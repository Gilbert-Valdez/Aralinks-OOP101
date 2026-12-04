package aralinks.model;

import aralinks.exception.InvalidLinkException;
import aralinks.model.enums.RequestStatus;
import aralinks.model.enums.SessionStatus;
import aralinks.users.Learner;
import aralinks.users.Tutor;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/** A one-on-one session, created when a tutor accepts a learner's request. */
public class TutoringSession {
    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("EEE, MMM d", Locale.ENGLISH);
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH);

    private final String id;
    private final Tutor tutor;
    private final Learner learner;
    private final Course course;
    private final LocalDate date;
    private final LocalTime start;
    private final LocalTime end;
    /** The tutor's rate when the session was booked; later rate changes don't reprice it. */
    private final double hourlyRate;
    private SessionStatus status = SessionStatus.SCHEDULED;

    // Where it happens, and the live state that lets the learner join (same flow as group classes).
    private String platform = "Google Meet";
    private String meetingLink = "";
    private String chatLink = "";
    private LocalDateTime liveSince;

    public TutoringSession(String id, Request request, LocalDate date) {
        if (id == null || id.isBlank() || request == null || date == null
                || request.getStatus() != RequestStatus.ACCEPTED) {
            throw new IllegalArgumentException("Accepted request and date required");
        }
        this.id = id;
        this.tutor = request.getTutor();
        this.learner = request.getLearner();
        this.course = request.getCourse();
        this.date = date;
        this.start = request.getStart();
        this.end = request.getEnd();
        this.hourlyRate = tutor.getHourlyRate();
        learner.addToHistory(this);
    }

    /** Rebuilds a saved session from the database, keeping the rate it was booked at. */
    public TutoringSession(String id, Tutor tutor, Learner learner, Course course,
                           LocalDate date, LocalTime start, LocalTime end, double hourlyRate) {
        if (id == null || id.isBlank() || tutor == null || learner == null || course == null
                || date == null || start == null || end == null || !end.isAfter(start) || hourlyRate < 0) {
            throw new IllegalArgumentException("Invalid saved session");
        }
        this.id = id;
        this.tutor = tutor;
        this.learner = learner;
        this.course = course;
        this.date = date;
        this.start = start;
        this.end = end;
        this.hourlyRate = hourlyRate;
        learner.addToHistory(this);
    }

    public void setMeeting(String platform, String meetingLink, String chatLink) throws InvalidLinkException {
        if (platform == null || platform.isBlank()) {
            throw new IllegalArgumentException("Choose a platform");
        }
        String call = meetingLink == null ? "" : meetingLink.trim();
        String chat = chatLink == null ? "" : chatLink.trim();
        requireWebLink(call);
        requireWebLink(chat);
        this.platform = platform;
        this.meetingLink = call;
        this.chatLink = chat;
    }

    /** Empty is allowed (no link yet); anything else must be an http(s) address. */
    private static void requireWebLink(String link) throws InvalidLinkException {
        if (!link.isEmpty() && !(link.startsWith("http://") || link.startsWith("https://"))) {
            throw new InvalidLinkException(link);
        }
    }

    /** Opens the session so the learner can join the call. */
    public void startSession(LocalDateTime now) {
        requireScheduled();
        if (isLive()) {
            throw new IllegalStateException("This session is already running.");
        }
        liveSince = now;
    }

    public void markCompleted() {
        requireScheduled();
        status = SessionStatus.COMPLETED;
        liveSince = null;
    }

    public void cancel() {
        requireScheduled();
        status = SessionStatus.CANCELLED;
        liveSince = null;
    }

    private void requireScheduled() {
        if (status != SessionStatus.SCHEDULED) {
            throw new IllegalStateException("Session is not scheduled");
        }
    }

    public double computeCost() {
        double hours = Duration.between(start, end).toMinutes() / 60.0;
        return hours * hourlyRate;
    }

    /** True when this session's time overlaps another one on the same date. */
    public boolean overlaps(LocalDate otherDate, LocalTime otherStart, LocalTime otherEnd) {
        return date.equals(otherDate) && start.isBefore(otherEnd) && otherStart.isBefore(end);
    }

    public double getHourlyRate() { return hourlyRate; }

    public boolean includes(Learner other) {
        return learner == other;
    }

    /** e.g. "Java Programming · Mon, Nov 30 · 10:00 AM–11:00 AM · ₱200 · Scheduled" */
    public String getDetails() {
        String label = status.name().charAt(0) + status.name().substring(1).toLowerCase();
        return course + " · " + DAY.format(date)
                + " · " + TIME.format(start) + "–" + TIME.format(end)
                + " · ₱" + Math.round(computeCost())
                + " · " + label;
    }

    public String getId() { return id; }
    public boolean isLive() { return liveSince != null; }
    public LocalDateTime getLiveSince() { return liveSince; }
    public String getPlatform() { return platform; }
    public String getMeetingLink() { return meetingLink; }
    public String getChatLink() { return chatLink; }
    public Tutor getTutor() { return tutor; }
    public Learner getLearner() { return learner; }
    public Course getCourse() { return course; }
    public SessionStatus getStatus() { return status; }
    public LocalDate getDate() { return date; }
    public LocalTime getStart() { return start; }
    public LocalTime getEnd() { return end; }
}
