package aralinks;

import aralinks.model.Course;
import aralinks.users.Learner;
import aralinks.users.Tutor;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.image.ImageView;
import javafx.scene.layout.*;
import javafx.stage.Stage;
import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.*;

final class LearnerDashboard {
    private final Stage stage;
    private final Scene welcome;
    private final StudyWorkspace classes;
    private final Learner learner;
    private final DemoStore store;
    private final List<Tutor> tutors = new ArrayList<>();
    private final List<Course> courses = new ArrayList<>();
    private final BorderPane shell = new BorderPane();
    private final FlowPane results = new FlowPane(16, 16);
    private final TextField query = new TextField();
    private final ComboBox<String> subject = new ComboBox<>();
    private final Slider rate = new Slider(100, 500, 500);
    private final Label rateLabel = new Label();
    private Scene scene;
    private VBox sidebar;

    LearnerDashboard(Stage stage, Scene welcome, StudyWorkspace classes, Learner learner, DemoStore store) {
        this.stage = stage;
        this.welcome = welcome;
        this.classes = classes;
        this.learner = learner;
        this.store = store;
        addTutor("Ben Reyes", "BS Computer Science · Year 3", 200,
                "Java programming", "I make Java click with live coding and short exercises.",
                DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY);
        addTutor("Gia Santos", "BS Electrical Engineering · Year 4", 180,
                "Calculus I", "Calculus is easier when we work through examples together.",
                DayOfWeek.TUESDAY, DayOfWeek.THURSDAY, DayOfWeek.FRIDAY);
        addTutor("Marco Dizon", "BS Architecture · Year 3", 150,
                "Architectural drafting", "Bring your drawings and we will work through the details.",
                DayOfWeek.WEDNESDAY, DayOfWeek.SATURDAY);
    }

    private void addTutor(String name, String program, double price, String subjectName, String bio, DayOfWeek... days) {
        Tutor tutor = new Tutor(UUID.randomUUID().toString(), String.valueOf(tutors.size() + 1),
                name, name.toLowerCase().replace(' ', '.') + "@example.com", "demo",
                program, price, bio);
        Course course = new Course(subjectName, subjectName, "Academic", "Private");
        tutor.addCourse(course);
        for (DayOfWeek day : days) {
            try { tutor.addAvailability(day, LocalTime.of(9, 0), LocalTime.of(17, 0)); }
            catch (Exception error) { throw new IllegalStateException(error); }
        }
        tutors.add(tutor);
        courses.add(course);
    }

    void open() {
        VBox navigation = new VBox(8);
        navigation.getStyleClass().add("learner-sidebar");
        sidebar = navigation;
        ImageView logo = new ImageView(getClass().getResource("/logo/aralinks-logo.png").toExternalForm());
        logo.setFitWidth(150);
        logo.setPreserveRatio(true);
        navigation.getChildren().add(logo);
        Button browse = navButton("Browse", "browse", this::showClasses);
        browse.getStyleClass().add("active");
        navigation.getChildren().addAll(browse,
                navButton("My classes", "classes", this::showMyClasses),
                navButton("Sessions", "sessions", this::showSessions),
                navButton("Profile", "profile", this::showProfile));
        Region spacer = new Region();
        VBox.setVgrow(spacer, Priority.ALWAYS);
        Button reset = navButton("Reset demo", "reset", () -> {
            Alert confirmation = new Alert(Alert.AlertType.CONFIRMATION, "Reset all demo accounts and classes?");
            if (confirmation.showAndWait().orElse(ButtonType.CANCEL) == ButtonType.OK) {
                store.reset();
                stage.setScene(welcome);
            }
        });
        Button logout = navButton("Log out", "logout", () -> stage.setScene(welcome));
        reset.getStyleClass().add("footer-action");
        logout.getStyleClass().add("footer-action");
        String[] names = learner.getName().split("\\s+");
        Label initials = new Label(("" + names[0].charAt(0) + names[names.length - 1].charAt(0)).toUpperCase());
        initials.getStyleClass().add("account-avatar");
        VBox account = new VBox(2, new Label(learner.getName()), new Label("LEARNER"));
        account.getStyleClass().add("account-details");
        HBox identity = new HBox(12, initials, account);
        identity.setAlignment(Pos.CENTER_LEFT);
        identity.getStyleClass().add("account-row");
        navigation.getChildren().addAll(spacer, reset, logout, new Separator(), identity);
        shell.setLeft(navigation);
        Button menu = navButton("Menu", () ->
                shell.setLeft(shell.getLeft() == null ? navigation : null));
        HBox mobileHeader = new HBox(12, menu);
        mobileHeader.setPadding(new Insets(10, 16, 10, 16));
        shell.widthProperty().addListener((observable, oldWidth, width) -> {
            if (width.doubleValue() < 850) {
                shell.setTop(mobileHeader);
                shell.setLeft(null);
                shell.setRight(null);
            } else {
                shell.setTop(null);
                shell.setLeft(navigation);
                showAside();
            }
        });
        scene = new Scene(shell, 1200, 760);
        scene.getStylesheets().add(getClass().getResource("/learner-dashboard.css").toExternalForm());
        stage.setScene(scene);
        stage.setMaximized(true);
        showClasses();
    }

    private Button navButton(String title, Runnable action) {
        Button button = new Button(title);
        button.setMaxWidth(Double.MAX_VALUE);
        button.setOnAction(event -> action.run());
        return button;
    }

    private Button navButton(String title, String iconName, Runnable action) {
        Button button = navButton(title, action);
        StackPane slot = new StackPane(SpartyIcons.load(iconName));
        slot.setMinSize(28, 28);
        slot.setPrefSize(28, 28);
        button.setGraphic(slot);
        button.setGraphicTextGap(12);
        return button;
    }

    private void showTutors() {
        showAside();
        Label title = new Label("Find a tutor");
        title.getStyleClass().add("learner-title");
        Label subtitle = new Label("Search tutors by course, availability, and rate.");
        Button classesTab = new Button("Classes");
        classesTab.setOnAction(event -> showClasses());
        Button tutorsTab = new Button("Tutors");
        tutorsTab.getStyleClass().add("active");
        HBox tabs = new HBox(8, classesTab, tutorsTab);
        tabs.setAlignment(Pos.CENTER_RIGHT);
        query.setPromptText("Search tutors by name");
        query.textProperty().addListener((observable, oldValue, value) -> refresh());
        subject.getItems().setAll("All courses", "Java programming", "Calculus I", "Architectural drafting");
        if (subject.getValue() == null) subject.setValue("All courses");
        subject.setOnAction(event -> refresh());
        rate.setShowTickLabels(false);
        rate.valueProperty().addListener((observable, oldValue, value) -> {
            rateLabel.setText("Up to PHP " + value.intValue() + "/hr");
            refresh();
        });
        rateLabel.setText("Up to PHP " + (int) rate.getValue() + "/hr");
        VBox priceFilter = new VBox(4, rateLabel, rate);
        FlowPane filters = new FlowPane(12, 12, query, subject, priceFilter);
        filters.setAlignment(Pos.CENTER_LEFT);
        query.setPrefWidth(280);
        VBox main = new VBox(18, title, subtitle, tabs, filters, results);
        main.getStyleClass().add("learner-content");
        ScrollPane scroll = new ScrollPane(main);
        scroll.setFitToWidth(true);
        shell.setCenter(scroll);
        refresh();
    }

    private void refresh() {
        results.getChildren().clear();
        for (var account : store.users) {
            if (!(account instanceof Tutor tutor) || !tutor.isActive() || tutor.getCourses().isEmpty()) continue;
            Course course = tutor.getCourses().get(0);
            String nameQuery = query.getText() == null ? "" : query.getText().trim().toLowerCase();
            if (!tutor.getName().toLowerCase().contains(nameQuery)
                    || tutor.getHourlyRate() > rate.getValue()
                    || (!"All courses".equals(subject.getValue()) && !course.getName().equals(subject.getValue()))) continue;
            results.getChildren().add(tutorCard(tutor, course));
        }
        if (results.getChildren().isEmpty()) results.getChildren().add(new Label("No tutors match these filters."));
    }

    private Node tutorCard(Tutor tutor, Course course) {
        String[] words = tutor.getName().split(" ");
        Label avatar = new Label(("" + words[0].charAt(0) + words[1].charAt(0)).toUpperCase());
        avatar.getStyleClass().add("tutor-avatar");
        Label name = new Label(tutor.getName());
        name.getStyleClass().add("tutor-name");
        Label program = new Label(tutor.getUniversity());
        program.setWrapText(true);
        Label bio = new Label(tutor.getBio());
        bio.setWrapText(true);
        Label subjectChip = new Label(course.getName());
        subjectChip.getStyleClass().add("subject-chip");
        Label schedule = new Label(tutor.getAvailableSchedules().stream()
                .map(slot -> slot.day().name().substring(0, 3)).reduce((a, b) -> a + " · " + b).orElse(""));
        Label price = new Label("PHP " + (int) tutor.getHourlyRate() + "/hr");
        price.getStyleClass().add("tutor-price");
        Button request = new Button("Request session");
        request.getStyleClass().add("request-button");
        request.setOnAction(event -> {
            try {
                DayOfWeek day = tutor.getAvailableSchedules().get(0).day();
                var pending = learner.submitRequest(UUID.randomUUID().toString(), tutor, course, day,
                        LocalTime.of(10, 0), LocalTime.of(11, 0), "I would like a tutoring session.");
                store.privateRequests.add(pending);
                Notice.success(request, "Request sent to " + tutor.getName() + ".");
            } catch (Exception error) {
                Notice.error(request, error);
            }
        });
        VBox card = new VBox(12, new HBox(10, avatar, new VBox(3, name, program)),
                bio, subjectChip, schedule, price, request);
        card.getStyleClass().add("tutor-card");
        return card;
    }

    private void showClasses() {
        showAside();
        Label title = new Label("Browse classes");
        title.getStyleClass().add("learner-title");
        Label subtitle = new Label("Join a group class with other learners.");
        Button classesTab = new Button("Classes");
        classesTab.getStyleClass().add("active");
        Button tutorsTab = new Button("Tutors");
        tutorsTab.setOnAction(event -> showTutors());
        HBox tabs = new HBox(8, classesTab, tutorsTab);
        tabs.setAlignment(Pos.CENTER_RIGHT);
        TextField search = new TextField();
        search.setPromptText("Search classes, subjects, tutors");
        ComboBox<String> subjectFilter = new ComboBox<>();
        subjectFilter.getItems().add("Subject: All");
        store.listings.stream().map(item -> item.course().getName()).distinct()
                .forEach(subjectFilter.getItems()::add);
        subjectFilter.setValue("Subject: All");
        ComboBox<String> dayFilter = new ComboBox<>();
        dayFilter.getItems().addAll("Day: Any", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun");
        dayFilter.setValue("Day: Any");
        FlowPane cards = new FlowPane(16, 16);
        Runnable update = () -> {
            cards.getChildren().clear();
            String term = search.getText().trim().toLowerCase();
            for (DemoStore.Listing listing : store.listings) {
                if (!listing.tutor().isActive()
                        || listing.model().getStatus() == aralinks.model.enums.ClassStatus.CANCELLED
                        || (!term.isEmpty() && !(listing.title() + " " + listing.course().getName() + " "
                        + listing.tutor().getName()).toLowerCase().contains(term))
                        || (!"Subject: All".equals(subjectFilter.getValue())
                        && !listing.course().getName().equals(subjectFilter.getValue()))
                        || (!"Day: Any".equals(dayFilter.getValue())
                        && !listing.schedule().contains(dayFilter.getValue()))) continue;
                cards.getChildren().add(classCard(listing));
            }
            if (cards.getChildren().isEmpty()) cards.getChildren().add(new Label("No classes match these filters."));
        };
        search.textProperty().addListener((observable, oldValue, newValue) -> update.run());
        subjectFilter.setOnAction(event -> update.run());
        dayFilter.setOnAction(event -> update.run());
        Button searchButton = new Button("Search");
        searchButton.getStyleClass().add("search-button");
        searchButton.setOnAction(event -> update.run());
        FlowPane filters = new FlowPane(10, 10, search, subjectFilter, dayFilter, searchButton);
        search.setPrefWidth(260);
        VBox heading = new VBox(3, title, subtitle);
        Region headingSpacer = new Region();
        HBox.setHgrow(headingSpacer, Priority.ALWAYS);
        HBox header = new HBox(12, heading, headingSpacer, tabs);
        header.setAlignment(Pos.CENTER_LEFT);
        VBox content = new VBox(18, header, filters, cards);
        content.getStyleClass().add("learner-content");
        ScrollPane scroll = new ScrollPane(content);
        scroll.setFitToWidth(true);
        shell.setCenter(scroll);
        update.run();
    }

    private Node classCard(DemoStore.Listing listing) {
        Label title = new Label(listing.title());
        title.setWrapText(true);
        title.getStyleClass().add("listing-title");
        StackPane icon = new StackPane(SpartyIcons.load("classes"));
        icon.getStyleClass().add("banner-icon");
        Label course = new Label(listing.course().getName() + " · Course");
        Label tutorName = new Label(listing.tutor().getName());
        VBox banner = new VBox(3, icon, title, course, tutorName);
        banner.getStyleClass().addAll("listing-banner", "banner-" + listing.accent());
        String[] nameParts = listing.tutor().getName().split("\\s+");
        Label avatar = new Label(("" + nameParts[0].charAt(0)
                + nameParts[nameParts.length - 1].charAt(0)).toUpperCase());
        avatar.getStyleClass().addAll("listing-avatar", "avatar-" + listing.accent());
        StackPane bannerWrap = new StackPane(banner, avatar);
        StackPane.setAlignment(avatar, Pos.BOTTOM_RIGHT);
        StackPane.setMargin(avatar, new Insets(0, 14, -18, 0));
        Label schedule = new Label(listing.schedule());
        schedule.setGraphic(SpartyIcons.load("calendar"));
        schedule.setGraphicTextGap(6);
        schedule.setWrapText(true);
        Label fee = new Label("₱" + (int) listing.model().getRate()
                + " per tutee · " + listing.platform());
        fee.setGraphic(SpartyIcons.load("fee"));
        fee.setGraphicTextGap(6);
        fee.setWrapText(true);
        int taken = listing.model().getParticipants().size();
        int capacity = listing.model().getMaxCapacity();
        Label seats = new Label(taken + "/" + capacity + " slots");
        ProgressBar progress = new ProgressBar((double) taken / capacity);
        if (listing.model().isFull()) progress.getStyleClass().add("full-bar");
        progress.setMaxWidth(Double.MAX_VALUE);
        Button open = new Button(listing.model().getParticipants().contains(learner)
                ? "Joined" : listing.model().isFull() ? "Full" : "Join");
        open.setDisable(listing.model().isFull() && !listing.model().getParticipants().contains(learner));
        open.setOnAction(event -> showClassDetails(listing));
        Region fill = new Region();
        VBox.setVgrow(fill, Priority.ALWAYS);
        HBox occupancy = new HBox(8, progress, seats);
        HBox.setHgrow(progress, Priority.ALWAYS);
        Label rating = new Label(listing.tutor().getAverageRating() == 0
                ? "New" : String.format("%.1f", listing.tutor().getAverageRating()));
        rating.setGraphic(SpartyIcons.load("star"));
        rating.getStyleClass().add("rating-label");
        Region bottomSpacer = new Region();
        HBox.setHgrow(bottomSpacer, Priority.ALWAYS);
        HBox bottom = new HBox(8, rating, bottomSpacer, open);
        bottom.setAlignment(Pos.CENTER_LEFT);
        VBox body = new VBox(10, schedule, fee, fill, occupancy, bottom);
        body.getStyleClass().add("listing-body");
        VBox card = new VBox(0, bannerWrap, body);
        card.getStyleClass().add("listing-card");
        return card;
    }

    private void showClassDetails(DemoStore.Listing listing) {
        Button back = new Button("Back to classes");
        back.setOnAction(event -> showClasses());
        VBox overview = new VBox(14, new Label(listing.title()),
                new Label(listing.course().getName() + " · " + listing.tutor().getName()),
                new Label(listing.schedule()),
                new Label("PHP " + (int) listing.model().getRate() + " per learner"),
                new Label(listing.platform()),
                new Label(listing.model().getParticipants().size() + "/"
                        + listing.model().getMaxCapacity() + " seats filled"));
        overview.getStyleClass().add("detail-card");
        TextArea message = new TextArea();
        message.setPromptText("What topics do you need help with?");
        message.setPrefRowCount(3);
        DemoStore.JoinRequest existing = store.joinRequests.stream()
                .filter(request -> request.learner == learner && request.listing == listing)
                .filter(request -> request.status == DemoStore.JoinStatus.PENDING)
                .findFirst().orElse(null);
        Button join = new Button(existing == null ? "Request to join" : "Cancel request");
        join.getStyleClass().add("request-button");
        join.setOnAction(event -> {
            try {
                if (existing == null) store.requestJoin(learner, listing, message.getText());
                else existing.status = DemoStore.JoinStatus.CANCELLED;
                showClassDetails(listing);
            } catch (RuntimeException error) {
                Notice.error(join, error);
            }
        });
        Button privateRequest = new Button("Request private session");
        privateRequest.setOnAction(event -> {
            try {
                DayOfWeek day = listing.tutor().getAvailableSchedules().get(0).day();
                var request = learner.submitRequest(UUID.randomUUID().toString(), listing.tutor(),
                        listing.course(), day, LocalTime.of(10, 0), LocalTime.of(11, 0), message.getText());
                store.privateRequests.add(request);
                Notice.success(privateRequest, "Private session request sent.");
            } catch (Exception error) {
                Notice.error(privateRequest, error);
            }
        });
        VBox actionCard = new VBox(12, new Label("Join this class"), message, join,
                new Separator(), privateRequest);
        actionCard.getStyleClass().add("detail-card");
        FlowPane body = new FlowPane(18, 18, overview, actionCard);
        VBox content = new VBox(20, back, body);
        content.getStyleClass().add("learner-content");
        ScrollPane scroll = new ScrollPane(content);
        scroll.setFitToWidth(true);
        shell.setCenter(scroll);
    }

    private void showMyClasses() {
        showAside();
        VBox content = new VBox(16, new Label("My classes"));
        content.getStyleClass().add("learner-content");
        for (DemoStore.Listing listing : store.listings) {
            if (listing.model().getParticipants().contains(learner)) {
                content.getChildren().add(classCard(listing));
            }
        }
        for (DemoStore.JoinRequest request : store.joinRequests) {
            if (request.learner == learner && request.status == DemoStore.JoinStatus.PENDING) {
                content.getChildren().add(new Label("Waiting for " + request.listing.tutor().getName()
                        + " to review " + request.listing.title()));
            }
        }
        if (content.getChildren().size() == 1) {
            content.getChildren().add(new Label("Classes you join will appear here."));
        }
        ScrollPane scroll = new ScrollPane(content);
        scroll.setFitToWidth(true);
        shell.setCenter(scroll);
    }

    private void showSessions() {
        showAside();
        VBox content = new VBox(16, new Label("Sessions"));
        content.getStyleClass().add("learner-content");
        for (var session : learner.getSessionHistory()) {
            VBox row = new VBox(10, new Label(session.getDetails()));
            if (session.getStatus() == aralinks.model.enums.SessionStatus.COMPLETED
                    && store.reviews.stream().noneMatch(review ->
                    review.getSession() == session && review.getAuthor() == learner)) {
                ComboBox<Integer> stars = new ComboBox<>();
                stars.getItems().addAll(1, 2, 3, 4, 5);
                stars.setValue(5);
                TextField comment = new TextField();
                comment.setPromptText("How was the session?");
                Button submit = new Button("Submit review");
                submit.setOnAction(event -> {
                    try {
                        store.reviews.add(learner.rateSession(UUID.randomUUID().toString(),
                                session, stars.getValue(), comment.getText()));
                        showSessions();
                    } catch (Exception error) {
                        Notice.error(submit, error);
                    }
                });
                row.getChildren().addAll(stars, comment, submit);
            }
            row.getStyleClass().add("detail-card");
            content.getChildren().add(row);
        }
        if (content.getChildren().size() == 1)
            content.getChildren().add(new Label("Your sessions will appear here after a tutor accepts a request."));
        shell.setCenter(content);
    }

    private void showProfile() {
        showAside();
        VBox content = new VBox(16, new Label("Profile"), new Label(learner.getName()),
                new Label(learner.getEmail()), new Label(learner.getProgram()));
        content.getStyleClass().add("learner-content");
        shell.setCenter(content);
    }

    private void showAside() {
        if (shell.getWidth() > 0 && shell.getWidth() < 850) return;
        long joined = store.listings.stream().filter(listing ->
                listing.model().getParticipants().contains(learner)).count();
        long requests = store.joinRequests.stream().filter(request ->
                request.learner == learner && request.status == DemoStore.JoinStatus.PENDING).count();
        int xp = (int) (joined * 10 + requests * 5);
        ProgressBar progress = new ProgressBar(Math.min(xp, 50) / 50.0);
        progress.setMaxWidth(Double.MAX_VALUE);
        Label goalTitle = new Label("Daily goal");
        goalTitle.getStyleClass().add("aside-title");
        Label goalValue = new Label(Math.min(xp, 50) + "/50 XP");
        Region goalGap = new Region();
        HBox.setHgrow(goalGap, Priority.ALWAYS);
        HBox goalHeader = new HBox(goalTitle, goalGap, goalValue);
        ProgressBar levelProgress = new ProgressBar(Math.min(xp, 100) / 100.0);
        levelProgress.setMaxWidth(Double.MAX_VALUE);
        levelProgress.getStyleClass().add("level-bar");
        Label level = new Label("Level 1                         " + Math.min(xp, 100) + "/100 to Level 2");
        level.getStyleClass().add("aside-muted");
        VBox goal = new VBox(10, goalHeader, progress, level, levelProgress);
        goal.getStyleClass().add("learner-aside-card");
        VBox next = new VBox(10, new Label("UP NEXT"));
        next.getStyleClass().add("learner-aside-card");
        store.listings.stream().filter(listing -> listing.model().getParticipants().contains(learner))
                .findFirst().ifPresentOrElse(listing -> {
                    Label nextTitle = new Label(listing.title());
                    nextTitle.getStyleClass().add("aside-title");
                    Button open = new Button("VIEW CLASS");
                    open.getStyleClass().add("aside-open");
                    open.setMaxWidth(Double.MAX_VALUE);
                    open.setOnAction(event -> showClassDetails(listing));
                    next.getChildren().addAll(nextTitle, new Label(listing.schedule()), open);
                },
                        () -> next.getChildren().add(new Label("Join a class to see it here.")));
        Label counters = new Label("✦ " + joined + " classes    " + xp + " XP");
        counters.getStyleClass().add("aside-counters");
        ImageView mascot = new ImageView(getClass().getResource("/mascot/sparty-happy.png").toExternalForm());
        mascot.setFitWidth(62);
        mascot.setPreserveRatio(true);
        Label tip = new Label("Classes with empty seats still have room. Open one to join!");
        tip.setWrapText(true);
        HBox hint = new HBox(8, mascot, tip);
        hint.setAlignment(Pos.CENTER_LEFT);
        VBox aside = new VBox(15, counters, goal, next, hint);
        aside.getStyleClass().add("learner-aside");
        shell.setRight(aside);
    }
}

