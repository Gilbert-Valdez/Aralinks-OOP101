package aralinks;

import aralinks.users.*;
import javafx.animation.*;
import javafx.geometry.*;
import javafx.scene.*;
import javafx.scene.control.*;
import javafx.scene.image.*;
import javafx.scene.layout.*;
import javafx.stage.Stage;
import javafx.util.Duration;
import java.util.*;

final class AuthScreen {
    private final Stage stage;
    private final TutorDashboard dashboard;
    private final DemoStore store;
    private final BorderPane root = new BorderPane();
    private final StackPane formHost = new StackPane();
    private Scene scene;

    AuthScreen(Stage stage, TutorDashboard dashboard, DemoStore store) {
        this.stage = stage;
        this.dashboard = dashboard;
        this.store = store;
        dashboard.setStore(store);
    }

    Scene scene() {
        ImageView brand = image("/logo/aralinks-logo.png", 145);
        HBox header = new HBox(brand);
        header.setAlignment(Pos.CENTER_LEFT);
        header.getStyleClass().add("auth-header");
        Label demo = new Label("DEMO BUILD");
        demo.getStyleClass().add("demo-badge");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        Button newWindow = new Button("+ New login window");
        newWindow.getStyleClass().add("auth-new-window");
        newWindow.setOnAction(event -> openWindow(store, stage));
        header.getChildren().addAll(spacer, newWindow, demo);
        header.setSpacing(10);
        root.setTop(header);

        ImageView sparty = image("/mascot/sparty-waving.png", 185);
        TranslateTransition floatSparty = new TranslateTransition(Duration.seconds(1.4), sparty);
        floatSparty.setFromY(-7);
        floatSparty.setToY(7);
        floatSparty.setAutoReverse(true);
        floatSparty.setCycleCount(Animation.INDEFINITE);
        floatSparty.play();

        Label headline = new Label("Find a peer tutor. Share what you know.");
        headline.getStyleClass().add("auth-headline");
        headline.setWrapText(true);
        Label description = new Label("AraLinks connects students who need help with classmates who can teach it — one-on-one or in group classes.");
        description.setWrapText(true);
        description.getStyleClass().add("auth-description");
        VBox hero = new VBox(20, sparty, headline, description);
        hero.setAlignment(Pos.CENTER);
        hero.getStyleClass().add("auth-hero");
        HBox body = new HBox(64, hero, formHost);
        body.setAlignment(Pos.CENTER);
        body.getStyleClass().add("auth-body");
        HBox.setHgrow(hero, Priority.ALWAYS);
        HBox.setHgrow(formHost, Priority.ALWAYS);
        // Content is capped and centred, so a full-screen window doesn't spread it to the edges.
        body.setMaxWidth(1180);
        body.setMaxHeight(Region.USE_PREF_SIZE);
        StackPane center = new StackPane(body);
        ScrollPane scroller = new ScrollPane(center);
        scroller.setFitToWidth(true);
        scroller.setFitToHeight(true);
        scroller.getStyleClass().add("auth-scroll");
        root.setCenter(scroller);
        // Responsive: wide screens get a bigger hero; narrow windows drop the hero so the form fits.
        root.widthProperty().addListener((o, was, now) -> {
            double width = now.doubleValue();
            boolean wide = width >= 1280, narrow = width < 820;
            root.pseudoClassStateChanged(javafx.css.PseudoClass.getPseudoClass("wide"), wide);
            hero.setVisible(!narrow);
            hero.setManaged(!narrow);
            sparty.setFitWidth(wide ? 240 : 185);
            boolean phone = Responsive.isPhone(width);
            brand.setFitWidth(phone ? 110 : 145);
            demo.setVisible(!phone);
            demo.setManaged(!phone);
        });
        Responsive.trackPhone(root);
        root.getStyleClass().add("auth-root");
        scene = new Scene(root, 1000, 700);
        scene.getStylesheets().add(getClass().getResource("/auth-screen.css").toExternalForm());
        showLogin();
        return scene;
    }

    /** Card title shown where the LOG IN / REGISTER tabs used to be. */
    private static Label heading(String text) {
        Label heading = new Label(text);
        heading.getStyleClass().add("auth-card-title");
        return heading;
    }

    /** Bottom-of-card prompt that switches between logging in and registering. */
    private HBox switchLink(String prompt, String action, Runnable onClick) {
        Label question = new Label(prompt);
        Button link = new Button(action);
        link.getStyleClass().add("auth-link");
        link.setOnAction(event -> onClick.run());
        HBox row = new HBox(2, question, link);
        row.setAlignment(Pos.CENTER);
        row.getStyleClass().add("auth-switch");
        return row;
    }

    private void showLogin() {
        TextField sr = new TextField();
        sr.setPromptText("25-00374");
        PasswordField password = new PasswordField();
        password.setPromptText("Password");
        ComboBox<String> role = choice("Learner", "Tutor", "Administrator");
        Label error = new Label();
        error.getStyleClass().add("auth-error");
        error.setMinHeight(Region.USE_PREF_SIZE);
        Button submit = primary("LOG IN");
        submit.setDefaultButton(true);
        submit.setOnAction(event -> {
            User account = store.account(sr.getText().trim());
            if (account != null && !account.isActive()) {
                error.setText("This account has been deactivated. Contact the AraLinks admin.");
                return;
            }
            if (account == null || !account.login(password.getText()) || !account.getRole().equals(role.getValue())) {
                error.setText("Check your SR code, password, and role.");
                return;
            }
            if (account instanceof Tutor tutor) {
                dashboard.useTutor(tutor);
                dashboard.open();
            } else if (account instanceof Learner learner) {
                new LearnerDashboard(stage, scene, learner, store).open();
            } else if (account instanceof Administrator admin) {
                new AdminDashboard(stage, scene, store, admin).open();
            }
        });
        // Holds the accounts themselves (not list positions), and re-reads them each time it opens,
        // so accounts added by Register or removed by Reset demo are always current.
        ComboBox<User> demoAccounts = new ComboBox<>();
        demoAccounts.setConverter(new javafx.util.StringConverter<>() {
            @Override public String toString(User user) {
                return user == null ? "" : user.getName() + " · " + user.getRole() + " · " + user.getSrCode();
            }
            @Override public User fromString(String text) { return null; }
        });
        demoAccounts.getItems().setAll(store.users);
        demoAccounts.setOnShowing(event -> demoAccounts.getItems().setAll(store.users));
        demoAccounts.setPromptText("Choose a demo account");
        // The chosen account's SR code is already in the field above, so the name and role are enough here.
        demoAccounts.setButtonCell(new ListCell<>() {
            @Override protected void updateItem(User user, boolean empty) {
                super.updateItem(user, empty);
                setText(empty || user == null ? demoAccounts.getPromptText() : user.getName() + " · " + user.getRole());
            }
        });
        demoAccounts.setMaxWidth(Double.MAX_VALUE);
        demoAccounts.setOnAction(event -> {
            User user = demoAccounts.getValue();
            if (user == null) return;
            sr.setText(user.getSrCode());
            password.setText("demo123");
            role.setValue(user.getRole());
        });
        VBox card = card(heading("Log in"), field("SR code", sr), field("Password", password),
                field("Role", role), error, submit, field("Demo accounts", demoAccounts),
                switchLink("Don't have an account?", "Register", this::showRegister));
        formHost.getChildren().setAll(card);
    }

    private void showRegister() {
        TextField name = new TextField();
        name.setPromptText("Juan Dela Cruz");
        TextField sr = new TextField();
        sr.setPromptText("25-00000");
        TextField email = new TextField();
        email.setPromptText("you@g.batstate-u.edu.ph");
        PasswordField password = new PasswordField();
        password.setPromptText("At least 6 characters");
        TextField program = new TextField();
        program.setPromptText("BS Computer Science");
        ComboBox<String> role = choice("Learner", "Tutor");
        ComboBox<String> year = choice("1", "2", "3", "4", "5");
        role.setMinWidth(118); // beside a text field, so keep room for "Learner"
        Label error = new Label();
        error.getStyleClass().add("auth-error");
        error.setMinHeight(Region.USE_PREF_SIZE);
        Button submit = primary("CREATE ACCOUNT");
        submit.setOnAction(event -> {
            String code = sr.getText().trim();
            if (name.getText().isBlank() || code.isBlank() || !email.getText().contains("@")
                    || program.getText().isBlank() || password.getText().length() < 6) {
                error.setText("Complete every field and use a password of at least 6 characters.");
                return;
            }
            if (store.account(code) != null) {
                error.setText("This SR code is already registered.");
                return;
            }
            User account;
            if ("Tutor".equals(role.getValue())) {
                account = new Tutor(UUID.randomUUID().toString(), code, name.getText().trim(), email.getText().trim(),
                        password.getText(), "BatStateU", 150, "New tutor on AraLinks!");
            } else {
                account = new Learner(UUID.randomUUID().toString(), code, name.getText().trim(), email.getText().trim(),
                        password.getText(), "BatStateU", Integer.parseInt(year.getValue()), program.getText().trim());
            }
            if (account instanceof Tutor tutor) {
                tutor.setProgram(program.getText().trim());
                tutor.setYearLevel(Integer.parseInt(year.getValue()));
            }
            store.users.add(account);
            if (account instanceof Tutor tutor) {
                dashboard.useTutor(tutor);
                dashboard.open();
            } else {
                new LearnerDashboard(stage, scene, (Learner) account, store).open();
            }
        });
        VBox card = card(heading("Create an account"), field("Full name", name),
                new HBox(8, field("SR code", sr), field("I want to", role)),
                field("University email", email), field("Password", password),
                new HBox(8, field("Program", program), field("Year level", year)), error, submit,
                switchLink("Already have an account?", "Log in", this::showLogin));
        formHost.getChildren().setAll(card);
    }

    private static int windowCount = 1;

    /**
     * Opens another login window that shares the same in-memory store, so two accounts
     * (e.g. a learner and a tutor) can be signed in side by side.
     */
    static void openWindow(DemoStore store, Stage owner) {
        Stage window = new Stage();
        window.getIcons().addAll(owner.getIcons());
        window.setTitle("AraLinks · Window " + (++windowCount));
        TutorDashboard dashboard = new TutorDashboard(window);
        Scene login = new AuthScreen(window, dashboard, store).scene();
        dashboard.setWelcome(login);
        window.setScene(login);
        window.setWidth(owner.getWidth() > 0 && !owner.isMaximized() ? owner.getWidth() : 1000);
        window.setHeight(owner.getHeight() > 0 && !owner.isMaximized() ? owner.getHeight() : 700);
        window.setX(owner.getX() + 40);
        window.setY(owner.getY() + 40);
        window.show();
    }

    private static VBox card(Node... content) {
        VBox box = new VBox(12, content);
        box.getStyleClass().add("auth-card");
        box.setMaxWidth(400);
        // Keep the card its natural height; otherwise it stretches to fill a maximized window.
        box.setMaxHeight(Region.USE_PREF_SIZE);
        return box;
    }
    private static VBox field(String text, Control input) {
        input.setMaxWidth(Double.MAX_VALUE);
        VBox field = new VBox(5, new Label(text), input);
        HBox.setHgrow(field, Priority.ALWAYS);
        return field;
    }
    private static ComboBox<String> choice(String... values) {
        ComboBox<String> combo = new ComboBox<>();
        combo.getItems().addAll(values);
        combo.setValue(values[0]);
        return combo;
    }
    private static Button primary(String text) {
        Button button = new Button(text);
        button.getStyleClass().add("auth-primary");
        button.setMaxWidth(Double.MAX_VALUE);
        return button;
    }
    private static ImageView image(String path, int width) {
        ImageView view = new ImageView(AuthScreen.class.getResource(path).toExternalForm());
        view.setFitWidth(width);
        view.setPreserveRatio(true);
        return view;
    }
}
