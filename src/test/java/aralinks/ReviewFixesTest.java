package aralinks;

import aralinks.exception.ClassFullException;
import aralinks.exception.InvalidRequestStateException;
import aralinks.model.Course;
import aralinks.model.Request;
import aralinks.model.TutoringClass;
import aralinks.model.TutoringSession;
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

/** Regression tests for the bugs found in the code review. */
class ReviewFixesTest {
    private static final LocalDate MONDAY = LocalDate.of(2026, 11, 2);

    private static Tutor tutor() throws Exception {
        Tutor tutor = new Tutor("T", "1", "Ben", "b@example.com", "pw", "U", 200, "");
        tutor.addAvailability(DayOfWeek.MONDAY, LocalTime.of(9, 0), LocalTime.of(17, 0));
        return tutor;
    }

    private static Learner learner(String name) {
        return new Learner(name, name, name, name + "@example.com", "pw", "U", 2, "CS");
    }

    private static TutoringClass mondayClass(Tutor tutor, int seats) {
        TutoringClass group = new TutoringClass("C", tutor, new Course("java", "Java Programming", "A", "G"), seats, 100);
        group.setSchedule(List.of(DayOfWeek.MONDAY), LocalTime.of(15, 0), LocalTime.of(17, 0));
        group.setStartDate(MONDAY);
        return group;
    }

    @Test
    void cannotRemoveStudentDuringLiveSessionSoClassNeverGetsStuck() throws Exception {
        Learner cara = learner("Cara");
        TutoringClass group = mondayClass(tutor(), 5);
        group.addLearner(cara);
        group.startSession(MONDAY, LocalDateTime.of(2026, 11, 2, 15, 0));
        assertThrows(IllegalStateException.class, () -> group.removeLearner(cara));
        assertTrue(group.isLive());
        assertEquals(1, group.endSession(List.of(cara), "").getAttendees().size());
        assertFalse(group.isLive());
    }

    @Test
    void failedEndSessionKeepsTheSessionLive() throws Exception {
        Learner cara = learner("Cara");
        Learner stranger = learner("Stranger");
        TutoringClass group = mondayClass(tutor(), 5);
        group.addLearner(cara);
        group.startSession(MONDAY, LocalDateTime.of(2026, 11, 2, 15, 0));
        assertThrows(IllegalArgumentException.class, () -> group.endSession(List.of(stranger), ""));
        assertTrue(group.isLive(), "the meeting must not be lost when logging it fails");
        assertEquals(0, group.getMeetings().size());
    }

    @Test
    void fullClassThrowsClassFullException() throws Exception {
        TutoringClass group = mondayClass(tutor(), 1);
        group.addLearner(learner("Cara"));
        assertThrows(ClassFullException.class, () -> group.addLearner(learner("Dan")));
    }

    @Test
    void sessionCostKeepsTheRateItWasBookedAt() throws Exception {
        Tutor tutor = tutor();
        Learner cara = learner("Cara");
        Course course = new Course("java", "Java Programming", "A", "P");
        Request request = cara.submitRequest("R", tutor, course, DayOfWeek.MONDAY,
                LocalTime.of(10, 0), LocalTime.of(11, 0), "");
        TutoringSession session = tutor.acceptRequest(request, "S", MONDAY);
        tutor.setRate(500);
        assertEquals(200, session.computeCost());
    }

    @Test
    void tutorCannotBeDoubleBooked() throws Exception {
        Tutor tutor = tutor();
        Course course = new Course("java", "Java Programming", "A", "P");
        Request first = learner("Cara").submitRequest("R1", tutor, course, DayOfWeek.MONDAY,
                LocalTime.of(10, 0), LocalTime.of(11, 0), "");
        Request second = learner("Dan").submitRequest("R2", tutor, course, DayOfWeek.MONDAY,
                LocalTime.of(10, 30), LocalTime.of(11, 30), "");
        tutor.acceptRequest(first, "S1", MONDAY);
        assertThrows(InvalidRequestStateException.class, () -> tutor.acceptRequest(second, "S2", MONDAY));
        assertTrue(second.isPending());
        assertDoesNotThrow(() -> tutor.acceptRequest(second, "S2", MONDAY.plusWeeks(1)));
    }

    @Test
    void learnerAndTutorCanCancelAScheduledSession() throws Exception {
        Tutor tutor = tutor();
        Learner cara = learner("Cara");
        Course course = new Course("java", "Java Programming", "A", "P");
        TutoringSession session = tutor.acceptRequest(cara.submitRequest("R", tutor, course, DayOfWeek.MONDAY,
                LocalTime.of(10, 0), LocalTime.of(11, 0), ""), "S", MONDAY);
        assertThrows(IllegalArgumentException.class, () -> learner("Dan").cancelSession(session));
        cara.cancelSession(session);
        assertEquals(SessionStatus.CANCELLED, session.getStatus());
        assertThrows(IllegalStateException.class, () -> tutor.cancelSession(session));
    }

    @Test
    void tutorProfileDetailsLiveOnTheTutor() throws Exception {
        Tutor tutor = tutor();
        tutor.setBio("  New bio  ");
        tutor.setProgram("BS CS");
        tutor.setYearLevel(3);
        assertEquals("New bio", tutor.getBio());
        assertEquals(3, tutor.getYearLevel());
        assertThrows(IllegalArgumentException.class, () -> tutor.setYearLevel(9));
    }

    @Test
    void storeSharesOneCourseCatalogAndTutorsTeachTheirClasses() {
        DemoStore store = new DemoStore();
        assertSame(store.course("Java Programming"), store.course("Java Programming"));
        for (DemoStore.Listing listing : store.listings) {
            assertTrue(DemoStore.subjects().contains(listing.course().getName()));
            assertTrue(listing.tutor().teaches(listing.course()));
        }
        assertEquals("physics", DemoStore.bannerKey("Physics for Engineers"));
    }

    @Test
    void initialsWorkForOneWordNames() {
        assertEquals("GI", Avatars.initials("Gilbert"));
        assertEquals("BR", Avatars.initials("Ben  Reyes"));
    }
}
