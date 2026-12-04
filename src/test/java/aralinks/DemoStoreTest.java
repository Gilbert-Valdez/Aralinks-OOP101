package aralinks;

import aralinks.model.enums.ClassStatus;
import aralinks.users.Learner;
import aralinks.users.Tutor;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class DemoStoreTest {
    @Test
    void learnerTutorAndAdminShareClassState() {
        DemoStore store = new DemoStore();
        Learner learner = (Learner) store.account("24-22222");
        Tutor tutor = (Tutor) store.account("22-04567");
        DemoStore.Listing listing = store.listings.stream()
                .filter(item -> item.tutor() == tutor).findFirst().orElseThrow();

        DemoStore.JoinRequest request = store.requestJoin(learner, listing, "Help with calculus");
        assertEquals(DemoStore.JoinStatus.PENDING, request.status);
        assertFalse(listing.model().getParticipants().contains(learner));

        store.accept(request);
        assertEquals(DemoStore.JoinStatus.ACCEPTED, request.status);
        assertTrue(listing.model().getParticipants().contains(learner));
        assertTrue(store.admin.viewRecords(store.users,
                store.listings.stream().map(DemoStore.Listing::model).toList()).contains("open classes"));

        store.admin.removeListing(listing.model());
        assertEquals(ClassStatus.CANCELLED, listing.model().getStatus());
        assertThrows(IllegalStateException.class, () -> store.requestJoin(learner, listing, ""));
    }

    @Test
    void tutorCanRemoveAcceptedLearnerWhoCanThenRequestAgain() {
        DemoStore store = new DemoStore();
        Learner learner = (Learner) store.account("24-22222");
        Tutor tutor = (Tutor) store.account("22-04567");
        DemoStore.Listing listing = store.listings.stream()
                .filter(item -> item.tutor() == tutor).findFirst().orElseThrow();
        DemoStore.JoinRequest request = store.requestJoin(learner, listing, "");
        store.accept(request);
        assertThrows(IllegalStateException.class, () -> store.requestJoin(learner, listing, ""));

        store.removeFromClass(listing, learner);
        assertFalse(listing.model().getParticipants().contains(learner));
        assertEquals(DemoStore.JoinStatus.REMOVED, request.status);
        assertEquals(DemoStore.JoinStatus.PENDING, store.requestJoin(learner, listing, "").status);
    }

    @Test
    void endingRunFreesStudentsAndDeletingRemovesClass() {
        DemoStore store = new DemoStore();
        Learner learner = (Learner) store.account("24-22222");
        Tutor tutor = (Tutor) store.account("22-04567");
        DemoStore.Listing listing = store.listings.stream()
                .filter(item -> item.tutor() == tutor).findFirst().orElseThrow();
        DemoStore.JoinRequest request = store.requestJoin(learner, listing, "");
        store.accept(request);

        store.endRun(listing);
        assertEquals(DemoStore.JoinStatus.FINISHED, request.status);
        assertFalse(listing.model().getParticipants().contains(learner));
        assertEquals(1, listing.model().getPastRuns().size());
        assertEquals(DemoStore.JoinStatus.PENDING, store.requestJoin(learner, listing, "").status);

        store.deleteListing(listing);
        assertFalse(store.listings.contains(listing));
        assertTrue(store.joinRequests.stream().noneMatch(item -> item.listing == listing));
    }

    @Test
    void addSubjectTrimsAndUsesTheCustomBanner() {
        DemoStore store = new DemoStore();
        assertEquals("Discrete Math", store.addSubject("  Discrete Math  "));
        assertTrue(store.subjects().contains("Discrete Math"));
        assertEquals("custom", DemoStore.bannerKey("Discrete Math"));
        assertEquals("calculus-one", DemoStore.bannerKey("Calculus I"));
    }

    @Test
    void addSubjectReusesTheExistingSpelling() {
        DemoStore store = new DemoStore();
        assertEquals("Calculus I", store.addSubject(" calculus i "));
        store.addSubject("Discrete Math");
        assertEquals("Discrete Math", store.addSubject("DISCRETE MATH"));
        assertEquals(7, store.subjects().size());
    }

    @Test
    void addSubjectRejectsBlankAndLongNames() {
        DemoStore store = new DemoStore();
        assertThrows(IllegalArgumentException.class, () -> store.addSubject("   "));
        assertThrows(IllegalArgumentException.class, () -> store.addSubject(null));
        assertThrows(IllegalArgumentException.class, () -> store.addSubject("x".repeat(41)));
        assertEquals("x".repeat(40), store.addSubject("x".repeat(40)));
    }

    @Test
    void resetRemovesAddedSubjects() {
        DemoStore store = new DemoStore();
        store.addSubject("Discrete Math");
        store.reset();
        assertFalse(store.subjects().contains("Discrete Math"));
        assertEquals(6, store.subjects().size());
    }

    @Test
    void similarSubjectNamesAreStillDifferentCourses() {
        DemoStore store = new DemoStore();
        assertNotEquals(store.course("C++"), store.course("C#"));
        assertEquals(store.course("C++"), store.course("C++"));
    }
}
