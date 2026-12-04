package aralinks;

import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.application.Application;
import javafx.application.HostServices;
import javafx.application.Platform;
import javafx.util.Duration;
import javafx.scene.image.Image;
import javafx.scene.text.Font;
import javafx.stage.Stage;

import java.nio.file.Path;
import java.util.List;

public class App extends Application {
    private static HostServices hostServices;
    private final DemoStore store = new DemoStore();
    /** Null when the database couldn't be opened; the app then runs on demo data without saving. */
    private Database database;
    private boolean saveErrorShown;

    /** Opens a web link in the user's browser the JavaFX way (no AWT needed). */
    static void openLink(String link) {
        if (link == null || link.isBlank()) throw new IllegalStateException("There's no link to open yet.");
        if (hostServices == null) throw new IllegalStateException("Could not open the link.");
        hostServices.showDocument(link);
    }

    @Override
    public void start(Stage stage) {
        hostServices = getHostServices();

        for (String weight : List.of("SemiBold", "Bold", "ExtraBold", "Black")) {
            Font.loadFont(App.class.getResourceAsStream("/fonts/Nunito-" + weight + ".ttf"), 14);
        }
        stage.getIcons().add(new Image(App.class.getResourceAsStream("/logo/aralinks-app-icon.png")));
        stage.setTitle("AraLinks");
        stage.setOpacity(0);
        stage.show();

        openDatabase();
        new WelcomeGateway(stage, new TutorDashboard(stage), store).show();

        // Autosave: once a second, write any changes to the database file.
        Timeline autosave = new Timeline(new KeyFrame(Duration.seconds(1), event -> save()));
        autosave.setCycleCount(Timeline.INDEFINITE);
        autosave.play();
    }

    /** Loads saved data, or saves the demo data the first time the app runs. */
    private void openDatabase() {
        Path file = Path.of(System.getProperty("aralinks.db", Database.DEFAULT_FILE));
        try {
            database = new Database(file);
            if (!database.load(store)) database.save(store);
        } catch (Exception error) {
            // Leave the file untouched so nothing saved is overwritten; run on demo data instead.
            System.err.println("AraLinks database not used: " + error.getMessage());
            closeDatabase();
            store.reset();
            Platform.runLater(() -> Dialogs.notice("AraLinks couldn't open its database (" + file.getFileName()
                    + "), so it is running on demo data and changes won't be saved this time."));
        }
    }

    private void save() {
        if (database == null) return;
        try {
            database.save(store);
        } catch (Exception error) {
            System.err.println("AraLinks could not save: " + error.getMessage());
            if (!saveErrorShown) {
                saveErrorShown = true;
                Dialogs.notice("AraLinks couldn't save your latest changes to its database.");
            }
        }
    }

    private void closeDatabase() {
        if (database == null) return;
        try {
            database.close();
        } catch (Exception ignored) {
            // Closing on exit; nothing left to do.
        }
        database = null;
    }

    @Override
    public void stop() {
        save();
        closeDatabase();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
