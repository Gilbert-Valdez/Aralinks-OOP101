package aralinks;

import aralinks.exception.InvalidLinkException;
import aralinks.model.ClassMeeting;
import aralinks.model.ClassRun;
import aralinks.model.Course;
import aralinks.model.Request;
import aralinks.model.Review;
import aralinks.model.TutoringClass;
import aralinks.model.TutoringSession;
import aralinks.model.enums.ClassStatus;
import aralinks.model.enums.SessionStatus;
import aralinks.users.Learner;
import aralinks.users.Tutor;
import javafx.beans.value.ChangeListener;
import javafx.css.PseudoClass;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.geometry.Rectangle2D;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.*;
import javafx.scene.shape.Rectangle;
import javafx.stage.Stage;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.temporal.TemporalAdjusters;
import java.util.*;

/** The tutor's side of the app: My Classes, Requests, History and Profile. */
final class TutorDashboard {
    private static final String FACE_TO_FACE = "Face-to-face";
    private static final String OTHER_SUBJECT = "Other…";
    private static final List<String> DAY_NAMES = List.of("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun");
    /** The aside is never narrower than this; when the page needs the room, it's hidden instead. */
    private static final double ASIDE_WIDTH = 290;
    /** What the sidebar, the page padding and a scroll bar take up beside the main column. */
    private static final double SIDE_SPACE = 235 + 60 + 16;
    /** My Classes: room for the class rows, alone and beside the create form. */
    private static final double CLASS_LIST_WIDTH = 570, LIST_AND_FORM_WIDTH = 335 + 18 + CLASS_LIST_WIDTH;
    private static final DateTimeFormatter CLOCK = DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH);

    private static final String[] PAGES = {"My Classes", "Requests", "History", "Profile"};
    private static final String[] PAGE_ICONS = {"classes", "requests", "history", "profile"};
    private static final String[] PAGE_SUBTITLES = {
            "Create classes, manage tutees and respond to join requests.",
            "Private session requests and class join requests from learners.",
            "Completed sessions and the feedback you’ve received.",
            "Your tutor listing — this is what learners see."};
    private static final String[] PAGE_TIPS = {
            "Open a class and choose Mark meeting done after each meeting.",
            "Accepted students show up under the Accepted tab, grouped by class.",
            "Ended classes and completed sessions appear here.",
            "Keep your courses and availability up to date."};

    private final Stage stage;
    private final BorderPane shell = new BorderPane();
    private Scene welcome;
    private DemoStore store;

    // The signed-in tutor; their program, year, bio and mode live on the Tutor object itself.
    private Tutor tutor;

    // Page state
    private Pane classColumns;
    /** Re-runs the responsive layout after the page changes shape (e.g. the create form opens). */
    private Runnable relayout = () -> {};
    /** The class whose "Edit class" section is open, so it stays open after saving. */
    private DemoStore.Listing editingListing;
    /** Requests page sub-tab: false = Pending, true = Accepted. */
    private boolean showAcceptedRequests;
    private ChangeListener<Number> resizeListener;

    /** The tutor account comes from the login screen via {@link #useTutor}. */
    TutorDashboard(Stage stage) {
        this.stage = stage;
    }

    void setWelcome(Scene welcome) {
        this.welcome = welcome;
    }

    void setStore(DemoStore store) {
        this.store = store;
    }

    void useTutor(Tutor account) {
        this.tutor = account;
    }

    void open() {
        Scene scene = shell.getScene();
        if (scene == null) {
            scene = new Scene(shell, 1200, 760);
            scene.getStylesheets().add(getClass().getResource("/tutor-dashboard.css").toExternalForm());
            Responsive.trackPhone(shell);
        }
        stage.setScene(scene);
        Responsive.maximize(stage);
        show(0);
    }

    // =====================================================================
    // Small UI helpers
    // =====================================================================

    private static VBox box(Node... nodes) {
        return new VBox(10, nodes);
    }

    /** A white panel with a small uppercase title. */
    private static VBox card(String title, Node... nodes) {
        VBox card = box(new Label(title.toUpperCase()));
        card.getStyleClass().add("panel");
        card.getChildren().addAll(nodes);
        return card;
    }

    private static ImageView image(String file, int width) {
        ImageView view = new ImageView(TutorDashboard.class.getResource(file).toExternalForm());
        view.setPreserveRatio(true);
        view.setFitWidth(width);
        return view;
    }

    /** A button whose errors show up as a notice next to it instead of crashing. */
    private static Button action(String name, Runnable run) {
        Button button = new Button(name);
        button.setOnAction(event -> {
            try {
                run.run();
            } catch (RuntimeException error) {
                Notice.error(button, error);
            }
        });
        return button;
    }

    private static ComboBox<String> choice(List<String> items, String initial) {
        ComboBox<String> combo = new ComboBox<>();
        combo.getItems().addAll(items);
        combo.setValue(initial);
        combo.setMaxWidth(Double.MAX_VALUE);
        return combo;
    }

    private static VBox field(String label, Node input) {
        return new VBox(4, new Label(label), input);
    }

    /** A row whose items stack one under another in a phone-sized window. */
    private StackingRow stacking(HBox row) {
        return new StackingRow(row, shell.widthProperty());
    }

    private static Label wrapping(String text) {
        Label label = new Label(text);
        label.setWrapText(true);
        return label;
    }

    private static Region hSpacer() {
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        return spacer;
    }

    /** Sparty, a title and a hint, in a soft pink box. */
    private static VBox empty(String title, String hint) {
        Label heading = new Label(title);
        heading.getStyleClass().add("empty-state-title");
        Label text = new Label(hint);
        text.getStyleClass().add("empty-state-hint");
        text.setWrapText(true);
        VBox content = box(image("/mascot/sparty-happy.png", 85), heading, text);
        content.getStyleClass().add("empty-state");
        content.setMaxWidth(Double.MAX_VALUE);
        content.setAlignment(Pos.CENTER);
        content.setMinHeight(180);
        return content;
    }

    private static String plural(long count, String word) {
        return count + " " + word + (count == 1 ? "" : "s");
    }

    // ---- Class location (link or address) ----

    private static boolean isFaceToFace(String platform) {
        return FACE_TO_FACE.equals(platform) || "In person".equals(platform);
    }

    /** Relabels the location field: an address for face-to-face classes, a meeting link otherwise. */
    private static void locationField(VBox field, TextField input, String platform) {
        boolean inPerson = isFaceToFace(platform);
        ((Label) field.getChildren().get(0)).setText(inPerson ? "Address" : "Classroom link");
        input.setPromptText(inPerson ? "e.g. Room 301, CICS Building, BatStateU Alangilan" : "https://...");
    }

    private static void applyLocation(TutoringClass group, String platform, String location, String chat) {
        String place = location == null ? "" : location.trim();
        try {
            if (isFaceToFace(platform)) {
                group.setAddress(place);
            } else if (!place.isBlank()) {
                group.setClassroomLink(place);
            }
        } catch (InvalidLinkException error) {
            throw new IllegalArgumentException(error.getMessage());
        }
        try {
            group.setChatLink(chat == null ? "" : chat.trim());
        } catch (InvalidLinkException error) {
            throw new IllegalArgumentException("Class chat link must start with http:// or https://");
        }
    }

    // ---- Parsing form input ----

    private static DayOfWeek dayOf(String shortName) {
        return DayOfWeek.of(DAY_NAMES.indexOf(shortName) + 1);
    }

    /** Accepts 24-hour ("15:00") or 12-hour ("3:00 PM") times. */
    private static LocalTime parseTime(String text) {
        String value = text == null ? "" : text.trim().toUpperCase(Locale.ENGLISH);
        try {
            return LocalTime.parse(value);
        } catch (DateTimeParseException notTwentyFourHour) {
            return LocalTime.parse(value.replaceAll("\\s*(AM|PM)$", " $1"), CLOCK);
        }
    }

    private static double price(TextField input) {
        double value = Double.parseDouble(input.getText());
        if (!Double.isFinite(value) || value < 0 || value > 5000) {
            throw new IllegalArgumentException("Enter a rate from 0 to 5000.");
        }
        return value;
    }

    private static void openLink(String link) {
        App.openLink(link);
    }

    // =====================================================================
    // Page shell: sidebar, main column and the right-hand aside
    // =====================================================================

    private void show(int index) {
        if (resizeListener != null) {
            shell.widthProperty().removeListener(resizeListener);
        }
        classColumns = null;
        editingListing = null;

        VBox nav = sidebar(index);
        MobileMenu menu = new MobileMenu(shell, nav);

        String greeting = "Hi, " + tutor.getName().split(" ")[0] + "!";
        Label heading = new Label(index == 0 ? greeting : PAGES[index]);
        heading.getStyleClass().add("heading");
        Node page = switch (index) {
            case 0 -> classes();
            case 1 -> requests();
            case 2 -> history();
            default -> profile();
        };
        VBox main = box(heading, new Label(PAGE_SUBTITLES[index]), page);
        main.getStyleClass().add("main-content");

        VBox aside = aside(index);
        HBox layout = new HBox(22, main, aside);
        layout.getStyleClass().add("canvas");
        HBox.setHgrow(main, Priority.ALWAYS);
        ScrollPane scroll = new ScrollPane(layout);
        scroll.setFitToWidth(true);
        shell.setCenter(scroll);

        double pageWidth = index == 3 ? 600 : 430;
        Runnable responsive = () -> {
            menu.update();
            applyResponsiveLayout(pageWidth, layout, aside);
        };
        relayout = responsive;
        resizeListener = (observable, oldWidth, newWidth) -> responsive.run();
        shell.widthProperty().addListener(resizeListener);
        responsive.run();
    }

    private VBox sidebar(int selectedIndex) {
        VBox nav = box(image("/logo/aralinks-logo.png", 150));
        nav.getStyleClass().add("rail");
        for (int i = 0; i < PAGES.length; i++) {
            int target = i;
            Button button = action(PAGES[i], () -> show(target));
            StackPane iconSlot = new StackPane(SpartyIcons.load(PAGE_ICONS[i]));
            iconSlot.setMinSize(28, 28);
            iconSlot.setPrefSize(28, 28);
            iconSlot.setMaxSize(28, 28);
            button.setGraphic(iconSlot);
            button.getStyleClass().add("nav-item");
            if (i == 1) {
                addPendingBadge(button, iconSlot);
            }
            button.setMaxWidth(Double.MAX_VALUE);
            if (i == selectedIndex) {
                button.getStyleClass().add("selected");
            }
            nav.getChildren().add(button);
        }

        Region spacer = new Region();
        VBox.setVgrow(spacer, Priority.ALWAYS);
        Button resetButton = action("Reset demo", () -> {
            if (Dialogs.confirm("Reset this tutor demo?")) {
                store.reset();
                stage.setScene(welcome);
            }
        });
        resetButton.setGraphic(SpartyIcons.load("reset"));
        resetButton.getStyleClass().addAll("footer-action", "reset-action");
        resetButton.setMaxWidth(Double.MAX_VALUE);
        Button logoutButton = action("Log out", () -> {
            stage.setMaximized(false);
            stage.setScene(welcome);
        });
        logoutButton.setGraphic(SpartyIcons.load("logout"));
        logoutButton.getStyleClass().addAll("footer-action", "logout-action");
        logoutButton.setMaxWidth(Double.MAX_VALUE);

        nav.getChildren().addAll(spacer, resetButton, logoutButton, new Separator(), accountSummary());
        return nav;
    }

    /** Shows "Requests  3" in the sidebar when there are pending requests. */
    private void addPendingBadge(Button button, StackPane iconSlot) {
        long count = pendingRequestCount();
        if (count == 0) {
            return;
        }
        Label badge = new Label(String.valueOf(count));
        badge.getStyleClass().add("nav-badge");
        Label text = new Label(PAGES[1]);
        text.getStyleClass().add("nav-text");
        HBox graphic = new HBox(12, iconSlot, text, hSpacer(), badge);
        graphic.setAlignment(Pos.CENTER_LEFT);
        graphic.setPrefWidth(165);
        button.setText("");
        button.setGraphic(graphic);
        button.setAccessibleText(PAGES[1] + ", " + count + " pending");
    }

    private long pendingRequestCount() {
        long joinRequests = store.joinRequests.stream()
                .filter(request -> request.listing.tutor() == tutor
                        && request.status == DemoStore.JoinStatus.PENDING)
                .count();
        long privateRequests = store.privateRequests.stream()
                .filter(request -> request.getTutor() == tutor && request.isPending())
                .count();
        return joinRequests + privateRequests;
    }

    private HBox accountSummary() {
        Label accountName = new Label(tutor.getName());
        accountName.setWrapText(true);
        accountName.getStyleClass().add("account-name");
        Label role = new Label("TUTOR");
        role.getStyleClass().add("account-role");
        HBox account = new HBox(12, Avatars.circle(tutor, 40, "account-avatar"), new VBox(2, accountName, role));
        account.setAlignment(Pos.CENTER_LEFT);
        account.getStyleClass().add("account-summary");
        return account;
    }

    /** Right-hand column: XP stats, daily goal, up next, reviews and a Sparty tip. */
    private VBox aside(int index) {
        int completed = store.listings.stream()
                .filter(item -> item.tutor() == tutor)
                .mapToInt(item -> item.model().getTotalMeetingsDone())
                .sum();
        int reviewCount = (int) store.reviews.stream().filter(review -> review.getTutor() == tutor).count();
        String rating = reviewCount == 0 ? "—" : String.format("%.1f", tutor.computeAverageRating(store.reviews));

        // XP comes from real activity: 10 per meeting held or private session completed, 5 per review received.
        long sessionsDone = tutor.getSessions().stream()
                .filter(session -> session.getStatus() == SessionStatus.COMPLETED).count();
        int xp = (int) (completed * 10 + sessionsDone * 10 + reviewCount * 5);
        int level = xp / 100 + 1;
        int levelProgress = xp % 100;
        Label stats = new Label("⚡ " + xp + " XP    ★ " + rating);
        stats.getStyleClass().add("stats");
        VBox goal = card("Progress",
                new Label(plural(completed, "meeting") + " held · " + plural(sessionsDone, "session") + " done"),
                new HBox(new Label("Level " + level), hSpacer(),
                        new Label(levelProgress + "/100 to Level " + (level + 1))),
                new ProgressBar(levelProgress / 100.0));
        goal.getStyleClass().add("goal-card");
        VBox reviews = card(plural(reviewCount, "review"),
                new Label("Average ★ " + rating),
                action("View", () -> show(2)));

        Label tip = new Label(PAGE_TIPS[index]);
        tip.setWrapText(true);
        HBox mascotTip = new HBox(8, image("/mascot/sparty-pointing.png", 65), tip);
        mascotTip.getStyleClass().add("mascot-tip");

        VBox aside = box(stats, goal, upNext(), reviews, mascotTip);
        aside.setPrefWidth(ASIDE_WIDTH);
        aside.setMinWidth(ASIDE_WIDTH);
        return aside;
    }

    /**
     * On phone-sized windows the sidebar collapses behind a Menu button. The aside is hidden whenever the main
     * column wouldn't fit beside it, and the create-class form stacks above the class list when
     * the two don't fit side by side.
     */
    private void applyResponsiveLayout(double pageWidth, HBox layout, VBox aside) {
        double width = shell.getWidth();
        boolean collapsed = width > 0 && width < Responsive.COLLAPSED;
        boolean formOpen = classColumns != null && classColumns.getChildren().size() == 2;
        double needed = formOpen ? LIST_AND_FORM_WIDTH : classColumns != null ? CLASS_LIST_WIDTH : pageWidth;
        double room = width - SIDE_SPACE;
        boolean showAside = width <= 0 || (!collapsed && room - ASIDE_WIDTH - 38 >= needed);
        boolean stackForm = width > 0 && (collapsed || room < LIST_AND_FORM_WIDTH);
        layout.setStyle(collapsed ? "-fx-padding: 16;" : "");
        if (!showAside) {
            layout.getChildren().remove(aside);
        } else if (!layout.getChildren().contains(aside)) {
            layout.getChildren().add(aside);
        }
        if (stackForm) {
            if (classColumns instanceof HBox columns && columns.getChildren().size() == 2) {
                Node form = columns.getChildren().get(0);
                Node summary = columns.getChildren().get(1);
                columns.getChildren().clear();
                // Stacked: let the create-class form use the full width instead of its 335px column.
                form.setStyle("-fx-max-width: infinity;");
                if (form instanceof Region region) {
                    region.setPrefWidth(Region.USE_COMPUTED_SIZE);
                    region.setMinWidth(0);
                }
                VBox stacked = new VBox(14, form, summary);
                replaceInParent(columns, stacked);
                classColumns = stacked;
            }
        } else {
            if (classColumns instanceof VBox stacked && stacked.getChildren().size() == 2) {
                Node form = stacked.getChildren().get(0);
                Node summary = stacked.getChildren().get(1);
                stacked.getChildren().clear();
                form.setStyle("");
                if (form instanceof Region region) {
                    region.setPrefWidth(335);
                    region.setMinWidth(335);
                }
                HBox columns = new HBox(18, form, summary);
                HBox.setHgrow(summary, Priority.ALWAYS);
                replaceInParent(stacked, columns);
                classColumns = columns;
            }
        }
    }

    private static void replaceInParent(Node oldNode, Node newNode) {
        Pane parent = (Pane) oldNode.getParent();
        parent.getChildren().set(parent.getChildren().indexOf(oldNode), newNode);
    }

    /** "Edit class" card for changing the days and times a class meets. */
    private VBox scheduleEditor(DemoStore.Listing listing, boolean locked) {
        TutoringClass model = listing.model();
        FlowPane days = new FlowPane(4, 4);
        List<ToggleButton> dayButtons = new ArrayList<>();
        for (String name : DAY_NAMES) {
            ToggleButton button = new ToggleButton(name);
            button.setSelected(model.getDays().contains(dayOf(name)));
            dayButtons.add(button);
            days.getChildren().add(button);
        }

        TextField start = new TextField(model.getStartTime() == null ? "" : model.getStartTime().toString());
        TextField end = new TextField(model.getEndTime() == null ? "" : model.getEndTime().toString());
        start.setPromptText("15:00");
        end.setPromptText("17:00");
        start.setPrefColumnCount(5);
        end.setPrefColumnCount(5);
        HBox times = new HBox(8, field("Start", start), field("End", end));
        HBox.setHgrow(times.getChildren().get(0), Priority.ALWAYS);
        HBox.setHgrow(times.getChildren().get(1), Priority.ALWAYS);

        Button save = action("Save schedule", () -> {
            List<DayOfWeek> selected = dayButtons.stream()
                    .filter(ToggleButton::isSelected)
                    .map(button -> dayOf(button.getText()))
                    .toList();
            model.setSchedule(selected, parseTime(start.getText()), parseTime(end.getText()));
            manageClass(listing);
            Notice.success(shell, "Schedule saved: " + model.getScheduleText() + ". Students see the new times.");
        });
        save.getStyleClass().add("blue-action");

        Label current = new Label("Currently: " + model.getScheduleText());
        current.setWrapText(true);
        if (locked) {
            days.setDisable(true);
            times.setDisable(true);
            save.setDisable(true);
        }
        return card("Schedule", current, field("Days", days), times, save);
    }

    /** "Edit class" card for changing how many seats the class has. */
    private VBox seatsEditor(DemoStore.Listing listing, boolean locked) {
        TutoringClass model = listing.model();
        int enrolled = model.getParticipants().size();
        int lowest = Math.max(2, enrolled);
        int highest = Math.max(50, model.getMaxCapacity());
        Spinner<Integer> seats = new Spinner<>(lowest, highest, Math.max(lowest, model.getMaxCapacity()));
        seats.setMaxWidth(Double.MAX_VALUE);

        Button save = action("Save seats", () -> {
            model.setMaxCapacity(seats.getValue());
            manageClass(listing);
            Notice.success(shell, "Seats saved: " + enrolled + "/" + model.getMaxCapacity()
                    + " filled. Students see the new number of slots.");
        });
        save.getStyleClass().add("blue-action");

        Label current = new Label("Currently: " + enrolled + "/" + model.getMaxCapacity() + " seats filled");
        current.setWrapText(true);
        Label hint = new Label(enrolled > 2
                ? "Can't go below the " + enrolled + " students already enrolled."
                : "From 2 to 50 seats.");
        hint.setWrapText(true);
        if (locked) {
            seats.setDisable(true);
            save.setDisable(true);
        }
        return card("Seats", current, field("Max tutees", seats), hint, save);
    }

    /** Aside card: the live class if there is one, otherwise the soonest upcoming meeting. */
    private VBox upNext() {
        VBox card = card("Up next");
        LocalDate today = LocalDate.now();
        Optional<DemoStore.Listing> next = store.listings.stream()
                .filter(item -> item.tutor() == tutor
                        && item.model().isRunning()
                        && item.model().nextMeeting(today) != null)
                .min(Comparator.comparing((DemoStore.Listing item) -> !item.model().isLive())
                        .thenComparing(item -> item.model().nextMeeting(today)));
        if (next.isEmpty()) {
            card.getChildren().add(new Label("No upcoming class"));
            return card;
        }

        DemoStore.Listing item = next.get();
        TutoringClass model = item.model();
        Label name = new Label(item.title());
        name.getStyleClass().add("row-title");
        card.getChildren().add(name);
        if (model.isLive()) {
            Label liveNow = new Label("●  LIVE NOW");
            liveNow.getStyleClass().add("meeting-live");
            card.getChildren().addAll(liveNow, action("Manage session", () -> manageClass(item)));
        }
        card.getChildren().add(new Label(model.formatMeeting(model.nextMeeting(today))));
        card.getChildren().add(new Label(plural(model.getParticipants().size(), "student") + " enrolled"));

        if (isFaceToFace(item.platform())) {
            String address = model.getAddress().isBlank() ? "Face-to-face · address not set" : model.getAddress();
            card.getChildren().add(new Label("📍 " + address));
            if (!model.getChatLink().isBlank()) {
                Button chat = action("Open class chat ↗", () -> openLink(model.getChatLink()));
                chat.getStyleClass().add("blue-action");
                card.getChildren().add(chat);
            }
        } else {
            Button open = action("Open " + item.platform() + " ↗", () -> {
                if (model.getClassroomLink().isBlank()) {
                    throw new IllegalStateException("Add a classroom link before opening the meeting.");
                }
                openLink(model.getClassroomLink());
            });
            open.getStyleClass().add("blue-action");
            card.getChildren().add(open);
        }
        return card;
    }

    // =====================================================================
    // My Classes page
    // =====================================================================

    private Node classes() {
        VBox form = createClassForm();
        VBox right = box(myClassesCard(), joinRequestsCard());
        right.getStyleClass().add("class-summary");
        // The create form stays hidden until "+ New class" is tapped, so this page stays focused on managing classes.
        Button newClass = new Button("+  New class");
        newClass.getStyleClass().addAll("primary", "new-class-button");
        long running = store.listings.stream()
                .filter(listing -> listing.tutor() == tutor && listing.model().isRunning())
                .count();
        Label summary = new Label(running + (running == 1 ? " class running" : " classes running"));
        summary.getStyleClass().add("request-section-title");
        HBox toolbar = new HBox(12, summary, hSpacer(), newClass);
        toolbar.setAlignment(Pos.CENTER_LEFT);
        // The create form only appears beside the list (or above it on narrow windows) while open.
        HBox columns = new HBox(18, right);
        HBox.setHgrow(right, Priority.ALWAYS);
        columns.setAlignment(Pos.TOP_LEFT);
        classColumns = columns;
        newClass.setOnAction(event -> {
            if (form.getParent() instanceof Pane parent) {
                parent.getChildren().remove(form);
                newClass.setText("+  New class");
                newClass.getStyleClass().remove("new-class-open");
            } else {
                boolean stacked = classColumns instanceof VBox;
                form.setStyle(stacked ? "-fx-max-width: infinity;" : "");
                form.setPrefWidth(stacked ? Region.USE_COMPUTED_SIZE : 335);
                form.setMinWidth(stacked ? 0 : 335);
                classColumns.getChildren().add(0, form);
                newClass.setText("×  Close");
                newClass.getStyleClass().add("new-class-open");
            }
            relayout.run();
        });
        return new VBox(16, toolbar, columns);
    }

    private VBox createClassForm() {
        TextField title = new TextField();
        title.setPromptText("e.g. Java Basics");
        ComboBox<String> subject = choice(store.subjects(), null);
        subject.getItems().add(OTHER_SUBJECT);
        subject.setPromptText("Select subject");
        TextField newSubject = new TextField();
        newSubject.setPromptText("e.g. Discrete Math");
        VBox newSubjectField = field("New subject name", newSubject);
        newSubjectField.managedProperty().bind(newSubjectField.visibleProperty());
        newSubjectField.visibleProperty().bind(subject.valueProperty().isEqualTo(OTHER_SUBJECT));

        FlowPane days = new FlowPane(4, 4);
        List<ToggleButton> dayButtons = new ArrayList<>();
        for (String day : DAY_NAMES) {
            ToggleButton button = new ToggleButton(day);
            dayButtons.add(button);
            days.getChildren().add(button);
        }
        TextField start = new TextField("15:00");
        TextField end = new TextField("17:00");
        start.setPrefColumnCount(5);
        end.setPrefColumnCount(5);
        HBox times = new HBox(8, field("Start", start), field("End", end));
        HBox.setHgrow(times.getChildren().get(0), Priority.ALWAYS);
        HBox.setHgrow(times.getChildren().get(1), Priority.ALWAYS);

        Spinner<Integer> seats = new Spinner<>(2, 50, 5);
        TextField rate = new TextField();
        rate.setPromptText("PHP");
        HBox capacity = new HBox(10, field("Max tutees", seats), field("Rate / tutee (₱)", rate));

        ComboBox<String> platform = choice(List.of("Google Meet", "Zoom", FACE_TO_FACE), "Google Meet");
        TextField link = new TextField();
        VBox linkField = field("Classroom link", link);
        Runnable syncLocation = () -> locationField(linkField, link, platform.getValue());
        platform.valueProperty().addListener((observable, oldValue, newValue) -> syncLocation.run());
        syncLocation.run();
        TextField chat = new TextField();
        chat.setPromptText("https://m.me/j/... or Discord invite (optional)");

        Button create = action("Create class", () -> {
            List<String> selectedDays = dayButtons.stream()
                    .filter(ToggleButton::isSelected)
                    .map(ButtonBase::getText)
                    .toList();
            if (title.getText().isBlank() || subject.getValue() == null || selectedDays.isEmpty()) {
                throw new IllegalArgumentException("Enter a title, subject and at least one day.");
            }
            LocalTime from = parseTime(start.getText());
            LocalTime to = parseTime(end.getText());
            if (!to.isAfter(from)) {
                throw new IllegalArgumentException("End time must follow start time.");
            }
            // The subject is only added once everything else is valid, so a failed try leaves nothing behind.
            boolean isNew = OTHER_SUBJECT.equals(subject.getValue());
            String subjectName = isNew ? store.cleanSubject(newSubject.getText()) : subject.getValue();
            Course course = store.course(subjectName);
            TutoringClass group = new TutoringClass(UUID.randomUUID().toString(), tutor, course,
                    seats.getValue(), price(rate));
            applyLocation(group, platform.getValue(), link.getText(), chat.getText());
            group.setSchedule(selectedDays.stream().map(TutorDashboard::dayOf).toList(), from, to);

            String name = title.getText().trim();
            if (isNew) store.addSubject(newSubject.getText());
            tutor.addCourse(course); // so learners can also find this tutor under Find a tutor
            store.listings.add(new DemoStore.Listing(name, course, tutor, platform.getValue(), group,
                    DemoStore.bannerKey(subjectName)));
            show(0);
            Notice.success(shell, "“" + name + "” is live. Learners can find it in Browse classes.");
        });
        create.getStyleClass().add("primary");

        VBox form = card("Create a class",
                field("Class title", title),
                field("Subject", subject),
                newSubjectField,
                field("Schedule", days),
                times,
                capacity,
                field("Platform", platform),
                linkField,
                field("Class chat link", chat),
                create);
        form.getStyleClass().add("class-form");
        form.setPrefWidth(335);
        return form;
    }

    /** One row per running class: photo, name and status, schedule, seats and a Manage button. */
    private VBox myClassesCard() {
        VBox active = card("My classes");
        for (DemoStore.Listing listing : store.listings) {
            TutoringClass model = listing.model();
            if (listing.tutor() != tutor || model.getStatus() == ClassStatus.CANCELLED) {
                continue;
            }
            Label name = new Label(listing.title());
            name.getStyleClass().add("row-title");
            int held = model.getMeetingsDone();
            String state = model.isLive() ? "● LIVE" : model.isFull() ? "FULL" : "RUNNING";
            Label status = new Label(state + (held > 0 ? " · " + held + " DONE" : ""));
            status.getStyleClass().add("status-pill");
            status.setMinWidth(Region.USE_PREF_SIZE);
            VBox nameAndStatus = new VBox(3, name, status);
            name.setWrapText(true);
            name.setMinHeight(Region.USE_PREF_SIZE);
            // The name column takes the spare space, and its title wraps when there is little of it.
            nameAndStatus.setPrefWidth(145);
            HBox.setHgrow(nameAndStatus, Priority.ALWAYS);

            Label schedule = new Label(listing.schedule().replace(" · ", "\n"));
            // Wide enough for "12:00 PM–12:00 PM"; wraps instead of cutting off when space is tight.
            schedule.setPrefWidth(150);
            schedule.setMinWidth(95);
            schedule.setWrapText(true);
            schedule.setMinHeight(Region.USE_PREF_SIZE);
            Label occupancy = new Label(model.getParticipants().size() + "/" + model.getMaxCapacity());
            occupancy.setPrefWidth(50);
            occupancy.setMinWidth(Region.USE_PREF_SIZE);
            Button manage = action("Manage", () -> manageClass(listing));
            manage.setMinWidth(Region.USE_PREF_SIZE);

            Node thumb = coverThumb(listing.bannerKey(), 120, 68);
            HBox row = new HBox(14, thumb, nameAndStatus, schedule, occupancy, manage);
            row.setAlignment(Pos.CENTER_LEFT);
            row.getStyleClass().add("class-row");
            // On phones: picture and name, then schedule and seats, then the button.
            active.getChildren().add(new StackingRow(row, shell.widthProperty(), Responsive.PHONE, () -> List.of(
                    new HBox(12, thumb, nameAndStatus),
                    new HBox(12, schedule, hSpacer(), occupancy),
                    new HBox(manage))));
        }
        if (active.getChildren().size() == 1) {
            active.getChildren().add(empty("No classes yet", "Click + New class to create your first one."));
        }
        return active;
    }

    private VBox joinRequestsCard() {
        VBox requestsCard = card("Join requests");
        for (DemoStore.JoinRequest request : store.joinRequests) {
            if (request.listing.tutor() != tutor || request.status != DemoStore.JoinStatus.PENDING) {
                continue;
            }
            Label name = new Label(request.learner.getName());
            name.getStyleClass().add("row-title");
            VBox info = new VBox(3, name);
            if (!request.message.isBlank()) info.getChildren().add(wrapping(request.message));
            info.getChildren().add(wrapping(request.listing.title()));
            HBox.setHgrow(info, Priority.ALWAYS);
            Button accept = action("Accept", () -> {
                store.accept(request);
                show(0);
                acceptedNotice(request);
            });
            Button decline = action("Decline", () -> {
                store.decline(request);
                show(0);
                declinedNotice(request);
            });
            accept.setMinWidth(Region.USE_PREF_SIZE);
            decline.setMinWidth(Region.USE_PREF_SIZE);
            HBox row = new HBox(10, info, accept, decline);
            row.setAlignment(Pos.CENTER_LEFT);
            row.getStyleClass().add("class-row");
            requestsCard.getChildren().add(stacking(row));
        }
        if (requestsCard.getChildren().size() == 1) {
            requestsCard.getChildren().add(new Label("No new requests"));
        }
        return requestsCard;
    }

    // =====================================================================
    // Manage class page (opened from "Manage" on My Classes)
    // =====================================================================

    private void manageClass(DemoStore.Listing listing) {
        VBox students = studentsCard(listing);
        VBox meetings = meetingsCard(listing.model());
        students.setMaxWidth(Double.MAX_VALUE);
        meetings.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(students, Priority.ALWAYS);
        HBox.setHgrow(meetings, Priority.ALWAYS);
        HBox columns = new HBox(18, students, meetings);
        columns.getStyleClass().add("detail-columns");

        VBox content = new VBox(18, editClassSection(listing),
                new StackingRow(columns, shell.widthProperty(), 1000, null));
        showDetail(classHero(listing), content);
    }

    /**
     * Left card: next meeting, Start/End session, the student list with attendance toggles,
     * then Cancel meeting and End class.
     */
    private VBox studentsCard(DemoStore.Listing listing) {
        TutoringClass model = listing.model();
        boolean takenDown = !model.isRunning();
        boolean live = model.isLive();
        boolean hasStudents = !model.getParticipants().isEmpty();
        LocalDate due = model.meetingDue(LocalDate.now());

        VBox card = card("Students · " + model.getParticipants().size());
        card.getChildren().add(meetingStatusLabel(model, due, takenDown));

        // Attendance toggles are filled in below, but the Start/End button needs them first.
        List<ToggleButton> attendance = new ArrayList<>();
        card.getChildren().add(sessionButton(listing, due, attendance, takenDown));
        if (!live && hasStudents && !takenDown) {
            Label hint = new Label("Attendance opens once the session starts.");
            hint.getStyleClass().add("edit-class-hint");
            card.getChildren().add(hint);
        }

        if (hasStudents) {
            Label rosterTitle = new Label("STUDENTS");
            rosterTitle.getStyleClass().add("past-runs-title");
            card.getChildren().add(rosterTitle);
        } else {
            card.getChildren().add(wrapping("No students yet. Accept join requests to start holding meetings."));
        }
        for (Learner learner : model.getParticipants()) {
            ToggleButton present = new ToggleButton("Present");
            present.setSelected(true);
            present.setUserData(learner);
            present.selectedProperty().addListener(
                    (observable, wasPresent, isPresent) -> present.setText(isPresent ? "Present" : "Absent"));
            present.setDisable(takenDown || !live);
            attendance.add(present);

            Button remove = action("Remove", () -> {
                if (Dialogs.confirm("Remove " + learner.getName() + " from " + listing.title() + "?")) {
                    store.removeFromClass(listing, learner);
                    manageClass(listing);
                }
            });
            // Removing someone mid-session would leave the session with nobody to log, so wait until it ends.
            remove.setDisable(takenDown || live);

            present.setMinWidth(Region.USE_PREF_SIZE);
            remove.setMinWidth(Region.USE_PREF_SIZE);
            HBox row = new HBox(12, new Label(learner.getName()), hSpacer(), present, remove);
            row.setAlignment(Pos.CENTER_LEFT);
            card.getChildren().add(row);
        }

        card.getChildren().add(new HBox(8, cancelMeetingButton(listing, due), endClassButton(listing)));
        return card;
    }

    /** "Next meeting: …", "● LIVE · …", or a taken-down notice. */
    private static Label meetingStatusLabel(TutoringClass model, LocalDate due, boolean takenDown) {
        String text;
        if (takenDown) {
            text = "This class was taken down by an administrator.";
        } else if (model.isLive()) {
            text = "●  LIVE · " + dayOnly(model, model.getLiveDate())
                    + " · started " + CLOCK.format(model.getLiveSince()) + " · students can join now";
        } else {
            text = "Next meeting: " + model.formatMeeting(due) + " · students can join once you start it";
        }
        Label label = new Label(text);
        label.getStyleClass().add(model.isLive() ? "meeting-live" : "meeting-due");
        label.setWrapText(true);
        return label;
    }

    /** "Wed, Dec 2 · 3:00 PM–5:00 PM" → "Wed, Dec 2" */
    private static String dayOnly(TutoringClass model, LocalDate date) {
        return model.formatMeeting(date).split(" · ")[0];
    }

    /** One main button: Start session opens the class to students; End session logs the meeting. */
    private Button sessionButton(DemoStore.Listing listing, LocalDate due,
                                 List<ToggleButton> attendance, boolean takenDown) {
        TutoringClass model = listing.model();
        boolean live = model.isLive();
        Button button = action(live ? "■  End session" : "▶  Start session", () -> {
            if (!model.isLive()) {
                model.startSession(due, LocalDateTime.now());
                manageClass(listing);
                Notice.success(shell, "Session started. Students can now join the video call. "
                        + "Mark who's present, then End session.");
                return;
            }
            List<Learner> attended = attendance.stream()
                    .filter(ToggleButton::isSelected)
                    .map(toggle -> (Learner) toggle.getUserData())
                    .toList();
            LocalDate day = model.getLiveDate();
            model.endSession(attended, "");
            manageClass(listing);
            Notice.success(shell, "Session on " + dayOnly(model, day) + " ended · " + attended.size() + " present.");
        });
        button.getStyleClass().add(live ? "end-session" : "primary");
        button.setMaxWidth(Double.MAX_VALUE);
        button.setDisable(takenDown || model.getParticipants().isEmpty());
        return button;
    }

    private Button cancelMeetingButton(DemoStore.Listing listing, LocalDate due) {
        TutoringClass model = listing.model();
        String dueDay = due == null ? "" : dayOnly(model, due);
        Button button = action("Cancel " + (due == null ? "meeting" : dueDay), () -> {
            if (Dialogs.confirm("Cancel the meeting on " + dueDay + "? "
                    + "The class carries on and the next meeting moves forward.")) {
                model.cancelMeeting(due);
                manageClass(listing);
                Notice.success(shell, "Meeting on " + dueDay + " cancelled. Next: "
                        + model.formatMeeting(model.meetingDue(LocalDate.now())) + ".");
            }
        });
        button.setDisable(!model.isRunning() || due == null || model.isLive());
        return button;
    }

    /** Ends the run for the current group of students; history and ratings stay. */
    private Button endClassButton(DemoStore.Listing listing) {
        TutoringClass model = listing.model();
        Button button = action("End class", () -> {
            if (Dialogs.confirm(endClassMessage(listing))) {
                store.endRun(listing);
                manageClass(listing);
                Notice.success(shell, "Class ended for this group. " + listing.title() + " is open for new students.");
            }
        });
        button.getStyleClass().add("end-class");
        boolean nothingToEnd = model.getParticipants().isEmpty() && model.getMeetings().isEmpty();
        button.setDisable(!model.isRunning() || model.isLive() || nothingToEnd);
        return button;
    }

    /** End class confirmation, worded for 0, 1 or several students. */
    private static String endClassMessage(DemoStore.Listing listing) {
        TutoringClass model = listing.model();
        List<Learner> students = model.getParticipants();
        int held = model.getMeetingsDone();
        String start = "End " + listing.title() + " for this group? ";
        if (students.isEmpty()) {
            String history = held == 0 ? "No meetings were held, so the class just starts fresh"
                    : "This group's " + plural(held, "meeting") + " will move to History, and the class stays open";
            return start + "No students are enrolled right now. " + history + " for new students.";
        }
        if (students.size() == 1) {
            String name = students.get(0).getName();
            return start + name + " will be removed so you can start fresh with new students. "
                    + "Past meetings and ratings stay in History, and " + name + " can still rate the class.";
        }
        return start + "All " + students.size() + " students will be removed so you can start fresh with new ones. "
                + "Past meetings and ratings stay in History, and these students can still rate the class.";
    }

    /** Right card: this group's meetings (newest first), then a line per past group. */
    private VBox meetingsCard(TutoringClass model) {
        VBox card = card("Meetings · " + model.getMeetingsDone() + " done");
        List<ClassMeeting> meetings = new ArrayList<>(model.getMeetings());
        Collections.reverse(meetings);
        for (ClassMeeting meeting : meetings) {
            Label date = new Label(model.formatMeeting(meeting.getDate()));
            date.getStyleClass().add("row-title");
            String outcome = meeting.isDone()
                    ? "Done · " + meeting.getAttendees().size() + "/" + model.getParticipants().size() + " present"
                    : "Cancelled";
            Label result = new Label(outcome);
            result.getStyleClass().add(meeting.isDone() ? "meeting-done" : "meeting-skipped");
            HBox row = new HBox(10, date, hSpacer(), result);
            row.setAlignment(Pos.CENTER_LEFT);
            row.getStyleClass().add("class-row");
            card.getChildren().add(stacking(row));
        }
        if (meetings.isEmpty()) {
            card.getChildren().add(new Label("No meetings logged yet."));
        }

        if (!model.getPastRuns().isEmpty()) {
            Label pastTitle = new Label("PAST GROUPS");
            pastTitle.getStyleClass().add("past-runs-title");
            card.getChildren().add(pastTitle);
            List<ClassRun> runs = new ArrayList<>(model.getPastRuns());
            Collections.reverse(runs);
            for (ClassRun run : runs) {
                card.getChildren().add(new Label(runSummary(model, run)));
            }
        }
        return card;
    }

    /** "✎ Edit class" bar; opening it shows the schedule, classroom info and delete cards. */
    private VBox editClassSection(DemoStore.Listing listing) {
        FlowPane editPanel = new FlowPane(18, 18,
                scheduleEditor(listing, !listing.model().isRunning()),
                seatsEditor(listing, !listing.model().isRunning()),
                classroomInfoCard(listing),
                deleteClassCard(listing));
        editPanel.getStyleClass().add("edit-class-panel");
        Responsive.grid(editPanel, 1);

        Button toggle = new Button();
        toggle.getStyleClass().add("edit-class-toggle");
        Label hint = new Label("Schedule, seats, platform, links, or delete the class");
        hint.getStyleClass().add("edit-class-hint");
        HBox bar = new HBox(12, toggle, hint);
        bar.setAlignment(Pos.CENTER_LEFT);
        VBox section = new VBox(14, stacking(bar));
        section.getStyleClass().add("edit-class-section");

        Runnable render = () -> {
            boolean open = editingListing == listing;
            toggle.setText(open ? "▴  Hide class details" : "✎  Edit class");
            if (open && !section.getChildren().contains(editPanel)) {
                section.getChildren().add(editPanel);
            } else if (!open) {
                section.getChildren().remove(editPanel);
            }
            section.pseudoClassStateChanged(PseudoClass.getPseudoClass("open"), open);
        };
        toggle.setOnAction(event -> {
            editingListing = editingListing == listing ? null : listing;
            render.run();
        });
        render.run();
        return section;
    }

    private VBox classroomInfoCard(DemoStore.Listing listing) {
        TutoringClass model = listing.model();
        ComboBox<String> platform = choice(List.of("Google Meet", "Zoom", "Discord", FACE_TO_FACE), listing.platform());
        TextField link = new TextField();
        VBox linkField = field("Classroom link", link);
        TextField chat = new TextField(model.getChatLink());
        chat.setPromptText("https://m.me/j/... or Discord invite (optional)");
        Runnable syncLocation = () -> {
            locationField(linkField, link, platform.getValue());
            link.setText(isFaceToFace(platform.getValue()) ? model.getAddress() : model.getClassroomLink());
        };
        platform.valueProperty().addListener((observable, oldValue, newValue) -> syncLocation.run());
        syncLocation.run();

        Button save = action("Save details", () -> {
            applyLocation(model, platform.getValue(), link.getText(), chat.getText());
            manageClass(listing);
            Notice.success(shell, "Classroom details saved.");
        });
        save.getStyleClass().add("blue-action");

        Label note = wrapping("AraLinks stores the meeting details — "
                + "the class itself happens on the platform or at the address.");
        return card("Classroom info", note, field("Platform", platform), linkField, field("Class chat link", chat), save);
    }

    private VBox deleteClassCard(DemoStore.Listing listing) {
        Button delete = action("Delete class", () -> {
            if (Dialogs.confirm("Delete " + listing.title() + " permanently? It disappears for you and your students, "
                    + "and pending join requests are dropped. Ratings you've already received stay on your profile.")) {
                store.deleteListing(listing);
                show(0);
                Notice.success(shell, listing.title() + " was deleted.");
            }
        });
        delete.getStyleClass().add("danger-action");
        Label hint = new Label("Removes this class for good. To start over with new students, use End class instead.");
        hint.setWrapText(true);
        VBox card = card("Delete class", hint, delete);
        card.getStyleClass().add("danger-zone");
        return card;
    }

    /** Full-width banner at the top of the Manage page: class photo, title, schedule, seats and rating. */
    private Node classHero(DemoStore.Listing listing) {
        TutoringClass model = listing.model();
        StackPane hero = coverBanner(listing.bannerKey(), 240, 24);
        hero.getStyleClass().add("class-hero");
        Region shade = new Region();
        shade.getStyleClass().add("class-hero-shade");

        Label category = new Label("GROUP CLASS  ·  " + listing.course().getName().toUpperCase());
        category.getStyleClass().add("class-hero-category");
        Label title = new Label(listing.title());
        title.setWrapText(true);
        title.getStyleClass().add("class-hero-title");
        Label schedule = new Label(listing.schedule() + "  ·  " + listing.platform());
        schedule.getStyleClass().add("class-hero-meta");

        FlowPane chips = new FlowPane(8, 8,
                heroChip(model.getParticipants().size() + "/" + model.getMaxCapacity() + " students"),
                heroChip(plural(model.getTotalMeetingsDone(), "meeting") + " held"),
                heroChip(classRatingText(model)));
        if (model.getRunNumber() > 1) {
            chips.getChildren().add(heroChip("Group " + model.getRunNumber()));
        }
        if (model.isLive()) {
            Label live = heroChip("●  LIVE NOW");
            live.getStyleClass().add("class-hero-live");
            chips.getChildren().add(0, live);
        }

        chips.setMinWidth(0);
        VBox text = new VBox(10, category, title, schedule, chips);
        text.setMaxWidth(640);
        StackPane.setAlignment(text, Pos.CENTER_LEFT);
        StackPane.setMargin(text, new Insets(26, 30, 26, 30));
        hero.getChildren().addAll(shade, text);
        return hero;
    }

    /** "★ 4.5 · 2 reviews", or "No ratings yet". */
    private String classRatingText(TutoringClass model) {
        List<Review> reviews = store.reviews.stream()
                .filter(review -> review.getTutoringClass() == model)
                .toList();
        if (reviews.isEmpty()) {
            return "No ratings yet";
        }
        double average = reviews.stream().mapToInt(Review::getRating).average().orElse(0);
        return String.format("★ %.1f · %s", average, plural(reviews.size(), "review"));
    }

    private static Label heroChip(String text) {
        Label chip = new Label(text);
        chip.getStyleClass().add("class-hero-chip");
        return chip;
    }

    private void showDetail(Node header, Node content) {
        Button back = action("← MY CLASSES", () -> show(0));
        VBox main = new VBox(18, back, header, content);
        main.getStyleClass().add("detail-main");
        main.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(main, Priority.ALWAYS);
        // No "Up next" here: the class page already shows its own next meeting.
        HBox layout = new HBox(28, main);
        layout.getStyleClass().add("canvas");
        ScrollPane scroll = new ScrollPane(layout);
        scroll.setFitToWidth(true);
        shell.setCenter(scroll);
    }

    // =====================================================================
    // Requests page: Pending and Accepted tabs
    // =====================================================================

    private Node requests() {
        long pendingCount = pendingRequestCount();
        long enrolledStudents = store.listings.stream()
                .filter(listing -> listing.tutor() == tutor && listing.model().getStatus() != ClassStatus.CANCELLED)
                .mapToLong(listing -> listing.model().getParticipants().size())
                .sum();
        long scheduledSessions = store.sessions.stream()
                .filter(session -> session.getTutor() == tutor && session.getStatus() == SessionStatus.SCHEDULED)
                .count();
        long acceptedCount = enrolledStudents + scheduledSessions;

        Button pendingTab = action("Pending" + (pendingCount > 0 ? "  " + pendingCount : ""), () -> {
            showAcceptedRequests = false;
            show(1);
        });
        Button acceptedTab = action("Accepted" + (acceptedCount > 0 ? "  " + acceptedCount : ""), () -> {
            showAcceptedRequests = true;
            show(1);
        });
        (showAcceptedRequests ? acceptedTab : pendingTab).getStyleClass().add("selected");
        HBox tabs = new HBox(8, pendingTab, acceptedTab);
        tabs.getStyleClass().add("request-tabs");
        return new VBox(18, tabs, showAcceptedRequests ? acceptedRequests() : pendingRequests());
    }
    /** Pending tab: join requests grouped by class, then private session requests. */
    private Node pendingRequests() {
        VBox classList = new VBox(13), privateList = new VBox(13);
        for (DemoStore.Listing listing : store.listings) {
            if (listing.tutor() != tutor) continue;
            List<DemoStore.JoinRequest> waiting = store.joinRequests.stream()
                    .filter(r -> r.listing == listing && r.status == DemoStore.JoinStatus.PENDING).toList();
            if (waiting.isEmpty()) continue;
            VBox group = classGroup(listing);
            for (DemoStore.JoinRequest request : waiting) {
                Label name = new Label(request.learner.getName());
                name.getStyleClass().add("row-title");
                VBox info = new VBox(3, name);
                if (!request.message.isBlank()) info.getChildren().add(wrapping(request.message));
                HBox.setHgrow(info, Priority.ALWAYS);
                Button accept = action("Accept", () -> {
                    store.accept(request);
                    show(1);
                    acceptedNotice(request);
                });
                Button decline = action("Decline", () -> {
                    store.decline(request);
                    show(1);
                    declinedNotice(request);
                });
                accept.setMinWidth(Region.USE_PREF_SIZE);
                decline.setMinWidth(Region.USE_PREF_SIZE);
                HBox row = new HBox(10, info, accept, decline);
                row.setAlignment(Pos.CENTER_LEFT);
                row.getStyleClass().add("class-row");
                group.getChildren().add(stacking(row));
            }
            classList.getChildren().add(group);
        }
        for (Request request : store.privateRequests) {
            if (request.getTutor() != tutor || !request.isPending()) continue;
            VBox row = card(request.getLearner().getName(), wrapping(request.getDetails()));
            if (!request.getMessage().isBlank()) row.getChildren().add(wrapping("“" + request.getMessage() + "”"));
            row.getChildren().add(new HBox(8,
                    action("Accept", () -> {
                        // Today only if the session hasn't started yet; otherwise the same weekday next week.
                        LocalDate today = LocalDate.now();
                        boolean laterToday = today.getDayOfWeek() == request.getDay()
                                && LocalTime.now().isBefore(request.getStart());
                        LocalDate date = laterToday ? today : today.with(TemporalAdjusters.next(request.getDay()));
                        try {
                            TutoringSession accepted = tutor.acceptRequest(request, UUID.randomUUID().toString(), date);
                            // Demo meeting link so the learner's Join button has somewhere to go; editable later.
                            accepted.setMeeting("Google Meet", "https://meet.google.com/aralinks-"
                                    + UUID.randomUUID().toString().substring(0, 8), "");
                            store.sessions.add(accepted);
                        }
                        catch (Exception error) { throw new IllegalStateException(error.getMessage(), error); }
                        show(1);
                    }),
                    action("Decline", () -> {
                        try { tutor.declineRequest(request); }
                        catch (Exception error) { throw new IllegalStateException(error.getMessage(), error); }
                        show(1);
                    })));
            privateList.getChildren().add(row);
        }
        long classPending = store.joinRequests.stream().filter(r -> r.listing.tutor() == tutor
                && r.status == DemoStore.JoinStatus.PENDING).count();
        long privatePending = privateList.getChildren().size();
        if (classList.getChildren().isEmpty())
            classList.getChildren().add(empty("No class requests yet", "Learners asking to join your group classes appear here."));
        if (privateList.getChildren().isEmpty())
            privateList.getChildren().add(empty("No private session requests yet", "One-on-one tutoring requests appear here."));
        return new VBox(22, requestSection("Class join requests", classPending, classList),
                requestSection("Private session requests", privatePending, privateList));
    }

    /** Accepted tab: enrolled learners grouped by class (removable), then scheduled private sessions. */
    private Node acceptedRequests() {
        VBox classList = new VBox(13), privateList = new VBox(13);
        for (DemoStore.Listing listing : store.listings) {
            TutoringClass model = listing.model();
            if (listing.tutor() != tutor || model.getParticipants().isEmpty()
                    || model.getStatus() == ClassStatus.CANCELLED) continue;
            boolean editable = (model.getStatus() == ClassStatus.OPEN
                    || model.getStatus() == ClassStatus.FULL) && !model.isLive();
            VBox group = classGroup(listing);
            List<CheckBox> picks = new ArrayList<>();
            Button remove = action("Remove selected", () -> {
                List<Learner> chosen = new ArrayList<>();
                for (CheckBox pick : picks) if (pick.isSelected()) chosen.add((Learner) pick.getUserData());
                String who = chosen.size() == 1 ? chosen.get(0).getName() : chosen.size() + " students";
                if (Dialogs.confirm("Remove " + who + " from " + listing.title() + "?")) {
                    chosen.forEach(learner -> store.removeFromClass(listing, learner));
                    show(1);
                }
            });
            remove.getStyleClass().add("remove-selected");
            remove.setDisable(true);
            for (Learner learner : model.getParticipants()) {
                CheckBox pick = new CheckBox(learner.getName());
                pick.setUserData(learner);
                pick.getStyleClass().add("student-pick");
                pick.setDisable(!editable);
                pick.selectedProperty().addListener((observable, was, now) ->
                        remove.setDisable(picks.stream().noneMatch(CheckBox::isSelected)));
                picks.add(pick);
                HBox row = new HBox(pick);
                row.setAlignment(Pos.CENTER_LEFT);
                row.getStyleClass().add("class-row");
                group.getChildren().add(row);
            }
            if (editable) {
                HBox footer = new HBox(remove);
                footer.setAlignment(Pos.CENTER_RIGHT);
                group.getChildren().add(footer);
            } else {
                group.getChildren().add(new Label(model.isLive()
                        ? "A session is running. End it before removing students."
                        : "This class has ended, so its students can no longer be removed."));
            }
            classList.getChildren().add(group);
        }
        for (TutoringSession session : store.sessions) {
            if (session.getTutor() != tutor
                    || session.getStatus() != SessionStatus.SCHEDULED) continue;
            privateList.getChildren().add(privateSessionCard(session));
        }
        if (classList.getChildren().isEmpty())
            classList.getChildren().add(empty("No students enrolled yet", "Students you accept appear here, grouped by class."));
        if (privateList.getChildren().isEmpty())
            privateList.getChildren().add(empty("No private sessions scheduled", "Accepted one-on-one requests appear here."));
        return new VBox(22, requestSection("Enrolled students", 0, classList),
                requestSection("Private sessions", 0, privateList));
    }

    private void acceptedNotice(DemoStore.JoinRequest request) {
        Notice.success(shell, request.learner.getName() + " joined " + request.listing.title()
                + ". See them under Requests → Accepted.");
    }
    private void declinedNotice(DemoStore.JoinRequest request) {
        Notice.success(shell, "Declined " + request.learner.getName() + "'s request.");
    }

    /** History row: square class photo on the left, then the class title, rating, students and creation date. */
    private Node historyBanner(DemoStore.Listing item) {
        TutoringClass model = item.model();
        Label subject = new Label(item.course().getName().toUpperCase());
        subject.getStyleClass().add("history-subject");
        Label name = new Label(item.title());
        name.getStyleClass().add("history-title");
        name.setWrapText(true);
        List<Review> classReviews = store.reviews.stream()
                .filter(review -> review.getTutoringClass() == model).toList();
        String rating = classReviews.isEmpty() ? "No ratings yet" : String.format("★ %.1f · %d %s",
                classReviews.stream().mapToInt(Review::getRating).average().orElse(0),
                classReviews.size(), classReviews.size() == 1 ? "review" : "reviews");
        Label ratingLabel = new Label(rating);
        ratingLabel.getStyleClass().add("history-rating");
        VBox text = new VBox(3, subject, name, ratingLabel);
        int students = model.getParticipants().size();
        Label details = new Label(students + (students == 1 ? " student" : " students") + " · created "
                + DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.ENGLISH).format(model.getCreatedOn()));
        details.getStyleClass().add("history-run");
        text.getChildren().add(details);
        HBox.setHgrow(text, Priority.ALWAYS);
        StackPane banner = coverBanner(item.bannerKey(), 132, 16);
        banner.getStyleClass().add("history-banner");
        Region shade = new Region();
        shade.getStyleClass().add("banner-shade");
        StackPane.setAlignment(text, Pos.CENTER_LEFT);
        StackPane.setMargin(text, new Insets(16, 20, 16, 20));
        banner.getChildren().addAll(shade, text);
        return banner;
    }

    /**
     * A full-width class banner: the photo is cropped to the banner's shape ("cover"), never squashed,
     * and re-cropped whenever the width changes. Callers lay their own text over it.
     */
    private static StackPane coverBanner(String bannerKey, double height, double radius) {
        StackPane banner = new StackPane();
        banner.setMinHeight(height); // taller when its text needs more lines
        banner.setMaxWidth(Double.MAX_VALUE);
        var url = TutorDashboard.class.getResource("/background-cards/" + bannerKey + ".png");
        if (url != null) {
            Image photo = new Image(url.toExternalForm());
            ImageView art = new ImageView(photo);
            art.setSmooth(true);
            art.setManaged(false);
            Runnable cover = () -> fitCover(art, photo, banner.getWidth(), banner.getHeight());
            banner.widthProperty().addListener((o, a, b) -> cover.run());
            banner.heightProperty().addListener((o, a, b) -> cover.run());
            banner.getChildren().add(art);
        } else {
            banner.getChildren().add(plainBanner());
        }
        Rectangle clip = new Rectangle();
        clip.setArcWidth(radius);
        clip.setArcHeight(radius);
        clip.widthProperty().bind(banner.widthProperty());
        clip.heightProperty().bind(banner.heightProperty());
        banner.setClip(clip);
        return banner;
    }
    /** A fixed-size rounded thumbnail of the class photo, cropped to fit (used in list rows). */
    private static Node coverThumb(String bannerKey, double width, double height) {
        ImageView view = new ImageView();
        var url = TutorDashboard.class.getResource("/background-cards/" + bannerKey + ".png");
        if (url != null) {
            Image photo = new Image(url.toExternalForm());
            view.setImage(photo);
            fitCover(view, photo, width, height);
        }
        view.setSmooth(true);
        Rectangle clip = new Rectangle(width, height);
        clip.setArcWidth(16);
        clip.setArcHeight(16);
        view.setClip(clip);
        StackPane frame = new StackPane(view);
        frame.setMinSize(width, height);
        frame.setMaxSize(width, height);
        frame.getStyleClass().add("history-thumb");
        if (url == null) {
            view.setClip(null);
            Region plain = plainBanner();
            plain.setClip(clip);
            frame.getChildren().setAll(plain);
        }
        return frame;
    }

    /** The brand-colored background shown when a subject has no photo. */
    private static Region plainBanner() {
        Region plain = new Region();
        plain.getStyleClass().add("plain-banner");
        return plain;
    }

    /** Crops the photo (centred) to the w×h shape and scales it to fill exactly that size. */
    private static void fitCover(ImageView view, Image photo, double w, double h) {
        if (w <= 0 || h <= 0) return;
        double pw = photo.getWidth(), ph = photo.getHeight();
        double cropW = pw, cropH = pw * h / w;
        if (cropH > ph) { cropH = ph; cropW = ph * w / h; }
        view.setViewport(new Rectangle2D((pw - cropW) / 2, (ph - cropH) / 2, cropW, cropH));
        view.setFitWidth(w);
        view.setFitHeight(h);
    }

    /** A Requests-page card for one class, headed by its photo, subject, title and seats. */
    private static VBox classGroup(DemoStore.Listing listing) {
        Label subject = new Label(listing.course().getName().toUpperCase());
        subject.getStyleClass().add("history-subject");
        Label title = new Label(listing.title());
        title.getStyleClass().add("history-title");
        title.setWrapText(true);
        Label seats = seatsLabel(listing);
        seats.getStyleClass().add("history-run");
        StackPane header = coverBanner(listing.bannerKey(), 104, 16);
        header.getStyleClass().add("class-group-header");
        Region shade = new Region();
        shade.getStyleClass().add("banner-shade");
        VBox text = new VBox(3, subject, title, seats);
        StackPane.setAlignment(text, Pos.CENTER_LEFT);
        StackPane.setMargin(text, new Insets(14, 18, 14, 18));
        header.getChildren().addAll(shade, text);
        VBox group = new VBox(10, header);
        group.getStyleClass().addAll("panel", "class-group");
        return group;
    }

    /** e.g. "Ended Nov 30 · 5 meetings · 4 students" */
    private static String runSummary(TutoringClass model, ClassRun run) {
        int held = run.getMeetingsDone(), members = run.getMembers().size();
        return "Ended " + model.formatMeeting(run.getEndedOn()).split(" · ")[0].replaceFirst("^\\w+, ", "")
                + " · " + held + (held == 1 ? " meeting" : " meetings") + " · " + members + (members == 1 ? " student" : " students");
    }

    /** Accepted private session: details, Start/End session (same flow as classes) and editable links. */
    private Node privateSessionCard(TutoringSession session) {
        boolean live = session.isLive();
        DateTimeFormatter clock = DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH);
        Label state = new Label(live ? "●  LIVE · started " + clock.format(session.getLiveSince()) + " · "
                + session.getLearner().getName() + " can join now"
                : session.getLearner().getName() + " can join once you start the session");
        state.getStyleClass().add(live ? "meeting-live" : "meeting-due");
        state.setWrapText(true);
        Label where = new Label(session.getPlatform() + (session.getMeetingLink().isBlank()
                ? " · no call link yet" : " · " + session.getMeetingLink()));
        where.getStyleClass().add("history-run");
        Button main = action(live ? "■  End session" : "▶  Start session", () -> {
            if (!session.isLive()) {
                session.startSession(LocalDateTime.now());
                show(1);
                Notice.success(shell, "Session started. " + session.getLearner().getName() + " can now join the call.");
            } else {
                tutor.completeSession(session);
                show(1);
                Notice.success(shell, "Session completed. It's now in History, and "
                        + session.getLearner().getName() + " can rate it.");
            }
        });
        main.getStyleClass().add(live ? "end-session" : "primary");
        main.setMaxWidth(Double.MAX_VALUE);

        ComboBox<String> platform = choice(List.of("Google Meet", "Zoom", "Discord"), session.getPlatform());
        TextField link = new TextField(session.getMeetingLink());
        link.setPromptText("https://meet.google.com/...");
        TextField chat = new TextField(session.getChatLink());
        chat.setPromptText("https://m.me/j/... (optional)");
        Button save = action("Save links", () -> {
            try { session.setMeeting(platform.getValue(), link.getText(), chat.getText()); }
            catch (InvalidLinkException error) { throw new IllegalArgumentException(error.getMessage(), error); }
            show(1);
            Notice.success(shell, "Session links saved.");
        });
        save.getStyleClass().add("blue-action");
        VBox editor = new VBox(10, field("Platform", platform), field("Video call link", link),
                field("Chat link", chat), save);
        Button editLinks = new Button("✎  Edit links");
        editLinks.setOnAction(event -> {
            VBox card = (VBox) editLinks.getParent().getParent();
            if (card.getChildren().remove(editor)) editLinks.setText("✎  Edit links");
            else { card.getChildren().add(editor); editLinks.setText("▴  Hide links"); }
        });
        Button cancel = action("Cancel session", () -> {
            if (Dialogs.confirm("Cancel the session with " + session.getLearner().getName() + "?")) {
                tutor.cancelSession(session);
                show(1);
                Notice.success(shell, "Session cancelled.");
            }
        });
        VBox card = card("Private session · " + session.getLearner().getName(),
                wrapping(session.getDetails()), where, state, main, new HBox(8, editLinks, cancel));
        return card;
    }

    private static Label seatsLabel(DemoStore.Listing listing) {
        return new Label(listing.model().getParticipants().size() + "/" + listing.model().getMaxCapacity()
                + " seats filled · " + listing.schedule());
    }

    private static VBox requestSection(String title, long pendingCount, VBox items) {
        Label heading = new Label(title);
        heading.getStyleClass().add("request-section-title");
        HBox header = new HBox(10, heading);
        header.setAlignment(Pos.CENTER_LEFT);
        if (pendingCount > 0) {
            Label badge = new Label(pendingCount + " pending");
            badge.getStyleClass().add("request-section-badge");
            header.getChildren().add(badge);
        }
        VBox section = new VBox(12, header, items);
        section.getStyleClass().add("request-section");
        return section;
    }
    private Node history(){
        VBox list = card("Meetings & sessions");
        store.listings.stream().filter(item -> item.tutor() == tutor && item.model().getTotalMeetingsDone() > 0)
                .forEach(item -> list.getChildren().add(historyBanner(item)));
        store.sessions.stream().filter(session -> session.getTutor() == tutor
                && session.getStatus() == SessionStatus.COMPLETED)
                .forEach(session -> list.getChildren().add(new Label(session.getDetails())));
        long reviewCount = store.reviews.stream()
                .filter(review -> review.getTutor() == tutor).count();
        double averageRating = reviewCount == 0 ? 0 : tutor.computeAverageRating(store.reviews);
        String summary = reviewCount == 0 ? "★ — · 0 reviews"
                : String.format("★ %.1f · %s", averageRating, plural(reviewCount, "review"));
        if (list.getChildren().size() == 1)
            list.getChildren().add(empty("No meetings yet", "Open a class from My Classes and mark a meeting done."));
        // Ratings live in the same card, as their own section below the meetings.
        Label ratingsTitle = new Label("YOUR RATING · " + summary);
        ratingsTitle.getStyleClass().add("past-runs-title");
        list.getChildren().add(ratingsTitle);
        store.reviews.stream().filter(review -> review.getTutor() == tutor)
                .forEach(review -> list.getChildren().add(wrapping(
                        "★".repeat(review.getRating()) + "☆".repeat(5 - review.getRating())
                                + " · " + review.getAuthor().getName()
                                + " · " + review.getComment())));
        if (reviewCount == 0) list.getChildren().add(new Label("No reviews yet."));
        list.setMaxWidth(Double.MAX_VALUE);
        return list;
    }
    // =====================================================================
    // Profile page
    // =====================================================================

    private Node profile() {
        HBox columns = new HBox(18, profileDetailsCard(), new VBox(14, coursesCard(), availabilityCard()));
        columns.getStyleClass().add("profile-columns");
        return new VBox(14, stacking(profileHeader()), new StackingRow(columns, shell.widthProperty(), 1000, null));
    }

    /** Round photo (click to upload), name, SR code, email and university. */
    private HBox profileHeader() {
        StackPane photo = Avatars.circle(tutor, 96, "profile-photo");
        photo.getStyleClass().add("profile-photo-frame");
        Runnable pickPhoto = () -> {
            if (Avatars.choosePhoto(stage, tutor)) {
                show(3);
                Notice.success(shell, "Profile picture updated.");
            }
        };
        photo.setOnMouseClicked(event -> {
            try {
                pickPhoto.run();
            } catch (RuntimeException error) {
                Notice.error(shell, error);
            }
        });

        boolean hasPhoto = !tutor.getPhotoUri().isEmpty();
        HBox photoActions = new HBox(8, action(hasPhoto ? "Change photo" : "Upload photo", pickPhoto));
        if (hasPhoto) {
            photoActions.getChildren().add(action("Remove", () -> {
                tutor.setPhotoUri("");
                show(3);
                Notice.success(shell, "Profile picture removed.");
            }));
        }

        Label name = new Label(tutor.getName());
        name.getStyleClass().add("profile-name");
        VBox text = new VBox(6, name,
                new Label(tutor.getSrCode() + " · " + tutor.getEmail()),
                new Label(tutor.getUniversity()),
                photoActions);
        HBox header = new HBox(22, photo, text);
        header.setAlignment(Pos.CENTER_LEFT);
        header.getStyleClass().addAll("panel", "profile-summary");
        return header;
    }

    private VBox profileDetailsCard() {
        TextField name = new TextField(tutor.getName());
        TextField programField = new TextField(tutor.getProgram());
        TextField fee = new TextField(String.valueOf(tutor.getHourlyRate()));
        TextArea about = new TextArea(tutor.getBio());
        about.setPrefRowCount(2);
        about.setWrapText(true);
        ComboBox<String> level = choice(List.of("1", "2", "3", "4", "5"), String.valueOf(tutor.getYearLevel()));
        ComboBox<String> format = choice(List.of("Face-to-face", "Online", "Hybrid"), tutor.getMode());

        Button save = action("Save changes", () -> {
            double hourly = price(fee);
            if (name.getText().isBlank()) {
                throw new IllegalArgumentException("Name is required.");
            }
            tutor.updateProfile(name.getText().trim(), tutor.getEmail(), tutor.getUniversity());
            try {
                tutor.setRate(hourly);
            } catch (Exception error) {
                throw new IllegalArgumentException(error.getMessage());
            }
            // Saved on the Tutor itself, so learners see the new details and they survive logging out.
            tutor.setProgram(programField.getText());
            tutor.setBio(about.getText());
            tutor.setYearLevel(Integer.parseInt(level.getValue()));
            tutor.setMode(format.getValue());
            show(3);
            Notice.success(shell, "Profile saved.");
        });
        save.getStyleClass().add("primary");

        VBox details = card("Your details",
                field("Full name", name),
                field("Program", programField),
                field("Year level", level),
                field("Bio", about),
                field("Hourly rate (PHP)", fee),
                field("Mode", format),
                save);
        details.getStyleClass().add("profile-step-card");
        return details;
    }

    private VBox coursesCard() {
        VBox courses = card("Courses I teach");
        if (tutor.getCourses().isEmpty()) {
            courses.getChildren().add(new Label("None yet"));
        }
        for (Course course : tutor.getCourses()) {
            Button remove = action("Remove", () -> {
                if (Dialogs.confirm("Remove " + course.getName() + " from the courses you teach?")) {
                    tutor.removeCourse(course);
                    show(3);
                }
            });
            remove.setMinWidth(Region.USE_PREF_SIZE);
            HBox row = new HBox(10, wrapping(course.getName()), hSpacer(), remove);
            row.setAlignment(Pos.CENTER_LEFT);
            courses.getChildren().add(row);
        }

        ComboBox<String> subject = choice(store.subjects(), store.subjects().get(0));
        Button add = action("Add course", () -> {
            String name = subject.getValue();
            tutor.addCourse(store.course(name));
            show(3);
        });
        courses.getChildren().addAll(subject, add);
        courses.getStyleClass().add("profile-step-card");
        return courses;
    }

    private VBox availabilityCard() {
        VBox hours = card("Availability");
        if (tutor.getAvailableSchedules().isEmpty()) {
            hours.getChildren().add(new Label("No hours set"));
        }
        for (var block : tutor.getAvailableSchedules()) {
            String dayName = block.day().getDisplayName(java.time.format.TextStyle.FULL, Locale.ENGLISH);
            Label text = new Label(dayName + " · " + CLOCK.format(block.startTime()) + "–" + CLOCK.format(block.endTime()));
            Button remove = action("Remove", () -> {
                tutor.removeAvailability(block);
                show(3);
            });
            text.setWrapText(true);
            remove.setMinWidth(Region.USE_PREF_SIZE);
            HBox row = new HBox(10, text, hSpacer(), remove);
            row.setAlignment(Pos.CENTER_LEFT);
            hours.getChildren().add(row);
        }

        List<String> dayNames = Arrays.stream(DayOfWeek.values()).map(Enum::name).toList();
        ComboBox<String> day = choice(dayNames, "MONDAY");
        TextField start = new TextField("09:00");
        TextField end = new TextField("12:00");
        start.setPromptText("9:00 AM");
        end.setPromptText("12:00 PM");
        Button add = action("Add hours", () -> {
            try {
                DayOfWeek chosenDay = DayOfWeek.valueOf(day.getValue());
                LocalTime from = parseTime(start.getText());
                LocalTime to = parseTime(end.getText());
                for (var block : tutor.getAvailableSchedules()) {
                    boolean overlaps = block.day() == chosenDay
                            && from.isBefore(block.endTime())
                            && block.startTime().isBefore(to);
                    if (overlaps) {
                        throw new IllegalArgumentException("This time overlaps an existing block.");
                    }
                }
                tutor.addAvailability(chosenDay, from, to);
            } catch (Exception error) {
                // Keep the cause so the notice can explain a badly typed time in plain words.
                throw new IllegalArgumentException(error.getMessage(), error);
            }
            show(3);
        });
        hours.getChildren().addAll(day, new HBox(6, start, end), add);
        hours.getStyleClass().add("profile-step-card");
        return hours;
    }
}
