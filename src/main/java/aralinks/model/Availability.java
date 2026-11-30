package aralinks.model;

import java.time.DayOfWeek;
import java.time.LocalTime;

/** One block of a tutor's weekly free time, e.g. Monday 9:00–12:00. */
public record Availability(DayOfWeek day, LocalTime startTime, LocalTime endTime) {

    public Availability {
        if (day == null || startTime == null || endTime == null || !endTime.isAfter(startTime)) {
            throw new IllegalArgumentException("Invalid availability");
        }
    }

    /** True if the requested start–end fits entirely inside this block on the same day. */
    public boolean isAvailable(DayOfWeek requestedDay, LocalTime start, LocalTime end) {
        return day == requestedDay
                && start != null && end != null
                && end.isAfter(start)
                && !start.isBefore(startTime)
                && !end.isAfter(endTime);
    }
}
