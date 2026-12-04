package aralinks;

import javafx.beans.property.ReadOnlyDoubleProperty;
import javafx.beans.value.ChangeListener;
import javafx.beans.value.WeakChangeListener;
import javafx.scene.Node;
import javafx.scene.control.ButtonBase;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/** Shows an HBox as it is on wide screens, and its items one under another on narrow ones. */
final class StackingRow extends VBox {
    private final HBox row;
    private final List<Node> items;
    private final List<String> rowStyles;
    private final Supplier<List<Node>> stackedItems;
    private final double breakpoint;
    private boolean stacked;
    // Kept in a field: the screen only holds this listener weakly, so old pages can be forgotten.
    private final ChangeListener<Number> onWidth = (observable, was, now) -> update(now.doubleValue());

    StackingRow(HBox row, ReadOnlyDoubleProperty screenWidth) {
        this(row, screenWidth, Responsive.PHONE, null);
    }

    /** @param stackedItems the narrow arrangement, or null to stack the row's own items */
    StackingRow(HBox row, ReadOnlyDoubleProperty screenWidth, double breakpoint, Supplier<List<Node>> stackedItems) {
        this.row = row;
        this.items = List.copyOf(row.getChildren());
        this.rowStyles = List.copyOf(row.getStyleClass());
        this.breakpoint = breakpoint;
        this.stackedItems = stackedItems == null ? this::stackItems : stackedItems;
        setSpacing(row.getSpacing());
        getChildren().add(row);
        screenWidth.addListener(new WeakChangeListener<>(onWidth));
        update(screenWidth.get());
    }

    private void update(double width) {
        boolean narrow = width > 0 && width < breakpoint;
        if (narrow == stacked) return;
        stacked = narrow;
        getChildren().clear();
        if (narrow) {
            row.getChildren().clear();
            getStyleClass().addAll(rowStyles);
            getChildren().setAll(stackedItems.get());
        } else {
            getStyleClass().removeAll(rowStyles);
            row.getChildren().setAll(items);
            getChildren().setAll(row);
        }
    }

    /** The row's items top to bottom, without the spacers; buttons next to each other stay side by side. */
    private List<Node> stackItems() {
        List<Node> result = new ArrayList<>();
        HBox buttons = null;
        for (Node item : items) {
            if (item.getClass() == Region.class && item.getStyleClass().isEmpty()) continue;
            if (!(item instanceof ButtonBase)) {
                buttons = null;
                result.add(item);
                continue;
            }
            if (buttons == null) {
                buttons = new HBox(8);
                result.add(buttons);
            }
            buttons.getChildren().add(item);
        }
        return result;
    }
}
