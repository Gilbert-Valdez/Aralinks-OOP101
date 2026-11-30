package aralinks;

import aralinks.model.Course;
import aralinks.model.Request;
import aralinks.model.TutoringClass;
import aralinks.model.enums.ClassStatus;
import aralinks.users.Administrator;
import aralinks.users.Learner;
import aralinks.users.Tutor;
import aralinks.users.User;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** One in-memory data set shared by all three demo roles. */
final class DemoStore {
    record Listing(String title, Course course, Tutor tutor,
                   String platform, TutoringClass model, String bannerKey) {
        /** The schedule lives on the class model so tutors can edit it. */
        String schedule() { return model.getScheduleText(); }
    }

    enum JoinStatus { PENDING, ACCEPTED, DECLINED, CANCELLED, REMOVED, FINISHED }

    static final class JoinRequest {
        final Learner learner;
        final Listing listing;
        final String message;
        JoinStatus status = JoinStatus.PENDING;

        JoinRequest(Learner learner, Listing listing, String message) {
            this.learner = learner;
            this.listing = listing;
            this.message = message == null ? "" : message.trim();
        }
    }

    final List<User> users = new ArrayList<>();
    final List<Listing> listings = new ArrayList<>();
    final List<JoinRequest> joinRequests = new ArrayList<>();
    final List<Request> privateRequests = new ArrayList<>();
    final List<aralinks.model.TutoringSession> sessions = new ArrayList<>();
    final List<aralinks.model.Review> reviews = new ArrayList<>();
    final Administrator admin = new Administrator("A1", "ADMIN", "00-00001",
            "Admin Office", "admin@aralinks.edu", "demo123", "BatStateU");

    DemoStore() {
        seed();
    }

    void reset() {
        users.clear();
        listings.clear();
        joinRequests.clear();
        privateRequests.clear();
        sessions.clear();
        reviews.clear();
        seed();
    }

    private void seed() {
        users.add(admin);
        Tutor ben = tutor("Ben Reyes", "23-01234", 200, "Java tutor and third-year CS student.");
        Tutor gia = tutor("Gia Santos", "22-04567", 180, "Calculus and engineering peer tutor.");
        Tutor marco = tutor("Marco Dizon", "23-07890", 150, "Architecture student and design tutor.");
        tutor("Princess Aifa Magracia", "25-00374", 150, "New tutor on AraLinks!");
        Learner cara = learner("Cara Lim", "25-11111");
        learner("Dan Cruz", "24-22222");
        learner("Ella Mendoza", "25-33333");
        learner("Felix Tan", "25-44444");

        Listing java = listing("Java Basics Bootcamp", "Java Programming", ben,
                List.of(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY), LocalTime.of(15, 0), LocalTime.of(17, 0), "Google Meet", 5, 150, "java-programming");
        listing("Recursion & Linked Lists", "Data Structures", ben,
                List.of(DayOfWeek.SATURDAY), LocalTime.of(9, 0), LocalTime.of(11, 0), "Discord", 5, 120, "data-structures");
        listing("Limits & Derivatives Crash Course", "Calculus I", gia,
                List.of(DayOfWeek.TUESDAY, DayOfWeek.THURSDAY), LocalTime.of(13, 0), LocalTime.of(15, 0), "Zoom", 5, 150, "calculus-one");
        listing("Mechanics Problem-Set Party", "Physics for Engineers", gia,
                List.of(DayOfWeek.FRIDAY), LocalTime.of(16, 0), LocalTime.of(18, 0), "Google Meet", 4, 100, "physics");
        listing("Drafting 101: Line Weights", "Architectural Drafting", marco,
                List.of(DayOfWeek.WEDNESDAY), LocalTime.of(10, 0), LocalTime.of(12, 0), "Google Meet", 6, 130, "architectural-drafting");
        listing("Figma in an Afternoon", "UI/UX Design", marco,
                List.of(DayOfWeek.SATURDAY), LocalTime.of(13, 0), LocalTime.of(16, 0), "Discord", 8, 100, "ui-ux-design");
        java.model.addLearner(cara);
        listings.forEach(DemoStore::addDemoLinks);
        logPastMeetings(java, 2);
    }

    /** Gives a seeded class a short history: its most recent scheduled meetings before today are logged as done. */
    private static void logPastMeetings(Listing listing, int count) {
        TutoringClass model = listing.model;
        LocalDate today = LocalDate.now();
        model.setStartDate(today.minusWeeks(3));
        model.setCreatedOn(today.minusWeeks(3));
        List<LocalDate> past = new ArrayList<>();
        for (LocalDate date = today.minusDays(1); past.size() < count; date = date.minusDays(1)) {
            if (model.getDays().contains(date.getDayOfWeek())) past.add(0, date);
        }
        past.forEach(date -> model.completeMeeting(date, model.getParticipants(), ""));
    }

    /** Sample video-call and group-chat links so enrolled learners can try the join buttons. */
    private static void addDemoLinks(Listing listing) {
        String code = listing.bannerKey();
        String call = switch (listing.platform()) {
            case "Zoom" -> "https://zoom.us/j/aralinks-" + code;
            case "Discord" -> "https://discord.gg/aralinks-" + code;
            default -> "https://meet.google.com/aralinks-" + code;
        };
        try {
            listing.model.setClassroomLink(call);
            listing.model.setChatLink("https://m.me/j/aralinks-" + code);
        } catch (aralinks.exception.InvalidLinkException error) {
            throw new IllegalStateException(error);
        }
    }

    private Tutor tutor(String name, String srCode, double rate, String bio) {
        Tutor tutor = new Tutor(UUID.randomUUID().toString(), srCode, name,
                name.toLowerCase().replace(' ', '.') + "@aralinks.edu",
                "demo123", "BatStateU", rate, bio);
        users.add(tutor);
        try {
            tutor.addAvailability(DayOfWeek.MONDAY, LocalTime.of(9, 0), LocalTime.of(17, 0));
            tutor.addAvailability(DayOfWeek.TUESDAY, LocalTime.of(9, 0), LocalTime.of(17, 0));
            tutor.addAvailability(DayOfWeek.THURSDAY, LocalTime.of(9, 0), LocalTime.of(17, 0));
        } catch (Exception error) {
            throw new IllegalStateException(error);
        }
        return tutor;
    }

    private Learner learner(String name, String srCode) {
        Learner learner = new Learner(UUID.randomUUID().toString(), srCode, name,
                name.toLowerCase().replace(' ', '.') + "@aralinks.edu",
                "demo123", "BatStateU", 2, "BS Computer Science");
        users.add(learner);
        return learner;
    }

    Listing listing(String title, String subject, Tutor tutor, List<DayOfWeek> days, LocalTime start, LocalTime end,
                    String platform, int capacity, double rate, String bannerKey) {
        Course course = new Course(UUID.randomUUID().toString(), subject, "Academic", "Group");
        tutor.addCourse(course);
        TutoringClass model = new TutoringClass(UUID.randomUUID().toString(), tutor, course, capacity, rate);
        model.setSchedule(days, start, end);
        Listing listing = new Listing(title, course, tutor, platform, model, bannerKey);
        listings.add(listing);
        return listing;
    }

    User account(String srCode) {
        return users.stream().filter(user -> user.getSrCode().equals(srCode)).findFirst().orElse(null);
    }

    JoinRequest requestJoin(Learner learner, Listing listing, String message) {
        if (listing.model.isFull() || listing.model.getStatus() != ClassStatus.OPEN) {
            throw new IllegalStateException("This class is full or closed.");
        }
        if (listing.model.getParticipants().contains(learner)) {
            throw new IllegalStateException("You already joined this class.");
        }
        boolean pending = joinRequests.stream().anyMatch(request ->
                request.learner == learner && request.listing == listing && request.status == JoinStatus.PENDING);
        if (pending) throw new IllegalStateException("Your request is already waiting for the tutor.");
        JoinRequest request = new JoinRequest(learner, listing, message);
        joinRequests.add(request);
        return request;
    }

    void accept(JoinRequest request) {
        if (request.status != JoinStatus.PENDING) throw new IllegalStateException("Request already handled.");
        request.listing.model.addLearner(request.learner);
        request.status = JoinStatus.ACCEPTED;
    }

    /** Tutor removes an enrolled learner; their accepted request is marked REMOVED so they can ask again. */
    void removeFromClass(Listing listing, Learner learner) {
        listing.model.removeLearner(learner);
        joinRequests.stream()
                .filter(request -> request.listing == listing && request.learner == learner
                        && request.status == JoinStatus.ACCEPTED)
                .forEach(request -> request.status = JoinStatus.REMOVED);
    }

    /** Ends the class's current run: students are released (their requests become FINISHED) and the roster resets. */
    void endRun(Listing listing) {
        listing.model.endRun(LocalDate.now());
        joinRequests.stream()
                .filter(request -> request.listing == listing && request.status == JoinStatus.ACCEPTED)
                .forEach(request -> request.status = JoinStatus.FINISHED);
    }

    /** Permanently removes a class and its join requests. Reviews already given stay on the tutor's record. */
    void deleteListing(Listing listing) {
        listings.remove(listing);
        joinRequests.removeIf(request -> request.listing == listing);
    }

    void decline(JoinRequest request) {
        if (request.status != JoinStatus.PENDING) throw new IllegalStateException("Request already handled.");
        request.status = JoinStatus.DECLINED;
    }
}
