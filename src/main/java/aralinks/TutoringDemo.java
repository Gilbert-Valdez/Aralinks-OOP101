package aralinks;
import aralinks.users.*; import aralinks.model.*; import java.time.*; import java.util.*;
import javafx.application.Application; import javafx.geometry.*; import javafx.scene.*; import javafx.scene.control.*; import javafx.scene.layout.*; import javafx.stage.Stage;
public class TutoringDemo extends Application {
 private final Course course=new Course("CS101","OOP 101","Computer Science","Peer tutoring");
 private final Tutor tutor=new Tutor("T1","2024-001","Alex Tutor","alex@example.com","demo","AraLinks University",250,"Java and OOP peer tutor");
 private final Learner learner=new Learner("L1","2024-002","Sam Learner","sam@example.com","demo","AraLinks University",2,"Computer Science");
 private Request request; private TutoringSession session; private Review review;
 private final Label status=new Label("Ready to request a session");
 private final TextArea log=new TextArea();
 @Override public void start(Stage stage)throws Exception {
  tutor.addCourse(course); tutor.addAvailability(DayOfWeek.MONDAY,LocalTime.of(9,0),LocalTime.of(17,0));
  Label title=new Label("AraLinks tutoring demo");title.setStyle("-fx-font-size:24px;-fx-font-weight:bold");
  Label info=new Label("Tutor: "+tutor.getName()+" | "+course+" | PHP "+tutor.getHourlyRate()+"/hour\nAvailability: Monday 9:00 AM–5:00 PM");
  Button find=new Button("1. Find tutor"), send=new Button("2. Request Monday 10–11 AM"), accept=new Button("3. Accept request"), complete=new Button("4. Complete session"), rate=new Button("5. Rate 5 stars"), reset=new Button("Reset");
  find.setOnAction(e->run(()->{log.appendText("Found "+learner.searchTutors(List.of(tutor),course,500).size()+" tutor(s).\n");}));
  send.setOnAction(e->run(()->{if(request!=null&&request.isPending())throw new IllegalStateException("Request already pending");request=learner.submitRequest(UUID.randomUUID().toString(),tutor,course,DayOfWeek.MONDAY,LocalTime.of(10,0),LocalTime.of(11,0),"Please help me with Java classes");status.setText("Request: "+request.getStatus());log.appendText(request.getDetails()+"\n");}));
  accept.setOnAction(e->run(()->{if(request==null)throw new IllegalStateException("Send a request first");LocalDate date=LocalDate.now().with(java.time.temporal.TemporalAdjusters.nextOrSame(DayOfWeek.MONDAY));session=tutor.acceptRequest(request,UUID.randomUUID().toString(),date);status.setText("Session: "+session.getStatus());log.appendText(session.getDetails()+"\n");}));
  complete.setOnAction(e->run(()->{if(session==null)throw new IllegalStateException("Accept a request first");tutor.completeSession(session);status.setText("Session: "+session.getStatus());log.appendText(session.getDetails()+"\n");}));
  rate.setOnAction(e->run(()->{if(session==null)throw new IllegalStateException("Complete a session first");if(review!=null)throw new IllegalStateException("Already reviewed");review=learner.rateSession(UUID.randomUUID().toString(),session,5,"Helpful tutor!");tutor.computeAverageRating(List.of(review));status.setText("Tutor rating: "+tutor.getAverageRating()+"/5");log.appendText(review.displayReview()+"\n");}));
  reset.setOnAction(e->{request=null;session=null;review=null;status.setText("Ready to request a session");log.clear();});
  log.setEditable(false);log.setPrefHeight(180);
  VBox root=new VBox(15,title,info,new HBox(8,find,send),new HBox(8,accept,complete,rate,reset),status,log);
  root.setPadding(new Insets(25));Scene scene=new Scene(root,820,400);stage.setTitle("AraLinks Demo");stage.setScene(scene);stage.show();
  var brand = new javafx.scene.image.ImageView(getClass().getResource("/logo/aralinks-logo.png").toExternalForm());
  brand.setPreserveRatio(true);
  brand.setFitWidth(130);
  root.getChildren().add(0, brand);
  root.getChildren().add(root.getChildren().indexOf(log), new Label("Session activity"));
  root.getStyleClass().add("demo-dashboard");
  info.getStyleClass().add("tutor-card");
  status.getStyleClass().add("session-status");
  send.getStyleClass().add("request-action");
  find.setGraphic(StudyWorkspace.icon("M15 15 L21 21 M16 9 A7 7 0 1 1 2 9 A7 7 0 1 1 16 9"));
  complete.setGraphic(StudyWorkspace.icon("M2 10 L8 16 L19 4"));
  VBox.setVgrow(log, Priority.ALWAYS);
  log.setWrapText(true);
  scene.getStylesheets().add(getClass().getResource("/demo-dashboard.css").toExternalForm());
  stage.setWidth(940);
  stage.setHeight(680);
 }
 private void run(Action action){try{action.perform();}catch(Exception ex){status.setText("Error: "+ex.getMessage());}}
 @FunctionalInterface private interface Action{void perform()throws Exception;}
 public static void main(String[] args){launch(args);}
}

