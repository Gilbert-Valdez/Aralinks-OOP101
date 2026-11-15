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
}
