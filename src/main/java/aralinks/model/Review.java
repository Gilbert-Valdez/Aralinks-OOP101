package aralinks.model;

import aralinks.exception.InvalidRatingException;
import aralinks.users.Learner;
import aralinks.users.Tutor;

import java.time.LocalDate;

/** A learner's 1–5 star rating of either a private session or a group class. */
public class Review {
    private final String id;
    private final Tutor tutor;
    private final Learner author;
    private final TutoringSession session;      // set for private-session reviews, otherwise null
    private final TutoringClass tutoringClass;  // set for class reviews, otherwise null
    private LocalDate dateSubmitted = LocalDate.now();

    private int rating;
    private String comment;
    private LocalDate editedOn;

    /** Review of a private session. */
    public Review(String id, TutoringSession session, Learner author, int rating, String comment)
            throws InvalidRatingException {
        checkRating(rating);
        if (id == null || id.isBlank() || session == null || author == null) {
            throw new IllegalArgumentException("Incomplete review");
        }
        this.id = id;
        this.tutor = session.getTutor();
        this.session = session;
        this.tutoringClass = null;
        this.author = author;
        this.rating = rating;
        this.comment = comment == null ? "" : comment;
    }

    /** Review of a group class. */
    public Review(String id, TutoringClass tutoringClass, Learner author, int rating, String comment)
            throws InvalidRatingException {
        checkRating(rating);
        if (id == null || id.isBlank() || tutoringClass == null || author == null) {
            throw new IllegalArgumentException("Incomplete review");
        }
        this.id = id;
        this.tutor = tutoringClass.getTutor();
        this.session = null;
        this.tutoringClass = tutoringClass;
        this.author = author;
        this.rating = rating;
        this.comment = comment == null ? "" : comment;
    }

    /** Lets the author change their mind; the same 1–5 rule applies. */
    public void edit(Learner editor, int newRating, String newComment) throws InvalidRatingException {
        if (editor != author) {
            throw new IllegalArgumentException("Only the author can change this review");
        }
        checkRating(newRating);
        rating = newRating;
        comment = newComment == null ? "" : newComment;
        editedOn = LocalDate.now();
    }

    /** Puts back the dates of a review loaded from the database. */
    public void restoreDates(LocalDate submitted, LocalDate edited) {
        if (submitted == null) throw new IllegalArgumentException("Date is required");
        dateSubmitted = submitted;
        editedOn = edited;
    }

    private static void checkRating(int rating) throws InvalidRatingException {
        if (rating < 1 || rating > 5) {
            throw new InvalidRatingException(rating);
        }
    }

    public boolean validateRating() {
        return rating >= 1 && rating <= 5;
    }

    public String displayReview() {
        return rating + "/5 - " + comment;
    }

    public String getId() { return id; }
    public LocalDate getEditedOn() { return editedOn; }
    public int getRating() { return rating; }
    public String getComment() { return comment; }
    public Tutor getTutor() { return tutor; }
    public Learner getAuthor() { return author; }
    public TutoringSession getSession() { return session; }
    public TutoringClass getTutoringClass() { return tutoringClass; }
    public LocalDate getDateSubmitted() { return dateSubmitted; }
    public boolean isEdited() { return editedOn != null; }
}
