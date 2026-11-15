package aralinks.model;
import aralinks.users.*; import aralinks.model.enums.*; import java.time.*;
public class TutoringSession {
 private final String id; private final Tutor tutor; private final Learner learner; private final Course course;
 private final LocalDate date; private final LocalTime start,end; private SessionStatus status=SessionStatus.SCHEDULED;
 public TutoringSession(String id,Request r,LocalDate date){
  if(id==null||id.isBlank()||r==null||date==null||r.getStatus()!=aralinks.model.enums.RequestStatus.ACCEPTED)throw new IllegalArgumentException("Accepted request and date required");
  this.id=id;this.tutor=r.getTutor();this.learner=r.getLearner();this.course=r.getCourse();this.date=date;this.start=r.getStart();this.end=r.getEnd();learner.addToHistory(this);
 }
 public void markCompleted(){if(status!=SessionStatus.SCHEDULED)throw new IllegalStateException("Session is not scheduled");status=SessionStatus.COMPLETED;}
 public void cancel(){if(status!=SessionStatus.SCHEDULED)throw new IllegalStateException("Session is not scheduled");status=SessionStatus.CANCELLED;}
 public double computeCost(){return Duration.between(start,end).toMinutes()/60.0*tutor.getHourlyRate();}
 public boolean includes(Learner l){return learner==l;} public Tutor getTutor(){return tutor;} public SessionStatus getStatus(){return status;}
 public String getDetails(){return course+" on "+date+" "+start+"-"+end+" | PHP "+computeCost()+" | "+status;}
}
