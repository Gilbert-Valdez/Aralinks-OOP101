package aralinks.model;
import aralinks.users.*; import aralinks.exception.*; import java.time.*;
public class Review {
 private final String id; private String comment; private final Tutor tutor; private final TutoringSession session;
 private final TutoringClass tutoringClass; private final Learner author; private int rating;
 private final LocalDate dateSubmitted=LocalDate.now(); private LocalDate editedOn;
 public Review(String id,TutoringSession session,Learner author,int rating,String comment)throws InvalidRatingException{
  if(rating<1||rating>5)throw new InvalidRatingException(rating);
  if(id==null||id.isBlank()||session==null||author==null)throw new IllegalArgumentException("Incomplete review");
  this.id=id;this.tutor=session.getTutor();this.session=session;this.tutoringClass=null;
  this.author=author;this.rating=rating;this.comment=comment==null?"":comment;
 }
 public Review(String id,TutoringClass tutoringClass,Learner author,int rating,String comment)throws InvalidRatingException{
  if(rating<1||rating>5)throw new InvalidRatingException(rating);
  if(id==null||id.isBlank()||tutoringClass==null||author==null)throw new IllegalArgumentException("Incomplete review");
  this.id=id;this.tutor=tutoringClass.getTutor();this.session=null;this.tutoringClass=tutoringClass;
  this.author=author;this.rating=rating;this.comment=comment==null?"":comment;
 }
 public boolean validateRating(){return rating>=1&&rating<=5;} public int getRating(){return rating;} public String getComment(){return comment;}
 public Tutor getTutor(){return tutor;} public TutoringSession getSession(){return session;}
 public TutoringClass getTutoringClass(){return tutoringClass;} public Learner getAuthor(){return author;}
 public String displayReview(){return rating+"/5 - "+comment;}
 /** Lets the author change their mind; the same 1–5 rule applies. */
 public void edit(Learner editor,int newRating,String newComment)throws InvalidRatingException{
  if(editor!=author)throw new IllegalArgumentException("Only the author can change this review");
  if(newRating<1||newRating>5)throw new InvalidRatingException(newRating);
  rating=newRating;comment=newComment==null?"":newComment;editedOn=LocalDate.now();
 }
 public boolean isEdited(){return editedOn!=null;} public LocalDate getDateSubmitted(){return dateSubmitted;}
}
