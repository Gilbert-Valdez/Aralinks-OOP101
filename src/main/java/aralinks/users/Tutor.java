package aralinks.users;

import aralinks.exception.InvalidRateException;
import aralinks.exception.InvalidRequestStateException;
import aralinks.exception.InvalidScheduleException;
import aralinks.model.Availability;
import aralinks.model.Course;
import aralinks.model.Request;
import aralinks.model.Review;
import aralinks.model.TutoringSession;
import aralinks.model.enums.SessionStatus;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class Tutor extends User {
    private static final double MAX_RATE = 5000;

    private final List<Course> courses = new ArrayList<>();
    private final List<Availability> availableSchedules = new ArrayList<>();
    private final List<TutoringSession> sessions = new ArrayList<>();
    private double hourlyRate;
    private double averageRating;
    private String bio;
    private String program = "";
    private int yearLevel = 1;
    private String mode = "Face-to-face";

    public Tutor(String userId, String srCode, String name, String email, String password,
                 String university, double hourlyRate, String bio) {
        super(userId, srCode, name, email, password, university);
        if (hourlyRate < 0 || hourlyRate > MAX_RATE) {
            throw new IllegalArgumentException("Rate must be 0 to 5000");
        }
        this.hourlyRate = hourlyRate;
        this.bio = bio == null ? "" : bio;
    }

    @Override
    public String getRole() {
        return "Tutor";
    }

    @Override
    public List<String> displayMenu() {
        return List.of("My Classes", "Requests", "History", "Profile");
    }

    // ---- Courses and rate ----

    public void addCourse(Course course) {
        if (course == null) {
            throw new IllegalArgumentException("Course required");
        }
        if (!courses.contains(course)) {
            courses.add(course);
        }
    }

    public void removeCourse(Course course) {
        courses.remove(course);
    }

    public boolean teaches(Course course) {
        return courses.contains(course);
    }

    public void setRate(double rate) throws InvalidRateException {
        if (!Double.isFinite(rate) || rate < 0 || rate > MAX_RATE) {
            throw new InvalidRateException(String.valueOf(rate));
        }
        hourlyRate = rate;
    }

    // ---- Availability ----

    public void addAvailability(DayOfWeek day, LocalTime start, LocalTime end) throws InvalidScheduleException {
        try {
            availableSchedules.add(new Availability(day, start, end));
        } catch (IllegalArgumentException error) {
            throw new InvalidScheduleException(error.getMessage());
        }
    }

    public void removeAvailability(Availability block) {
        availableSchedules.remove(block);
    }

    public boolean isAvailable(DayOfWeek day, LocalTime start, LocalTime end) {
        return availableSchedules.stream().anyMatch(block -> block.isAvailable(day, start, end));
    }

    // ---- Requests and sessions ----

    public TutoringSession acceptRequest(Request request, String sessionId, LocalDate date)
            throws InvalidRequestStateException {
        requireOwnRequest(request);
        if (date == null || date.getDayOfWeek() != request.getDay()) {
            throw new InvalidRequestStateException("Date must match the requested weekday");
        }
        boolean booked = sessions.stream().anyMatch(other -> other.getStatus() == SessionStatus.SCHEDULED
                && other.overlaps(date, request.getStart(), request.getEnd()));
        if (booked) {
            throw new InvalidRequestStateException("You already have a private session at that time on " + date + ".");
        }
        request.accept();
        TutoringSession session = new TutoringSession(sessionId, request, date);
        sessions.add(session);
        return session;
    }

    public void declineRequest(Request request) throws InvalidRequestStateException {
        requireOwnRequest(request);
        request.decline();
    }

    private void requireOwnRequest(Request request) throws InvalidRequestStateException {
        if (request == null || request.getTutor() != this) {
            throw new InvalidRequestStateException("Request belongs to another tutor");
        }
    }

    public void completeSession(TutoringSession session) {
        if (session == null || session.getTutor() != this) {
            throw new IllegalArgumentException("Session belongs to another tutor");
        }
        session.markCompleted();
    }

    public void cancelSession(TutoringSession session) {
        if (session == null || session.getTutor() != this) {
            throw new IllegalArgumentException("Session belongs to another tutor");
        }
        session.cancel();
    }

    /** Puts back a session loaded from the database, without re-checking the request it came from. */
    public void restoreSession(TutoringSession session) {
        if (session == null || session.getTutor() != this) throw new IllegalArgumentException("Session belongs to another tutor");
        if (!sessions.contains(session)) sessions.add(session);
    }

    /** Averages only this tutor's reviews out of the given list (0 if there are none). */
    public double computeAverageRating(List<Review> allReviews) {
        averageRating = allReviews.stream()
                .filter(review -> review.getTutor() == this)
                .mapToInt(Review::getRating)
                .average()
                .orElse(0);
        return averageRating;
    }

    public List<Course> getCourses() { return Collections.unmodifiableList(courses); }
    public List<Availability> getAvailableSchedules() { return Collections.unmodifiableList(availableSchedules); }
    public double getHourlyRate() { return hourlyRate; }
    public String getBio() { return bio; }
    public String getProgram() { return program; }
    public int getYearLevel() { return yearLevel; }
    public String getMode() { return mode; }
    public List<TutoringSession> getSessions() { return Collections.unmodifiableList(sessions); }

    public void setBio(String bio) { this.bio = bio == null ? "" : bio.trim(); }
    public void setProgram(String program) { this.program = program == null ? "" : program.trim(); }

    public void setYearLevel(int yearLevel) {
        if (yearLevel < 1 || yearLevel > 5) {
            throw new IllegalArgumentException("Year level must be 1 to 5");
        }
        this.yearLevel = yearLevel;
    }

    public void setMode(String mode) {
        if (mode == null || mode.isBlank()) {
            throw new IllegalArgumentException("Choose a tutoring mode");
        }
        this.mode = mode;
    }
    public double getAverageRating() { return averageRating; }
}
