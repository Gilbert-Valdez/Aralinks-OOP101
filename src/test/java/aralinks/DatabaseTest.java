package aralinks;

import aralinks.model.Request;
import aralinks.model.Review;
import aralinks.model.TutoringSession;
import aralinks.model.enums.ClassStatus;
import aralinks.model.enums.RequestStatus;
import aralinks.model.enums.SessionStatus;
import aralinks.users.Learner;
import aralinks.users.Tutor;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.temporal.TemporalAdjusters;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class DatabaseTest {

    @TempDir
    Path folder;

    private static DemoStore.Listing listing(DemoStore store, String title) {
        return store.listings.stream().filter(item -> item.title().equals(title)).findFirst().orElseThrow();
    }

    private static DemoStore loadFrom(Path file) throws Exception {
        DemoStore loaded = new DemoStore();
        try (Database database = new Database(file)) {
            assertTrue(database.load(loaded), "the file should have saved data");
        }
        return loaded;
    }

    @Test
    void emptyFileLoadsNothingAndDemoDataRoundTrips() throws Exception {
        Path file = folder.resolve("fresh.db");
        DemoStore store = new DemoStore();
        try (Database database = new Database(file)) {
            assertFalse(database.load(store), "a new file has nothing to load");
            assertTrue(database.save(store));
            assertFalse(database.save(store), "nothing changed, so the autosave skips writing");
        }
        DemoStore loaded = loadFrom(file);
        assertEquals(Database.snapshot(store), Database.snapshot(loaded));
        assertEquals(9, loaded.users.size());
        assertEquals(6, loaded.listings.size());
        assertEquals(2, listing(loaded, "Java Basics Bootcamp").model().getMeetingsDone());
    }

    @Test
    void everyKindOfChangeSurvivesARestart() throws Exception {
        Path file = folder.resolve("busy.db");
        DemoStore store = new DemoStore();
        Learner cara = (Learner) store.account("25-11111");
        Learner dan = (Learner) store.account("24-22222");
        Learner ella = (Learner) store.account("25-33333");
        Tutor ben = (Tutor) store.account("23-01234");
        Tutor gia = (Tutor) store.account("22-04567");

        // Group classes: accepted, pending and declined join requests, more seats, an ended run.
        DemoStore.Listing java = listing(store, "Java Basics Bootcamp");
        store.accept(store.requestJoin(dan, java, "Hi Ben"));
        store.requestJoin(ella, listing(store, "Figma in an Afternoon"), "");
        store.decline(store.requestJoin(ella, listing(store, "Recursion & Linked Lists"), "Please?"));
        java.model().setMaxCapacity(7);
        DemoStore.Listing limits = listing(store, "Limits & Derivatives Crash Course");
        store.accept(store.requestJoin(cara, limits, ""));
        LocalDate due = limits.model().meetingDue(LocalDate.now());
        limits.model().startSession(due, LocalDateTime.of(due, LocalTime.of(13, 5)));
        limits.model().endSession(List.of(cara), "Covered limits");
        store.endRun(limits);

        // A class taken down by the admin, and one live right now.
        store.admin.removeListing(listing(store, "Mechanics Problem-Set Party").model());
        LocalDate javaDue = java.model().meetingDue(LocalDate.now());
        java.model().startSession(javaDue, LocalDateTime.of(javaDue, LocalTime.of(15, 2)));

        // A new subject and class from a tutor, with a face-to-face address.
        String subject = store.addSubject("Robotics Club");
        DemoStore.Listing robotics = store.listing("Build-a-Bot", subject, gia, List.of(DayOfWeek.FRIDAY),
                LocalTime.of(14, 0), LocalTime.of(16, 0), "Face-to-face", 3, 90, DemoStore.bannerKey(subject));
        robotics.model().setAddress("Room 301, CICS Building");

        // Private sessions: one completed and reviewed, one live, one pending request.
        LocalDate monday = LocalDate.now().with(TemporalAdjusters.next(DayOfWeek.MONDAY));
        Request first = ella.submitRequest("R-1", ben, ben.getCourses().get(0), DayOfWeek.MONDAY,
                LocalTime.of(10, 0), LocalTime.of(11, 0), "Help with loops");
        store.privateRequests.add(first);
        TutoringSession done = ben.acceptRequest(first, "S-1", monday);
        store.sessions.add(done);
        done.setMeeting("Zoom", "https://zoom.us/j/1", "");
        ben.completeSession(done);
        Review sessionReview = ella.rateSession("V-1", done, 3, "Okay");
        store.reviews.add(sessionReview);
        sessionReview.edit(ella, 5, "Great after all");
        ben.setRate(450); // the booked session keeps its old price

        Request second = cara.submitRequest("R-2", ben, ben.getCourses().get(0), DayOfWeek.TUESDAY,
                LocalTime.of(9, 0), LocalTime.of(10, 0), "");
        store.privateRequests.add(second);
        TutoringSession live = ben.acceptRequest(second, "S-2", monday.plusDays(1));
        store.sessions.add(live);
        live.startSession(LocalDateTime.of(monday.plusDays(1), LocalTime.of(9, 1)));
        store.privateRequests.add(dan.submitRequest("R-3", gia, gia.getCourses().get(0), DayOfWeek.THURSDAY,
                LocalTime.of(9, 0), LocalTime.of(10, 30), ""));

        // A class review, then that class is deleted: the rating must still load.
        store.reviews.add(cara.rateClass("V-2", java.model(), 4, "Clear"));
        java.model().endSession(java.model().getParticipants(), "");
        store.deleteListing(java);

        // Accounts: a deactivated learner and an edited profile.
        store.admin.manageUser(dan, false);
        ben.setBio("Now teaching recursion too.");
        cara.setPhotoUri("file:/tmp/cara.png");

        try (Database database = new Database(file)) {
            database.save(store);
        }
        DemoStore loaded = loadFrom(file);

        assertEquals(Database.snapshot(store), Database.snapshot(loaded), "loaded data should match exactly");

        Learner loadedDan = (Learner) loaded.account("24-22222");
        assertFalse(loadedDan.isActive());
        assertFalse(loadedDan.login("demo123"));
        assertTrue(loaded.account("25-33333").login("demo123"));

        Tutor loadedBen = (Tutor) loaded.account("23-01234");
        assertEquals(450, loadedBen.getHourlyRate());
        assertEquals("Now teaching recursion too.", loadedBen.getBio());
        assertEquals(2, loadedBen.getSessions().size());

        TutoringSession loadedDone = loaded.sessions.get(0);
        assertEquals(SessionStatus.COMPLETED, loadedDone.getStatus());
        assertEquals(200, loadedDone.computeCost(), "price stays at the rate it was booked at");
        assertTrue(loaded.sessions.get(1).isLive());

        Review loadedReview = loaded.reviews.get(0);
        assertEquals(5, loadedReview.getRating());
        assertTrue(loadedReview.isEdited());
        assertSame(loadedDone, loadedReview.getSession());
        assertEquals(java.model().getId(), loaded.reviews.get(1).getTutoringClass().getId());
        assertTrue(loaded.listings.stream().noneMatch(item -> item.title().equals("Java Basics Bootcamp")));

        DemoStore.Listing loadedLimits = listing(loaded, "Limits & Derivatives Crash Course");
        assertTrue(loadedLimits.model().getParticipants().isEmpty());
        assertEquals(1, loadedLimits.model().getPastRuns().size());
        assertTrue(loadedLimits.model().hasAttended((Learner) loaded.account("25-11111")));
        assertEquals(ClassStatus.CANCELLED, listing(loaded, "Mechanics Problem-Set Party").model().getStatus());
        assertEquals("Room 301, CICS Building", listing(loaded, "Build-a-Bot").model().getAddress());
        assertTrue(loaded.subjects().contains("Robotics Club"));

        List<RequestStatus> statuses = loaded.privateRequests.stream().map(Request::getStatus).toList();
        assertEquals(List.of(RequestStatus.ACCEPTED, RequestStatus.ACCEPTED, RequestStatus.PENDING), statuses);
        DemoStore.JoinRequest declined = loaded.joinRequests.stream()
                .filter(request -> request.listing.title().equals("Recursion & Linked Lists")).findFirst().orElseThrow();
        assertEquals(DemoStore.JoinStatus.DECLINED, declined.status);
        assertEquals("Please?", declined.message);
    }

    @Test
    void resetIsSavedToo() throws Exception {
        Path file = folder.resolve("reset.db");
        DemoStore store = new DemoStore();
        store.addSubject("Chess");
        try (Database database = new Database(file)) {
            database.save(store);
            store.reset();
            assertTrue(database.save(store));
        }
        assertFalse(loadFrom(file).subjects().contains("Chess"));
    }
}
