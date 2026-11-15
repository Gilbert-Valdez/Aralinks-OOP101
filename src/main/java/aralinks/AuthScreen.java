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
    private final StudyWorkspace workspace;
    private final TutorDashboard dashboard;
    private final DemoStore store;
    private final Map<String, User> accounts = new HashMap<>();
    private final Map<String, String> programs = new HashMap<>();
    private final Map<String, String> years = new HashMap<>();
    private final BorderPane root = new BorderPane();
    private final StackPane formHost = new StackPane();
    private Scene scene;

    AuthScreen(Stage stage, StudyWorkspace workspace, TutorDashboard dashboard, DemoStore store) {
        this.stage = stage;
        this.workspace = workspace;
        this.dashboard = dashboard;
        this.store = store;
        store.users.forEach(user -> accounts.put(user.getSrCode(), user));
        programs.put("23-01234", "BS Computer Science");
        programs.put("22-04567", "BS Electrical Engineering");
        programs.put("23-07890", "BS Architecture");
        years.put("23-01234", "3");
        years.put("22-04567", "4");
        years.put("23-07890", "3");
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
        header.getChildren().addAll(spacer, demo);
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
        HBox body = new HBox(50, hero, formHost);
        body.setAlignment(Pos.CENTER);
        body.getStyleClass().add("auth-body");
        HBox.setHgrow(hero, Priority.ALWAYS);
        HBox.setHgrow(formHost, Priority.ALWAYS);
        root.setCenter(body);
        root.getStyleClass().add("auth-root");
        scene = new Scene(root, 1000, 700);
        scene.getStylesheets().add(getClass().getResource("/auth-screen.css").toExternalForm());
        showLogin();
        return scene;
    }

    private HBox tabs(boolean registering) {
        Button login = new Button("LOG IN");
        Button register = new Button("REGISTER");
        login.getStyleClass().add(registering ? "auth-tab" : "auth-tab-active");
        register.getStyleClass().add(registering ? "auth-tab-active" : "auth-tab");
        login.setOnAction(event -> showLogin());
        register.setOnAction(event -> showRegister());
        login.setMaxWidth(Double.MAX_VALUE);
        register.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(login, Priority.ALWAYS);
        HBox.setHgrow(register, Priority.ALWAYS);
        return new HBox(8, login, register);
    }

    private void showLogin() {
        TextField sr = new TextField();
        sr.setPromptText("25-00374");
        PasswordField password = new PasswordField();
        password.setPromptText("Password");
        ComboBox<String> role = choice("Learner", "Tutor", "Administrator");
        Label error = new Label();
        error.getStyleClass().add("auth-error");
        Button submit = primary("LOG IN");
        submit.setDefaultButton(true);
        submit.setOnAction(event -> {
            User account = store.account(sr.getText().trim());
            if (account == null || !account.login(password.getText()) || !account.getRole().equals(role.getValue())) {
                error.setText("Check your SR code, password, and role.");
                return;
            }
            if (account instanceof Tutor tutor) {
                dashboard.useTutor(tutor, programs.getOrDefault(sr.getText().trim(), "BS Computer Science"),
                        years.getOrDefault(sr.getText().trim(), "2"));
                dashboard.open();
            } else if (account instanceof Learner learner) {
                new LearnerDashboard(stage, scene, workspace, learner, store).open();
            } else if (account instanceof Administrator admin) {
                new AdminDashboard(stage, scene, store, admin).open();
            }
        });
        ComboBox<String> demoAccounts = new ComboBox<>();
        store.users.forEach(user -> demoAccounts.getItems().add(
                user.getName() + " · " + user.getRole() + " · " + user.getSrCode()));
        demoAccounts.setPromptText("Choose a demo account");
        demoAccounts.setMaxWidth(Double.MAX_VALUE);
        demoAccounts.setOnAction(event -> {
            int selected = demoAccounts.getSelectionModel().getSelectedIndex();
            if (selected < 0) return;
            User user = store.users.get(selected);
            sr.setText(user.getSrCode());
            password.setText("demo123");
            role.setValue(user.getRole());
        });
        VBox card = card(tabs(false), field("SR code", sr), field("Password", password),
                field("Role", role), error, submit, field("Demo accounts", demoAccounts));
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
        Label error = new Label();
        error.getStyleClass().add("auth-error");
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
            accounts.put(code, account);
            store.users.add(account);
            programs.put(code, program.getText().trim());
            years.put(code, year.getValue());
            if (account instanceof Tutor tutor) {
                dashboard.useTutor(tutor, program.getText().trim(), year.getValue());
                dashboard.open();
            } else {
                new LearnerDashboard(stage, scene, workspace, (Learner) account, store).open();
            }
        });
        VBox card = card(tabs(true), field("Full name", name),
                new HBox(8, field("SR code", sr), field("I want to", role)),
                field("University email", email), field("Password", password),
                new HBox(8, field("Program", program), field("Year level", year)), error, submit);
        formHost.getChildren().setAll(card);
    }

    private static VBox card(Node... content) {
        VBox box = new VBox(12, content);
        box.getStyleClass().add("auth-card");
        box.setMaxWidth(390);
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
