package aralinks;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.image.ImageView;
import javafx.scene.image.Image;
import javafx.scene.layout.*;
import javafx.stage.Stage;
import javafx.animation.*;
import javafx.util.Duration;

final class WelcomeGateway {
    private final Stage stage;
    private final StudyWorkspace workspace;
    private final TutorDashboard dashboard;
    private Scene welcome;

    WelcomeGateway(Stage stage, Scene originalWelcome, StudyWorkspace workspace, TutorDashboard dashboard) {
        this.stage = stage;
        this.workspace = workspace;
        this.dashboard = dashboard;
    }

    void show() {
        welcome = new AuthScreen(stage, workspace, dashboard, new DemoStore()).scene();
        dashboard.setWelcome(welcome);
        playIntro();
        stage.setWidth(900);
        stage.setHeight(660);
    }

    private void playIntro() {
        ImageView animatedSparty = image("/mascot/sparty-waving.png", 190);
        Label caption = new Label("Welcome to AraLinks");
        caption.getStyleClass().add("intro-caption");
        VBox center = new VBox(20, animatedSparty, caption);
        center.setAlignment(Pos.CENTER);
        StackPane splash = new StackPane(center);
        splash.getStyleClass().addAll("gateway", "intro-screen");
        Button skip = new Button("Skip intro");
        skip.getStyleClass().add("intro-skip");
        StackPane.setAlignment(skip, Pos.TOP_RIGHT);
        StackPane.setMargin(skip, new Insets(22));
        splash.getChildren().add(skip);
        Scene intro = new Scene(splash, 900, 660);
        intro.getStylesheets().add(getClass().getResource("/welcome-gateway.css").toExternalForm());
        Timeline sequence = new Timeline(
                new KeyFrame(Duration.ZERO, event -> animatedSparty.setImage(
                        new Image(getClass().getResource("/mascot/sparty-waving.png").toExternalForm()))),
                new KeyFrame(Duration.seconds(0.8), event -> animatedSparty.setImage(
                        new Image(getClass().getResource("/mascot/sparty-surprised.png").toExternalForm()))),
                new KeyFrame(Duration.seconds(1.6), event -> animatedSparty.setImage(
                        new Image(getClass().getResource("/mascot/sparty-happy.png").toExternalForm()))),
                new KeyFrame(Duration.seconds(2.4), event -> animatedSparty.setImage(
                        new Image(getClass().getResource("/mascot/sparty-cheering.png").toExternalForm()))));
        FadeTransition appear = new FadeTransition(Duration.millis(350), center);
        appear.setFromValue(0);
        appear.setToValue(1);
        PauseTransition finish = new PauseTransition(Duration.seconds(3.2));
        Runnable continueToWelcome = () -> {
            sequence.stop();
            finish.stop();
            if (stage.getScene() == intro) stage.setScene(welcome);
        };
        skip.setOnAction(event -> continueToWelcome.run());
        finish.setOnFinished(event -> continueToWelcome.run());
        stage.setScene(intro);
        stage.setOpacity(1);
        sequence.play();
        appear.play();
        finish.play();
    }

    private static ImageView image(String path, double width) {
        ImageView view = new ImageView(WelcomeGateway.class.getResource(path).toExternalForm());
        view.setFitWidth(width);
        view.setPreserveRatio(true);
        return view;
    }
}
