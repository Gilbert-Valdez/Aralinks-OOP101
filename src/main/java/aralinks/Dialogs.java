package aralinks;

import aralinks.model.Availability;
import aralinks.users.Tutor;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import javafx.stage.Window;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.util.List;
import java.util.Locale;
import java.util.Optional;


final class Dialogs {
    private Dialogs() {}


    static boolean confirm(String message) {
        Alert alert = styledAlert(Alert.AlertType.CONFIRMATION, message, ButtonType.OK, ButtonType.CANCEL);
        var pane = alert.getDialogPane();
        ((Button) pane.lookupButton(ButtonType.OK)).setText("Yes");
        ((Button) pane.lookupButton(ButtonType.CANCEL)).setText("No");
        return alert.showAndWait().orElse(ButtonType.CANCEL) == ButtonType.OK;
    }

    /** A message with a single OK button, styled like confirm(). */
    static void notice(String message) {
        Alert alert = styledAlert(Alert.AlertType.INFORMATION, message, ButtonType.OK);
        alert.showAndWait();
    }

    private static Alert styledAlert(Alert.AlertType type, String message, ButtonType... buttons) {
        Alert alert = new Alert(type, "", buttons);
        alert.setTitle("AraLinks");
        alert.setHeaderText(null);
        // A wrapping label in place of the built-in text, and a pane that grows to fit it,
        // so long messages show in full instead of being cut off with "...".
        Label text = new Label(message);
        text.setWrapText(true);
        // Narrower in a phone-sized window, leaving room for the mascot and padding.
        Window owner = Responsive.activeWindow();
        double textWidth = Responsive.fitWidth(owner, 400, 145);
        if (owner != null) alert.initOwner(owner);
        text.setPrefWidth(textWidth);
        text.setMaxWidth(textWidth);
        text.setMinHeight(Region.USE_PREF_SIZE);
        text.getStyleClass().add("dialog-message");
        // DialogPane measures content wider than it lays it out, so a bare label can end up one
        // line short. The VBox keeps the label at its own width when measuring.
        alert.getDialogPane().setContent(new VBox(text));
        alert.getDialogPane().setMinHeight(Region.USE_PREF_SIZE);
        alert.setResizable(true);
        ImageView mascot = new ImageView(Dialogs.class.getResource("/mascot/sparty-worried.png").toExternalForm());
        mascot.setFitWidth(56);
        mascot.setPreserveRatio(true);
        alert.setGraphic(mascot);

        var pane = alert.getDialogPane();
        pane.getStylesheets().add(Dialogs.class.getResource("/dialog.css").toExternalForm());
        pane.getStyleClass().add("aralinks-dialog");
        ((Stage) pane.getScene().getWindow()).getIcons()
                .add(new Image(Dialogs.class.getResource("/logo/aralinks-app-icon.png").toExternalForm()));

        return alert;
    }


    record SessionChoice(DayOfWeek day, LocalTime start, LocalTime end, String message) {}

    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH);


    static Optional<SessionChoice> requestSession(Tutor tutor, String subject) {
        List<Availability> hours = tutor.getAvailableSchedules();
        if (hours.isEmpty()) return Optional.empty();
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("AraLinks");
        Window owner = Responsive.activeWindow();
        if (owner != null) dialog.initOwner(owner);
        var pane = dialog.getDialogPane();
        ButtonType send = new ButtonType("Send request", javafx.scene.control.ButtonBar.ButtonData.OK_DONE);
        pane.getButtonTypes().addAll(send, ButtonType.CANCEL);
        pane.getStylesheets().add(Dialogs.class.getResource("/dialog.css").toExternalForm());
        pane.getStyleClass().addAll("aralinks-dialog", "session-dialog");
        ((Button) pane.lookupButton(ButtonType.CANCEL)).setText("Not now");

        Label title = new Label("Request a private session");
        title.getStyleClass().add("dialog-title");
        Label hint = new Label(tutor.getName() + " · " + subject + " · ₱" + (int) tutor.getHourlyRate() + "/hr");
        hint.getStyleClass().add("dialog-hint");

        ComboBox<Availability> day = new ComboBox<>();
        day.getItems().setAll(hours);
        day.setConverter(new javafx.util.StringConverter<>() {
            @Override public String toString(Availability slot) {
                return slot == null ? "" : slot.day().getDisplayName(TextStyle.FULL, Locale.ENGLISH)
                        + "  (" + TIME.format(slot.startTime()) + "–" + TIME.format(slot.endTime()) + ")";
            }
            @Override public Availability fromString(String text) { return null; }
        });
        ComboBox<LocalTime> start = new ComboBox<>();
        start.setConverter(timeConverter());
        ComboBox<Integer> length = new ComboBox<>();
        length.getItems().setAll(60, 90, 120);
        length.setConverter(new javafx.util.StringConverter<>() {
            @Override public String toString(Integer minutes) {
                return minutes == null ? "" : minutes == 60 ? "1 hour" : minutes == 90 ? "1.5 hours" : "2 hours";
            }
            @Override public Integer fromString(String text) { return null; }
        });
        length.setValue(60);
        Label cost = new Label();
        cost.getStyleClass().add("dialog-hint");
        Runnable refreshTimes = () -> {
            Availability slot = day.getValue();
            LocalTime previous = start.getValue();
            start.getItems().clear();
            if (slot == null || length.getValue() == null) return;
            for (LocalTime time = slot.startTime(); !time.plusMinutes(length.getValue()).isAfter(slot.endTime());
                 time = time.plusMinutes(30)) start.getItems().add(time);
            start.setValue(start.getItems().contains(previous) ? previous
                    : start.getItems().isEmpty() ? null : start.getItems().get(0));
        };
        Runnable refreshCost = () -> cost.setText(length.getValue() == null ? ""
                : "Estimated cost: ₱" + Math.round(tutor.getHourlyRate() * length.getValue() / 60.0));
        day.valueProperty().addListener((o, a, b) -> refreshTimes.run());
        length.valueProperty().addListener((o, a, b) -> { refreshTimes.run(); refreshCost.run(); });
        day.setValue(hours.get(0));
        refreshCost.run();

        TextArea message = new TextArea();
        message.setPromptText("What do you need help with?");
        message.setPrefRowCount(3);
        message.setWrapText(true);
        HBox times = new HBox(10, field("Start", start), field("Length", length));
        VBox form = new VBox(12, title, hint, field("Day", day), times, cost, field("Message (optional)", message));
        form.setPrefWidth(Responsive.fitWidth(owner, 380, 60));
        pane.setContent(form);
        pane.setMinHeight(Region.USE_PREF_SIZE);
        pane.lookupButton(send).disableProperty().bind(start.valueProperty().isNull());

        if (dialog.showAndWait().orElse(ButtonType.CANCEL) != send) return Optional.empty();
        LocalTime from = start.getValue();
        return Optional.of(new SessionChoice(day.getValue().day(), from,
                from.plusMinutes(length.getValue()), message.getText()));
    }

    private static VBox field(String label, javafx.scene.control.Control input) {
        input.setMaxWidth(Double.MAX_VALUE);
        Label caption = new Label(label);
        caption.getStyleClass().add("dialog-label");
        VBox box = new VBox(5, caption, input);
        HBox.setHgrow(box, Priority.ALWAYS);
        return box;
    }

    private static javafx.util.StringConverter<LocalTime> timeConverter() {
        return new javafx.util.StringConverter<>() {
            @Override public String toString(LocalTime time) { return time == null ? "" : TIME.format(time); }
            @Override public LocalTime fromString(String text) { return null; }
        };
    }
}
