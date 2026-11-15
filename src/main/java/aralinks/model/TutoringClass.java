package aralinks.model;
import aralinks.model.enums.*; import aralinks.users.*; import aralinks.exception.*; import java.util.*;
public class TutoringClass {
 private final String id; private final Tutor tutor; private final Course course; private final int maxCapacity; private final double rate;
 private final List<Learner> participants=new ArrayList<>(); private String classroomLink="",platform=""; private ClassStatus status=ClassStatus.OPEN;
 public TutoringClass(String id,Tutor tutor,Course course,int maxCapacity,double rate){
  if(id==null||id.isBlank()||tutor==null||course==null||maxCapacity<1||rate<0)throw new IllegalArgumentException("Invalid class");
  this.id=id;this.tutor=tutor;this.course=course;this.maxCapacity=maxCapacity;this.rate=rate;
 }
 public void addLearner(Learner learner){if(status!=ClassStatus.OPEN||learner==null||participants.contains(learner))throw new IllegalStateException("Cannot enroll");participants.add(learner);if(isFull())status=ClassStatus.FULL;}
 public void removeLearner(Learner learner){if(status!=ClassStatus.OPEN&&status!=ClassStatus.FULL)throw new IllegalStateException("Class is closed");participants.remove(learner);status=ClassStatus.OPEN;}
 public boolean isFull(){return participants.size()>=maxCapacity;} public int getAvailableSlots(){return maxCapacity-participants.size();}
 public void setClassroomLink(String link)throws InvalidLinkException{if(link==null||!(link.startsWith("http://")||link.startsWith("https://")))throw new InvalidLinkException(link);classroomLink=link;}
 public void startClass(){if(status!=ClassStatus.OPEN&&status!=ClassStatus.FULL)throw new IllegalStateException("Class cannot start");status=ClassStatus.ONGOING;}
 public void endClass(){if(status!=ClassStatus.ONGOING)throw new IllegalStateException("Class is not ongoing");status=ClassStatus.COMPLETED;}
 public void cancel(){if(status==ClassStatus.COMPLETED)throw new IllegalStateException("Completed class cannot be cancelled");status=ClassStatus.CANCELLED;}
 public ClassStatus getStatus(){return status;} public List<Learner> getParticipants(){return Collections.unmodifiableList(participants);}
 public int getMaxCapacity(){return maxCapacity;} public double getRate(){return rate;}
 public Tutor getTutor(){return tutor;} public Course getCourse(){return course;}
 public String getClassroomLink(){return classroomLink;}
}
