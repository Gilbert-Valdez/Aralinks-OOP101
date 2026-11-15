package aralinks.model;
import aralinks.users.*; import aralinks.exception.*; import java.time.*;
public class Review {
 private final String id,comment; private final TutoringSession session; private final Learner author; private final int rating; private final LocalDate dateSubmitted=LocalDate.now();
 public Review(String id,TutoringSession session,Learner author,int rating,String comment)throws InvalidRatingException{
  if(rating<1||rating>5)throw new InvalidRatingException(rating);
  if(id==null||id.isBlank()||session==null||author==null)throw new IllegalArgumentException("Incomplete review");
  this.id=id;this.session=session;this.author=author;this.rating=rating;this.comment=comment==null?"":comment;
 }
 public boolean validateRating(){return rating>=1&&rating<=5;} public int getRating(){return rating;} public String getComment(){return comment;}
 public TutoringSession getSession(){return session;} public Learner getAuthor(){return author;}
 public String displayReview(){return rating+"/5 - "+comment;}
}
