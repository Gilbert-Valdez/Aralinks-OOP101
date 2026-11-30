package aralinks;
import aralinks.users.*; import aralinks.model.*; import aralinks.model.enums.*;
import org.junit.jupiter.api.Test; import static org.junit.jupiter.api.Assertions.*;
import java.time.*; import java.util.*;
class TutoringFlowTest {
 @Test void requestToReviewFlow() throws Exception {
  Course course=new Course("CS101","OOP 101","CS","Peer");
  Tutor tutor=new Tutor("T","1","Tutor","t@example.com","pw","University",250,"Java");
  Learner learner=new Learner("L","2","Learner","l@example.com","pw","University",2,"CS");
  tutor.addCourse(course);tutor.addAvailability(DayOfWeek.MONDAY,LocalTime.of(9,0),LocalTime.of(12,0));
  assertEquals(List.of(tutor),learner.searchTutors(List.of(tutor),course,300));
  Request request=learner.submitRequest("R",tutor,course,DayOfWeek.MONDAY,LocalTime.of(10,0),LocalTime.of(11,0),"Help");
  assertThrows(aralinks.exception.DuplicateRequestException.class,()->learner.submitRequest("R2",tutor,course,DayOfWeek.MONDAY,LocalTime.of(10,0),LocalTime.of(11,0),"Again"));
  TutoringSession session=tutor.acceptRequest(request,"S",LocalDate.of(2026,11,16));
  assertEquals(RequestStatus.ACCEPTED,request.getStatus());assertEquals(250,session.computeCost());
  tutor.completeSession(session); Review review=learner.rateSession("V",session,5,"Great");
  assertEquals(5,tutor.computeAverageRating(List.of(review)));
  assertEquals(SessionStatus.COMPLETED,session.getStatus());
 }

 @Test void joinedLearnerCanRateClassAfterFirstMeeting() throws Exception {
  Course course=new Course("CS102","Java Basics","CS","Group");
  Tutor tutor=new Tutor("T","1","Tutor","t@example.com","pw","University",250,"Java");
  Learner learner=new Learner("L","2","Learner","l@example.com","pw","University",2,"CS");
  TutoringClass tutoringClass=new TutoringClass("C",tutor,course,5,150);
  tutoringClass.setSchedule(List.of(DayOfWeek.MONDAY),LocalTime.of(15,0),LocalTime.of(17,0));
  tutoringClass.setStartDate(LocalDate.of(2026,11,2));
  tutoringClass.addLearner(learner);
  assertThrows(IllegalStateException.class,()->learner.rateClass("V1",tutoringClass,4,"Good"));
  tutoringClass.completeMeeting(LocalDate.of(2026,11,2),List.of(learner),"");

  Review review=learner.rateClass("V2",tutoringClass,4,"Good");
  assertSame(tutoringClass,review.getTutoringClass());
  assertSame(tutor,review.getTutor());
  assertEquals(4,tutor.computeAverageRating(List.of(review)));
 }
 @Test void faceToFaceClassStoresAddressAndChatLink() throws Exception {
  Tutor tutor=new Tutor("T","1","Tutor","t@example.com","pw","University",250,"Java");
  TutoringClass tutoringClass=new TutoringClass("C",tutor,new Course("CS103","OOP","CS","Group"),5,150);
  assertThrows(IllegalArgumentException.class,()->tutoringClass.setAddress("  "));
  tutoringClass.setAddress(" Room 301, CICS Building ");
  assertEquals("Room 301, CICS Building",tutoringClass.getAddress());
  assertThrows(aralinks.exception.InvalidLinkException.class,()->tutoringClass.setChatLink("m.me/group"));
  tutoringClass.setChatLink("https://m.me/j/abc");
  assertEquals("https://m.me/j/abc",tutoringClass.getChatLink());
  tutoringClass.setChatLink("");
  assertEquals("",tutoringClass.getChatLink());
 }
 @Test void tutorCanRescheduleOpenClass() {
  Tutor tutor=new Tutor("T","1","Tutor","t@example.com","pw","University",250,"Java");
  TutoringClass tutoringClass=new TutoringClass("C",tutor,new Course("CS104","OOP","CS","Group"),5,150);
  tutoringClass.setSchedule(List.of(DayOfWeek.WEDNESDAY,DayOfWeek.MONDAY),LocalTime.of(15,0),LocalTime.of(17,0));
  assertEquals("Mon, Wed · 3:00 PM–5:00 PM",tutoringClass.getScheduleText());
  assertThrows(IllegalArgumentException.class,()->tutoringClass.setSchedule(List.of(),LocalTime.of(9,0),LocalTime.of(10,0)));
  assertThrows(IllegalArgumentException.class,()->tutoringClass.setSchedule(List.of(DayOfWeek.FRIDAY),LocalTime.of(10,0),LocalTime.of(9,0)));
  tutoringClass.cancel();
  assertThrows(IllegalStateException.class,()->tutoringClass.setSchedule(List.of(DayOfWeek.FRIDAY),LocalTime.of(9,0),LocalTime.of(10,0)));
 }
 @Test void classRunsResetRosterButKeepHistory() {
  Tutor tutor=new Tutor("T","1","Tutor","t@example.com","pw","University",250,"Java");
  Learner cara=new Learner("L1","2","Cara","c@example.com","pw","University",2,"CS");
  Learner dan=new Learner("L2","3","Dan","d@example.com","pw","University",2,"CS");
  TutoringClass tutoringClass=new TutoringClass("C",tutor,new Course("CS105","OOP","CS","Group"),5,150);
  tutoringClass.setSchedule(List.of(DayOfWeek.MONDAY,DayOfWeek.WEDNESDAY),LocalTime.of(15,0),LocalTime.of(17,0));
  tutoringClass.setStartDate(LocalDate.of(2026,11,2));
  LocalDate wednesday=LocalDate.of(2026,11,4);
  assertThrows(IllegalStateException.class,()->tutoringClass.completeMeeting(wednesday,List.of(),""));
  tutoringClass.addLearner(cara);tutoringClass.addLearner(dan);

  // Thursday: the due meeting is Wednesday's; the next upcoming one is Monday.
  LocalDate thursday=LocalDate.of(2026,11,5);
  assertEquals(wednesday,tutoringClass.meetingDue(thursday));
  ClassMeeting meeting=tutoringClass.completeMeeting(wednesday,List.of(cara),"Covered loops");
  assertEquals(List.of(cara),meeting.getAttendees());
  assertEquals(ClassStatus.OPEN,tutoringClass.getStatus());
  assertEquals(LocalDate.of(2026,11,9),tutoringClass.nextMeeting(thursday));
  assertEquals(LocalDate.of(2026,11,9),tutoringClass.meetingDue(thursday));
  assertEquals("Mon, Nov 9 · 3:00 PM–5:00 PM",tutoringClass.formatMeeting(LocalDate.of(2026,11,9)));
  assertThrows(IllegalStateException.class,()->tutoringClass.completeMeeting(wednesday,List.of(cara),""));
  assertThrows(IllegalArgumentException.class,()->tutoringClass.completeMeeting(thursday,List.of(cara),""));

  tutoringClass.cancelMeeting(LocalDate.of(2026,11,9));
  tutoringClass.completeMeeting(LocalDate.of(2026,11,11),List.of(cara,dan),"");
  assertEquals(2,tutoringClass.getMeetingsDone());
  assertEquals(3,tutoringClass.getMeetings().size());
  assertEquals(MeetingStatus.CANCELLED,tutoringClass.getMeetings().get(1).getStatus());

  // Ending the run clears the roster; history and the right to rate stay.
  ClassRun run=tutoringClass.endRun(LocalDate.of(2026,11,12));
  assertEquals(1,run.getNumber());
  assertEquals(List.of(cara,dan),run.getMembers());
  assertEquals(2,run.getMeetingsDone());
  assertTrue(tutoringClass.getParticipants().isEmpty());
  assertTrue(tutoringClass.getMeetings().isEmpty());
  assertEquals(2,tutoringClass.getRunNumber());
  assertEquals(2,tutoringClass.getTotalMeetingsDone());
  assertTrue(tutoringClass.hasAttended(cara));
  assertThrows(IllegalStateException.class,()->tutoringClass.endRun(LocalDate.of(2026,11,12)));

  // A fresh group can join and meet on the same schedule.
  Learner ella=new Learner("L3","4","Ella","e@example.com","pw","University",2,"CS");
  tutoringClass.addLearner(ella);
  assertEquals(LocalDate.of(2026,11,16),tutoringClass.meetingDue(LocalDate.of(2026,11,16)));
  tutoringClass.completeMeeting(LocalDate.of(2026,11,16),List.of(ella),"");
  assertEquals(3,tutoringClass.getTotalMeetingsDone());
  assertEquals(4,tutoringClass.getAllMeetings().size());
 }
 @Test void pastStudentsCanStillRateAfterRunEnds() throws Exception {
  Tutor tutor=new Tutor("T","1","Tutor","t@example.com","pw","University",250,"Java");
  Learner cara=new Learner("L1","2","Cara","c@example.com","pw","University",2,"CS");
  TutoringClass tutoringClass=new TutoringClass("C",tutor,new Course("CS106","OOP","CS","Group"),5,150);
  tutoringClass.setSchedule(List.of(DayOfWeek.MONDAY),LocalTime.of(15,0),LocalTime.of(17,0));
  tutoringClass.setStartDate(LocalDate.of(2026,11,2));
  tutoringClass.addLearner(cara);
  tutoringClass.endRun(LocalDate.of(2026,11,3));
  assertThrows(IllegalStateException.class,()->cara.rateClass("V0",tutoringClass,5,"No meetings yet"));

  tutoringClass.addLearner(cara);
  tutoringClass.completeMeeting(LocalDate.of(2026,11,9),List.of(cara),"");
  tutoringClass.endRun(LocalDate.of(2026,11,10));
  Review review=cara.rateClass("V1",tutoringClass,5,"Great run");
  assertEquals(5,review.getRating());
 }
 @Test void classOpensOnlyWhileSessionIsLive() {
  Tutor tutor=new Tutor("T","1","Tutor","t@example.com","pw","University",250,"Java");
  Learner cara=new Learner("L1","2","Cara","c@example.com","pw","University",2,"CS");
  TutoringClass tutoringClass=new TutoringClass("C",tutor,new Course("CS107","OOP","CS","Group"),5,150);
  tutoringClass.setSchedule(List.of(DayOfWeek.MONDAY),LocalTime.of(15,0),LocalTime.of(17,0));
  tutoringClass.setStartDate(LocalDate.of(2026,11,2));
  LocalDate monday=LocalDate.of(2026,11,2);
  assertThrows(IllegalStateException.class,()->tutoringClass.startSession(monday,LocalDateTime.of(2026,11,2,15,0)));
  tutoringClass.addLearner(cara);
  assertFalse(tutoringClass.isLive());
  assertThrows(IllegalStateException.class,()->tutoringClass.endSession(List.of(cara),""));

  tutoringClass.startSession(monday,LocalDateTime.of(2026,11,2,15,2));
  assertTrue(tutoringClass.isLive());
  assertEquals(monday,tutoringClass.getLiveDate());
  assertThrows(IllegalStateException.class,()->tutoringClass.startSession(monday,LocalDateTime.of(2026,11,2,15,3)));
  assertThrows(IllegalStateException.class,()->tutoringClass.cancelMeeting(monday));
  assertThrows(IllegalStateException.class,()->tutoringClass.endRun(monday));

  ClassMeeting meeting=tutoringClass.endSession(List.of(cara),"");
  assertTrue(meeting.wasPresent(cara)); // tagged present by the tutor; no "join" needed
  assertFalse(tutoringClass.isLive());
  assertEquals(monday,meeting.getDate());
  assertEquals(1,tutoringClass.getMeetingsDone());
  assertEquals(LocalDate.of(2026,11,9),tutoringClass.meetingDue(LocalDate.of(2026,11,3)));
 }
 @Test void learnerCanChangeTheirRating() throws Exception {
  Tutor tutor=new Tutor("T","1","Tutor","t@example.com","pw","University",250,"Java");
  Learner cara=new Learner("L1","2","Cara","c@example.com","pw","University",2,"CS");
  Learner dan=new Learner("L2","3","Dan","d@example.com","pw","University",2,"CS");
  TutoringClass tutoringClass=new TutoringClass("C",tutor,new Course("CS108","OOP","CS","Group"),5,150);
  tutoringClass.setSchedule(List.of(DayOfWeek.MONDAY),LocalTime.of(15,0),LocalTime.of(17,0));
  tutoringClass.setStartDate(LocalDate.of(2026,11,2));
  tutoringClass.addLearner(cara);
  tutoringClass.completeMeeting(LocalDate.of(2026,11,2),List.of(cara),"");
  Review review=cara.rateClass("V",tutoringClass,2,"Too fast");
  assertFalse(review.isEdited());

  review.edit(cara,5,"Much better now");
  assertEquals(5,review.getRating());
  assertEquals("Much better now",review.getComment());
  assertTrue(review.isEdited());
  assertEquals(5,tutor.computeAverageRating(List.of(review)));
  assertThrows(aralinks.exception.InvalidRatingException.class,()->review.edit(cara,6,""));
  assertThrows(IllegalArgumentException.class,()->review.edit(dan,1,"Not mine"));
 }
 @Test void privateSessionOpensOnlyWhileLive() throws Exception {
  Course course=new Course("CS109","OOP","CS","Peer");
  Tutor tutor=new Tutor("T","1","Tutor","t@example.com","pw","University",200,"Java");
  Learner cara=new Learner("L1","2","Cara","c@example.com","pw","University",2,"CS");
  tutor.addCourse(course);tutor.addAvailability(DayOfWeek.MONDAY,LocalTime.of(9,0),LocalTime.of(12,0));
  Request request=cara.submitRequest("R",tutor,course,DayOfWeek.MONDAY,LocalTime.of(10,0),LocalTime.of(11,0),"");
  TutoringSession session=tutor.acceptRequest(request,"S",LocalDate.of(2026,11,16));
  assertThrows(aralinks.exception.InvalidLinkException.class,()->session.setMeeting("Zoom","zoom.us/j/1",""));
  session.setMeeting("Zoom","https://zoom.us/j/123","");
  assertEquals("https://zoom.us/j/123",session.getMeetingLink());
  assertFalse(session.isLive());

  session.startSession(LocalDateTime.of(2026,11,16,10,0));
  assertTrue(session.isLive());
  assertThrows(IllegalStateException.class,()->session.startSession(LocalDateTime.of(2026,11,16,10,1)));
  tutor.completeSession(session);
  assertFalse(session.isLive());
  assertEquals(SessionStatus.COMPLETED,session.getStatus());
  assertThrows(IllegalStateException.class,()->session.startSession(LocalDateTime.of(2026,11,16,10,5)));
 }
}
