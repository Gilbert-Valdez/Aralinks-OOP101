package aralinks;

import javafx.application.Platform;
import javafx.css.PseudoClass;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.Region;
import javafx.stage.Stage;
import javafx.stage.Window;

/** Breakpoints and small helpers that fit the screens to narrow, phone-sized windows. */
final class Responsive {
    /** Below this, rows stack and labels wrap (the stylesheets' ":phone" rules). */
    static final double PHONE = 640;
    /**
     * Below this, the sidebar collapses behind the Menu button. Same as PHONE, so an ordinary window
     * that isn't full screen keeps the sidebar on the left; only phone-sized windows get the Menu bar.
     */
    static final double COLLAPSED = PHONE;
    /** Below this, the learner pages hide their right-hand aside. */
    static final double ASIDE = 1200;

    private static final PseudoClass PHONE_STATE = PseudoClass.getPseudoClass("phone");

    private Responsive() {}

    static boolean isPhone(double width) {
        return width > 0 && width < PHONE;
    }

    /** Turns the ":phone" style rules on and off as the screen's width changes. */
    static void trackPhone(Region root) {
        root.widthProperty().addListener((observable, was, width) ->
                root.pseudoClassStateChanged(PHONE_STATE, isPhone(width.doubleValue())));
        root.pseudoClassStateChanged(PHONE_STATE, isPhone(root.getWidth()));
    }

    /** Opens a dashboard full screen, unless the window was made narrow on purpose. */
    static void maximize(Stage stage) {
        if (!(stage.getWidth() < COLLAPSED)) stage.setMaximized(true);
    }

    /**
     * Lets a FlowPane shrink with the window. Cards keep their normal width on wide windows;
     * on phones they share the full width over the given number of columns.
     */
    static FlowPane grid(FlowPane grid, int phoneColumns) {
        grid.setMinWidth(0);
        grid.widthProperty().addListener((observable, was, now) -> {
            double width = now.doubleValue();
            double card = Math.floor((width - grid.getHgap() * (phoneColumns - 1)) / phoneColumns) - 1;
            String style = isPhone(width) ? "-fx-pref-width: " + card + "; -fx-min-width: 0;" : "";
            grid.getChildren().forEach(child -> child.setStyle(style));
            // The width can change in the middle of a layout pass, so lay out again with the new card sizes.
            Platform.runLater(grid::requestLayout);
        });
        return grid;
    }

    /** A row of buttons that wraps onto more lines, and never lets one button grow past the row. */
    static FlowPane buttons(FlowPane row) {
        row.setMinWidth(0);
        for (Node child : row.getChildren()) {
            if (child instanceof Button button) button.maxWidthProperty().bind(row.widthProperty());
        }
        return row;
    }

    /** The app window in use right now, so pop-ups can center on it and fit inside it. */
    static Window activeWindow() {
        return Window.getWindows().stream()
                .filter(window -> window instanceof Stage && window.isFocused()).findFirst().orElse(null);
    }

    /** How wide pop-up content can be: its normal width, or less to fit a narrow window. */
    static double fitWidth(Window window, double normal, double around) {
        if (window == null || !(window.getWidth() > 0)) return normal;
        return Math.min(normal, Math.max(180, window.getWidth() - around));
    }
}
