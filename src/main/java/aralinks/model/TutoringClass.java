package aralinks.model;

import aralinks.exception.ClassFullException;
import aralinks.exception.InvalidLinkException;
import aralinks.model.enums.ClassStatus;
import aralinks.model.enums.MeetingStatus;
import aralinks.users.Learner;
import aralinks.users.Tutor;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.TreeSet;

/**
 * A group class. It meets on a weekly schedule and keeps running until an administrator takes it down.
 *
 * <ul>
 *   <li><b>Meetings</b> – each scheduled date is logged as done (with attendance) or cancelled.</li>
 *   <li><b>Live session</b> – students can only get into the call while the tutor has a session running.</li>
 *   <li><b>Runs</b> – ending a run clears the roster but keeps its meetings (and ratings) in history.</li>
 * </ul>
 */
public class TutoringClass {
    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("EEE, MMM d", Locale.ENGLISH);
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH);

    private final String id;
    private final Tutor tutor;
    private final Course course;
    private int maxCapacity;
    private final double rate;
    private final List<Learner> participants = new ArrayList<>();
    private ClassStatus status = ClassStatus.OPEN;

    // Where the class happens
    private String classroomLink = "";
    private String address = "";
    private String chatLink = "";

    // Weekly schedule
    private final List<DayOfWeek> days = new ArrayList<>();
    private LocalTime startTime;
    private LocalTime endTime;
    private LocalDate startDate = LocalDate.now();   // first day meetings can be logged
    private LocalDate createdOn = LocalDate.now();   // never moves, unlike startDate

    // Meetings of the current run, and the runs before it
    private final List<ClassMeeting> meetings = new ArrayList<>();
    private final List<ClassRun> pastRuns = new ArrayList<>();

    // Live session (null when no session is running)
    private LocalDate liveDate;
    private LocalDateTime liveSince;

    public TutoringClass(String id, Tutor tutor, Course course, int maxCapacity, double rate) {
        if (id == null || id.isBlank() || tutor == null || course == null || maxCapacity < 1 || rate < 0) {
            throw new IllegalArgumentException("Invalid class");
        }
        this.id = id;
        this.tutor = tutor;
        this.course = course;
        this.maxCapacity = maxCapacity;
        this.rate = rate;
    }

    // ================================================================ Roster

    public void addLearner(Learner learner) throws ClassFullException {
        if (status == ClassStatus.FULL || (isRunning() && isFull())) {
            throw new ClassFullException(participants.size(), maxCapacity);
        }
        if (status != ClassStatus.OPEN || learner == null || participants.contains(learner)) {
            throw new IllegalStateException("Cannot enroll");
        }
        participants.add(learner);
        if (isFull()) {
            status = ClassStatus.FULL;
        }
    }

    public void removeLearner(Learner learner) {
        if (!isRunning()) {
            throw new IllegalStateException("Class is closed");
        }
        requireNotLive();
        participants.remove(learner);
        status = ClassStatus.OPEN;
    }

    public boolean isFull() {
        return participants.size() >= maxCapacity;
    }

    /**
     * Changes how many students the class takes. It can't go below the students already enrolled,
     * and the class turns FULL or OPEN again to match.
     */
    public void setMaxCapacity(int seats) {
        if (!isRunning()) {
            throw new IllegalStateException("Class is closed");
        }
        if (seats < 1) {
            throw new IllegalArgumentException("A class needs at least 1 seat.");
        }
        if (seats < participants.size()) {
            throw new IllegalArgumentException(participants.size() + " students are enrolled, so the class needs at least "
                    + participants.size() + " seats. Remove a student first to go lower.");
        }
        maxCapacity = seats;
        status = isFull() ? ClassStatus.FULL : ClassStatus.OPEN;
    }

    public int getAvailableSlots() {
        return maxCapacity - participants.size();
    }

    // ================================================================ Location

    public void setClassroomLink(String link) throws InvalidLinkException {
        if (!isWebLink(link)) {
            throw new InvalidLinkException(link);
        }
        classroomLink = link;
    }

    public void setAddress(String address) {
        if (address == null || address.isBlank()) {
            throw new IllegalArgumentException("Enter the meeting address for this face-to-face class.");
        }
        this.address = address.trim();
    }

    /** Optional group-chat link; blank clears it. */
    public void setChatLink(String link) throws InvalidLinkException {
        if (link == null || link.isBlank()) {
            chatLink = "";
            return;
        }
        if (!isWebLink(link)) {
            throw new InvalidLinkException(link);
        }
        chatLink = link;
    }

    private static boolean isWebLink(String link) {
        return link != null && (link.startsWith("http://") || link.startsWith("https://"));
    }

    // ================================================================ Schedule

    /** Sets the recurring meeting days and time; days are kept in week order. */
    public void setSchedule(Collection<DayOfWeek> meetingDays, LocalTime start, LocalTime end) {
        if (meetingDays == null || meetingDays.isEmpty()) {
            throw new IllegalArgumentException("Select at least one day.");
        }
        if (start == null || end == null || !end.isAfter(start)) {
            throw new IllegalArgumentException("End time must follow start time.");
        }
        if (!isRunning()) {
            throw new IllegalStateException("Class is closed");
        }
        days.clear();
        days.addAll(new TreeSet<>(meetingDays));
        startTime = start;
        endTime = end;
    }

    /** e.g. "Mon, Wed · 3:00 PM–5:00 PM" */
    public String getScheduleText() {
        if (days.isEmpty()) {
            return "Schedule not set";
        }
        List<String> dayNames = days.stream()
                .map(day -> day.getDisplayName(TextStyle.SHORT, Locale.ENGLISH))
                .toList();
        boolean everyDay = days.size() == DayOfWeek.values().length;
        return (everyDay ? "Daily" : String.join(", ", dayNames)) + " · " + TIME.format(startTime) + "–" + TIME.format(endTime);
    }

    /** e.g. "Wed, Dec 2 · 3:00 PM–5:00 PM" */
    public String formatMeeting(LocalDate date) {
        if (date == null) {
            return "Schedule not set";
        }
        String time = startTime == null ? "" : " · " + TIME.format(startTime) + "–" + TIME.format(endTime);
        return DAY.format(date) + time;
    }

    public void setStartDate(LocalDate date) {
        if (date == null) {
            throw new IllegalArgumentException("Start date is required");
        }
        startDate = date;
    }

    public void setCreatedOn(LocalDate date) {
        if (date == null) {
            throw new IllegalArgumentException("Date is required");
        }
        createdOn = date;
    }

    private boolean meetsOn(LocalDate date) {
        return days.contains(date.getDayOfWeek());
    }

    // ================================================================ Meetings

    /** Next scheduled date on or after {@code today} that has not been logged yet, or null without a schedule. */
    public LocalDate nextMeeting(LocalDate today) {
        if (days.isEmpty()) {
            return null;
        }
        LocalDate date = today.isBefore(startDate) ? startDate : today;
        LocalDate last = lastLogged();
        if (last != null && !last.isBefore(date)) {
            date = last.plusDays(1);
        }
        while (!meetsOn(date)) {
            date = date.plusDays(1);
        }
        return date;
    }

    /** The meeting a tutor would log now: this week's latest unlogged meeting so far, otherwise the next one. */
    public LocalDate meetingDue(LocalDate today) {
        if (days.isEmpty()) {
            return null;
        }
        LocalDate last = lastLogged();
        LocalDate weekAgo = today.minusDays(7);
        for (LocalDate date = today; date.isAfter(weekAgo); date = date.minusDays(1)) {
            boolean alreadyCovered = date.isBefore(startDate) || (last != null && !date.isAfter(last));
            if (alreadyCovered) {
                break;
            }
            if (meetsOn(date)) {
                return date;
            }
        }
        return nextMeeting(today);
    }

    /** Logs a meeting as done; the class keeps running with the same students. */
    public ClassMeeting completeMeeting(LocalDate date, Collection<Learner> attendees, String note) {
        requireNotLive();
        return logDone(date, attendees, note);
    }

    /** Calls off one meeting (e.g. a holiday); the class carries on and the next meeting moves forward. */
    public ClassMeeting cancelMeeting(LocalDate date) {
        requireNotLive();
        checkLoggable(date);
        ClassMeeting meeting = new ClassMeeting(date, MeetingStatus.CANCELLED, List.of(), "");
        meetings.add(meeting);
        return meeting;
    }

    private ClassMeeting logDone(LocalDate date, Collection<Learner> attendees, String note) {
        checkLoggable(date);
        if (participants.isEmpty()) {
            throw new IllegalStateException("Accept at least one student before holding a meeting.");
        }
        if (attendees != null && !participants.containsAll(attendees)) {
            throw new IllegalArgumentException("Only enrolled students can attend.");
        }
        ClassMeeting meeting = new ClassMeeting(date, MeetingStatus.DONE, attendees, note);
        meetings.add(meeting);
        return meeting;
    }

    private void checkLoggable(LocalDate date) {
        if (!isRunning()) {
            throw new IllegalStateException("This class has been taken down.");
        }
        if (date == null || !meetsOn(date)) {
            throw new IllegalArgumentException("The class doesn't meet on that day.");
        }
        if (date.isBefore(startDate)) {
            throw new IllegalArgumentException("That date is before the class started.");
        }
        LocalDate last = lastLogged();
        if (last != null && !date.isAfter(last)) {
            throw new IllegalStateException("That meeting is already logged.");
        }
    }

    private LocalDate lastLogged() {
        return meetings.isEmpty() ? null : meetings.get(meetings.size() - 1).getDate();
    }

    public int getMeetingsDone() {
        return (int) meetings.stream().filter(ClassMeeting::isDone).count();
    }

    // ================================================================ Live session

    /** Opens the class for the given scheduled meeting; students can join the call until the session ends. */
    public void startSession(LocalDate date, LocalDateTime now) {
        if (isLive()) {
            throw new IllegalStateException("A session is already running.");
        }
        checkLoggable(date);
        if (participants.isEmpty()) {
            throw new IllegalStateException("Accept at least one student before starting a session.");
        }
        liveDate = date;
        liveSince = now;
    }

    /** Closes the live session and logs it as a done meeting with the given attendance. */
    public ClassMeeting endSession(Collection<Learner> attendees, String note) {
        if (!isLive()) {
            throw new IllegalStateException("Start a session first.");
        }
        // Log first: if the meeting can't be logged, the session stays live instead of being lost.
        ClassMeeting meeting = logDone(liveDate, attendees, note);
        liveDate = null;
        liveSince = null;
        return meeting;
    }

    private void requireNotLive() {
        if (isLive()) {
            throw new IllegalStateException("End the current session first.");
        }
    }

    // ================================================================ Runs

    /**
     * Ends the current group of students: they and this run's meetings move into history, and the class
     * starts again with an empty roster on the same schedule. Ratings stay attached to the class.
     */
    public ClassRun endRun(LocalDate today) {
        if (!isRunning()) {
            throw new IllegalStateException("This class has been taken down.");
        }
        requireNotLive();
        if (participants.isEmpty() && meetings.isEmpty()) {
            throw new IllegalStateException("There are no students or meetings to end yet.");
        }
        ClassRun run = new ClassRun(getRunNumber(), participants, meetings, today);
        pastRuns.add(run);
        participants.clear();
        meetings.clear();
        status = ClassStatus.OPEN;
        startDate = today.plusDays(1);
        return run;
    }

    /** 1 for the first group of students, 2 after the first run ends, and so on. */
    public int getRunNumber() {
        return pastRuns.size() + 1;
    }

    public int getTotalMeetingsDone() {
        int pastMeetings = pastRuns.stream().mapToInt(ClassRun::getMeetingsDone).sum();
        return getMeetingsDone() + pastMeetings;
    }

    /** Every meeting this class has logged, oldest run first. */
    public List<ClassMeeting> getAllMeetings() {
        List<ClassMeeting> all = new ArrayList<>();
        pastRuns.forEach(run -> all.addAll(run.getMeetings()));
        all.addAll(meetings);
        return all;
    }

    /** True when the learner was in a run (current or past) that held at least one meeting. */
    public boolean hasAttended(Learner learner) {
        if (participants.contains(learner) && getMeetingsDone() > 0) {
            return true;
        }
        return pastRuns.stream()
                .anyMatch(run -> run.getMembers().contains(learner) && run.getMeetingsDone() > 0);
    }

    // ================================================================ Status

    public boolean isRunning() {
        return status == ClassStatus.OPEN || status == ClassStatus.FULL;
    }

    /** Takes the listing down (used by administrators). */
    public void cancel() {
        status = ClassStatus.CANCELLED;
        liveDate = null;
        liveSince = null;
    }

    // ================================================================ Loading from the database

    /** One meeting as saved in the database. */
    public record SavedMeeting(LocalDate date, MeetingStatus status, List<Learner> attendees, String note) {}

    /** One finished run as saved in the database. */
    public record SavedRun(int number, List<Learner> members, LocalDate endedOn, List<SavedMeeting> meetings) {}

    /**
     * Puts back the history of a class loaded from the database: its meetings, past runs, status and live
     * session. These already passed the rules when they first happened, so they aren't checked again.
     * Call it after the roster is filled with addLearner().
     */
    public void restoreSaved(List<SavedMeeting> currentMeetings, List<SavedRun> runs, ClassStatus savedStatus,
                             LocalDate savedLiveDate, LocalDateTime savedLiveSince) {
        meetings.clear();
        for (SavedMeeting meeting : currentMeetings) meetings.add(toMeeting(meeting));
        pastRuns.clear();
        for (SavedRun run : runs) {
            pastRuns.add(new ClassRun(run.number(), run.members(),
                    run.meetings().stream().map(TutoringClass::toMeeting).toList(), run.endedOn()));
        }
        status = savedStatus == ClassStatus.CANCELLED ? ClassStatus.CANCELLED
                : isFull() ? ClassStatus.FULL : ClassStatus.OPEN;
        liveDate = savedLiveDate;
        liveSince = savedLiveDate == null ? null : savedLiveSince;
    }

    private static ClassMeeting toMeeting(SavedMeeting saved) {
        return new ClassMeeting(saved.date(), saved.status(), saved.attendees(), saved.note());
    }

    // ================================================================ Getters

    public String getId() { return id; }
    public ClassStatus getStatus() { return status; }
    public Tutor getTutor() { return tutor; }
    public Course getCourse() { return course; }
    public int getMaxCapacity() { return maxCapacity; }
    public double getRate() { return rate; }
    public List<Learner> getParticipants() { return Collections.unmodifiableList(participants); }
    public String getClassroomLink() { return classroomLink; }
    public String getAddress() { return address; }
    public String getChatLink() { return chatLink; }
    public List<DayOfWeek> getDays() { return Collections.unmodifiableList(days); }
    public LocalTime getStartTime() { return startTime; }
    public LocalTime getEndTime() { return endTime; }
    public LocalDate getStartDate() { return startDate; }
    public LocalDate getCreatedOn() { return createdOn; }
    public List<ClassMeeting> getMeetings() { return Collections.unmodifiableList(meetings); }
    public List<ClassRun> getPastRuns() { return Collections.unmodifiableList(pastRuns); }
    public boolean isLive() { return liveDate != null; }
    public LocalDate getLiveDate() { return liveDate; }
    public LocalDateTime getLiveSince() { return liveSince; }
}
