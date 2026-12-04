package aralinks.model;

import aralinks.exception.InvalidRequestStateException;
import aralinks.model.enums.RequestStatus;
import aralinks.users.Learner;
import aralinks.users.Tutor;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.util.Locale;

/** A learner asking a tutor for a weekly private session. Starts PENDING. */
public class Request {
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH);

    private final String id;
    private final String message;
    private final Learner learner;
    private final Tutor tutor;
    private final Course course;
    private final DayOfWeek day;
    private final LocalTime start;
    private final LocalTime end;
    private RequestStatus status = RequestStatus.PENDING;

    public Request(String id, Learner learner, Tutor tutor, Course course,
                   DayOfWeek day, LocalTime start, LocalTime end, String message) {
        if (id == null || id.isBlank() || learner == null || tutor == null || course == null
                || day == null || start == null || end == null || !end.isAfter(start)) {
            throw new IllegalArgumentException("Invalid request");
        }
        this.id = id;
        this.learner = learner;
        this.tutor = tutor;
        this.course = course;
        this.day = day;
        this.start = start;
        this.end = end;
        this.message = message == null ? "" : message;
    }

    public void accept() throws InvalidRequestStateException { changeTo(RequestStatus.ACCEPTED); }
    public void decline() throws InvalidRequestStateException { changeTo(RequestStatus.DECLINED); }
    public void cancel() throws InvalidRequestStateException { changeTo(RequestStatus.CANCELLED); }

    /** Only a pending request can be accepted, declined or cancelled. */
    private void changeTo(RequestStatus next) throws InvalidRequestStateException {
        if (!isPending()) {
            throw new InvalidRequestStateException("Only pending requests can change");
        }
        status = next;
    }

    /** e.g. "Java Programming with Ben Reyes · Monday 10:00 AM–11:00 AM" */
    public String getDetails() {
        String dayName = day.getDisplayName(TextStyle.FULL, Locale.ENGLISH);
        return course + " with " + tutor.getName() + " · " + dayName + " "
                + TIME.format(start) + "–" + TIME.format(end);
    }

    public String getId() { return id; }
    public boolean isPending() { return status == RequestStatus.PENDING; }
    public RequestStatus getStatus() { return status; }
    public Learner getLearner() { return learner; }
    public Tutor getTutor() { return tutor; }
    public Course getCourse() { return course; }
    public DayOfWeek getDay() { return day; }
    public LocalTime getStart() { return start; }
    public LocalTime getEnd() { return end; }
    public String getMessage() { return message; }
}
