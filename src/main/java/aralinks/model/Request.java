package aralinks.model;
import aralinks.users.*; import aralinks.model.enums.*; import aralinks.exception.*; import java.time.*;
public class Request {
 private final String id, message; private final Learner learner; private final Tutor tutor; private final Course course;
 private final DayOfWeek day; private final LocalTime start,end; private RequestStatus status=RequestStatus.PENDING;
 public Request(String id,Learner learner,Tutor tutor,Course course,DayOfWeek day,LocalTime start,LocalTime end,String message){
  if(id==null||id.isBlank()||learner==null||tutor==null||course==null||day==null||start==null||end==null||!end.isAfter(start)) throw new IllegalArgumentException("Invalid request");
  this.id=id;this.learner=learner;this.tutor=tutor;this.course=course;this.day=day;this.start=start;this.end=end;this.message=message==null?"":message;
 }
 private void change(RequestStatus next)throws InvalidRequestStateException{if(!isPending())throw new InvalidRequestStateException("Only pending requests can change");status=next;}
 public void accept()throws InvalidRequestStateException{change(RequestStatus.ACCEPTED);}
 public void decline()throws InvalidRequestStateException{change(RequestStatus.DECLINED);}
 public void cancel()throws InvalidRequestStateException{change(RequestStatus.CANCELLED);}
 public boolean isPending(){return status==RequestStatus.PENDING;}
 public Learner getLearner(){return learner;} public Tutor getTutor(){return tutor;} public Course getCourse(){return course;}
 public DayOfWeek getDay(){return day;} public LocalTime getStart(){return start;} public LocalTime getEnd(){return end;}
 public RequestStatus getStatus(){return status;}
 public String getMessage(){return message;}
 /** e.g. "Java Programming with Ben Reyes · Mondays 10:00 AM–11:00 AM" */
 public String getDetails(){
  java.time.format.DateTimeFormatter time=java.time.format.DateTimeFormatter.ofPattern("h:mm a",java.util.Locale.ENGLISH);
  String dayName=day.getDisplayName(java.time.format.TextStyle.FULL,java.util.Locale.ENGLISH);
  return course+" with "+tutor.getName()+" · "+dayName+" "+time.format(start)+"–"+time.format(end);
 }
}
