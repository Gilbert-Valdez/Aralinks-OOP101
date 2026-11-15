package aralinks.model;
import java.time.*;
public record Availability(DayOfWeek day, LocalTime startTime, LocalTime endTime) {
 public Availability { if(day==null||startTime==null||endTime==null||!endTime.isAfter(startTime)) throw new IllegalArgumentException("Invalid availability"); }
 public boolean isAvailable(DayOfWeek d, LocalTime s, LocalTime e) { return day==d && s!=null && e!=null && !s.isBefore(startTime) && !e.isAfter(endTime) && e.isAfter(s); }
}
