package aralinks;

import aralinks.model.*;
import aralinks.users.*;
import javafx.geometry.Pos;
import javafx.scene.*;
import javafx.scene.control.*;
import javafx.scene.image.*;
import javafx.scene.layout.*;
import javafx.stage.Stage;
import java.time.*;
import java.util.*;

final class TutorDashboard {
    private final Stage stage;
    private Scene welcome;
    private final BorderPane shell = new BorderPane();
    private Tutor tutor;
    private DemoStore store;
    private String program, bio, mode, year;
    private final List<Listing> listings = new ArrayList<>();
    private final List<Listing> pending = new ArrayList<>();
    private final Learner guest = new Learner("demo","002","Sam","sam@example.com","demo","University",2,"CS");
    private final List<String> subjects = List.of("Java Programming","Mathematics","Data Structures","Physics");
    private record Listing(String title, String subject, String schedule, String platform, double rate, TutoringClass model) {}
    private final String[] pages = {"My Classes","Requests","History","Profile"};
    private final String[] icons = {"classes", "requests", "history", "profile"};

    private static javafx.scene.shape.SVGPath spartyIcon(String name) {
        String resource = "/icons/sparty/" + name + ".svg";
        try (var stream = TutorDashboard.class.getResourceAsStream(resource)) {
            var document = javax.xml.parsers.DocumentBuilderFactory.newDefaultInstance()
                    .newDocumentBuilder().parse(stream);
            var path = (org.w3c.dom.Element) document.getElementsByTagName("path").item(0);
            var icon = new javafx.scene.shape.SVGPath();
            icon.setContent(path.getAttribute("d"));
            icon.setFill(javafx.scene.paint.Color.web(path.getAttribute("fill")));
            icon.setFillRule(javafx.scene.shape.FillRule.EVEN_ODD);
            return icon;
        } catch (Exception error) {
            throw new IllegalStateException("Cannot load " + resource, error);
        }
    }
    private String page;
    private Pane classColumns;
    /** Re-runs the responsive layout after the page changes shape (e.g. the create form opens). */
    private Runnable relayout = () -> {};
    /** The class whose "Edit class" section is open, so it stays open after saving. */
    private DemoStore.Listing editingListing;
    private int profileStep;
    private javafx.beans.value.ChangeListener<Number> resizeListener;
    TutorDashboard(Stage stage, Scene welcome) {
        this.stage = stage;
        this.welcome = welcome;
        reset();
    }
    void setWelcome(Scene welcome) { this.welcome = welcome; }
    void setStore(DemoStore store) { this.store = store; }
    void useTutor(Tutor account, String program, String year) {
        this.tutor = account;
        this.program = program;
        this.year = year;
        this.bio = account.getBio();
        listings.clear();
        pending.clear();
    }
    private void reset() {
        tutor = new Tutor("T1","25-00374","Princess Aifa Magracia","25-00374@g.batstate-u.edu.ph","demo","BatStateU – Alangilan",150,"New tutor on AraLinks!");
        program = "BS Computer Science"; year = "2"; mode = "Face-to-face"; bio = tutor.getBio();
        listings.clear(); pending.clear();
    }
    void open() {
        Scene scene = shell.getScene();
        if (scene == null) {
            scene = new Scene(shell,1200,760);
            scene.getStylesheets().add(getClass().getResource("/tutor-dashboard.css").toExternalForm());
        }
        stage.setScene(scene); stage.setMaximized(true); show(0);
    }
    private static VBox box(Node... nodes) { return new VBox(10,nodes); }
    private static VBox card(String title, Node... nodes) {
        VBox card = box(new Label(title.toUpperCase()));
        card.getStyleClass().add("panel"); card.getChildren().addAll(nodes); return card;
    }
    private static ImageView image(String file,int width) {
        ImageView view = new ImageView(TutorDashboard.class.getResource(file).toExternalForm());
        view.setPreserveRatio(true); view.setFitWidth(width); return view;
    }
    private static Button action(String name,Runnable run) {
        Button b = new Button(name); b.setOnAction(e -> {
            try { run.run(); } catch (RuntimeException ex) { Notice.error(b, ex); }
        }); return b;
    }
    private static ComboBox<String> choice(List<String> items,String initial) {
        ComboBox<String> c = new ComboBox<>(); c.getItems().addAll(items); c.setValue(initial); c.setMaxWidth(Double.MAX_VALUE); return c;
    }
    private static VBox field(String label,Node input) { return new VBox(4,new Label(label),input); }
    private static final String FACE_TO_FACE = "Face-to-face";
    private static boolean isFaceToFace(String platform) { return FACE_TO_FACE.equals(platform) || "In person".equals(platform); }
    /** Relabels the location field: an address for face-to-face classes, a meeting link otherwise. */
    private static void locationField(VBox field,TextField input,String platform) {
        boolean inPerson = isFaceToFace(platform);
        ((Label) field.getChildren().get(0)).setText(inPerson ? "Address" : "Classroom link");
        input.setPromptText(inPerson ? "e.g. Room 301, CICS Building, BatStateU Alangilan" : "https://...");
    }
    private static void applyLocation(TutoringClass group,String platform,String location,String chat) {
        String place = location == null ? "" : location.trim();
        try {
            if (isFaceToFace(platform)) group.setAddress(place);
            else if (!place.isBlank()) group.setClassroomLink(place);
        } catch (aralinks.exception.InvalidLinkException ex) { throw new IllegalArgumentException(ex.getMessage()); }
        try { group.setChatLink(chat == null ? "" : chat.trim()); }
        catch (aralinks.exception.InvalidLinkException ex) { throw new IllegalArgumentException("Class chat link must start with http:// or https://"); }
    }
    private static VBox empty(String title,String hint) {
        VBox content = box(image("/mascot/sparty-happy.png",85),new Label(title),new Label(hint));
        content.setAlignment(Pos.CENTER); content.setMinHeight(180); return content;
    }
    private void show(int index) {
        if (resizeListener != null) shell.widthProperty().removeListener(resizeListener);
        classColumns = null;
        editingListing = null;
        page = pages[index];
        VBox nav = box(image("/logo/aralinks-logo.png",150)); nav.getStyleClass().add("rail");
        for (int i=0;i<pages.length;i++) {
            int target=i; Button b=action(pages[i],()->show(target));
            StackPane iconSlot = new StackPane(spartyIcon(icons[i]));
            iconSlot.setMinSize(28, 28);
            iconSlot.setPrefSize(28, 28);
            iconSlot.setMaxSize(28, 28);
            b.setGraphic(iconSlot);
            b.getStyleClass().add("nav-item");
            if (i == 1 && store != null) {
                long count = store.joinRequests.stream().filter(r -> r.listing.tutor() == tutor && r.status == DemoStore.JoinStatus.PENDING).count()
                        + store.privateRequests.stream().filter(r -> r.getTutor() == tutor && r.isPending()).count();
                if (count > 0) {
                    Label badge = new Label(String.valueOf(count));
                    badge.getStyleClass().add("nav-badge");
                    Label text = new Label(pages[i]);
                    text.getStyleClass().add("nav-text");
                    Region push = new Region(); HBox.setHgrow(push, Priority.ALWAYS);
                    HBox graphic = new HBox(12, iconSlot, text, push, badge);
                    graphic.setAlignment(Pos.CENTER_LEFT);
                    graphic.setPrefWidth(165);
                    b.setText("");
                    b.setGraphic(graphic);
                    b.setAccessibleText(pages[i] + ", " + count + " pending");
                }
            }
            b.setMaxWidth(Double.MAX_VALUE); if(i==index)b.getStyleClass().add("selected"); nav.getChildren().add(b);
        }
        Region spacer=new Region(); VBox.setVgrow(spacer,Priority.ALWAYS);
        Button resetButton = action("Reset demo",()->{
            if(Dialogs.confirm("Reset this tutor demo?")){
                if (store != null) { store.reset(); stage.setScene(welcome); }
                else { reset(); show(0); }
            }
        });
        resetButton.setGraphic(spartyIcon("reset"));
        resetButton.getStyleClass().add("footer-action");
        resetButton.getStyleClass().add("reset-action");
        resetButton.setMaxWidth(Double.MAX_VALUE);
        Button logoutButton = action("Log out",()->{stage.setMaximized(false);stage.setScene(welcome);});
        logoutButton.setGraphic(spartyIcon("logout"));
        logoutButton.getStyleClass().add("footer-action");
        logoutButton.getStyleClass().add("logout-action");
        logoutButton.setMaxWidth(Double.MAX_VALUE);
        String[] nameParts = tutor.getName().trim().split("\\s+");
        String avatarText = nameParts.length > 1
                ? ("" + nameParts[0].charAt(0) + nameParts[1].charAt(0)).toUpperCase()
                : nameParts[0].substring(0, Math.min(2, nameParts[0].length())).toUpperCase();
        Label initials = new Label(avatarText);
        initials.getStyleClass().add("account-avatar");
        initials.setAlignment(Pos.CENTER);
        initials.setMinSize(40, 40);
        initials.setPrefSize(40, 40);
        initials.setMaxSize(40, 40);
        Label accountName = new Label(tutor.getName());
        accountName.setWrapText(true);
        accountName.getStyleClass().add("account-name");
        Label role = new Label("TUTOR");
        role.getStyleClass().add("account-role");
        VBox identity = new VBox(2, accountName, role);
        HBox account = new HBox(12, initials, identity);
        account.setAlignment(Pos.CENTER_LEFT);
        account.getStyleClass().add("account-summary");
        nav.getChildren().addAll(spacer, resetButton, logoutButton, new Separator(), account);
        Button menu = new Button("Menu");
        menu.setGraphic(StudyWorkspace.icon("M3 6 H21 M3 12 H21 M3 18 H21"));
        menu.getStyleClass().add("menu-button");
        menu.setOnAction(event -> shell.setLeft(shell.getLeft() == null ? nav : null));
        HBox mobileHeader = new HBox(12, menu, image("/logo/aralinks-logo.png", 110));
        mobileHeader.setAlignment(Pos.CENTER_LEFT);
        mobileHeader.getStyleClass().add("mobile-header");
        Label heading=new Label(index==0?"Hi, "+tutor.getName().split(" ")[0]+"!":page); heading.getStyleClass().add("heading");
        String[] subtitles={"Create classes, manage tutees and respond to join requests.","Private session requests and class join requests from learners.","Completed sessions and the feedback you’ve received.","Your tutor listing — this is what learners see."};
        VBox main=box(heading,new Label(subtitles[index]),switch(index){case 0->classes();case 1->requests();case 2->history();default->profile();});
        main.getStyleClass().add("main-content");
        int completed = store == null ? (int) listings.stream().filter(this::done).count()
                : store.listings.stream().filter(item -> item.tutor() == tutor)
                .mapToInt(item -> item.model().getTotalMeetingsDone()).sum();
        int reviewCount = store == null ? 0 : (int) store.reviews.stream()
                .filter(review -> review.getTutor() == tutor).count();
        double averageRating = reviewCount == 0 ? 0 : tutor.computeAverageRating(store.reviews);
        String rating = reviewCount == 0 ? "—" : String.format("%.1f", averageRating);
        int xp=520+completed*10;
        Label stats = new Label("🔥 12    ⚡ " + xp + "    ★ " + rating);
        stats.getStyleClass().add("stats");
        VBox goal=card("Daily goal",new Label(Math.min(30+completed*10,50)+"/50 XP"),
                new ProgressBar(Math.min(30+completed*10,50)/50.0),
                new Label("Level 6                         "+((xp-500)%100)+"/100 to Level 7"),
                new ProgressBar(((xp-500)%100)/100.0));
        goal.getStyleClass().add("goal-card");
        VBox aside=box(stats,goal,upNext(),
                card(reviewCount+" reviews",new Label("Average ★ "+rating),action("View",()->show(2))));
        String[] tips={"Open a class and choose Mark meeting done after each meeting.","Accepted students show up under the Accepted tab, grouped by class.","Ended classes and completed sessions appear here.","Keep your courses and availability up to date."};
        Label tip=new Label(tips[index]);tip.setWrapText(true);
        HBox mascotTip = new HBox(8,image("/mascot/sparty-pointing.png",65),tip);
        mascotTip.getStyleClass().add("mascot-tip");
        aside.getChildren().add(mascotTip);aside.setPrefWidth(290);
        HBox layout=new HBox(22,main,aside);layout.getStyleClass().add("canvas");HBox.setHgrow(main,Priority.ALWAYS);
        ScrollPane scroll=new ScrollPane(layout);scroll.setFitToWidth(true); shell.setCenter(scroll);
        Runnable responsive = () -> {
            // Sidebar collapses at the same width as the learner dashboard;
            // the page content still stacks into one column below 1050px.
            boolean collapsed = shell.getWidth() > 0 && shell.getWidth() < 850;
            boolean narrow = shell.getWidth() > 0 && shell.getWidth() < 1050;
            shell.setTop(collapsed ? mobileHeader : null);
            shell.setLeft(collapsed ? null : nav);
            if (narrow) {
                layout.setStyle("-fx-padding: 16;");
                double sidebarWidth = collapsed ? 0 : nav.prefWidth(-1);
                main.setPrefWidth(Math.max(260, shell.getWidth() - sidebarWidth - 32));
                layout.getChildren().remove(aside);
                if (classColumns instanceof HBox columns && columns.getChildren().size() == 2) {
                    Node form = columns.getChildren().get(0);
                    Node summary = columns.getChildren().get(1);
                    columns.getChildren().clear();
                    // Stacked: let the create-class form use the full width instead of its 335px column.
                    form.setStyle("-fx-max-width: infinity;");
                    if (form instanceof Region region) region.setPrefWidth(Region.USE_COMPUTED_SIZE);
                    VBox stacked = new VBox(14, form, summary);
                    ((Pane) columns.getParent()).getChildren().set(columns.getParent().getChildrenUnmodifiable().indexOf(columns), stacked);
                    classColumns = stacked;
                }
            } else {
                layout.setStyle("");
                main.setPrefWidth(Region.USE_COMPUTED_SIZE);
                if (!layout.getChildren().contains(aside)) layout.getChildren().add(aside);
                if (classColumns instanceof VBox stacked && stacked.getChildren().size() == 2) {
                    Node form = stacked.getChildren().get(0);
                    Node summary = stacked.getChildren().get(1);
                    stacked.getChildren().clear();
                    form.setStyle("");
                    if (form instanceof Region region) region.setPrefWidth(335);
                    HBox columns = new HBox(18, form, summary);
                    HBox.setHgrow(summary, Priority.ALWAYS);
                    ((Pane) stacked.getParent()).getChildren().set(stacked.getParent().getChildrenUnmodifiable().indexOf(stacked), columns);
                    classColumns = columns;
                }
            }
        };
        relayout = responsive;
        resizeListener = (observable, oldWidth, newWidth) -> responsive.run();
        shell.widthProperty().addListener(resizeListener);
        responsive.run();
    }
    private boolean done(Listing l){return !l.model().getPastRuns().isEmpty() && l.model().getParticipants().isEmpty();}
    private static final List<String> DAY_NAMES = List.of("Mon","Tue","Wed","Thu","Fri","Sat","Sun");
    private static DayOfWeek dayOf(String shortName) { return DayOfWeek.of(DAY_NAMES.indexOf(shortName) + 1); }
    /** Accepts 24-hour ("15:00") or 12-hour ("3:00 PM") times. */
    private static LocalTime parseTime(String text) {
        String value = text == null ? "" : text.trim().toUpperCase(Locale.ENGLISH);
        try { return LocalTime.parse(value); }
        catch (java.time.format.DateTimeParseException ignored) {
            return LocalTime.parse(value.replaceAll("\\s*(AM|PM)$", " $1"),
                    java.time.format.DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH));
        }
    }
    private VBox scheduleEditor(DemoStore.Listing listing, boolean locked) {
        TutoringClass model = listing.model();
        FlowPane days = new FlowPane(4,4); List<ToggleButton> buttons = new ArrayList<>();
        for (String name : DAY_NAMES) {
            ToggleButton b = new ToggleButton(name);
            b.setSelected(model.getDays().contains(dayOf(name)));
            buttons.add(b); days.getChildren().add(b);
        }
        TextField start = new TextField(model.getStartTime() == null ? "" : model.getStartTime().toString());
        TextField end = new TextField(model.getEndTime() == null ? "" : model.getEndTime().toString());
        start.setPromptText("15:00"); end.setPromptText("17:00");
        start.setPrefColumnCount(5); end.setPrefColumnCount(5);
        HBox times = new HBox(8, field("Start", start), field("End", end));
        HBox.setHgrow(times.getChildren().get(0), Priority.ALWAYS);
        HBox.setHgrow(times.getChildren().get(1), Priority.ALWAYS);
        Button save = action("Save schedule", () -> {
            List<DayOfWeek> selected = buttons.stream().filter(ToggleButton::isSelected)
                    .map(b -> dayOf(b.getText())).toList();
            model.setSchedule(selected, parseTime(start.getText()), parseTime(end.getText()));
            manageClass(listing);
            Notice.success(shell, "Schedule saved: " + model.getScheduleText() + ". Students see the new times.");
        });
        save.getStyleClass().add("blue-action");
        Label current = new Label("Currently: " + model.getScheduleText());
        current.setWrapText(true);
        VBox card = card("Schedule", current, field("Days", days), times, save);
        if (locked) { days.setDisable(true); times.setDisable(true); save.setDisable(true); }
        return card;
    }
    private static void openLink(String link) {
        try { java.awt.Desktop.getDesktop().browse(java.net.URI.create(link)); }
        catch (Exception error) { throw new IllegalStateException("Could not open the link.", error); }
    }
    private VBox upNext() {
        VBox card = card("Up next");
        if (store != null) {
            LocalDate today = LocalDate.now();
            store.listings.stream().filter(item -> item.tutor() == tutor && item.model().isRunning()
                            && item.model().nextMeeting(today) != null)
                    .min(Comparator.comparing((DemoStore.Listing item) -> !item.model().isLive())
                            .thenComparing(item -> item.model().nextMeeting(today)))
                    .ifPresent(item -> {
                        Label name = new Label(item.title());
                        name.getStyleClass().add("row-title");
                        card.getChildren().add(name);
                        if (item.model().isLive()) {
                            Label liveNow = new Label("●  LIVE NOW");
                            liveNow.getStyleClass().add("meeting-live");
                            card.getChildren().addAll(liveNow, action("Manage session", () -> manageClass(item)));
                        }
                        card.getChildren().add(new Label(item.model().formatMeeting(item.model().nextMeeting(today))));
                        card.getChildren().add(new Label(item.model().getParticipants().size() + " students enrolled"));
                        if (isFaceToFace(item.platform())) {
                            card.getChildren().add(new Label("📍 " + (item.model().getAddress().isBlank()
                                    ? "Face-to-face · address not set" : item.model().getAddress())));
                            if (!item.model().getChatLink().isBlank()) {
                                Button chat = action("Open class chat ↗", () -> openLink(item.model().getChatLink()));
                                chat.getStyleClass().add("blue-action");
                                card.getChildren().add(chat);
                            }
                            return;
                        }
                        Button open = action("Open " + item.platform() + " ↗", () -> {
                            String link = item.model().getClassroomLink();
                            if (link.isBlank()) throw new IllegalStateException("Add a classroom link before opening the meeting.");
                            try { java.awt.Desktop.getDesktop().browse(java.net.URI.create(link)); }
                            catch (Exception error) { throw new IllegalStateException("Could not open the classroom link.", error); }
                        });
                        open.getStyleClass().add("blue-action");
                        card.getChildren().add(open);
                    });
        }
        if (card.getChildren().size() == 1) card.getChildren().add(new Label("No upcoming class"));
        return card;
    }
    private Node classes() {
        TextField title=new TextField(), start=new TextField("15:00"), end=new TextField("17:00"), rate=new TextField();title.setPromptText("e.g. Java Basics");rate.setPromptText("PHP");
        ComboBox<String> subject=choice(subjects,null), platform=choice(List.of("Google Meet","Zoom",FACE_TO_FACE),"Google Meet");subject.setPromptText("Select subject");
        FlowPane days=new FlowPane(4,4);List<ToggleButton> buttons=new ArrayList<>();
        for(String day:List.of("Mon","Tue","Wed","Thu","Fri","Sat","Sun")){ToggleButton b=new ToggleButton(day);buttons.add(b);days.getChildren().add(b);}
        TextField link=new TextField(), chat=new TextField(); Spinner<Integer> seats=new Spinner<>(2,50,5);
        chat.setPromptText("https://m.me/j/... or Discord invite (optional)");
        VBox linkField=field("Classroom link",link);
        Runnable syncLocation=()->locationField(linkField,link,platform.getValue());
        platform.valueProperty().addListener((o,a,b)->syncLocation.run()); syncLocation.run();
        Button create=action("Create class",()->{
            var selected=buttons.stream().filter(ToggleButton::isSelected).map(ButtonBase::getText).toList();
            if(title.getText().isBlank()||subject.getValue()==null||selected.isEmpty())throw new IllegalArgumentException("Enter a title, subject and at least one day.");
            LocalTime from=parseTime(start.getText()), to=parseTime(end.getText());if(!to.isAfter(from))throw new IllegalArgumentException("End time must follow start time.");
            double price=price(rate);Course course=new Course(subject.getValue(),subject.getValue(),"Academic","Group");
            TutoringClass group=new TutoringClass(UUID.randomUUID().toString(),tutor,course,seats.getValue(),price);
            applyLocation(group,platform.getValue(),link.getText(),chat.getText());
            group.setSchedule(selected.stream().map(TutorDashboard::dayOf).toList(),from,to);
            if (store != null) {
                store.listings.add(new DemoStore.Listing(title.getText().trim(), course, tutor,
                        platform.getValue(), group, bannerKeyForSubject(subject.getValue())));
            } else {
                listings.add(new Listing(title.getText().trim(),course.getName(),String.join(", ",selected)+" "+from+"–"+to,platform.getValue(),price,group));
            }
            show(0);
            Notice.success(shell, "“" + title.getText().trim() + "” is live. Learners can find it in Browse classes.");
        }); create.getStyleClass().add("primary");
        HBox times = new HBox(8,field("Start",start),field("End",end));
        HBox.setHgrow(times.getChildren().get(0),Priority.ALWAYS);
        HBox.setHgrow(times.getChildren().get(1),Priority.ALWAYS);
        start.setPrefColumnCount(5); end.setPrefColumnCount(5);
        HBox capacity = new HBox(10,field("Max tutees",seats),field("Rate / tutee (₱)",rate));
        VBox form = card("Create a class",field("Class title",title),field("Subject",subject),
                field("Schedule",days),times,capacity,field("Platform",platform),
                linkField,field("Class chat link",chat),create);
        form.getStyleClass().add("class-form");
        form.setPrefWidth(335);
        VBox active=card("My classes");
        if (store != null) {
            for (DemoStore.Listing listing : store.listings) {
                if (listing.tutor() != tutor || listing.model().getStatus() == aralinks.model.enums.ClassStatus.CANCELLED) continue;
                Label titleLabel = new Label(listing.title()); titleLabel.getStyleClass().add("row-title");
                int held = listing.model().getMeetingsDone();
                Label status = new Label((listing.model().isLive() ? "● LIVE" : listing.model().isFull() ? "FULL" : "RUNNING")
                        + (held > 0 ? " · " + held + " DONE" : ""));
                status.getStyleClass().add("status-pill");
                VBox className = new VBox(3,titleLabel,status); className.setPrefWidth(200);
                Label scheduleLabel = new Label(listing.schedule().replace(" · ","\n"));
                scheduleLabel.setPrefWidth(95);
                Label occupancy = new Label(listing.model().getParticipants().size()+"/"+listing.model().getMaxCapacity());
                occupancy.setPrefWidth(50);
                Button manage = action("Manage",() -> manageClass(listing));
                Region rowGap = new Region(); HBox.setHgrow(rowGap, Priority.ALWAYS);
                HBox row = new HBox(12,squareThumb(listing.bannerKey(), 48),className,scheduleLabel,occupancy,rowGap,manage);
                row.setAlignment(Pos.CENTER_LEFT);
                row.getStyleClass().add("class-row");
                active.getChildren().add(row);
            }
        }
        for(Listing l:listings)if(!done(l)){
            VBox row=box(new Label(l.title()),new Label(l.subject()+" · "+l.schedule()),new Label(l.platform()+" · PHP "+l.rate()+" · "+l.model().getAvailableSlots()+" seats"));
            if(!pending.contains(l)&&!l.model().getParticipants().contains(guest))row.getChildren().add(action("Simulate join request",()->{pending.add(l);show(1);}));
            if(!l.model().getParticipants().isEmpty())row.getChildren().add(action("Complete class",()->completeClass(l.model())));
            active.getChildren().add(row);
        }
        if(active.getChildren().size()==1)active.getChildren().add(empty("No classes yet","Click + New class to create your first one."));
        long pendingCount = store == null ? pending.size() : store.joinRequests.stream()
                .filter(request -> request.listing.tutor() == tutor
                        && request.status == DemoStore.JoinStatus.PENDING).count();
        VBox requestsCard=card("Join requests");
        if (store != null) store.joinRequests.stream().filter(r -> r.listing.tutor() == tutor
                && r.status == DemoStore.JoinStatus.PENDING).forEach(r -> {
            Label name = new Label(r.learner.getName()); name.getStyleClass().add("row-title");
            VBox info = new VBox(3,name,new Label(r.message),new Label(r.listing.title()));
            HBox row = new HBox(10,info,action("Accept",()->{store.accept(r);show(0);acceptedNotice(r);}),
                    action("Decline",()->{store.decline(r);show(0);declinedNotice(r);}));
            row.setAlignment(Pos.CENTER_LEFT); row.getStyleClass().add("class-row");
            requestsCard.getChildren().add(row);
        });
        if (requestsCard.getChildren().size() == 1) requestsCard.getChildren().add(new Label("No new requests"));
        VBox right=box(active,requestsCard);
        right.getStyleClass().add("class-summary");
        // The create form lives in a pop-up so this page stays focused on managing classes.
        Button newClass = new Button("+  New class");
        newClass.getStyleClass().addAll("primary", "new-class-button");
        long running = store == null ? listings.stream().filter(l -> !done(l)).count()
                : store.listings.stream().filter(l -> l.tutor() == tutor && l.model().isRunning()).count();
        Label summary = new Label(running + (running == 1 ? " class running" : " classes running"));
        summary.getStyleClass().add("request-section-title");
        Region push = new Region(); HBox.setHgrow(push, Priority.ALWAYS);
        HBox toolbar = new HBox(12, summary, push, newClass);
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
                classColumns.getChildren().add(0, form);
                newClass.setText("×  Close");
                newClass.getStyleClass().add("new-class-open");
            }
            relayout.run();
        });
        return new VBox(16, toolbar, columns);
    }

    private static String bannerKeyForSubject(String subject) {
        return switch (subject) {
            case "Java Programming" -> "java-programming";
            case "Mathematics" -> "calculus-one";
            case "Data Structures" -> "data-structures";
            case "Physics" -> "physics";
            default -> throw new IllegalArgumentException("Unknown class subject: " + subject);
        };
    }

    private static double price(TextField input){
        double value=Double.parseDouble(input.getText());if(!Double.isFinite(value)||value<0||value>5000)throw new IllegalArgumentException("Enter a rate from 0 to 5000.");return value;
    }
    private void manageClass(DemoStore.Listing listing) {
        var status = listing.model().getStatus();
        boolean editable = status == aralinks.model.enums.ClassStatus.OPEN
                || status == aralinks.model.enums.ClassStatus.FULL;
        TutoringClass model = listing.model();
        boolean terminal = !editable;
        LocalDate due = model.meetingDue(LocalDate.now());
        VBox participants = card("Students · " + model.getParticipants().size());
        boolean live = model.isLive();
        java.time.format.DateTimeFormatter clock = java.time.format.DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH);
        Label dueLabel = new Label(terminal ? "This class was taken down by an administrator."
                : live ? "●  LIVE · " + model.formatMeeting(model.getLiveDate()).split(" · ")[0]
                        + " · started " + clock.format(model.getLiveSince()) + " · students can join now"
                : "Next meeting: " + model.formatMeeting(due) + " · students can join once you start it");
        dueLabel.getStyleClass().add(live ? "meeting-live" : "meeting-due");
        dueLabel.setWrapText(true);
        participants.getChildren().add(dueLabel);
        List<ToggleButton> presence = new ArrayList<>();
        for (Learner learner : model.getParticipants()) {
            ToggleButton present = new ToggleButton("Present");
            present.setSelected(true);
            present.setUserData(learner);
            present.selectedProperty().addListener((o, was, now) -> present.setText(now ? "Present" : "Absent"));
            present.setDisable(terminal || !live);
            presence.add(present);
            Button remove = action("Remove",()->{
                if (Dialogs.confirm("Remove " + learner.getName() + " from " + listing.title() + "?")) {
                    store.removeFromClass(listing, learner); manageClass(listing);
                }
            });
            remove.setDisable(!editable);
            Region gap = new Region(); HBox.setHgrow(gap, Priority.ALWAYS);
            HBox row = new HBox(12,new Label(learner.getName()),gap,present,remove);
            row.setAlignment(Pos.CENTER_LEFT);
            participants.getChildren().add(row);
        }
        if (model.getParticipants().isEmpty())
            participants.getChildren().add(new Label("No students yet. Accept join requests to start holding meetings."));
        // One main button: Start session opens the class to students; End session logs the meeting.
        Button complete = action(live ? "■  End session" : "▶  Start session", ()->{
            if (!model.isLive()) {
                model.startSession(due, java.time.LocalDateTime.now());
                manageClass(listing);
                Notice.success(shell, "Session started. Students can now join the video call. Mark who's present, then End session.");
                return;
            }
            List<Learner> attended = presence.stream().filter(ToggleButton::isSelected)
                    .map(toggle -> (Learner) toggle.getUserData()).toList();
            LocalDate day = model.getLiveDate();
            model.endSession(attended, "");
            manageClass(listing);
            Notice.success(shell, "Session on " + model.formatMeeting(day).split(" · ")[0] + " ended · "
                    + attended.size() + " present.");
        }); complete.getStyleClass().add(live ? "end-session" : "primary");
        complete.setMaxWidth(Double.MAX_VALUE);
        complete.setDisable(terminal || model.getParticipants().isEmpty());
        String dueDay = due == null ? "" : model.formatMeeting(due).split(" · ")[0];
        Button cancelMeeting = action("Cancel " + (due == null ? "meeting" : dueDay), ()->{
            if (Dialogs.confirm("Cancel the meeting on " + dueDay + "? The class carries on and the next meeting moves forward.")) {
                model.cancelMeeting(due);
                manageClass(listing);
                Notice.success(shell, "Meeting on " + dueDay + " cancelled. Next: "
                        + model.formatMeeting(model.meetingDue(LocalDate.now())) + ".");
            }
        });
        cancelMeeting.setDisable(terminal || due == null || live);
        int members = model.getParticipants().size();
        Button end = action("End class",()->{
            if (Dialogs.confirm("End " + listing.title() + " for this group? All " + members
                    + (members == 1 ? " student" : " students") + " will be removed so you can start fresh with new ones. "
                    + "Past meetings and ratings stay in History, and these students can still rate the class.")) {
                store.endRun(listing);
                manageClass(listing);
                Notice.success(shell, "Class ended for this group. " + listing.title() + " is open for new students.");
            }
        });
        end.getStyleClass().add("end-class");
        end.setDisable(terminal || live || (model.getParticipants().isEmpty() && model.getMeetings().isEmpty()));
        // Start/End session comes first, above the student list.
        participants.getChildren().add(2, complete);
        HBox secondary = new HBox(8, cancelMeeting, end);
        participants.getChildren().add(secondary);
        if (!live && !model.getParticipants().isEmpty() && !terminal) {
            Label attendanceHint = new Label("Attendance opens once the session starts.");
            attendanceHint.getStyleClass().add("edit-class-hint");
            participants.getChildren().add(3, attendanceHint);
        }

        VBox log = card("Meetings · " + model.getMeetingsDone() + " done");
        List<ClassMeeting> meetings = new ArrayList<>(model.getMeetings());
        Collections.reverse(meetings);
        for (ClassMeeting meeting : meetings) {
            Label date = new Label(model.formatMeeting(meeting.getDate()));
            date.getStyleClass().add("row-title");
            Label result = new Label(meeting.isDone()
                    ? "Done · " + meeting.getAttendees().size() + "/" + model.getParticipants().size() + " present"
                    : "Cancelled");
            result.getStyleClass().add(meeting.isDone() ? "meeting-done" : "meeting-skipped");
            Region gap = new Region(); HBox.setHgrow(gap, Priority.ALWAYS);
            HBox row = new HBox(10, date, gap, result);
            row.setAlignment(Pos.CENTER_LEFT);
            row.getStyleClass().add("class-row");
            log.getChildren().add(row);
        }
        if (meetings.isEmpty()) log.getChildren().add(new Label("No meetings logged yet."));
        if (!model.getPastRuns().isEmpty()) {
            Label pastTitle = new Label("PAST GROUPS");
            pastTitle.getStyleClass().add("past-runs-title");
            log.getChildren().add(pastTitle);
            List<ClassRun> runs = new ArrayList<>(model.getPastRuns());
            Collections.reverse(runs);
            for (ClassRun run : runs) log.getChildren().add(new Label(runSummary(model, run)));
        }
        ComboBox<String> platform = choice(List.of("Google Meet","Zoom","Discord",FACE_TO_FACE),listing.platform());
        TextField link = new TextField();
        TextField chat = new TextField(listing.model().getChatLink());
        chat.setPromptText("https://m.me/j/... or Discord invite (optional)");
        VBox linkField = field("Classroom link",link);
        Runnable syncLocation = () -> {
            locationField(linkField,link,platform.getValue());
            link.setText(isFaceToFace(platform.getValue()) ? listing.model().getAddress() : listing.model().getClassroomLink());
        };
        platform.valueProperty().addListener((o,a,b)->syncLocation.run()); syncLocation.run();
        Button save = action("Save details",()->{
            applyLocation(listing.model(),platform.getValue(),link.getText(),chat.getText());
            manageClass(listing);
            Notice.success(shell, "Classroom details saved.");
        }); save.getStyleClass().add("blue-action");
        VBox classroom = card("Classroom info",new Label("AraLinks stores the meeting details — the class itself happens on the platform or at the address."),
                field("Platform",platform),linkField,field("Class chat link",chat),save);
        VBox schedule = scheduleEditor(listing, terminal);

        // Schedule and classroom info stay tucked away until the tutor chooses "Edit class".
        Button delete = action("Delete class", () -> {
            if (Dialogs.confirm("Delete " + listing.title() + " permanently? It disappears for you and your students, "
                    + "and pending join requests are dropped. Ratings you've already received stay on your profile.")) {
                store.deleteListing(listing);
                show(0);
                Notice.success(shell, listing.title() + " was deleted.");
            }
        });
        delete.getStyleClass().add("danger-action");
        Label deleteHint = new Label("Removes this class for good. To start over with new students, use End class instead.");
        deleteHint.setWrapText(true);
        VBox danger = card("Delete class", deleteHint, delete);
        danger.getStyleClass().add("danger-zone");
        FlowPane editPanel = new FlowPane(18, 18, schedule, classroom, danger);
        editPanel.getStyleClass().add("edit-class-panel");
        Button editToggle = new Button();
        editToggle.getStyleClass().add("edit-class-toggle");
        Label editHint = new Label("Schedule, platform, links, or delete the class");
        editHint.getStyleClass().add("edit-class-hint");
        HBox editBar = new HBox(12, editToggle, editHint);
        editBar.setAlignment(Pos.CENTER_LEFT);
        VBox editSection = new VBox(14, editBar);
        editSection.getStyleClass().add("edit-class-section");
        Runnable renderEdit = () -> {
            boolean open = editingListing == listing;
            editToggle.setText(open ? "▴  Hide class details" : "✎  Edit class");
            if (open && !editSection.getChildren().contains(editPanel)) editSection.getChildren().add(editPanel);
            if (!open) editSection.getChildren().remove(editPanel);
            editSection.pseudoClassStateChanged(javafx.css.PseudoClass.getPseudoClass("open"), open);
        };
        editToggle.setOnAction(event -> {
            editingListing = editingListing == listing ? null : listing;
            renderEdit.run();
        });
        renderEdit.run();
        HBox columns = new HBox(18, participants, log);
        columns.getStyleClass().add("detail-columns");
        participants.setMaxWidth(Double.MAX_VALUE); log.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(participants, Priority.ALWAYS); HBox.setHgrow(log, Priority.ALWAYS);
        VBox content = new VBox(18, editSection, columns);
        showDetail("Class · " + listing.title(),listing.course().getName()+" · "+listing.schedule(),content);
    }

    private void completeClass(TutoringClass tutoringClass) {
        tutoringClass.endRun(LocalDate.now());
        show(2);
    }

    private void showDetail(String title,String subtitle,Node content) {
        VBox main = new VBox(14,new Label(title),new Label(subtitle),content);
        main.getStyleClass().add("detail-main");
        Button back = action("← MY CLASSES",()->show(0));
        main.getChildren().add(0,back);
        main.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(main, Priority.ALWAYS);
        // The class page already shows its own next meeting; the tutor-wide "Up next" card lives on the home screen.
        HBox layout = new HBox(28,main);
        layout.getStyleClass().add("canvas");
        ScrollPane scroll = new ScrollPane(layout);
        scroll.setFitToWidth(true);
        shell.setCenter(scroll);
    }
    /** Requests page sub-tab: false = Pending, true = Accepted. */
    private boolean showAcceptedRequests;

    private Node requests(){
        if (store != null) {
            long pendingCount = store.joinRequests.stream().filter(r -> r.listing.tutor() == tutor
                    && r.status == DemoStore.JoinStatus.PENDING).count()
                    + store.privateRequests.stream().filter(r -> r.getTutor() == tutor && r.isPending()).count();
            long acceptedCount = store.listings.stream().filter(l -> l.tutor() == tutor
                    && l.model().getStatus() != aralinks.model.enums.ClassStatus.CANCELLED)
                    .mapToLong(l -> l.model().getParticipants().size()).sum()
                    + store.sessions.stream().filter(session -> session.getTutor() == tutor
                    && session.getStatus() == aralinks.model.enums.SessionStatus.SCHEDULED).count();
            Button pendingTab = action("Pending" + (pendingCount > 0 ? "  " + pendingCount : ""),
                    () -> { showAcceptedRequests = false; show(1); });
            Button acceptedTab = action("Accepted" + (acceptedCount > 0 ? "  " + acceptedCount : ""),
                    () -> { showAcceptedRequests = true; show(1); });
            (showAcceptedRequests ? acceptedTab : pendingTab).getStyleClass().add("selected");
            HBox tabs = new HBox(8, pendingTab, acceptedTab);
            tabs.getStyleClass().add("request-tabs");
            return new VBox(18, tabs, showAcceptedRequests ? acceptedRequests() : pendingRequests());
        }
        VBox list=card("Join requests");if(pending.isEmpty())list.getChildren().add(empty("No requests yet","When learners request you, they show up here."));
        for(Listing l:pending)list.getChildren().add(box(new Label(guest.getName()+" · "+l.title()),new HBox(8,action("Accept",()->{l.model().addLearner(guest);pending.remove(l);show(1);}),action("Decline",()->{pending.remove(l);show(1);}))));
        return list;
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
                if (!request.message.isBlank()) info.getChildren().add(new Label(request.message));
                Region gap = new Region();
                HBox.setHgrow(gap, Priority.ALWAYS);
                HBox row = new HBox(10, info, gap,
                        action("Accept", () -> { store.accept(request); show(1); acceptedNotice(request); }),
                        action("Decline", () -> { store.decline(request); show(1); declinedNotice(request); }));
                row.setAlignment(Pos.CENTER_LEFT);
                row.getStyleClass().add("class-row");
                group.getChildren().add(row);
            }
            classList.getChildren().add(group);
        }
        for (Request request : store.privateRequests) {
            if (request.getTutor() != tutor || !request.isPending()) continue;
            VBox row = card(request.getLearner().getName(), new Label(request.getDetails()));
            if (!request.getMessage().isBlank()) row.getChildren().add(new Label("“" + request.getMessage() + "”"));
            row.getChildren().add(new HBox(8,
                    action("Accept", () -> {
                        LocalDate date = LocalDate.now().with(
                                java.time.temporal.TemporalAdjusters.nextOrSame(request.getDay()));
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
                    || model.getStatus() == aralinks.model.enums.ClassStatus.CANCELLED) continue;
            boolean editable = model.getStatus() == aralinks.model.enums.ClassStatus.OPEN
                    || model.getStatus() == aralinks.model.enums.ClassStatus.FULL;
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
                group.getChildren().add(new Label("This class has ended, so its students can no longer be removed."));
            }
            classList.getChildren().add(group);
        }
        for (TutoringSession session : store.sessions) {
            if (session.getTutor() != tutor
                    || session.getStatus() != aralinks.model.enums.SessionStatus.SCHEDULED) continue;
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
        List<aralinks.model.Review> classReviews = store.reviews.stream()
                .filter(review -> review.getTutoringClass() == model).toList();
        String rating = classReviews.isEmpty() ? "No ratings yet" : String.format("★ %.1f · %d %s",
                classReviews.stream().mapToInt(aralinks.model.Review::getRating).average().orElse(0),
                classReviews.size(), classReviews.size() == 1 ? "review" : "reviews");
        Label ratingLabel = new Label(rating);
        ratingLabel.getStyleClass().add("history-rating");
        VBox text = new VBox(3, subject, name, ratingLabel);
        int students = model.getParticipants().size();
        Label details = new Label(students + (students == 1 ? " student" : " students") + " · created "
                + java.time.format.DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.ENGLISH).format(model.getCreatedOn()));
        details.getStyleClass().add("history-run");
        text.getChildren().add(details);
        HBox.setHgrow(text, Priority.ALWAYS);
        HBox banner = new HBox(14, squareThumb(item.bannerKey(), 76), text);
        banner.setAlignment(Pos.CENTER_LEFT);
        banner.getStyleClass().add("history-banner");
        return banner;
    }

    /** The class's banner photo, centre-cropped to a square with rounded corners. */
    private static Node squareThumb(String bannerKey, double size) {
        ImageView view = new ImageView();
        var url = TutorDashboard.class.getResource("/background-cards/" + bannerKey + ".png");
        if (url != null) {
            Image photo = new Image(url.toExternalForm());
            double side = Math.min(photo.getWidth(), photo.getHeight());
            view.setImage(photo);
            view.setViewport(new javafx.geometry.Rectangle2D((photo.getWidth() - side) / 2,
                    (photo.getHeight() - side) / 2, side, side));
        }
        view.setFitWidth(size);
        view.setFitHeight(size);
        view.setSmooth(true);
        javafx.scene.shape.Rectangle clip = new javafx.scene.shape.Rectangle(size, size);
        clip.setArcWidth(18);
        clip.setArcHeight(18);
        view.setClip(clip);
        StackPane frame = new StackPane(view);
        frame.setMinSize(size, size);
        frame.setMaxSize(size, size);
        frame.getStyleClass().add("history-thumb");
        return frame;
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
        HBox header = new HBox(12, squareThumb(listing.bannerKey(), 56), new VBox(2, subject, title, seats));
        header.setAlignment(Pos.CENTER_LEFT);
        header.getStyleClass().add("class-group-header");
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
        java.time.format.DateTimeFormatter clock = java.time.format.DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH);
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
                session.startSession(java.time.LocalDateTime.now());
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
            catch (aralinks.exception.InvalidLinkException error) { throw new IllegalArgumentException(error.getMessage(), error); }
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
        VBox card = card("Private session · " + session.getLearner().getName(),
                new Label(session.getDetails()), where, state, main, new HBox(8, editLinks));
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
        if (store != null) {
            VBox list = card("Meetings & sessions");
            store.listings.stream().filter(item -> item.tutor() == tutor && item.model().getTotalMeetingsDone() > 0)
                    .forEach(item -> list.getChildren().add(historyBanner(item)));
            store.sessions.stream().filter(session -> session.getTutor() == tutor
                    && session.getStatus() == aralinks.model.enums.SessionStatus.COMPLETED)
                    .forEach(session -> list.getChildren().add(new Label(session.getDetails())));
            long reviewCount = store.reviews.stream()
                    .filter(review -> review.getTutor() == tutor).count();
            double averageRating = reviewCount == 0 ? 0 : tutor.computeAverageRating(store.reviews);
            String summary = reviewCount == 0 ? "★ — · 0 reviews"
                    : String.format("★ %.1f · %d reviews", averageRating, reviewCount);
            if (list.getChildren().size() == 1)
                list.getChildren().add(empty("No meetings yet", "Open a class from My Classes and mark a meeting done."));
            // Ratings live in the same card, as their own section below the meetings.
            Label ratingsTitle = new Label("YOUR RATING · " + summary);
            ratingsTitle.getStyleClass().add("past-runs-title");
            list.getChildren().add(ratingsTitle);
            store.reviews.stream().filter(review -> review.getTutor() == tutor)
                    .forEach(review -> list.getChildren().add(new Label(
                            "★".repeat(review.getRating()) + "☆".repeat(5 - review.getRating())
                                    + " · " + review.getAuthor().getName()
                                    + " · " + review.getComment())));
            if (reviewCount == 0) list.getChildren().add(new Label("No reviews yet."));
            list.setMaxWidth(Double.MAX_VALUE);
            return list;
        }
        VBox list=card("Completed sessions");listings.stream().filter(this::done).forEach(l->list.getChildren().add(new Label(l.title()+" · "+l.schedule())));
        if(list.getChildren().size()==1)list.getChildren().add(empty("Nothing completed yet","Mark a class completed from My Classes."));
        VBox ratings=card("Your rating",new Label("New   ·   0 reviews"));for(int i=5;i>=1;i--)ratings.getChildren().add(new HBox(8,new Label(""+i),new ProgressBar(0),new Label("0")));
        return new HBox(14,list,ratings);
    }
    private Node profile(){
        TextField name=new TextField(tutor.getName()),prog=new TextField(program),fee=new TextField(""+tutor.getHourlyRate());TextArea about=new TextArea(bio);about.setPrefRowCount(2);about.setWrapText(true);
        var level=choice(List.of("1","2","3","4","5"),year);var format=choice(List.of("Face-to-face","Online","Hybrid"),mode);
        Runnable saveDetails=()->{
            double hourly=price(fee);if(name.getText().isBlank())throw new IllegalArgumentException("Name is required.");
            tutor.updateProfile(name.getText().trim(),tutor.getEmail(),tutor.getUniversity());
            try{tutor.setRate(hourly);}catch(Exception ex){throw new IllegalArgumentException(ex.getMessage());}
            program=prog.getText();bio=about.getText();year=level.getValue();mode=format.getValue();
        };
        Button save=action("Save changes",()->{saveDetails.run();show(3);});save.getStyleClass().add("primary");
        VBox details=card("Your details",field("Full name",name),field("Program",prog),field("Year level",level),field("Bio",about),field("Hourly rate (PHP)",fee),field("Mode",format),save);
        details.getStyleClass().add("profile-step-card");
        var subject=choice(subjects,subjects.get(0));VBox courses=card("Courses I teach");
        if(tutor.getCourses().isEmpty())courses.getChildren().add(new Label("None yet"));
        for(Course course:tutor.getCourses()){
            Label courseName=new Label(course.getName());Region gap=new Region();HBox.setHgrow(gap,Priority.ALWAYS);
            Button remove=action("Remove",()->{
                if(Dialogs.confirm("Remove "+course.getName()+" from the courses you teach?")){
                    tutor.removeCourse(course);show(3);
                }
            });
            HBox row=new HBox(10,courseName,gap,remove);row.setAlignment(Pos.CENTER_LEFT);courses.getChildren().add(row);
        }
        courses.getChildren().addAll(subject,action("Add course",()->{String s=subject.getValue();tutor.addCourse(new Course(s,s,"Academic","Group"));show(3);}));
        var day=choice(Arrays.stream(DayOfWeek.values()).map(Enum::name).toList(),"MONDAY");TextField start=new TextField("09:00"),end=new TextField("12:00");
        VBox hours=card("Availability");if(tutor.getAvailableSchedules().isEmpty())hours.getChildren().add(new Label("No hours set"));
        for(var a:tutor.getAvailableSchedules())hours.getChildren().add(new Label(a.day()+" "+a.startTime()+"–"+a.endTime()));
        hours.getChildren().addAll(day,new HBox(6,start,end),action("Add hours",()->{
            try{DayOfWeek d=DayOfWeek.valueOf(day.getValue());LocalTime s=LocalTime.parse(start.getText()),e=LocalTime.parse(end.getText());
                for(var a:tutor.getAvailableSchedules())if(a.day()==d&&s.isBefore(a.endTime())&&a.startTime().isBefore(e))throw new IllegalArgumentException("This time overlaps an existing block.");
                tutor.addAvailability(d,s,e);
            }catch(Exception ex){throw new IllegalArgumentException(ex.getMessage());}show(3);
        }));
        courses.getStyleClass().add("profile-step-card");
        hours.getStyleClass().add("profile-step-card");
        VBox summary = card(tutor.getName(),new Label(tutor.getSrCode()+" · "+tutor.getEmail()),
                new Label(tutor.getUniversity()));
        summary.getStyleClass().add("profile-summary");
        VBox right = new VBox(14,courses,hours);
        HBox columns = new HBox(18,details,right);
        columns.getStyleClass().add("profile-columns");
        return new VBox(14,summary,columns);
    }
}
