package aralinks.model;

import aralinks.model.enums.MeetingStatus;
import aralinks.users.Learner;

import java.time.LocalDate;
import java.util.Collection;
import java.util.Collections;
import java.util.List;

/**
 * One occurrence of a recurring {@link TutoringClass}, e.g. "Wed, Dec 2".
 * A class is composed of many meetings; each records whether it happened and who attended.
 */
public class ClassMeeting {
    private final LocalDate date;
    private final MeetingStatus status;
    private final List<Learner> attendees;
    private final String note;

    ClassMeeting(LocalDate date, MeetingStatus status, Collection<Learner> attendees, String note) {
        if (date == null || status == null) throw new IllegalArgumentException("Invalid meeting");
        this.date = date;
        this.status = status;
        this.attendees = List.copyOf(attendees == null ? List.of() : attendees);
        this.note = note == null ? "" : note.trim();
    }

    public LocalDate getDate()         { return date; }
    public MeetingStatus getStatus()   { return status; }
    public boolean isDone()            { return status == MeetingStatus.DONE; }
    public List<Learner> getAttendees() { return Collections.unmodifiableList(attendees); }
    public String getNote()            { return note; }
    /** True when the tutor marked this learner present; joining the call on screen doesn't matter. */
    public boolean wasPresent(Learner learner) { return isDone() && attendees.contains(learner); }
}
