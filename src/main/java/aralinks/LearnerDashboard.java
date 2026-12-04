package aralinks;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

import aralinks.exception.InvalidRatingException;
import aralinks.model.ClassMeeting;
import aralinks.model.Course;
import aralinks.model.Review;
import aralinks.model.TutoringClass;
import aralinks.model.TutoringSession;
import aralinks.model.enums.RequestStatus;
import aralinks.model.enums.SessionStatus;
import aralinks.users.Learner;
import aralinks.users.Tutor;

import javafx.animation.Animation;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Separator;
import javafx.scene.control.Slider;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.Tooltip;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Rectangle;
import javafx.stage.Popup;
import javafx.stage.Stage;
import javafx.util.Duration;

final class LearnerDashboard {
    private final Stage stage;
    private final Scene welcome;
    private final Learner learner;
    private final DemoStore store;
    private final BorderPane shell = new BorderPane();
    private final FlowPane results = centeredGrid(new FlowPane(16, 16), 270);
    private final TextField query = new TextField();
    private final ComboBox<String> subject = new ComboBox<>();
    private final Slider rate = new Slider(100, 500, 500);
    private final Label rateLabel = new Label();
    private Scene scene;
    private VBox sidebar;
    private List<Button> pageButtons = List.of();
    /** The list page a class was opened from; class details' Back button returns here. */
    private Runnable lastPage = this::showClasses;
    private String lastPageName = "classes";

    LearnerDashboard(Stage stage, Scene welcome, Learner learner, DemoStore store) {
        this.stage = stage;
        this.welcome = welcome;
        this.learner = learner;
        this.store = store;
    }

    /** Sidebar row with the learner's picture; refreshed after they change their photo. */
    private HBox accountRow;
    private void refreshAccountAvatar() {
        if (accountRow != null) accountRow.getChildren().set(0, Avatars.circle(learner, 40, "account-avatar"));
    }

    void open() {
        VBox navigation = new VBox(8);
        navigation.getStyleClass().add("learner-sidebar");
        sidebar = navigation;
        ImageView logo = new ImageView(getClass().getResource("/logo/aralinks-logo.png").toExternalForm());
        logo.setFitWidth(150);
        logo.setPreserveRatio(true);
        navigation.getChildren().add(logo);
        List<Button> pages = List.of(
                navButton("Browse", "browse", this::showClasses),
                navButton("My classes", "classes", this::showMyClasses),
                navButton("Sessions", "sessions", this::showSessions),
                navButton("Profile", "profile", this::showProfile));
        for (Button page : pages) {
            Runnable show = (Runnable) page.getUserData();
            page.setOnAction(event -> {
                pages.forEach(other -> other.getStyleClass().remove("active"));
                page.getStyleClass().add("active");
                show.run();
            });
        }
        pages.get(0).getStyleClass().add("active");
        pageButtons = pages;
        navigation.getChildren().addAll(pages);
        Region spacer = new Region();
        VBox.setVgrow(spacer, Priority.ALWAYS);
        Button reset = navButton("Reset demo", "reset", () -> {
            if (Dialogs.confirm("Reset all demo accounts and classes?")) {
                store.reset();
                stage.setScene(welcome);
            }
        });
        Button logout = navButton("Log out", "logout", () -> stage.setScene(welcome));
        reset.getStyleClass().addAll("footer-action", "reset-action");
        logout.getStyleClass().addAll("footer-action", "logout-action");
        StackPane initials = Avatars.circle(learner, 40, "account-avatar");
        VBox account = new VBox(2, new Label(learner.getName()), new Label("LEARNER"));
        account.getStyleClass().add("account-details");
        HBox identity = new HBox(12, initials, account);
        accountRow = identity;
        identity.setAlignment(Pos.CENTER_LEFT);
        identity.getStyleClass().add("account-row");
        navigation.getChildren().addAll(spacer, reset, logout, new Separator(), identity);
        MobileMenu menu = new MobileMenu(shell, navigation);
        pages.forEach(page -> page.addEventHandler(javafx.event.ActionEvent.ACTION, event -> menu.close()));
        shell.widthProperty().addListener((observable, oldWidth, width) -> {
            menu.update();
            if (width.doubleValue() < Responsive.ASIDE) shell.setRight(null);
            else if (shell.getRight() == null) showAside();
        });
        menu.update();
        Responsive.trackPhone(shell);
        scene = new Scene(shell, 1200, 760);
        scene.getStylesheets().add(getClass().getResource("/learner-dashboard.css").toExternalForm());
        stage.setScene(scene);
        Responsive.maximize(stage);
        showClasses();
    }

    /** Opens a sidebar page from elsewhere in the app and moves the highlight to it. */
    private void goToPage(int index) {
        pageButtons.forEach(button -> button.getStyleClass().remove("active"));
        if (index < pageButtons.size()) pageButtons.get(index).getStyleClass().add("active");
        ((Runnable) pageButtons.get(index).getUserData()).run();
    }

    private Button navButton(String title, Runnable action) {
        Button button = new Button(title);
        button.setMaxWidth(Double.MAX_VALUE);
        button.setOnAction(event -> action.run());
        button.setUserData(action);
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

    /** A row whose items stack one under another in a phone-sized window. */
    private StackingRow stacking(HBox row) {
        return new StackingRow(row, shell.widthProperty());
    }

    private void showTutors() {
        lastPage = this::showTutors; lastPageName = "tutors";
        showAside();
        Label title = new Label("Find a tutor");
        title.getStyleClass().add("learner-title");
        Label subtitle = new Label("Search tutors by course, availability, and rate.");
        Button classesTab = new Button("Classes");
        classesTab.setOnAction(event -> showClasses());
        Button tutorsTab = new Button("Tutors");
        tutorsTab.getStyleClass().add("active");
        HBox tabs = new HBox(8, classesTab, tutorsTab);
        tabs.setAlignment(Pos.CENTER_LEFT);
        query.setPromptText("Search tutors by name");
        // Only subjects some active tutor actually teaches, spelled exactly as the courses are.
        List<String> taught = store.users.stream()
                .filter(account -> account instanceof Tutor tutor && tutor.isActive())
                .flatMap(account -> ((Tutor) account).getCourses().stream())
                .map(Course::getName).distinct().sorted().toList();
        String chosen = subject.getValue();
        subject.getItems().setAll("All courses");
        subject.getItems().addAll(taught);
        subject.setValue(chosen != null && subject.getItems().contains(chosen) ? chosen : "All courses");
        wireTutorFilters();
        if (rateButton == null) rateButton = rateFilterButton();
        FlowPane filters = new FlowPane(12, 12, query, subject, rateButton);
        filters.setAlignment(Pos.CENTER_LEFT);
        query.setPrefWidth(280);
        // Same header as Browse classes: title on the left, Classes/Tutors tabs level with it on the right.
        VBox heading = new VBox(3, title, subtitle);
        Region headingSpacer = new Region();
        HBox.setHgrow(headingSpacer, Priority.ALWAYS);
        HBox header = new HBox(12, heading, headingSpacer, tabs);
        header.setAlignment(Pos.CENTER_LEFT);
        filters.setMinWidth(0);
        VBox main = new VBox(18, stacking(header), filters, results);
        main.getStyleClass().add("learner-content");
        ScrollPane scroll = new ScrollPane(main);
        scroll.setFitToWidth(true);
        shell.setCenter(scroll);
        refresh();
    }

    /** The tutor filters are fields that outlive the page, so their listeners are attached only once. */
    private boolean tutorFiltersWired;
    private void wireTutorFilters() {
        if (tutorFiltersWired) return;
        tutorFiltersWired = true;
        query.textProperty().addListener((observable, oldValue, value) -> refresh());
        subject.setOnAction(event -> refresh());
        rate.setShowTickLabels(false);
        rate.setBlockIncrement(10);
        rate.valueProperty().addListener((observable, oldValue, value) -> {
            rateLabel.setText(rateText());
            refresh();
        });
        rateLabel.setText(rateText());
    }
    private String rateText() {
        return "Rate: up to PHP " + Math.round(rate.getValue()) + "/hr  ▾";
    }

    /** Built once and reused, because its pop-up stays bound to the shared rate slider. */
    private Button rateButton;
    /** "Rate" filter button; tapping it pops up a number field and slider that stay in sync. */
    private Button rateFilterButton() {
        Button button = new Button();
        button.textProperty().bind(rateLabel.textProperty());
        button.getStyleClass().add("rate-filter-button");

        Label heading = new Label("Max hourly rate");
        heading.getStyleClass().add("rate-popup-title");
        Label currency = new Label("PHP");
        currency.getStyleClass().add("rate-popup-currency");
        TextField amount = new TextField(String.valueOf(Math.round(rate.getValue())));
        amount.setPrefColumnCount(5);
        amount.getStyleClass().add("rate-popup-input");
        Label perHour = new Label("/ hr");
        HBox inputRow = new HBox(8, currency, amount, perHour);
        inputRow.setAlignment(Pos.CENTER_LEFT);
        Slider slider = new Slider(rate.getMin(), rate.getMax(), rate.getValue());
        slider.setBlockIncrement(10);
        slider.setMajorTickUnit(50);
        slider.setMinorTickCount(4);
        slider.setSnapToTicks(true);
        slider.valueProperty().bindBidirectional(rate.valueProperty());
        Label range = new Label("PHP " + (int) rate.getMin() + " – " + (int) rate.getMax());
        range.getStyleClass().add("rate-popup-range");
        Label error = new Label();
        error.getStyleClass().add("rate-popup-error");
        error.setManaged(false);
        // Slider → field
        rate.valueProperty().addListener((o, was, now) -> {
            if (!amount.isFocused()) amount.setText(String.valueOf(Math.round(now.doubleValue())));
        });
        // Field → slider (as they type; out-of-range numbers are clamped when they press Enter or leave)
        Runnable commit = () -> {
            String text = amount.getText().trim();
            try {
                double value = Math.max(rate.getMin(), Math.min(rate.getMax(), Double.parseDouble(text)));
                rate.setValue(value);
                amount.setText(String.valueOf(Math.round(value)));
                error.setText(""); error.setManaged(false);
            } catch (NumberFormatException notANumber) {
                error.setText("Enter a number from " + (int) rate.getMin() + " to " + (int) rate.getMax() + ".");
                error.setManaged(true);
            }
        };
        amount.textProperty().addListener((o, was, now) -> {
            try {
                double value = Double.parseDouble(now.trim());
                if (value >= rate.getMin() && value <= rate.getMax()) rate.setValue(value);
            } catch (NumberFormatException ignored) { }
        });
        amount.setOnAction(event -> commit.run());
        amount.focusedProperty().addListener((o, was, focused) -> { if (!focused) commit.run(); });
        Button reset = new Button("Any rate");
        reset.getStyleClass().add("rate-popup-reset");
        reset.setOnAction(event -> {
            rate.setValue(rate.getMax());
            amount.setText(String.valueOf((int) rate.getMax()));
        });

        VBox box = new VBox(10, heading, inputRow, slider, range, error, reset);
        box.getStyleClass().add("rate-popup");
        box.getStylesheets().add(getClass().getResource("/learner-dashboard.css").toExternalForm());
        box.setPrefWidth(260);
        Popup popup = new Popup();
        popup.setAutoHide(true);
        popup.getContent().add(box);
        popup.setOnHidden(event -> {
            commit.run();
            button.getStyleClass().remove("active");
        });
        button.setOnAction(event -> {
            if (popup.isShowing()) { popup.hide(); return; }
            var corner = button.localToScreen(0, button.getHeight() + 6);
            popup.show(button, corner.getX(), corner.getY());
            button.getStyleClass().add("active");
            amount.requestFocus();
            amount.selectAll();
        });
        return button;
    }

    private void refresh() {
        results.getChildren().clear();
        for (var account : store.users) {
            if (!(account instanceof Tutor tutor) || !tutor.isActive() || tutor.getCourses().isEmpty()) continue;
            String wanted = subject.getValue();
            boolean anyCourse = wanted == null || "All courses".equals(wanted);
            // Match any course the tutor teaches, not just the first one.
            Course course = anyCourse ? tutor.getCourses().get(0) : tutor.getCourses().stream()
                    .filter(item -> item.getName().equals(wanted)).findFirst().orElse(null);
            String nameQuery = query.getText() == null ? "" : query.getText().trim().toLowerCase();
            if (course == null
                    || !tutor.getName().toLowerCase().contains(nameQuery)
                    || tutor.getHourlyRate() > rate.getValue()) continue;
            results.getChildren().add(tutorCard(tutor, course));
        }
        if (results.getChildren().isEmpty()) results.getChildren().add(new Label("No tutors match these filters."));
    }

    private Node tutorCard(Tutor tutor, Course course) {
        Label avatar = new Label(Avatars.initials(tutor.getName()));
        avatar.getStyleClass().add("tutor-avatar");
        Label name = new Label(tutor.getName());
        name.getStyleClass().add("tutor-name");
        Label program = new Label(tutor.getProgram().isBlank() ? tutor.getUniversity()
                : tutor.getProgram() + " · Year " + tutor.getYearLevel());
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
        request.setOnAction(event -> requestPrivateSession(request, tutor, course));
        VBox card = new VBox(12, new HBox(10, avatar, new VBox(3, name, program)),
                bio, subjectChip, schedule, price, request);
        card.getStyleClass().add("tutor-card");
        return card;
    }

    private void showClasses() {
        lastPage = this::showClasses; lastPageName = "classes";
        showAside();
        Label title = new Label("Browse classes");
        title.getStyleClass().add("learner-title");
        Label subtitle = new Label("Join a group class with other learners.");
        Button classesTab = new Button("Classes");
        classesTab.getStyleClass().add("active");
        Button tutorsTab = new Button("Tutors");
        tutorsTab.setOnAction(event -> showTutors());
        HBox tabs = new HBox(8, classesTab, tutorsTab);
        tabs.setAlignment(Pos.CENTER_LEFT);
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
        FlowPane cards = centeredGrid(new FlowPane(16, 16), 270);
        Runnable update = () -> {
            cards.getChildren().clear();
            String term = search.getText().trim().toLowerCase();
            for (DemoStore.Listing listing : store.listings) {
                if (!listing.tutor().isActive()
                        || !listing.model().isRunning()
                        || (!term.isEmpty() && !(listing.title() + " " + listing.course().getName() + " "
                        + listing.tutor().getName()).toLowerCase().contains(term))
                        || (!"Subject: All".equals(subjectFilter.getValue())
                        && !listing.course().getName().equals(subjectFilter.getValue()))
                        || (!"Day: Any".equals(dayFilter.getValue())
                        && !meetsOn(listing, dayFilter.getValue()))) continue;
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
        filters.setMinWidth(0);
        VBox content = new VBox(18, stacking(header), filters, cards);
        content.getStyleClass().add("learner-content");
        ScrollPane scroll = new ScrollPane(content);
        scroll.setFitToWidth(true);
        shell.setCenter(scroll);
        update.run();
    }

    /**
     * Keeps a grid of fixed-width cards centered: whatever space is left after the
     * cards that fit on one row is split evenly into left and right margins, while
     * a partly filled last row still lines up with the column edges.
     */
    private static FlowPane centeredGrid(FlowPane grid, double cardWidth) {
        grid.setMinWidth(0);
        grid.widthProperty().addListener((observable, oldWidth, width) -> {
            double available = width.doubleValue();
            if (available <= 0) return;
            double gap = grid.getHgap();
            int columns = Math.max(1, (int) ((available + gap) / (cardWidth + gap)));
            double used = columns * cardWidth + (columns - 1) * gap;
            double margin = Math.max(0, Math.floor((available - used) / 2) - 1);
            Insets padding = new Insets(0, margin, 0, margin);
            if (!padding.equals(grid.getPadding())) grid.setPadding(padding);
        });
        return grid;
    }

    /** Whether a class meets on a day, given its short name ("Mon"). */
    private static boolean meetsOn(DemoStore.Listing listing, String shortDay) {
        return listing.model().getDays().stream().anyMatch(day ->
                day.getDisplayName(TextStyle.SHORT, Locale.ENGLISH).equals(shortDay));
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
        banner.getStyleClass().add("listing-banner");
        Label avatar = new Label(Avatars.initials(listing.tutor().getName()));
        avatar.getStyleClass().addAll("listing-avatar", "avatar-" + listing.bannerKey());
        StackPane bannerWrap = new StackPane();
        Node art = bannerArt(listing.bannerKey(), bannerWrap, 268, 135);
        bannerWrap.getChildren().addAll(art, banner, avatar);
        bannerWrap.setMinHeight(135);
        bannerWrap.setPrefHeight(135);
        StackPane.setAlignment(avatar, Pos.BOTTOM_RIGHT);
        StackPane.setMargin(avatar, new Insets(0, 14, -18, 0));
        Label schedule = new Label(listing.schedule());
        schedule.setGraphic(SpartyIcons.load("calendar"));
        schedule.setGraphicTextGap(6);
        schedule.setWrapText(true);
        schedule.setMinHeight(Region.USE_PREF_SIZE);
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
        boolean enrolled = listing.model().getParticipants().contains(learner);
        boolean requested = store.joinRequests.stream().anyMatch(request -> request.learner == learner
                && request.listing == listing && request.status == DemoStore.JoinStatus.PENDING);
        Button open = new Button(!listing.tutor().isActive() ? "Tutor deactivated"
                : enrolled ? "Enrolled ✓" : requested ? "Requested"
                : listing.model().isFull() ? "Full · View" : "View class");
        if (enrolled || requested) open.getStyleClass().add("card-status-button");
        open.setOnAction(event -> showClassDetails(listing));
        Region fill = new Region();
        VBox.setVgrow(fill, Priority.ALWAYS);
        HBox occupancy = new HBox(8, progress, seats);
        HBox.setHgrow(progress, Priority.ALWAYS);
        long reviewCount = reviewCount(listing.tutor());
        double averageRating = listing.tutor().computeAverageRating(store.reviews);
        Label rating = new Label(reviewCount == 0
                ? "New" : String.format("%.1f · %d", averageRating, reviewCount));
        rating.setGraphic(SpartyIcons.load("star"));
        rating.getStyleClass().add("rating-label");
        Region bottomSpacer = new Region();
        HBox.setHgrow(bottomSpacer, Priority.ALWAYS);
        HBox bottom = new HBox(8, rating, bottomSpacer, open);
        bottom.setAlignment(Pos.CENTER_LEFT);
        VBox body = new VBox(10, schedule, fee, fill, occupancy, bottom);
        body.getStyleClass().add("listing-body");
        VBox cardContent = new VBox(0, bannerWrap, body);
        Rectangle clip = new Rectangle();
        clip.setArcWidth(24);
        clip.setArcHeight(24);
        clip.widthProperty().bind(cardContent.widthProperty());
        clip.heightProperty().bind(cardContent.heightProperty());
        cardContent.setClip(clip);
        StackPane card = new StackPane(cardContent);
        card.getStyleClass().add("listing-card");
        return card;
    }

    /** Asks for a day and time inside the tutor's hours, then sends a private session request. */
    private void requestPrivateSession(Node anchor, Tutor tutor, Course course) {
        if (tutor.getAvailableSchedules().isEmpty()) {
            Notice.error(anchor, new IllegalStateException(tutor.getName() + " hasn't set available hours yet."));
            return;
        }
        Dialogs.requestSession(tutor, course.getName()).ifPresent(choice -> {
            try {
                var request = learner.submitRequest(UUID.randomUUID().toString(), tutor, course, choice.day(),
                        choice.start(), choice.end(), choice.message());
                store.privateRequests.add(request);
                Notice.success(anchor, "Request sent to " + tutor.getName() + ". Track it under My classes.");
            } catch (Exception error) {
                Notice.error(anchor, error);
            }
        });
    }

    /** A class's banner, sized to its wrapper: the subject's photo, or a plain gradient for tutor-added subjects. */
    private static Node bannerArt(String bannerKey, StackPane wrap, double width, double height) {
        Image photo = loadBannerImage(bannerKey, width, height);
        if (photo == null) {
            Region plain = new Region();
            plain.getStyleClass().add("plain-banner");
            return plain;
        }
        ImageView art = new ImageView(photo);
        art.setPreserveRatio(false);
        art.fitWidthProperty().bind(wrap.widthProperty());
        art.fitHeightProperty().bind(wrap.heightProperty());
        return art;
    }

    /** The photo for a built-in subject, or null for a tutor-added one. */
    private static Image loadBannerImage(String bannerKey, double width, double height) {
        if (DemoStore.CUSTOM_BANNER.equals(bannerKey)) return null;
        String fileName = switch (bannerKey) {
            case "java-programming" -> "java-programming.png";
            case "data-structures" -> "data-structures.png";
            case "calculus-one" -> "calculus-one.png";
            case "physics" -> "physics.png";
            case "architectural-drafting" -> "architectural-drafting.png";
            case "ui-ux-design" -> "ui-ux-design.png";
            default -> throw new IllegalArgumentException("Unknown class banner key: " + bannerKey);
        };
        var resource = LearnerDashboard.class.getResource("/background-cards/" + fileName);
        if (resource == null) {
            throw new IllegalStateException("Missing class banner image: " + fileName);
        }
        return new Image(resource.toExternalForm(), width, height, false, true);
    }

    /**
     * A deactivated tutor's classes and sessions are locked. Shows the learner why and returns true;
     * returns false when the tutor is active.
     */
    private boolean tutorDeactivated(Tutor tutor) {
        if (tutor.isActive()) return false;
        Dialogs.notice(tutor.getName() + " has been deactivated by an AraLinks admin, so this class or session "
                + "can't be accessed anymore.");
        return true;
    }

    private void showClassDetails(DemoStore.Listing listing) {
        if (tutorDeactivated(listing.tutor())) return;
        Button back = new Button("← Back to " + lastPageName);
        Runnable returnTo = lastPage;
        back.setOnAction(event -> returnTo.run());
        long reviewCount = reviewCount(listing.tutor());
        double averageRating = listing.tutor().computeAverageRating(store.reviews);
        String ratingSummary = reviewCount == 0 ? "No ratings yet"
                : String.format("★ %.1f · %s", averageRating, plural(reviewCount, "review"));
        StackPane hero = new StackPane();
        hero.getChildren().add(bannerArt(listing.bannerKey(), hero, 560, 280));
        hero.setMinSize(260, 250);
        hero.setPrefSize(560, 280);
        hero.setMaxWidth(Double.MAX_VALUE);
        hero.getStyleClass().add("class-detail-hero");
        Rectangle heroClip = new Rectangle();
        heroClip.setArcWidth(24);
        heroClip.setArcHeight(24);
        heroClip.widthProperty().bind(hero.widthProperty());
        heroClip.heightProperty().bind(hero.heightProperty());
        hero.setClip(heroClip);
        Region shade = new Region();
        shade.getStyleClass().add("class-detail-shade");
        VBox heroCopy = new VBox(12);
        Label category = new Label("GROUP CLASS  ·  " + listing.course().getName().toUpperCase());
        category.getStyleClass().add("class-detail-category");
        Label title = new Label(listing.title());
        title.setWrapText(true);
        title.getStyleClass().add("class-detail-title");
        Label tutor = new Label("with " + listing.tutor().getName());
        tutor.getStyleClass().add("class-detail-tutor");
        Label rating = new Label(ratingSummary);
        rating.getStyleClass().add("class-detail-rating");
        heroCopy.getChildren().addAll(category, title, tutor, rating);
        StackPane.setAlignment(heroCopy, Pos.CENTER_LEFT);
        StackPane.setMargin(heroCopy, new Insets(26));
        hero.getChildren().addAll(shade, heroCopy);

        TextArea message = new TextArea();
        message.setPromptText("Add a note for the tutor (optional)");
        message.setPrefRowCount(3);
        message.setWrapText(true);
        DemoStore.JoinRequest existing = store.joinRequests.stream()
                .filter(request -> request.learner == learner && request.listing == listing)
                .filter(request -> request.status == DemoStore.JoinStatus.PENDING)
                .findFirst().orElse(null);
        boolean full = listing.model().isFull() && !listing.model().getParticipants().contains(learner);
        Button join = new Button(existing != null ? "Cancel request" : full ? "Class is full" : "Request to join");
        join.getStyleClass().add("request-button");
        join.setMaxWidth(Double.MAX_VALUE);
        join.setDisable(full && existing == null);
        join.setOnAction(event -> {
            try {
                if (existing == null) {
                    store.requestJoin(learner, listing, message.getText());
                    showClassDetails(listing);
                    Notice.success(shell, "Request sent. " + listing.tutor().getName()
                            + " will review it — track it under My classes.");
                } else if (Dialogs.confirm("Cancel your request to join " + listing.title() + "?")) {
                    existing.status = DemoStore.JoinStatus.CANCELLED;
                    showClassDetails(listing);
                    Notice.success(shell, "Request cancelled.");
                }
            } catch (RuntimeException error) {
                Notice.error(join, error);
            }
        });
        Button privateRequest = new Button("Request private session");
        privateRequest.setOnAction(event -> requestPrivateSession(privateRequest, listing.tutor(), listing.course()));
        privateRequest.getStyleClass().add("class-detail-secondary-action");
        privateRequest.setMaxWidth(Double.MAX_VALUE);
        Label actionTitle = new Label("Ready to learn?");
        actionTitle.getStyleClass().add("class-detail-action-title");
        Label actionHint = new Label("Join the group or ask " + listing.tutor().getName()
                + " for a one-to-one session.");
        actionHint.setWrapText(true);
        actionHint.getStyleClass().add("class-detail-action-hint");
        if (existing != null) {
            actionTitle.setText("Request sent");
            actionHint.setText("Waiting for " + listing.tutor().getName()
                    + " to accept. You'll find the class under Sessions once you're in.");
        } else if (full) {
            actionHint.setText("All seats are taken. You can still ask " + listing.tutor().getName()
                    + " for a one-to-one session.");
        }
        VBox actionCard = new VBox(14, new Label("TAKE THE NEXT STEP"), actionTitle,
                actionHint, message, join, new Separator(), privateRequest);
        if (existing != null || full) actionCard.getChildren().remove(message);
        if (listing.model().getParticipants().contains(learner)) {
            // Already accepted: replace the join request with a link to the class in Sessions.
            actionTitle.setText("You're enrolled!");
            actionHint.setText(listing.tutor().getName() + " accepted you into this class. "
                    + "Find it under Sessions with the schedule and class chat.");
            Button viewSessions = new Button("View in Sessions");
            viewSessions.getStyleClass().add("request-button");
            viewSessions.setMaxWidth(Double.MAX_VALUE);
            viewSessions.setOnAction(event -> goToPage(2));
            actionCard.getChildren().setAll(new Label("YOU'RE IN"), actionTitle, actionHint,
                    viewSessions, new Separator(), privateRequest);
        }
        actionCard.getStyleClass().add("class-detail-action");
        actionCard.setMinWidth(270);
        actionCard.setPrefWidth(300);
        FlowPane heroRow = new FlowPane(16, 16, hero, actionCard);
        heroRow.getStyleClass().add("class-detail-hero-row");
        heroRow.setMinWidth(0);
        heroRow.widthProperty().addListener((observable, was, width) -> {
            // Beside each other when both fit; otherwise the picture, and on phones also the card, fills the row.
            double room = Math.floor(width.doubleValue()) - 1;
            hero.setPrefWidth(Math.min(560, room));
            actionCard.setPrefWidth(Responsive.isPhone(shell.getWidth()) ? room : 300);
            javafx.application.Platform.runLater(heroRow::requestLayout);
        });
        HBox factsHeading = new HBox(8, new Label("Class at a glance"),
                new Label("Everything you need before joining"));
        factsHeading.getStyleClass().add("class-detail-section-heading");
        FlowPane facts = new FlowPane(12, 12,
                classFact("SCHEDULE", listing.schedule(), "◷"),
                classFact("PRICE", "₱" + (int) listing.model().getRate() + " per learner", "₱"),
                classFact("LOCATION", listing.model().getAddress().isBlank() ? listing.platform()
                        : listing.platform() + " · " + listing.model().getAddress(), "◎"),
                classFact("SEATS FILLED", listing.model().getParticipants().size() + " / "
                        + listing.model().getMaxCapacity() + " filled", "↗"));
        if (!listing.model().getChatLink().isBlank() && listing.model().getParticipants().contains(learner))
            facts.getChildren().add(classFact("CLASS CHAT", listing.model().getChatLink(), "✉"));
        facts.getStyleClass().add("class-detail-facts");
        VBox content = new VBox(22, back, heroRow, stacking(factsHeading), Responsive.grid(facts, 1));
        content.getStyleClass().add("learner-content");
        content.getStyleClass().add("class-detail-page");
        ScrollPane scroll = new ScrollPane(content);
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.getStyleClass().add("class-detail-scroll");
        shell.setCenter(scroll);
    }

    private static VBox classFact(String heading, String value, String iconText) {
        Label icon = new Label(iconText);
        icon.getStyleClass().add("class-detail-fact-icon");
        Label label = new Label(heading);
        label.getStyleClass().add("class-detail-fact-label");
        Label detail = new Label(value);
        detail.setWrapText(true);
        detail.getStyleClass().add("class-detail-fact-value");
        VBox fact = new VBox(10, icon, label, detail);
        fact.getStyleClass().add("class-detail-fact");
        return fact;
    }

    private void showMyClasses() {
        lastPage = this::showMyClasses; lastPageName = "My classes";
        showAside();
        Label title = new Label("My classes");
        title.getStyleClass().add("learner-title");
        Label subtitle = new Label("Classes you're enrolled in and requests waiting for a tutor.");
        VBox content = new VBox(16, title, subtitle);
        content.getStyleClass().add("learner-content");
        FlowPane joined = centeredGrid(new FlowPane(16, 16), 270);
        for (DemoStore.Listing listing : store.listings) {
            if (listing.model().getParticipants().contains(learner) && listing.model().isRunning()) {
                joined.getChildren().add(classCard(listing));
            }
        }
        content.getChildren().add(sectionTitle("Enrolled"));
        content.getChildren().add(joined.getChildren().isEmpty()
                ? emptyState("/mascot/sparty-happy.png", "You're not in a class yet",
                        "Browse group classes and send a request to join one.", "Browse classes", () -> goToPage(0))
                : joined);

        VBox requests = new VBox(10);
        for (DemoStore.JoinRequest request : store.joinRequests) {
            if (request.learner != learner || request.status == DemoStore.JoinStatus.CANCELLED) continue;
            String state = switch (request.status) {
                case PENDING -> "Waiting for " + request.listing.tutor().getName();
                case ACCEPTED -> "Accepted";
                case DECLINED -> "Declined";
                case REMOVED -> "Removed by tutor";
                case FINISHED -> "Class ended · rate it under Sessions";
                default -> "";
            };
            Button cancel = null;
            if (request.status == DemoStore.JoinStatus.PENDING) {
                cancel = new Button("Cancel");
                cancel.setOnAction(event -> {
                    if (Dialogs.confirm("Cancel your request to join " + request.listing.title() + "?")) {
                        request.status = DemoStore.JoinStatus.CANCELLED;
                        showMyClasses();
                    }
                });
            }
            Button view = new Button("View class");
            view.setOnAction(event -> showClassDetails(request.listing));
            requests.getChildren().add(requestRow("Join · " + request.listing.title(), state,
                    request.status == DemoStore.JoinStatus.PENDING, cancel, view));
        }
        for (var request : learner.getRequestsMade()) {
            if (request.getStatus() == RequestStatus.CANCELLED) continue;
            boolean pending = request.isPending();
            String state = switch (request.getStatus()) {
                case PENDING -> "Waiting for " + request.getTutor().getName();
                case ACCEPTED -> "Accepted · see Sessions";
                case DECLINED -> "Declined";
                default -> "";
            };
            Button cancel = null;
            if (pending) {
                cancel = new Button("Cancel");
                cancel.setOnAction(event -> {
                    if (Dialogs.confirm("Cancel your private session request with " + request.getTutor().getName() + "?")) {
                        try { learner.cancelRequest(request); showMyClasses(); }
                        catch (Exception error) { Notice.error(content, error); }
                    }
                });
            }
            requests.getChildren().add(requestRow("Private · " + request.getDetails(), state, pending, cancel, null));
        }
        content.getChildren().add(sectionTitle("Your requests"));
        content.getChildren().add(requests.getChildren().isEmpty()
                ? emptyState("/mascot/sparty-waving.png", "No requests yet",
                        "Requests you send to tutors appear here.", null, null)
                : requests);
        ScrollPane scroll = new ScrollPane(content);
        scroll.setFitToWidth(true);
        shell.setCenter(scroll);
    }

    /** Friendly empty state: Sparty, a short title, a hint and an optional button (same idea as the tutor side). */
    private VBox emptyState(String mascot, String title, String hint, String actionText, Runnable action) {
        ImageView sparty = new ImageView(new Image(getClass().getResource(mascot).toExternalForm()));
        sparty.setFitWidth(96);
        sparty.setPreserveRatio(true);
        sparty.setSmooth(true);
        Label heading = new Label(title);
        heading.getStyleClass().add("empty-state-title");
        Label text = new Label(hint);
        text.getStyleClass().add("empty-state-hint");
        text.setWrapText(true);
        VBox box = new VBox(8, sparty, heading, text);
        if (actionText != null) {
            Button button = new Button(actionText);
            button.getStyleClass().add("search-button");
            button.setOnAction(event -> action.run());
            VBox.setMargin(button, new Insets(6, 0, 0, 0));
            box.getChildren().add(button);
        }
        box.setAlignment(Pos.CENTER);
        box.setMinHeight(200);
        box.setMaxWidth(Double.MAX_VALUE);
        box.getStyleClass().add("empty-state");
        return box;
    }

    /** "1 review", "2 reviews", "1 class", "3 classes". */
    private static String plural(long count, String word) {
        String many = word.endsWith("s") ? word + "es" : word + "s";
        return count + " " + (count == 1 ? word : many);
    }

    private static Label sectionTitle(String text) {
        Label label = new Label(text);
        label.getStyleClass().add("session-section-title");
        return label;
    }

    /** One line in the learner's request list: what was asked, its status, and optional actions. */
    private Node requestRow(String what, String state, boolean pending, Button cancel, Button view) {
        Label title = new Label(what);
        title.getStyleClass().add("session-title");
        title.setWrapText(true);
        Label status = new Label(state);
        status.getStyleClass().add(pending ? "request-pending" : "request-settled");
        Region gap = new Region();
        HBox.setHgrow(gap, Priority.ALWAYS);
        HBox row = new HBox(10, new VBox(4, title, status), gap);
        if (view != null) row.getChildren().add(view);
        if (cancel != null) row.getChildren().add(cancel);
        row.setAlignment(Pos.CENTER_LEFT);
        row.getStyleClass().addAll("detail-card", "request-row");
        return stacking(row);
    }

    private void showSessions() {
        lastPage = this::showSessions; lastPageName = "Sessions";
        showAside();
        Label pageTitle = new Label("Sessions");
        pageTitle.getStyleClass().add("learner-title");
        Label pageSubtitle = new Label("Your upcoming class meetings, private sessions, and reviews.");
        VBox content = new VBox(16, pageTitle, pageSubtitle);
        content.getStyleClass().add("learner-content");
        VBox joinedClasses = new VBox(12);
        for (DemoStore.Listing listing : store.listings) {
            TutoringClass tutoringClass = listing.model();
            var status = tutoringClass.getStatus();
            if (!tutoringClass.getParticipants().contains(learner)
                    || !tutoringClass.isRunning()) continue;
            joinedClasses.getChildren().add(classAccessCard(listing));
        }
        // Upcoming private sessions sit with the classes and use the same join flow.
        for (var session : learner.getSessionHistory()) {
            if (session.getStatus() == SessionStatus.SCHEDULED)
                joinedClasses.getChildren().add(privateSessionCard(session));
        }
        if (!joinedClasses.getChildren().isEmpty()) {
            Label heading = new Label("Your classes & sessions");
            heading.getStyleClass().add("session-section-title");
            Label hint = new Label("Join the video call once your tutor starts the session. Chat links stay open.");
            hint.getStyleClass().add("session-section-hint");
            content.getChildren().addAll(new VBox(2, heading, hint), joinedClasses);
            Label past = new Label("Sessions & reviews");
            past.getStyleClass().add("session-section-title");
            content.getChildren().add(past);
        }
        for (var session : learner.getSessionHistory()) {
            if (session.getStatus() == SessionStatus.SCHEDULED) continue;
            content.getChildren().add(privateSessionCard(session));
        }
        for (DemoStore.Listing listing : store.listings) {
            TutoringClass tutoringClass = listing.model();
            // Finished runs this learner was part of (the class itself may have started a new run).
            var run = tutoringClass.getPastRuns().stream()
                    .filter(item -> item.getMembers().contains(learner)).reduce((first, second) -> second).orElse(null);
            if (run == null || tutoringClass.getParticipants().contains(learner)) continue;
            int held = run.getMeetingsDone();
            Label finishedTitle = new Label(listing.title() + " · " + listing.tutor().getName());
            finishedTitle.getStyleClass().add("session-title");
            VBox row = new VBox(10, finishedTitle, new Label(held == 0 ? "Ended before any meetings were held"
                    : "Finished after " + plural(held, "meeting")), attendanceLog(run.getMeetings()));
            Review review = store.reviews.stream().filter(item ->
                    item.getTutoringClass() == tutoringClass && item.getAuthor() == learner)
                    .findFirst().orElse(null);
            reviewArea(row, review, (rating, comment) -> learner.rateClass(
                        UUID.randomUUID().toString(), tutoringClass, rating, comment));
            row.getStyleClass().add("detail-card");
            content.getChildren().add(row);
        }
        if (content.getChildren().size() == 2)
            content.getChildren().add(emptyState("/mascot/sparty-sleepy.png", "No sessions yet",
                    "Your sessions will appear here after a tutor accepts a request.", "Find a tutor", this::showTutors));
        ScrollPane scroll = new ScrollPane(content);
        scroll.setFitToWidth(true);
        shell.setCenter(scroll);
        watchLiveSessions(scroll);
    }

    /**
     * While Sessions is on screen, re-checks every two seconds whether a tutor started or ended a session
     * for one of the learner's classes, and refreshes the page when that changes.
     */
    private void watchLiveSessions(Node page) {
        String shown = liveSignature();
        Timeline watcher = new Timeline();
        watcher.getKeyFrames().add(new KeyFrame(Duration.seconds(2), event -> {
            if (shell.getCenter() != page || shell.getScene() == null || shell.getScene().getWindow() == null
                    || !shell.getScene().getWindow().isShowing() || stage.getScene() != shell.getScene()) {
                watcher.stop();
            } else if (!liveSignature().equals(shown)) {
                watcher.stop();
                showSessions();
            }
        }));
        watcher.setCycleCount(Animation.INDEFINITE);
        watcher.play();
    }

    private String liveSignature() {
        StringBuilder signature = new StringBuilder();
        for (var session : learner.getSessionHistory())
            signature.append(session.isLive()).append(session.getStatus()).append(',');
        for (DemoStore.Listing listing : store.listings) {
            if (!listing.model().getParticipants().contains(learner)) continue;
            signature.append(listing.title()).append(listing.model().isLive())
                    .append(listing.model().getMeetings().size()).append(';');
        }
        return signature.toString();
    }

    /** Private session card: same layout and join buttons as a class card, plus its review once completed. */
    private Node privateSessionCard(TutoringSession session) {
        var status = session.getStatus();
        boolean live = session.isLive();
        Label title = new Label("Private session · " + session.getCourse().getName());
        title.getStyleClass().add("session-title");
        Label badge = new Label(live ? "●  LIVE NOW" : switch (status) {
            case SCHEDULED -> "UPCOMING";
            case COMPLETED -> "COMPLETED";
            default -> "CANCELLED";
        });
        badge.getStyleClass().add(live ? "session-badge-live" : "session-badge");
        HBox heading = new HBox(10, title, badge);
        heading.setAlignment(Pos.CENTER_LEFT);
        Label tutorName = new Label("with " + session.getTutor().getName() + " · one-on-one");
        tutorName.getStyleClass().add("session-meta");
        DateTimeFormatter day = DateTimeFormatter.ofPattern("EEE, MMM d", Locale.ENGLISH),
                time = DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH);
        String when = day.format(session.getDate()) + " · " + time.format(session.getStart()) + "–" + time.format(session.getEnd());
        Label schedule = new Label(live ? "●  Session in progress since " + time.format(session.getLiveSince()) + " · join now"
                : (status == SessionStatus.SCHEDULED ? "◷  Scheduled: " : "◷  ") + when);
        schedule.getStyleClass().add("session-schedule");
        if (live) schedule.getStyleClass().add("session-live");
        Label where = new Label("◎  " + session.getPlatform() + " · ₱" + Math.round(session.computeCost()));
        where.getStyleClass().add("session-meta");
        VBox card = new VBox(8, stacking(heading), tutorName, schedule, where);
        if (status == SessionStatus.SCHEDULED && !session.getTutor().isActive()) {
            Button cancel = new Button("Cancel session");
            cancel.setOnAction(event -> {
                try {
                    learner.cancelSession(session);
                    showSessions();
                    Notice.success(shell, "Session cancelled.");
                } catch (RuntimeException error) {
                    Notice.error(cancel, error);
                }
            });
            VBox locked = lockedCard("Private session · " + session.getCourse().getName(), session.getTutor());
            locked.getChildren().add(Responsive.buttons(new FlowPane(10, 10, cancel)));
            return locked;
        }
        if (status == SessionStatus.SCHEDULED) {
            Button videoCall = !live ? linkButton("Opens when the tutor starts the session", "", "")
                    : linkButton("Join video call ↗", session.getMeetingLink(), "No video call link yet");
            videoCall.getStyleClass().add("join-call");
            Button chat = linkButton("Open chat ↗", session.getChatLink(), "No chat link yet");
            chat.getStyleClass().add("join-chat");
            Button cancel = new Button("Cancel session");
            cancel.setOnAction(event -> {
                if (!Dialogs.confirm("Cancel your " + session.getCourse().getName() + " session with "
                        + session.getTutor().getName() + "?")) return;
                try {
                    learner.cancelSession(session);
                    showSessions();
                    Notice.success(shell, "Session cancelled.");
                } catch (RuntimeException error) {
                    Notice.error(cancel, error);
                }
            });
            card.getChildren().add(Responsive.buttons(new FlowPane(10, 10, videoCall, chat, cancel)));
        }
        card.getStyleClass().addAll("detail-card", "class-access-card");
        if (status == SessionStatus.COMPLETED) {
            Review review = store.reviews.stream().filter(item ->
                    item.getSession() == session && item.getAuthor() == learner).findFirst().orElse(null);
            card.getChildren().add(new Separator());
            reviewArea(card, review, (rating, comment) -> learner.rateSession(
                    UUID.randomUUID().toString(), session, rating, comment));
        }
        return card;
    }

    /** Card for a class or session whose tutor was deactivated: no call, chat or details, only the reason. */
    private VBox lockedCard(String name, Tutor tutor, Node... extra) {
        Label title = new Label(name);
        title.getStyleClass().add("session-title");
        Label badge = new Label("TUTOR DEACTIVATED");
        badge.getStyleClass().add("session-badge");
        HBox heading = new HBox(10, title, badge);
        heading.setAlignment(Pos.CENTER_LEFT);
        Label tutorName = new Label("with " + tutor.getName());
        tutorName.getStyleClass().add("session-meta");
        Label reason = new Label("⚠  " + tutor.getName() + " has been deactivated, so this can't be accessed anymore.");
        reason.setWrapText(true);
        reason.getStyleClass().add("session-schedule");
        Button why = new Button("Open");
        why.getStyleClass().add("join-call");
        why.setOnAction(event -> tutorDeactivated(tutor));
        VBox card = new VBox(8, stacking(heading), tutorName, reason);
        card.getChildren().addAll(extra);
        card.getChildren().add(Responsive.buttons(new FlowPane(10, 10, why)));
        card.getStyleClass().addAll("detail-card", "class-access-card");
        return card;
    }

    /** Sessions card for an enrolled class: schedule plus video-call and group-chat buttons. */
    private Node classAccessCard(DemoStore.Listing listing) {
        TutoringClass tutoringClass = listing.model();
        if (!listing.tutor().isActive()) {
            return lockedCard(listing.title(), listing.tutor(), attendanceLog(tutoringClass.getMeetings()));
        }
        Label title = new Label(listing.title());
        title.getStyleClass().add("session-title");
        int held = tutoringClass.getMeetingsDone();
        boolean live = tutoringClass.isLive();
        Label badge = new Label(live ? "●  LIVE NOW" : held > 0 ? "IN PROGRESS" : "STARTS SOON");
        badge.getStyleClass().add(live ? "session-badge-live" : "session-badge");
        HBox heading = new HBox(10, title, badge);
        heading.setAlignment(Pos.CENTER_LEFT);
        Label tutorName = new Label("with " + listing.tutor().getName());
        tutorName.getStyleClass().add("session-meta");

        Label schedule = new Label(live
                ? "●  Session in progress since " + DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH)
                        .format(tutoringClass.getLiveSince()) + " · join now"
                : "◷  Next meeting: " + tutoringClass.formatMeeting(tutoringClass.nextMeeting(LocalDate.now())));
        if (live) schedule.getStyleClass().add("session-live");
        schedule.getStyleClass().add("session-schedule");
        String daysOnly = listing.schedule().split(" · ")[0];
        Label progress = new Label((daysOnly.equals("Daily") ? "Meets daily" : "Meets every " + daysOnly) + " · "
                + held + (held == 1 ? " meeting" : " meetings") + " done");
        progress.getStyleClass().add("session-meta");
        boolean inPerson = !tutoringClass.getAddress().isBlank();
        Label where = new Label((inPerson ? "◎  Face-to-face · " + tutoringClass.getAddress()
                : "◎  " + listing.platform()));
        where.getStyleClass().add("session-meta");

        // The class only opens once the tutor presses Start session.
        Button videoCall = inPerson ? linkButton("No video call · meets in person", "", "")
                : !live ? linkButton("Opens when the tutor starts the session", "", "")
                : linkButton("Join video call ↗", tutoringClass.getClassroomLink(), "No video call link yet");
        videoCall.getStyleClass().add("join-call");
        Button groupChat = linkButton("Open group chat ↗", tutoringClass.getChatLink(), "No group chat yet");
        groupChat.getStyleClass().add("join-chat");
        Button details = new Button("View class");
        details.setOnAction(event -> showClassDetails(listing));
        FlowPane actions = Responsive.buttons(new FlowPane(10, 10, videoCall, groupChat, details));

        VBox card = new VBox(8, stacking(heading), tutorName, schedule, progress, where, attendanceLog(tutoringClass.getMeetings()), actions);
        card.getStyleClass().addAll("detail-card", "class-access-card");
        if (held > 0) {
            // Reviews open after the first meeting, one per student per class.
            Review review = store.reviews.stream().filter(item ->
                    item.getTutoringClass() == tutoringClass && item.getAuthor() == learner)
                    .findFirst().orElse(null);
            card.getChildren().add(new Separator());
            if (review == null) {
                Label prompt = new Label("How is the class going? Rate " + listing.tutor().getName() + ".");
                prompt.getStyleClass().add("session-meta");
                card.getChildren().add(prompt);
            }
            reviewArea(card, review, (rating, comment) -> learner.rateClass(
                    UUID.randomUUID().toString(), tutoringClass, rating, comment));
        }
        return card;
    }

    /**
     * The learner's own attendance, newest first, exactly as the tutor tagged it
     * (whether or not they pressed Join on their screen).
     */
    private Node attendanceLog(List<ClassMeeting> meetings) {
        List<ClassMeeting> held = meetings.stream()
                .filter(ClassMeeting::isDone).toList();
        long present = held.stream().filter(meeting -> meeting.wasPresent(learner)).count();
        Label summary = new Label(held.isEmpty() ? "Your attendance: no sessions held yet"
                : "Your attendance: " + present + " of " + held.size() + (held.size() == 1 ? " session" : " sessions"));
        summary.getStyleClass().add("attendance-summary");
        VBox log = new VBox(4, summary);
        DateTimeFormatter day = DateTimeFormatter.ofPattern("EEE, MMM d", Locale.ENGLISH);
        List<ClassMeeting> recent = new ArrayList<>(meetings);
        Collections.reverse(recent);
        for (ClassMeeting meeting : recent.subList(0, Math.min(5, recent.size()))) {
            boolean isPresent = meeting.wasPresent(learner);
            String state = !meeting.isDone() ? "Cancelled by tutor" : isPresent ? "✓  Present" : "✗  Absent";
            Label date = new Label(day.format(meeting.getDate()));
            date.setMinWidth(110);
            Label mark = new Label(state);
            mark.getStyleClass().add(!meeting.isDone() ? "attendance-cancelled"
                    : isPresent ? "attendance-present" : "attendance-absent");
            log.getChildren().add(new HBox(10, date, mark));
        }
        log.getStyleClass().add("attendance-log");
        return log;
    }

    /** A button that opens a link in the browser, or is disabled with a note when there is no link. */
    private static Button linkButton(String text, String link, String missingText) {
        boolean missing = link == null || link.isBlank();
        Button button = new Button(missing && !missingText.isEmpty() && !text.startsWith("No ") ? missingText : text);
        button.setDisable(missing);
        button.setOnAction(event -> {
            try { App.openLink(link); }
            catch (RuntimeException error) { Notice.error(button, error); }
        });
        return button;
    }

    /** Shows the learner's rating with a "Change rating" button, or the form if they haven't rated yet. */
    private void reviewArea(VBox row, Review existing, ReviewSubmission submission) {
        if (existing == null) {
            addReviewForm(row, submission, null);
            return;
        }
        Label mine = new Label("Your rating: " + ratingStars(existing.getRating())
                + (existing.getComment().isBlank() ? "" : "  ·  “" + existing.getComment() + "”")
                + (existing.isEdited() ? "  ·  edited" : ""));
        mine.getStyleClass().add("your-rating");
        mine.setWrapText(true);
        Button change = new Button("Change rating");
        change.setMinWidth(Region.USE_PREF_SIZE);
        HBox ratingRow = new HBox(10, mine, change);
        ratingRow.setAlignment(Pos.CENTER_LEFT);
        StackingRow line = stacking(ratingRow);
        change.setOnAction(event -> {
            row.getChildren().remove(line);
            addReviewForm(row, submission, existing);
        });
        row.getChildren().add(line);
    }

    private void addReviewForm(VBox row, ReviewSubmission submission, Review existing) {
        int[] selectedRating = {existing == null ? 0 : existing.getRating()};
        List<ToggleButton> starButtons = new ArrayList<>();
        HBox stars = new HBox(4);
        stars.getStyleClass().add("rating-stars");
        for (int value = 1; value <= 5; value++) {
            int rating = value;
            ToggleButton star = new ToggleButton("★");
            star.setAccessibleText("Rate " + rating + " out of 5 stars");
            star.setTooltip(new Tooltip(rating + (rating == 1 ? " star" : " stars")));
            star.setSelected(rating <= selectedRating[0]);
            star.setOnAction(event -> {
                selectedRating[0] = rating;
                for (int index = 0; index < starButtons.size(); index++) {
                    starButtons.get(index).setSelected(index < rating);
                }
            });
            starButtons.add(star);
            stars.getChildren().add(star);
        }
        TextField comment = new TextField(existing == null ? "" : existing.getComment());
        comment.setPromptText("How was the tutor?");
        Button submit = new Button(existing == null ? "Submit review" : "Save changes");
        submit.setOnAction(event -> {
            try {
                if (selectedRating[0] == 0) {
                    throw new IllegalArgumentException("Choose a star rating before submitting.");
                }
                Review review;
                if (existing == null) {
                    review = submission.submit(selectedRating[0], comment.getText());
                    store.reviews.add(review);
                } else {
                    existing.edit(learner, selectedRating[0], comment.getText());
                    review = existing;
                }
                review.getTutor().computeAverageRating(store.reviews);
                showSessions();
                Notice.success(shell, existing == null ? "Thanks! Your review was posted." : "Your rating was updated.");
            } catch (InvalidRatingException | RuntimeException error) {
                Notice.error(submit, error);
            }
        });
        HBox actions = new HBox(8, submit);
        if (existing != null) {
            Button cancel = new Button("Cancel");
            cancel.setOnAction(event -> showSessions());
            actions.getChildren().add(cancel);
        }
        row.getChildren().addAll(stars, comment, actions);
    }

    private static String ratingStars(int rating) {
        return "★".repeat(rating) + "☆".repeat(5 - rating);
    }

    @FunctionalInterface
    private interface ReviewSubmission {
        Review submit(int rating, String comment) throws InvalidRatingException;
    }

    private long reviewCount(Tutor tutor) {
        return store.reviews.stream()
                .filter(review -> review.getTutor() == tutor).count();
    }

    private void showProfile() {
        showAside();
        // Round profile picture: click it (or "Upload photo") to pick an image; initials show until then.
        StackPane avatar = Avatars.circle(learner, 88, "learner-profile-avatar");
        avatar.getStyleClass().add("profile-photo-frame");
        Runnable pickPhoto = () -> {
            try {
                if (Avatars.choosePhoto(stage, learner)) {
                    refreshAccountAvatar();
                    showProfile();
                    Notice.success(shell, "Profile picture updated.");
                }
            } catch (RuntimeException error) { Notice.error(shell, error); }
        };
        avatar.setOnMouseClicked(event -> pickPhoto.run());
        Button upload = new Button(learner.getPhotoUri().isEmpty() ? "Upload photo" : "Change photo");
        upload.getStyleClass().add("learner-profile-photo-action");
        upload.setOnAction(event -> pickPhoto.run());
        HBox photoActions = new HBox(8, upload);
        if (!learner.getPhotoUri().isEmpty()) {
            Button removePhoto = new Button("Remove");
            removePhoto.getStyleClass().add("learner-profile-photo-action");
            removePhoto.setOnAction(event -> {
                learner.setPhotoUri("");
                refreshAccountAvatar();
                showProfile();
                Notice.success(shell, "Profile picture removed.");
            });
            photoActions.getChildren().add(removePhoto);
        }
        Label name = new Label(learner.getName());
        name.getStyleClass().add("learner-profile-name");
        Label role = new Label("LEARNER");
        role.getStyleClass().add("learner-profile-role");
        Label welcome = new Label("Your learning journey, all in one place.");
        welcome.getStyleClass().add("learner-profile-welcome");
        Label program = new Label(learner.getProgram() + "  ·  Year " + learner.getYearLevel());
        program.getStyleClass().add("learner-profile-program");
        VBox identity = new VBox(9, role, name, welcome, program, photoActions);
        Button browse = new Button("Explore classes");
        browse.getStyleClass().add("learner-profile-action");
        browse.setOnAction(event -> showClasses());
        HBox hero = new HBox(22, avatar, identity, browse);
        hero.setAlignment(Pos.CENTER_LEFT);
        hero.getStyleClass().add("learner-profile-hero");
        HBox.setHgrow(identity, Priority.ALWAYS);
        StackingRow heroCard = stacking(hero);

        Label accountIcon = new Label("@");
        accountIcon.getStyleClass().add("learner-profile-card-icon");
        VBox account = new VBox(15, new HBox(10, accountIcon,
                        profileSectionTitle("Account details")),
                profileInfoRow("SR code", learner.getSrCode()),
                profileInfoRow("Email", learner.getEmail()),
                profileInfoRow("University", learner.getUniversity()),
                profileInfoRow("Account status", learner.isActive() ? "Active" : "Inactive"));
        account.getStyleClass().add("learner-profile-card");
        Label academicIcon = new Label("✦");
        academicIcon.getStyleClass().add("learner-profile-card-icon");
        VBox academic = new VBox(15, new HBox(10, academicIcon,
                        profileSectionTitle("Study details")),
                profileInfoRow("Program", learner.getProgram()),
                profileInfoRow("Year level", "Year " + learner.getYearLevel()),
                profileInfoRow("Learning community", learner.getUniversity()));
        academic.getStyleClass().add("learner-profile-card");
        FlowPane details = new FlowPane(14, 14, account, academic);
        details.getStyleClass().add("learner-profile-details");

        long joinedClasses = store.listings.stream()
                .filter(listing -> listing.model().getParticipants().contains(learner)).count();
        long completedClasses = store.listings.stream()
                .flatMap(listing -> listing.model().getAllMeetings().stream())
                .filter(meeting -> meeting.isDone() && meeting.getAttendees().contains(learner)).count();
        long completedSessions = learner.getSessionHistory().stream()
                .filter(session -> session.getStatus() == SessionStatus.COMPLETED).count();
        long reviews = store.reviews.stream().filter(review -> review.getAuthor() == learner).count();
        HBox activity = new HBox(12,
                profileStat("Classes joined", String.valueOf(joinedClasses), "Your learning groups"),
                profileStat("Attended", String.valueOf(completedClasses + completedSessions), "Class meetings & sessions"),
                profileStat("Reviews given", String.valueOf(reviews), "Tutor feedback"));
        activity.getStyleClass().add("learner-profile-activity");

        Label pageTitle = new Label("My profile");
        pageTitle.getStyleClass().add("learner-title");
        Label subtitle = new Label("Manage your account and keep track of your progress.");
        subtitle.getStyleClass().add("learner-profile-subtitle");
        HBox activityHeading = new HBox(8, profileSectionTitle("Your activity"),
                new Label("A snapshot of your progress"));
        activityHeading.getStyleClass().add("learner-profile-activity-heading");
        VBox content = new VBox(18, pageTitle, subtitle, heroCard,
                Responsive.grid(details, 1), stacking(activityHeading), stacking(activity));
        content.getStyleClass().add("learner-content");
        content.getStyleClass().add("learner-profile-page");
        ScrollPane scroll = new ScrollPane(content);
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.getStyleClass().add("learner-profile-scroll");
        shell.setCenter(scroll);
    }

    private static Label profileSectionTitle(String text) {
        Label title = new Label(text);
        title.getStyleClass().add("learner-profile-section-title");
        return title;
    }

    private static HBox profileInfoRow(String label, String value) {
        Label key = new Label(label);
        key.getStyleClass().add("learner-profile-key");
        Label detail = new Label(value == null || value.isBlank() ? "Not provided" : value);
        detail.setWrapText(true);
        detail.getStyleClass().add("learner-profile-value");
        VBox copy = new VBox(3, key, detail);
        HBox row = new HBox(copy);
        row.getStyleClass().add("learner-profile-info-row");
        return row;
    }

    private static VBox profileStat(String title, String value, String caption) {
        Label number = new Label(value);
        number.getStyleClass().add("learner-profile-stat-value");
        Label heading = new Label(title);
        heading.getStyleClass().add("learner-profile-stat-heading");
        Label note = new Label(caption);
        note.getStyleClass().add("learner-profile-stat-label");
        VBox stat = new VBox(7, number, heading, note);
        stat.getStyleClass().add("learner-profile-stat");
        HBox.setHgrow(stat, Priority.ALWAYS);
        return stat;
    }

    private void showAside() {
        if (shell.getWidth() > 0 && shell.getWidth() < Responsive.ASIDE) return;
        long joined = store.listings.stream().filter(listing ->
                listing.model().getParticipants().contains(learner)).count();
        long requests = store.joinRequests.stream().filter(request ->
                request.learner == learner && request.status == DemoStore.JoinStatus.PENDING).count();
        int xp = (int) (joined * 10 + requests * 5);
        ProgressBar progress = new ProgressBar(Math.min(xp, 50) / 50.0);
        progress.setMaxWidth(Double.MAX_VALUE);
        Label goalTitle = new Label("XP goal");
        goalTitle.getStyleClass().add("aside-title");
        Label goalValue = new Label(Math.min(xp, 50) + "/50 XP");
        Region goalGap = new Region();
        HBox.setHgrow(goalGap, Priority.ALWAYS);
        HBox goalHeader = new HBox(goalTitle, goalGap, goalValue);
        ProgressBar levelProgress = new ProgressBar(Math.min(xp, 100) / 100.0);
        levelProgress.setMaxWidth(Double.MAX_VALUE);
        levelProgress.getStyleClass().add("level-bar");
        Label levelName = new Label("Level 1");
        levelName.getStyleClass().add("aside-muted");
        Label levelNext = new Label(Math.min(xp, 100) + "/100 to Level 2");
        levelNext.getStyleClass().add("aside-muted");
        Region levelGap = new Region();
        HBox.setHgrow(levelGap, Priority.ALWAYS);
        HBox level = new HBox(levelName, levelGap, levelNext);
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
        Label counters = new Label("✦ " + plural(joined, "class") + "    " + xp + " XP");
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