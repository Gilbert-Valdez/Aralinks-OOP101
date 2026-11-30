package aralinks;

import javafx.application.Application;
import javafx.scene.image.Image;
import javafx.scene.text.Font;
import javafx.stage.Stage;

import java.util.List;

public class App extends Application {

    @Override
    public void start(Stage stage) {
        // Load the fonts once, before any screen uses them.
        for (String weight : List.of("SemiBold", "Bold", "ExtraBold", "Black")) {
            Font.loadFont(App.class.getResourceAsStream("/fonts/Nunito-" + weight + ".ttf"), 14);
        }
        stage.getIcons().add(new Image(App.class.getResourceAsStream("/logo/aralinks-app-icon.png")));
        stage.setTitle("AraLinks");
        stage.setOpacity(0);
        stage.show();
        // Intro animation, then the login screen.
        new WelcomeGateway(stage, new TutorDashboard(stage)).show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
