package aralinks.users;
import aralinks.model.*; import aralinks.exception.*; import java.time.*; import java.util.*;
public class Tutor extends User {
 private final List<Course> courses=new ArrayList<>(); private final List<Availability> availableSchedules=new ArrayList<>();
 private double hourlyRate,averageRating; private String bio;
 public Tutor(String userId,String srCode,String name,String email,String password,String university,double hourlyRate,String bio){
  super(userId,srCode,name,email,password,university);if(hourlyRate<0||hourlyRate>5000)throw new IllegalArgumentException("Rate must be 0 to 5000");
  this.hourlyRate=hourlyRate;this.bio=bio==null?"":bio;
 }
 @Override public String getRole(){return "Tutor";} @Override public List<String> displayMenu(){return List.of("My Classes","Requests","History","Profile");}
 public void addCourse(Course c){if(c==null)throw new IllegalArgumentException("Course required");if(!courses.contains(c))courses.add(c);}
 public void removeCourse(Course c){courses.remove(c);} public boolean teaches(Course c){return courses.contains(c);}
 public void setRate(double rate)throws InvalidRateException{if(!Double.isFinite(rate)||rate<0||rate>5000)throw new InvalidRateException(String.valueOf(rate));hourlyRate=rate;}
 public void addAvailability(DayOfWeek day,LocalTime start,LocalTime end)throws InvalidScheduleException{
  try{availableSchedules.add(new Availability(day,start,end));}catch(IllegalArgumentException e){throw new InvalidScheduleException(e.getMessage());}
 }
 public boolean isAvailable(DayOfWeek day,LocalTime start,LocalTime end){return availableSchedules.stream().anyMatch(a->a.isAvailable(day,start,end));}
 public TutoringSession acceptRequest(Request r,String sessionId,LocalDate date)throws InvalidRequestStateException{
  if(r==null||r.getTutor()!=this)throw new InvalidRequestStateException("Request belongs to another tutor");
  if(date==null||date.getDayOfWeek()!=r.getDay())throw new InvalidRequestStateException("Date must match the requested weekday");
  r.accept();return new TutoringSession(sessionId,r,date);
 }
 public void declineRequest(Request r)throws InvalidRequestStateException{if(r==null||r.getTutor()!=this)throw new InvalidRequestStateException("Request belongs to another tutor");r.decline();}
 public void completeSession(TutoringSession s){if(s==null||s.getTutor()!=this)throw new IllegalArgumentException("Session belongs to another tutor");s.markCompleted();}
 public double computeAverageRating(List<Review> all){averageRating=all.stream().filter(r->r.getSession().getTutor()==this).mapToInt(Review::getRating).average().orElse(0);return averageRating;}
 public List<Course> getCourses(){return Collections.unmodifiableList(courses);} public List<Availability> getAvailableSchedules(){return Collections.unmodifiableList(availableSchedules);}
 public double getHourlyRate(){return hourlyRate;} public String getBio(){return bio;} public double getAverageRating(){return averageRating;}
}
