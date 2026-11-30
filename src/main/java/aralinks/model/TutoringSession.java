package aralinks.model;
import aralinks.users.*; import aralinks.model.enums.*; import java.time.*;
public class TutoringSession {
 private final String id; private final Tutor tutor; private final Learner learner; private final Course course;
 private final LocalDate date; private final LocalTime start,end; private SessionStatus status=SessionStatus.SCHEDULED;
 public TutoringSession(String id,Request r,LocalDate date){
  if(id==null||id.isBlank()||r==null||date==null||r.getStatus()!=aralinks.model.enums.RequestStatus.ACCEPTED)throw new IllegalArgumentException("Accepted request and date required");
  this.id=id;this.tutor=r.getTutor();this.learner=r.getLearner();this.course=r.getCourse();this.date=date;this.start=r.getStart();this.end=r.getEnd();learner.addToHistory(this);
 }
 public void markCompleted(){if(status!=SessionStatus.SCHEDULED)throw new IllegalStateException("Session is not scheduled");status=SessionStatus.COMPLETED;liveSince=null;}
 // ---- Where it happens, and the live state that lets the learner join (same flow as group classes) ----
 private String platform="Google Meet",meetingLink="",chatLink=""; private LocalDateTime liveSince;
 public String getPlatform(){return platform;} public String getMeetingLink(){return meetingLink;} public String getChatLink(){return chatLink;}
 public void setMeeting(String platform,String meetingLink,String chatLink)throws aralinks.exception.InvalidLinkException{
  if(platform==null||platform.isBlank())throw new IllegalArgumentException("Choose a platform");
  String call=meetingLink==null?"":meetingLink.trim(),chat=chatLink==null?"":chatLink.trim();
  if(!call.isEmpty()&&!(call.startsWith("http://")||call.startsWith("https://")))throw new aralinks.exception.InvalidLinkException(call);
  if(!chat.isEmpty()&&!(chat.startsWith("http://")||chat.startsWith("https://")))throw new aralinks.exception.InvalidLinkException(chat);
  this.platform=platform;this.meetingLink=call;this.chatLink=chat;
 }
 public boolean isLive(){return liveSince!=null;} public LocalDateTime getLiveSince(){return liveSince;}
 /** Opens the session so the learner can join the call. */
 public void startSession(LocalDateTime now){
  if(status!=SessionStatus.SCHEDULED)throw new IllegalStateException("Session is not scheduled");
  if(isLive())throw new IllegalStateException("This session is already running.");
  liveSince=now;
 }
 public void cancel(){if(status!=SessionStatus.SCHEDULED)throw new IllegalStateException("Session is not scheduled");status=SessionStatus.CANCELLED;liveSince=null;}
 public double computeCost(){return Duration.between(start,end).toMinutes()/60.0*tutor.getHourlyRate();}
 public boolean includes(Learner l){return learner==l;} public Tutor getTutor(){return tutor;} public SessionStatus getStatus(){return status;}
 public Learner getLearner(){return learner;} public Course getCourse(){return course;} public LocalDate getDate(){return date;}
 public LocalTime getStart(){return start;} public LocalTime getEnd(){return end;}
 /** e.g. "Java Programming · Mon, Nov 30 · 10:00 AM–11:00 AM · ₱200 · Scheduled" */
 public String getDetails(){
  java.time.format.DateTimeFormatter day=java.time.format.DateTimeFormatter.ofPattern("EEE, MMM d",java.util.Locale.ENGLISH),
   time=java.time.format.DateTimeFormatter.ofPattern("h:mm a",java.util.Locale.ENGLISH);
  String label=status.name().charAt(0)+status.name().substring(1).toLowerCase();
  return course+" · "+day.format(date)+" · "+time.format(start)+"–"+time.format(end)+" · ₱"+Math.round(computeCost())+" · "+label;
 }
}
