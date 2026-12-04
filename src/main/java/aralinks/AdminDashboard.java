package aralinks;

import aralinks.users.*;
import aralinks.model.enums.ClassStatus;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.image.ImageView;
import javafx.scene.layout.*;
import javafx.stage.Stage;

final class AdminDashboard {
    private final Stage stage;
    private final Scene welcome;
    private final DemoStore store;
    private final Administrator admin;
    private final BorderPane shell = new BorderPane();
    private Scene scene;

    AdminDashboard(Stage stage, Scene welcome, DemoStore store, Administrator admin) {
        this.stage = stage;
        this.welcome = welcome;
        this.store = store;
        this.admin = admin;
    }

    void open() {
        VBox nav = new VBox(8);
        nav.getStyleClass().add("admin-sidebar");
        ImageView logo = new ImageView(getClass().getResource("/logo/aralinks-logo.png").toExternalForm());
        logo.setFitWidth(150);
        logo.setPreserveRatio(true);
        java.util.List<Button> pages = java.util.List.of(
                navButton("Users", "users", this::showUsers),
                navButton("Listings", "listings", this::showListings),
                navButton("Records", "records", this::showRecords));
        for (Button page : pages) {
            var show = page.getOnAction();
            page.setOnAction(event -> {
                pages.forEach(other -> other.getStyleClass().remove("active"));
                page.getStyleClass().add("active");
                show.handle(event);
            });
        }
        pages.get(0).getStyleClass().add("active");
        nav.getChildren().add(logo);
        nav.getChildren().addAll(pages);
        Region spacer = new Region();
        VBox.setVgrow(spacer, Priority.ALWAYS);
        Button reset = navButton("Reset demo", "reset", () -> {
            if (Dialogs.confirm("Reset all accounts, classes and saved data back to the demo? This can't be undone.")) {
                store.reset();
                stage.setScene(welcome);
            }
        });
        Button logout = navButton("Log out", "logout", () -> stage.setScene(welcome));
        reset.getStyleClass().addAll("footer-action", "reset-action");
        logout.getStyleClass().addAll("footer-action", "logout-action");
        Label initials = new Label("AO");
        initials.getStyleClass().add("account-avatar");
        VBox account = new VBox(2, new Label(admin.getName()), new Label("ADMINISTRATOR"));
        account.getStyleClass().add("account-details");
        HBox identity = new HBox(12, initials, account);
        identity.setAlignment(Pos.CENTER_LEFT);
        identity.getStyleClass().add("account-row");
        nav.getChildren().addAll(spacer, reset, logout, new Separator(), identity);
        MobileMenu menu = new MobileMenu(shell, nav);
        pages.forEach(page -> page.addEventHandler(javafx.event.ActionEvent.ACTION, event -> menu.close()));
        shell.widthProperty().addListener((observable, oldWidth, width) -> menu.update());
        menu.update();
        Responsive.trackPhone(shell);
        scene = new Scene(shell, 1200, 760);
        scene.getStylesheets().add(getClass().getResource("/admin-dashboard.css").toExternalForm());
        stage.setScene(scene);
        Responsive.maximize(stage);
        showUsers();
    }

    private Button button(String title, Runnable action) {
        Button button = new Button(title);
        button.setMaxWidth(Double.MAX_VALUE);
        button.setOnAction(event -> action.run());
        return button;
    }

    private Button navButton(String title, String iconName, Runnable action) {
        Button button = button(title, action);
        StackPane slot = new StackPane(SpartyIcons.load(iconName));
        slot.setMinSize(28, 28);
        slot.setPrefSize(28, 28);
        button.setGraphic(slot);
        button.setGraphicTextGap(12);
        button.getStyleClass().add("nav-item");
        return button;
    }

    private VBox page(String title, String subtitle) {
        Label heading = new Label(title);
        heading.getStyleClass().add("admin-heading");
        VBox content = new VBox(16, heading, new Label(subtitle));
        content.getStyleClass().add("admin-content");
        ScrollPane scroll = new ScrollPane(content);
        scroll.setFitToWidth(true);
        shell.setCenter(scroll);
        return content;
    }

    private void showUsers() {
        VBox content = page("Users", "Manage demo accounts and access.");
        VBox table = new VBox(0);
        table.getStyleClass().add("admin-table");
        for (User user : store.users) {
            Label name = new Label(user.getName());
            name.setMinWidth(200);
            Label code = new Label(user.getSrCode());
            code.setMinWidth(110);
            Label role = new Label(user.getRole());
            role.setMinWidth(105);
            Label status = new Label(user.isActive() ? "ACTIVE" : "INACTIVE");
            status.getStyleClass().add(user.isActive() ? "status-active" : "status-inactive");
            Region spacer = new Region();
            HBox.setHgrow(spacer, Priority.ALWAYS);
            HBox row = new HBox(12, name, code, role, status, spacer);
            row.setAlignment(Pos.CENTER_LEFT);
            row.getStyleClass().add("admin-row");
            Button toggle = null;
            if (user != admin) {
                toggle = button(user.isActive() ? "Deactivate" : "Activate", () -> {
                    boolean deactivating = user.isActive();
                    String effect = user instanceof Tutor
                            ? " They won't be able to log in, their classes will be hidden from Browse, and enrolled students will be locked out of their classes and sessions."
                            : " They won't be able to log in.";
                    if (deactivating && !Dialogs.confirm("Deactivate " + user.getName() + "?" + effect)) return;
                    admin.manageUser(user, !deactivating);
                    showUsers();
                    Notice.success(shell, user.getName() + (deactivating ? " is deactivated." : " can log in again."));
                });
                toggle.setMinWidth(Region.USE_PREF_SIZE);
                row.getChildren().add(toggle);
            }
            table.getChildren().add(tableRow(row, name, toggle, code, role, status));
        }
        content.getChildren().add(table);
    }

    /** A table row; when the window is too narrow for it, the name, then its details, then the button. */
    private Node tableRow(HBox row, Label name, Button button, Label... details) {
        return new StackingRow(row, shell.widthProperty(), 1060, () -> {
            FlowPane facts = new FlowPane(12, 4, details);
            facts.setMinWidth(0);
            return button == null ? java.util.List.of(name, facts) : java.util.List.of(name, facts, new HBox(button));
        });
    }

    private void showListings() {
        VBox content = page("Listings", "Review classes and remove inappropriate listings.");
        VBox table = new VBox(0);
        table.getStyleClass().add("admin-table");
        for (DemoStore.Listing listing : store.listings) {
            Label title = new Label(listing.title());
            title.setMinWidth(245);
            title.setWrapText(true);
            Label tutor = new Label(listing.tutor().getName());
            tutor.setMinWidth(150);
            Label seats = new Label(listing.model().getParticipants().size()
                    + "/" + listing.model().getMaxCapacity());
            seats.setMinWidth(55);
            Label status = new Label(listing.model().getStatus().name());
            status.setMinWidth(100);
            Region spacer = new Region();
            HBox.setHgrow(spacer, Priority.ALWAYS);
            HBox row = new HBox(12, title, tutor, seats, status, spacer);
            row.setAlignment(Pos.CENTER_LEFT);
            row.getStyleClass().add("admin-row");
            Button remove = null;
            if (listing.model().getStatus() != ClassStatus.CANCELLED) {
                remove = button("Remove", () -> {
                    if (Dialogs.confirm("Remove " + listing.title() + " from Browse classes?")) {
                        admin.removeListing(listing.model());
                        showListings();
                    }
                });
                remove.setMinWidth(Region.USE_PREF_SIZE);
                row.getChildren().add(remove);
            }
            table.getChildren().add(tableRow(row, title, remove, tutor, seats, status));
        }
        content.getChildren().add(table);
    }

    private void showRecords() {
        VBox content = page("Records", "Current numbers for this app session.");
        int tutors = (int) store.users.stream().filter(user -> user instanceof Tutor).count();
        int learners = (int) store.users.stream().filter(user -> user instanceof Learner).count();
        long open = store.listings.stream().filter(listing ->
                listing.model().getStatus() == ClassStatus.OPEN).count();
        long complete = store.listings.stream()
                .mapToLong(listing -> listing.model().getPastRuns().size()).sum();
        FlowPane metrics = new FlowPane(14, 14);
        metrics.getChildren().addAll(metric("Users", store.users.size()),
                metric("Tutors", tutors), metric("Learners", learners),
                metric("Open classes", open), metric("Groups finished", complete),
                metric("Pending requests", store.joinRequests.stream().filter(request ->
                        request.status == DemoStore.JoinStatus.PENDING).count()
                        + store.privateRequests.stream().filter(aralinks.model.Request::isPending).count()),
                metric("Reviews", store.reviews.size()));
        content.getChildren().add(Responsive.grid(metrics, 2));
    }

    private VBox metric(String label, long value) {
        Label number = new Label(Long.toString(value));
        number.getStyleClass().add("metric-number");
        VBox metric = new VBox(8, number, new Label(label));
        metric.getStyleClass().add("metric-card");
        return metric;
    }
}

