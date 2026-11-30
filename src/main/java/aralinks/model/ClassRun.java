package aralinks.model;

import aralinks.users.Learner;

import java.time.LocalDate;
import java.util.List;

/**
 * A finished run of a {@link TutoringClass}: the students who were in it and the meetings it held.
 * Ending a run gives the class a clean roster while this record keeps the history (and lets
 * those students still rate the class).
 */
public class ClassRun {
    private final int number;
    private final List<Learner> members;
    private final List<ClassMeeting> meetings;
    private final LocalDate endedOn;

    ClassRun(int number, List<Learner> members, List<ClassMeeting> meetings, LocalDate endedOn) {
        this.number = number;
        this.members = List.copyOf(members);
        this.meetings = List.copyOf(meetings);
        this.endedOn = endedOn;
    }

    public int getNumber()                  { return number; }
    public List<Learner> getMembers()       { return members; }
    public List<ClassMeeting> getMeetings() { return meetings; }
    public LocalDate getEndedOn()           { return endedOn; }
    public int getMeetingsDone()            { return (int) meetings.stream().filter(ClassMeeting::isDone).count(); }
}
