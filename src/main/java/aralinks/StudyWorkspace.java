package aralinks;

import aralinks.exception.ClassFullException;
import aralinks.model.Course;
import aralinks.model.TutoringClass;
import aralinks.users.Learner;
import aralinks.users.Tutor;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.shape.SVGPath;
import javafx.stage.Stage;
import javafx.scene.image.ImageView;

final class StudyWorkspace {
    private final Course course = new Course("OOP101", "Object-oriented programming", "Computer Science", "Group");
    private final Tutor tutor = new Tutor("T1", "001", "Alex", "alex@example.com", "demo", "AraLinks", 250, "Java tutor");
    private final Learner learner = new Learner("L1", "002", "Sam", "sam@example.com", "demo", "AraLinks", 2, "CS");
    private final TutoringClass listing = new TutoringClass("C1", tutor, course, 6, 150);
    private final Label availability = new Label();
    private final Button enroll = new Button();

    void show(Stage stage, Scene welcome) {
        tutor.addCourse(course);
        Button back = new Button("Back to AraLinks", icon("M14 5 L7 12 L14 19"));
        back.setOnAction(event -> stage.setScene(welcome));
        Label heading = new Label("Find your next class");
        heading.getStyleClass().add("page-title");
        Label intro = new Label("Explore classes and meet the peer tutors behind them.");
        TextField search = new TextField();
        search.setPromptText("Search classes or tutors");
        search.getStyleClass().add("catalog-search");
        HBox filters = new HBox(8);
        ToggleButton all = new ToggleButton("All subjects");
        ToggleButton cs = new ToggleButton("Computer Science");
        all.setSelected(true);
        all.setOnAction(event -> { all.setSelected(true); cs.setSelected(false); });
        cs.setOnAction(event -> { cs.setSelected(true); all.setSelected(false); });
        filters.getChildren().addAll(all, cs);
        Label name = new Label(course.getName());
        name.getStyleClass().add("course-title");
        Label format = new Label("GROUP TUTORING");
        format.getStyleClass().add("eyebrow");
        Label teacher = new Label("With " + tutor.getName());
        Label description = new Label("Learn Java classes, objects, and core OOP ideas in a small group.");
        description.setWrapText(true);
        Label price = new Label("PHP 150 per learner");
        price.getStyleClass().add("price");
        ImageView mascot = new ImageView(getClass().getResource("/mascot/sparty-pointing.png").toExternalForm());
        mascot.setFitWidth(84);
        mascot.setPreserveRatio(true);
        HBox artwork = new HBox(16, mascot, new VBox(8, new Label("OOP 101"), new Label("Build skills together")));
        artwork.getStyleClass().add("course-art");
        enroll.getStyleClass().add("primary-action");
        enroll.setOnAction(event -> toggleEnrollment());
        refresh();
        VBox card = new VBox(14, artwork, format, name, description, teacher, new Separator(), availability, price, enroll);
        card.getStyleClass().add("course-card");
        Label expertHeading = new Label("Meet your tutor");
        expertHeading.getStyleClass().add("section-title");
        ImageView portrait = new ImageView(getClass().getResource("/mascot/sparty-happy.png").toExternalForm());
        portrait.setFitWidth(80);
        portrait.setPreserveRatio(true);
        Label tutorName = new Label(tutor.getName());
        tutorName.getStyleClass().add("course-title");
        Label tutorBio = new Label(tutor.getBio());
        tutorBio.setWrapText(true);
        Button request = new Button("Request a private session");
        request.setOnAction(event -> {
            try {
                var day = java.time.DayOfWeek.MONDAY;
                if (tutor.getAvailableSchedules().isEmpty()) tutor.addAvailability(day, java.time.LocalTime.of(9, 0), java.time.LocalTime.of(17, 0));
                learner.submitRequest(java.util.UUID.randomUUID().toString(), tutor, course, day,
                        java.time.LocalTime.of(10, 0), java.time.LocalTime.of(11, 0), "I'd like help with OOP.");
                Notice.success(request, "Request sent for Monday, 10:00–11:00.");
            } catch (Exception error) {
                Notice.error(request, error);
            }
        });
        VBox expert = new VBox(12, portrait, tutorName, new Label("Java and OOP peer tutor"), tutorBio,
                new Label("PHP " + tutor.getHourlyRate() + " per hour"), request);
        expert.getStyleClass().add("expert-card");
        HBox cards = new HBox(22, card, expert);
        HBox.setHgrow(card, Priority.ALWAYS);
        HBox.setHgrow(expert, Priority.ALWAYS);
        VBox content = new VBox(20, back, heading, intro, search, filters, new Label("Available classes"), cards);
        content.setAlignment(Pos.TOP_LEFT);
        content.setMaxWidth(1000);
        search.textProperty().addListener((observable, oldValue, value) -> card.setVisible(
                value.isBlank() || course.getName().toLowerCase().contains(value.toLowerCase())
                        || tutor.getName().toLowerCase().contains(value.toLowerCase())));
        ScrollPane root = new ScrollPane(content);
        root.setFitToWidth(true);
        root.getStyleClass().add("study-workspace");
        Scene scene = new Scene(root, welcome.getWidth(), welcome.getHeight());
        scene.getStylesheets().add(getClass().getResource("/study-workspace.css").toExternalForm());
        stage.setScene(scene);
    }

    private void toggleEnrollment() {
        try {
            if (listing.getParticipants().contains(learner)) {
                listing.removeLearner(learner);
            } else {
                if (listing.isFull()) throw new ClassFullException(listing.getParticipants().size(), 6);
                listing.addLearner(learner);
            }
            refresh();
        } catch (ClassFullException | IllegalStateException error) {
            availability.setText(error.getMessage());
        }
    }

    private void refresh() {
        boolean joined = listing.getParticipants().contains(learner);
        availability.setText((joined ? "Enrolled   ·   " : "") + listing.getAvailableSlots() + " places available");
        enroll.setText(joined ? "Leave class" : "Join class");
    }

    static SVGPath icon(String path) {
        SVGPath icon = new SVGPath();
        icon.setContent(path);
        icon.setFill(Color.TRANSPARENT);
        icon.setStroke(Color.web("#A52A3E"));
        icon.setStrokeWidth(1.8);
        return icon;
    }
}
