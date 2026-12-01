package aralinks;

import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ScrollPane;
import javafx.scene.image.ImageView;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

/** The sidebar on wide windows; on narrow ones, a Menu button that drops it down above the page. */
final class MobileMenu {
    private final BorderPane shell;
    private final VBox nav;
    private final HBox header;
    private final ScrollPane drawer = new ScrollPane();
    private Boolean collapsed;

    MobileMenu(BorderPane shell, VBox nav) {
        this.shell = shell;
        this.nav = nav;
        Button menu = new Button("Menu");
        menu.setGraphic(SpartyIcons.outline("M3 6 H21 M3 12 H21 M3 18 H21"));
        menu.getStyleClass().add("menu-button");
        menu.setOnAction(event -> {
            if (drawer.getContent() == null) open(); else close();
        });
        ImageView logo = new ImageView(MobileMenu.class.getResource("/logo/aralinks-logo.png").toExternalForm());
        logo.setFitWidth(110);
        logo.setPreserveRatio(true);
        header = new HBox(12, menu, logo);
        header.setAlignment(Pos.CENTER_LEFT);
        header.getStyleClass().add("mobile-header");
        drawer.setFitToWidth(true);
        drawer.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        drawer.setMinHeight(0);
    }

    /** Call when the window's width changes. */
    void update() {
        boolean narrow = shell.getWidth() > 0 && shell.getWidth() < Responsive.COLLAPSED;
        if (collapsed != null && collapsed == narrow) return;
        collapsed = narrow;
        drawer.setContent(null);
        shell.setLeft(null);
        shell.setTop(narrow ? new VBox(header) : null);
        if (!narrow) shell.setLeft(nav);
    }

    private void open() {
        drawer.setContent(nav);
        VBox top = new VBox(header, drawer);
        shell.setTop(top);
        // As tall as its content, but always leaving the page some room.
        shell.applyCss();
        drawer.setPrefHeight(Math.min(nav.prefHeight(shell.getWidth()) + 4, Math.max(160, shell.getHeight() - 90)));
    }

    /** Closes the drop-down, if it's open. */
    void close() {
        if (drawer.getContent() == null) return;
        drawer.setContent(null);
        shell.setTop(new VBox(header));
    }
}
