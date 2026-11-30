package aralinks.users;

import aralinks.exception.InvalidRateException;
import aralinks.exception.InvalidRequestStateException;
import aralinks.exception.InvalidScheduleException;
import aralinks.model.Availability;
import aralinks.model.Course;
import aralinks.model.Request;
import aralinks.model.Review;
import aralinks.model.TutoringSession;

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
    private double hourlyRate;
    private double averageRating;
    private String bio;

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
        request.accept();
        return new TutoringSession(sessionId, request, date);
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
    public double getAverageRating() { return averageRating; }
}
