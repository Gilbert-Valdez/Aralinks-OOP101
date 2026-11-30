package aralinks.model;
import aralinks.model.enums.*; import aralinks.users.*; import aralinks.exception.*; import java.util.*; import java.time.*; import java.time.format.*;
public class TutoringClass {
 private final String id; private final Tutor tutor; private final Course course; private final int maxCapacity; private final double rate;
 private final List<Learner> participants=new ArrayList<>(); private String classroomLink="",platform="",address="",chatLink=""; private ClassStatus status=ClassStatus.OPEN;
 public TutoringClass(String id,Tutor tutor,Course course,int maxCapacity,double rate){
  if(id==null||id.isBlank()||tutor==null||course==null||maxCapacity<1||rate<0)throw new IllegalArgumentException("Invalid class");
  this.id=id;this.tutor=tutor;this.course=course;this.maxCapacity=maxCapacity;this.rate=rate;
 }
 public void addLearner(Learner learner){if(status!=ClassStatus.OPEN||learner==null||participants.contains(learner))throw new IllegalStateException("Cannot enroll");participants.add(learner);if(isFull())status=ClassStatus.FULL;}
 public void removeLearner(Learner learner){if(status!=ClassStatus.OPEN&&status!=ClassStatus.FULL)throw new IllegalStateException("Class is closed");participants.remove(learner);status=ClassStatus.OPEN;}
 public boolean isFull(){return participants.size()>=maxCapacity;} public int getAvailableSlots(){return maxCapacity-participants.size();}
 public void setClassroomLink(String link)throws InvalidLinkException{if(link==null||!(link.startsWith("http://")||link.startsWith("https://")))throw new InvalidLinkException(link);classroomLink=link;}
 public void setAddress(String address){if(address==null||address.isBlank())throw new IllegalArgumentException("Enter the meeting address for this face-to-face class.");this.address=address.trim();}
 public void setChatLink(String link)throws InvalidLinkException{if(link==null||link.isBlank()){chatLink="";return;}if(!(link.startsWith("http://")||link.startsWith("https://")))throw new InvalidLinkException(link);chatLink=link;}
 private final List<DayOfWeek> days=new ArrayList<>(); private LocalTime startTime, endTime;
 /** Sets the recurring meeting days and time; days are kept in week order. */
 public void setSchedule(Collection<DayOfWeek> meetingDays,LocalTime start,LocalTime end){
  if(meetingDays==null||meetingDays.isEmpty())throw new IllegalArgumentException("Select at least one day.");
  if(start==null||end==null||!end.isAfter(start))throw new IllegalArgumentException("End time must follow start time.");
  if(!isRunning())throw new IllegalStateException("Class is closed");
  days.clear();days.addAll(new TreeSet<>(meetingDays));startTime=start;endTime=end;
 }
 public List<DayOfWeek> getDays(){return Collections.unmodifiableList(days);} public LocalTime getStartTime(){return startTime;} public LocalTime getEndTime(){return endTime;}
 /** e.g. "Mon, Wed · 3:00 PM–5:00 PM" */
 public String getScheduleText(){
  if(days.isEmpty())return "Schedule not set";
  DateTimeFormatter time=DateTimeFormatter.ofPattern("h:mm a",Locale.ENGLISH);
  return String.join(", ",days.stream().map(d->d.getDisplayName(TextStyle.SHORT,Locale.ENGLISH)).toList())+" · "+time.format(startTime)+"–"+time.format(endTime);
 }
 // ---- Meetings: a running class meets on its schedule until the tutor ends it ----
 private final List<ClassMeeting> meetings=new ArrayList<>(); private LocalDate startDate=LocalDate.now();
 /** First day meetings can be logged; defaults to the day the class was created. */
 public void setStartDate(LocalDate date){if(date==null)throw new IllegalArgumentException("Start date is required");startDate=date;}
 public LocalDate getStartDate(){return startDate;}
 /** The day the tutor created the class; unlike the start date it never moves. */
 private LocalDate createdOn=LocalDate.now();
 public LocalDate getCreatedOn(){return createdOn;}
 public void setCreatedOn(LocalDate date){if(date==null)throw new IllegalArgumentException("Date is required");createdOn=date;}
 public boolean isRunning(){return status==ClassStatus.OPEN||status==ClassStatus.FULL;}
 private boolean meetsOn(LocalDate date){return days.contains(date.getDayOfWeek());}
 private LocalDate lastLogged(){return meetings.isEmpty()?null:meetings.get(meetings.size()-1).getDate();}
 /** Next scheduled date on or after {@code today} that has not been logged yet, or null without a schedule. */
 public LocalDate nextMeeting(LocalDate today){
  if(days.isEmpty())return null;
  LocalDate last=lastLogged(); LocalDate date=today.isBefore(startDate)?startDate:today;
  if(last!=null&&!last.isBefore(date))date=last.plusDays(1);
  while(!meetsOn(date))date=date.plusDays(1);
  return date;
 }
 /** The meeting a tutor would log now: this week's latest unlogged meeting so far, otherwise the next one. */
 public LocalDate meetingDue(LocalDate today){
  if(days.isEmpty())return null;
  LocalDate last=lastLogged();
  for(LocalDate date=today;date.isAfter(today.minusDays(7));date=date.minusDays(1)){
   if(date.isBefore(startDate)||(last!=null&&!date.isAfter(last)))break;
   if(meetsOn(date))return date;
  }
  return nextMeeting(today);
 }
 private void checkLoggable(LocalDate date){
  if(!isRunning())throw new IllegalStateException("This class has been taken down.");
  if(date==null||!meetsOn(date))throw new IllegalArgumentException("The class doesn't meet on that day.");
  if(date.isBefore(startDate))throw new IllegalArgumentException("That date is before the class started.");
  LocalDate last=lastLogged();
  if(last!=null&&!date.isAfter(last))throw new IllegalStateException("That meeting is already logged.");
 }
 // ---- Live session: students can only get into the class while the tutor has a session running ----
 private LocalDate liveDate; private LocalDateTime liveSince;
 public boolean isLive(){return liveDate!=null;}
 public LocalDate getLiveDate(){return liveDate;} public LocalDateTime getLiveSince(){return liveSince;}
 /** Opens the class for the given scheduled meeting; students can join the call until the session ends. */
 public void startSession(LocalDate date,LocalDateTime now){
  if(isLive())throw new IllegalStateException("A session is already running.");
  checkLoggable(date);
  if(participants.isEmpty())throw new IllegalStateException("Accept at least one student before starting a session.");
  liveDate=date;liveSince=now;
 }
 /** Closes the live session and logs it as a done meeting with the given attendance. */
 public ClassMeeting endSession(Collection<Learner> attendees,String note){
  if(!isLive())throw new IllegalStateException("Start a session first.");
  LocalDate date=liveDate;liveDate=null;liveSince=null;
  return logDone(date,attendees,note);
 }
 private void requireNotLive(){if(isLive())throw new IllegalStateException("End the current session first.");}

 /** Logs a meeting as done; the class keeps running with the same students. */
 public ClassMeeting completeMeeting(LocalDate date,Collection<Learner> attendees,String note){
  requireNotLive();
  return logDone(date,attendees,note);
 }
 private ClassMeeting logDone(LocalDate date,Collection<Learner> attendees,String note){
  checkLoggable(date);
  if(participants.isEmpty())throw new IllegalStateException("Accept at least one student before holding a meeting.");
  if(attendees!=null&&!participants.containsAll(attendees))throw new IllegalArgumentException("Only enrolled students can attend.");
  ClassMeeting meeting=new ClassMeeting(date,MeetingStatus.DONE,attendees,note);meetings.add(meeting);return meeting;
 }
 /** Calls off one meeting (e.g. a holiday); the class carries on and the next meeting moves forward. */
 public ClassMeeting cancelMeeting(LocalDate date){
  requireNotLive();
  checkLoggable(date);
  ClassMeeting meeting=new ClassMeeting(date,MeetingStatus.CANCELLED,List.of(),"");meetings.add(meeting);return meeting;
 }
 /** Meetings of the current run. */
 public List<ClassMeeting> getMeetings(){return Collections.unmodifiableList(meetings);}
 public int getMeetingsDone(){return (int)meetings.stream().filter(ClassMeeting::isDone).count();}

 // ---- Runs: ending a run clears the roster but keeps its meetings (and ratings) in history ----
 private final List<ClassRun> pastRuns=new ArrayList<>();
 public List<ClassRun> getPastRuns(){return Collections.unmodifiableList(pastRuns);}
 /** 1 for the first group of students, 2 after the first run ends, and so on. */
 public int getRunNumber(){return pastRuns.size()+1;}
 public int getTotalMeetingsDone(){return getMeetingsDone()+pastRuns.stream().mapToInt(ClassRun::getMeetingsDone).sum();}
 /** Every meeting this class has logged, oldest run first. */
 public List<ClassMeeting> getAllMeetings(){
  List<ClassMeeting> all=new ArrayList<>();pastRuns.forEach(run->all.addAll(run.getMeetings()));all.addAll(meetings);return all;
 }
 /** True when the learner was in a run (current or past) that held at least one meeting. */
 public boolean hasAttended(Learner learner){
  if(participants.contains(learner)&&getMeetingsDone()>0)return true;
  return pastRuns.stream().anyMatch(run->run.getMembers().contains(learner)&&run.getMeetingsDone()>0);
 }
 /**
  * Ends the current group of students: they and this run's meetings move into history, and the class
  * starts again with an empty roster on the same schedule. Ratings stay attached to the class.
  */
 public ClassRun endRun(LocalDate today){
  if(!isRunning())throw new IllegalStateException("This class has been taken down.");
  requireNotLive();
  if(participants.isEmpty()&&meetings.isEmpty())throw new IllegalStateException("There are no students or meetings to end yet.");
  ClassRun run=new ClassRun(getRunNumber(),participants,meetings,today);
  pastRuns.add(run);participants.clear();meetings.clear();status=ClassStatus.OPEN;
  startDate=today.plusDays(1);
  return run;
 }
 /** e.g. "Wed, Dec 2 · 3:00 PM–5:00 PM" */
 public String formatMeeting(LocalDate date){
  if(date==null)return "Schedule not set";
  DateTimeFormatter day=DateTimeFormatter.ofPattern("EEE, MMM d",Locale.ENGLISH),time=DateTimeFormatter.ofPattern("h:mm a",Locale.ENGLISH);
  return day.format(date)+(startTime==null?"":" · "+time.format(startTime)+"–"+time.format(endTime));
 }
 /** Takes the listing down (used by administrators). */
 public void cancel(){status=ClassStatus.CANCELLED;liveDate=null;liveSince=null;}
 public ClassStatus getStatus(){return status;} public List<Learner> getParticipants(){return Collections.unmodifiableList(participants);}
 public int getMaxCapacity(){return maxCapacity;} public double getRate(){return rate;}
 public Tutor getTutor(){return tutor;} public Course getCourse(){return course;}
 public String getClassroomLink(){return classroomLink;}
 public String getAddress(){return address;} public String getChatLink(){return chatLink;}
}
