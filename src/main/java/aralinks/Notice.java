package aralinks;

import javafx.animation.PauseTransition;
import javafx.application.Platform;
import javafx.geometry.Bounds;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.Popup;
import javafx.util.Duration;

/** Small, non-blocking feedback anchored to the current screen. */
final class Notice {
    private static Popup active;
    private Notice() {}

    static void success(Node source, String message) { show(source, "Done", message, false); }

    static void error(Node source, Throwable cause) {
        String message;
        Throwable problem = cause.getCause() == null ? cause : cause.getCause();
        if (problem instanceof java.time.format.DateTimeParseException) {
            message = "Enter a valid time, such as 3:00 PM or 15:00.";
        } else if (problem instanceof NumberFormatException) {
            message = "Enter a valid number in the amount field.";
        } else if (problem instanceof aralinks.exception.InvalidLinkException) {
            message = "Enter a complete classroom link starting with https://.";
        } else {
            String detail = cause.getMessage();
            message = detail == null || detail.isBlank() ? "Something went wrong. Please try again." : detail;
            if (message.equals("Enter a title, subject and at least one day."))
                message = "Add a class title, choose a subject, and select at least one day.";
            if (message.equals("Cannot enroll"))
                message = "This class is closed or you are already enrolled.";
            if (message.equals("Invalid availability"))
                message = "Choose an end time after the start time.";
        }
        show(source, "Please check", message, true);
    }

    private static void show(Node source, String title, String message, boolean warning) {
        if (source == null || source.getScene() == null || source.getScene().getWindow() == null) return;
        Label icon = new Label(warning ? "!" : "✓");
        icon.getStyleClass().add("notice-icon");
        Label heading = new Label(title);
        heading.getStyleClass().add("notice-heading");
        Label body = new Label(message);
        body.setWrapText(true);
        body.setMaxWidth(300);
        VBox copy = new VBox(2, heading, body);
        HBox content = new HBox(10, icon, copy);
        content.setPadding(new Insets(12, 16, 12, 12));
        content.getStyleClass().addAll("app-notice", warning ? "notice-warning" : "notice-success");
        Popup popup = new Popup();
        popup.setAutoFix(true);
        popup.setAutoHide(true);
        popup.getContent().add(content);
        content.getStylesheets().add(Notice.class.getResource("/notice.css").toExternalForm());
        Platform.runLater(() -> {
            if (source.getScene() == null || source.getScene().getWindow() == null) return;
            Bounds bounds = source.getScene().getRoot().localToScreen(source.getScene().getRoot().getBoundsInLocal());
            if (bounds == null) return;
            if (active != null) active.hide();
            active = popup;
            popup.show(source.getScene().getWindow(), bounds.getMaxX() - 355, bounds.getMinY() + 20);
            PauseTransition delay = new PauseTransition(Duration.seconds(warning ? 6 : 4));
            delay.setOnFinished(event -> popup.hide());
            delay.play();
        });
    }
}
