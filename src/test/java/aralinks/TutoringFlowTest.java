package aralinks;

import aralinks.exception.DuplicateRequestException;
import aralinks.exception.InvalidLinkException;
import aralinks.exception.InvalidRatingException;
import aralinks.model.ClassMeeting;
import aralinks.model.ClassRun;
import aralinks.model.Course;
import aralinks.model.Request;
import aralinks.model.Review;
import aralinks.model.TutoringClass;
import aralinks.model.TutoringSession;
import aralinks.model.enums.ClassStatus;
import aralinks.model.enums.MeetingStatus;
import aralinks.model.enums.RequestStatus;
import aralinks.model.enums.SessionStatus;
import aralinks.users.Learner;
import aralinks.users.Tutor;
import org.junit.jupiter.api.Test;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class TutoringFlowTest {

    // ---- Test fixtures ----

    private static Tutor tutor(double rate) {
        return new Tutor("T", "1", "Tutor", "t@example.com", "pw", "University", rate, "Java");
    }

    private static Learner learner(String id, String srCode, String name) {
        return new Learner(id, srCode, name, name.toLowerCase().charAt(0) + "@example.com", "pw", "University", 2, "CS");
    }

    /** A 5-seat class that meets on the given days, 3–5 PM, starting Monday Nov 2, 2026. */
    private static TutoringClass classMeetingOn(Tutor tutor, String courseId, DayOfWeek... days) {
        TutoringClass tutoringClass = new TutoringClass("C", tutor, new Course(courseId, "OOP", "CS", "Group"), 5, 150);
        tutoringClass.setSchedule(List.of(days), LocalTime.of(15, 0), LocalTime.of(17, 0));
        tutoringClass.setStartDate(LocalDate.of(2026, 11, 2));
        return tutoringClass;
    }

    private static LocalDate nov(int day) {
        return LocalDate.of(2026, 11, day);
    }

    // ---- Private sessions ----

    @Test
    void requestToReviewFlow() throws Exception {
        Course course = new Course("CS101", "OOP 101", "CS", "Peer");
        Tutor tutor = tutor(250);
        Learner learner = new Learner("L", "2", "Learner", "l@example.com", "pw", "University", 2, "CS");
        tutor.addCourse(course);
        tutor.addAvailability(DayOfWeek.MONDAY, LocalTime.of(9, 0), LocalTime.of(12, 0));
        assertEquals(List.of(tutor), learner.searchTutors(List.of(tutor), course, 300));

        Request request = learner.submitRequest("R", tutor, course, DayOfWeek.MONDAY,
                LocalTime.of(10, 0), LocalTime.of(11, 0), "Help");
        assertThrows(DuplicateRequestException.class, () -> learner.submitRequest("R2", tutor, course,
                DayOfWeek.MONDAY, LocalTime.of(10, 0), LocalTime.of(11, 0), "Again"));

        TutoringSession session = tutor.acceptRequest(request, "S", nov(16));
        assertEquals(RequestStatus.ACCEPTED, request.getStatus());
        assertEquals(250, session.computeCost());

        tutor.completeSession(session);
        Review review = learner.rateSession("V", session, 5, "Great");
        assertEquals(5, tutor.computeAverageRating(List.of(review)));
        assertEquals(SessionStatus.COMPLETED, session.getStatus());
    }

    @Test
    void privateSessionOpensOnlyWhileLive() throws Exception {
        Course course = new Course("CS109", "OOP", "CS", "Peer");
        Tutor tutor = tutor(200);
        Learner cara = learner("L1", "2", "Cara");
        tutor.addCourse(course);
        tutor.addAvailability(DayOfWeek.MONDAY, LocalTime.of(9, 0), LocalTime.of(12, 0));
        Request request = cara.submitRequest("R", tutor, course, DayOfWeek.MONDAY,
                LocalTime.of(10, 0), LocalTime.of(11, 0), "");
        TutoringSession session = tutor.acceptRequest(request, "S", nov(16));

        assertThrows(InvalidLinkException.class, () -> session.setMeeting("Zoom", "zoom.us/j/1", ""));
        session.setMeeting("Zoom", "https://zoom.us/j/123", "");
        assertEquals("https://zoom.us/j/123", session.getMeetingLink());
        assertFalse(session.isLive());

        session.startSession(LocalDateTime.of(2026, 11, 16, 10, 0));
        assertTrue(session.isLive());
        assertThrows(IllegalStateException.class, () -> session.startSession(LocalDateTime.of(2026, 11, 16, 10, 1)));

        tutor.completeSession(session);
        assertFalse(session.isLive());
        assertEquals(SessionStatus.COMPLETED, session.getStatus());
        assertThrows(IllegalStateException.class, () -> session.startSession(LocalDateTime.of(2026, 11, 16, 10, 5)));
    }

    // ---- Group classes: setup ----

    @Test
    void faceToFaceClassStoresAddressAndChatLink() throws Exception {
        TutoringClass tutoringClass = new TutoringClass("C", tutor(250), new Course("CS103", "OOP", "CS", "Group"), 5, 150);

        assertThrows(IllegalArgumentException.class, () -> tutoringClass.setAddress("  "));
        tutoringClass.setAddress(" Room 301, CICS Building ");
        assertEquals("Room 301, CICS Building", tutoringClass.getAddress());

        assertThrows(InvalidLinkException.class, () -> tutoringClass.setChatLink("m.me/group"));
        tutoringClass.setChatLink("https://m.me/j/abc");
        assertEquals("https://m.me/j/abc", tutoringClass.getChatLink());
        tutoringClass.setChatLink("");
        assertEquals("", tutoringClass.getChatLink());
    }

    @Test
    void tutorCanChangeSeats() throws Exception {
        TutoringClass tutoringClass = new TutoringClass("C", tutor(250), new Course("CS105", "OOP", "CS", "Group"), 2, 150);
        Learner cara = learner("L1", "1", "Cara");
        Learner dan = learner("L2", "2", "Dan");
        tutoringClass.addLearner(cara);
        tutoringClass.addLearner(dan);
        assertEquals(ClassStatus.FULL, tutoringClass.getStatus());

        tutoringClass.setMaxCapacity(4);
        assertEquals(ClassStatus.OPEN, tutoringClass.getStatus());
        assertEquals(2, tutoringClass.getAvailableSlots());

        assertThrows(IllegalArgumentException.class, () -> tutoringClass.setMaxCapacity(1));
        assertThrows(IllegalArgumentException.class, () -> tutoringClass.setMaxCapacity(0));
        assertEquals(4, tutoringClass.getMaxCapacity());

        tutoringClass.setMaxCapacity(2);
        assertEquals(ClassStatus.FULL, tutoringClass.getStatus());

        tutoringClass.cancel();
        assertThrows(IllegalStateException.class, () -> tutoringClass.setMaxCapacity(10));
    }

    @Test
    void tutorCanRescheduleOpenClass() {
        TutoringClass tutoringClass = new TutoringClass("C", tutor(250), new Course("CS104", "OOP", "CS", "Group"), 5, 150);
        tutoringClass.setSchedule(List.of(DayOfWeek.WEDNESDAY, DayOfWeek.MONDAY), LocalTime.of(15, 0), LocalTime.of(17, 0));
        assertEquals("Mon, Wed · 3:00 PM–5:00 PM", tutoringClass.getScheduleText());
        tutoringClass.setSchedule(List.of(DayOfWeek.values()), LocalTime.of(15, 0), LocalTime.of(17, 0));
        assertEquals("Daily · 3:00 PM–5:00 PM", tutoringClass.getScheduleText());
        tutoringClass.setSchedule(List.of(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY), LocalTime.of(15, 0), LocalTime.of(17, 0));

        assertThrows(IllegalArgumentException.class,
                () -> tutoringClass.setSchedule(List.of(), LocalTime.of(9, 0), LocalTime.of(10, 0)));
        assertThrows(IllegalArgumentException.class,
                () -> tutoringClass.setSchedule(List.of(DayOfWeek.FRIDAY), LocalTime.of(10, 0), LocalTime.of(9, 0)));

        tutoringClass.cancel();
        assertThrows(IllegalStateException.class,
                () -> tutoringClass.setSchedule(List.of(DayOfWeek.FRIDAY), LocalTime.of(9, 0), LocalTime.of(10, 0)));
    }

    // ---- Group classes: meetings, sessions and runs ----

    @Test
    void classRunsResetRosterButKeepHistory() throws Exception {
        Learner cara = learner("L1", "2", "Cara");
        Learner dan = learner("L2", "3", "Dan");
        TutoringClass tutoringClass = classMeetingOn(tutor(250), "CS105", DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY);
        LocalDate wednesday = nov(4);
        assertThrows(IllegalStateException.class, () -> tutoringClass.completeMeeting(wednesday, List.of(), ""));
        tutoringClass.addLearner(cara);
        tutoringClass.addLearner(dan);

        // Thursday: the due meeting is Wednesday's; the next upcoming one is Monday.
        LocalDate thursday = nov(5);
        assertEquals(wednesday, tutoringClass.meetingDue(thursday));
        ClassMeeting meeting = tutoringClass.completeMeeting(wednesday, List.of(cara), "Covered loops");
        assertEquals(List.of(cara), meeting.getAttendees());
        assertEquals(ClassStatus.OPEN, tutoringClass.getStatus());
        assertEquals(nov(9), tutoringClass.nextMeeting(thursday));
        assertEquals(nov(9), tutoringClass.meetingDue(thursday));
        assertEquals("Mon, Nov 9 · 3:00 PM–5:00 PM", tutoringClass.formatMeeting(nov(9)));
        assertThrows(IllegalStateException.class, () -> tutoringClass.completeMeeting(wednesday, List.of(cara), ""));
        assertThrows(IllegalArgumentException.class, () -> tutoringClass.completeMeeting(thursday, List.of(cara), ""));

        tutoringClass.cancelMeeting(nov(9));
        tutoringClass.completeMeeting(nov(11), List.of(cara, dan), "");
        assertEquals(2, tutoringClass.getMeetingsDone());
        assertEquals(3, tutoringClass.getMeetings().size());
        assertEquals(MeetingStatus.CANCELLED, tutoringClass.getMeetings().get(1).getStatus());

        // Ending the run clears the roster; history and the right to rate stay.
        ClassRun run = tutoringClass.endRun(nov(12));
        assertEquals(1, run.getNumber());
        assertEquals(List.of(cara, dan), run.getMembers());
        assertEquals(2, run.getMeetingsDone());
        assertTrue(tutoringClass.getParticipants().isEmpty());
        assertTrue(tutoringClass.getMeetings().isEmpty());
        assertEquals(2, tutoringClass.getRunNumber());
        assertEquals(2, tutoringClass.getTotalMeetingsDone());
        assertTrue(tutoringClass.hasAttended(cara));
        assertThrows(IllegalStateException.class, () -> tutoringClass.endRun(nov(12)));

        // A fresh group can join and meet on the same schedule.
        Learner ella = learner("L3", "4", "Ella");
        tutoringClass.addLearner(ella);
        assertEquals(nov(16), tutoringClass.meetingDue(nov(16)));
        tutoringClass.completeMeeting(nov(16), List.of(ella), "");
        assertEquals(3, tutoringClass.getTotalMeetingsDone());
        assertEquals(4, tutoringClass.getAllMeetings().size());
    }

    @Test
    void classOpensOnlyWhileSessionIsLive() throws Exception {
        Learner cara = learner("L1", "2", "Cara");
        TutoringClass tutoringClass = classMeetingOn(tutor(250), "CS107", DayOfWeek.MONDAY);
        LocalDate monday = nov(2);
        assertThrows(IllegalStateException.class,
                () -> tutoringClass.startSession(monday, LocalDateTime.of(2026, 11, 2, 15, 0)));
        tutoringClass.addLearner(cara);
        assertFalse(tutoringClass.isLive());
        assertThrows(IllegalStateException.class, () -> tutoringClass.endSession(List.of(cara), ""));

        tutoringClass.startSession(monday, LocalDateTime.of(2026, 11, 2, 15, 2));
        assertTrue(tutoringClass.isLive());
        assertEquals(monday, tutoringClass.getLiveDate());
        assertThrows(IllegalStateException.class,
                () -> tutoringClass.startSession(monday, LocalDateTime.of(2026, 11, 2, 15, 3)));
        assertThrows(IllegalStateException.class, () -> tutoringClass.cancelMeeting(monday));
        assertThrows(IllegalStateException.class, () -> tutoringClass.endRun(monday));

        ClassMeeting meeting = tutoringClass.endSession(List.of(cara), "");
        assertTrue(meeting.wasPresent(cara)); // tagged present by the tutor; no "join" needed
        assertFalse(tutoringClass.isLive());
        assertEquals(monday, meeting.getDate());
        assertEquals(1, tutoringClass.getMeetingsDone());
        assertEquals(nov(9), tutoringClass.meetingDue(nov(3)));
    }

    // ---- Group classes: ratings ----

    @Test
    void joinedLearnerCanRateClassAfterFirstMeeting() throws Exception {
        Tutor tutor = tutor(250);
        Learner learner = new Learner("L", "2", "Learner", "l@example.com", "pw", "University", 2, "CS");
        TutoringClass tutoringClass = new TutoringClass("C", tutor, new Course("CS102", "Java Basics", "CS", "Group"), 5, 150);
        tutoringClass.setSchedule(List.of(DayOfWeek.MONDAY), LocalTime.of(15, 0), LocalTime.of(17, 0));
        tutoringClass.setStartDate(nov(2));
        tutoringClass.addLearner(learner);
        assertThrows(IllegalStateException.class, () -> learner.rateClass("V1", tutoringClass, 4, "Good"));

        tutoringClass.completeMeeting(nov(2), List.of(learner), "");
        Review review = learner.rateClass("V2", tutoringClass, 4, "Good");
        assertSame(tutoringClass, review.getTutoringClass());
        assertSame(tutor, review.getTutor());
        assertEquals(4, tutor.computeAverageRating(List.of(review)));
    }

    @Test
    void pastStudentsCanStillRateAfterRunEnds() throws Exception {
        Learner cara = learner("L1", "2", "Cara");
        TutoringClass tutoringClass = classMeetingOn(tutor(250), "CS106", DayOfWeek.MONDAY);
        tutoringClass.addLearner(cara);
        tutoringClass.endRun(nov(3));
        assertThrows(IllegalStateException.class, () -> cara.rateClass("V0", tutoringClass, 5, "No meetings yet"));

        tutoringClass.addLearner(cara);
        tutoringClass.completeMeeting(nov(9), List.of(cara), "");
        tutoringClass.endRun(nov(10));
        Review review = cara.rateClass("V1", tutoringClass, 5, "Great run");
        assertEquals(5, review.getRating());
    }

    @Test
    void learnerCanChangeTheirRating() throws Exception {
        Tutor tutor = tutor(250);
        Learner cara = learner("L1", "2", "Cara");
        Learner dan = learner("L2", "3", "Dan");
        TutoringClass tutoringClass = classMeetingOn(tutor, "CS108", DayOfWeek.MONDAY);
        tutoringClass.addLearner(cara);
        tutoringClass.completeMeeting(nov(2), List.of(cara), "");
        Review review = cara.rateClass("V", tutoringClass, 2, "Too fast");
        assertFalse(review.isEdited());

        review.edit(cara, 5, "Much better now");
        assertEquals(5, review.getRating());
        assertEquals("Much better now", review.getComment());
        assertTrue(review.isEdited());
        assertEquals(5, tutor.computeAverageRating(List.of(review)));
        assertThrows(InvalidRatingException.class, () -> review.edit(cara, 6, ""));
        assertThrows(IllegalArgumentException.class, () -> review.edit(dan, 1, "Not mine"));
    }
}
