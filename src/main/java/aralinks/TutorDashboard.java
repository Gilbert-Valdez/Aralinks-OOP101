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
    private static VBox empty(String title,String hint) {
        VBox content = box(image("/mascot/sparty-happy.png",85),new Label(title),new Label(hint));
        content.setAlignment(Pos.CENTER); content.setMinHeight(180); return content;
    }
    private void show(int index) {
        if (resizeListener != null) shell.widthProperty().removeListener(resizeListener);
        classColumns = null;
        page = pages[index];
        VBox nav = box(image("/logo/aralinks-logo.png",143)); nav.getStyleClass().add("rail");
        for (int i=0;i<pages.length;i++) {
            int target=i; Button b=action(pages[i],()->show(target));
            StackPane iconSlot = new StackPane(spartyIcon(icons[i]));
            iconSlot.setMinSize(24, 24);
            iconSlot.setPrefSize(24, 24);
            iconSlot.setMaxSize(24, 24);
            b.setGraphic(iconSlot);
            b.getStyleClass().add("nav-item");
            if (i == 1 && store != null) {
                long count = store.joinRequests.stream().filter(r -> r.listing.tutor() == tutor && r.status == DemoStore.JoinStatus.PENDING).count()
                        + store.privateRequests.stream().filter(r -> r.getTutor() == tutor && r.isPending()).count();
                if (count > 0) b.setText("Requests     " + count);
            }
            b.setMaxWidth(Double.MAX_VALUE); if(i==index)b.getStyleClass().add("selected"); nav.getChildren().add(b);
        }
        Region spacer=new Region(); VBox.setVgrow(spacer,Priority.ALWAYS);
        Button resetButton = action("Reset demo",()->{
            if(new Alert(Alert.AlertType.CONFIRMATION,"Reset this tutor demo?").showAndWait().orElse(ButtonType.CANCEL)==ButtonType.OK){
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
        initials.setMinSize(36, 36);
        initials.setPrefSize(36, 36);
        initials.setMaxSize(36, 36);
        Label accountName = new Label(tutor.getName());
        accountName.setWrapText(true);
        accountName.getStyleClass().add("account-name");
        Label role = new Label("TUTOR");
        role.getStyleClass().add("account-role");
        VBox identity = new VBox(2, accountName, role);
        HBox account = new HBox(10, initials, identity);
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
                : (int) store.listings.stream().filter(item -> item.tutor() == tutor
                && item.model().getStatus() == aralinks.model.enums.ClassStatus.COMPLETED).count();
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
        String[] tips={"Enrollment closes when all seats are filled.","Accept a join request to reserve a seat.","Completed classes appear in your history.","Keep your courses and availability up to date."};
        Label tip=new Label(tips[index]);tip.setWrapText(true);
        HBox mascotTip = new HBox(8,image("/mascot/sparty-pointing.png",65),tip);
        mascotTip.getStyleClass().add("mascot-tip");
        aside.getChildren().add(mascotTip);aside.setPrefWidth(290);
        HBox layout=new HBox(22,main,aside);layout.getStyleClass().add("canvas");HBox.setHgrow(main,Priority.ALWAYS);
        ScrollPane scroll=new ScrollPane(layout);scroll.setFitToWidth(true); shell.setCenter(scroll);
        Runnable responsive = () -> {
            boolean narrow = shell.getWidth() > 0 && shell.getWidth() < 1050;
            shell.setTop(narrow ? mobileHeader : null);
            shell.setLeft(narrow ? null : nav);
            if (narrow) {
                layout.setStyle("-fx-padding: 16;");
                main.setPrefWidth(Math.max(260, shell.getWidth() - 32));
                layout.getChildren().remove(aside);
                if (classColumns instanceof HBox columns && columns.getChildren().size() == 2) {
                    Node form = columns.getChildren().get(0);
                    Node summary = columns.getChildren().get(1);
                    columns.getChildren().clear();
                    VBox stacked = new VBox(14, form, summary);
                    main.getChildren().set(2, stacked);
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
                    HBox columns = new HBox(18, form, summary);
                    main.getChildren().set(2, columns);
                    classColumns = columns;
                }
            }
        };
        resizeListener = (observable, oldWidth, newWidth) -> responsive.run();
        shell.widthProperty().addListener(resizeListener);
        responsive.run();
    }
    private boolean done(Listing l){return l.model().getStatus()==aralinks.model.enums.ClassStatus.COMPLETED;}
    private VBox upNext() {
        VBox card = card("Up next");
        if (store != null) {
            store.listings.stream().filter(item -> item.tutor() == tutor
                    && item.model().getStatus() == aralinks.model.enums.ClassStatus.OPEN)
                    .findFirst().ifPresent(item -> {
                        card.getChildren().add(new Label(item.title()));
                        card.getChildren().add(new Label(item.schedule()));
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
        ComboBox<String> subject=choice(subjects,null), platform=choice(List.of("Google Meet","Zoom","In person"),"Google Meet");subject.setPromptText("Select subject");
        FlowPane days=new FlowPane(4,4);List<ToggleButton> buttons=new ArrayList<>();
        for(String day:List.of("Mon","Tue","Wed","Thu","Fri","Sat","Sun")){ToggleButton b=new ToggleButton(day);buttons.add(b);days.getChildren().add(b);}
        TextField link=new TextField(); Spinner<Integer> seats=new Spinner<>(2,50,5);
        Button create=action("Create class",()->{
            var selected=buttons.stream().filter(ToggleButton::isSelected).map(ButtonBase::getText).toList();
            if(title.getText().isBlank()||subject.getValue()==null||selected.isEmpty())throw new IllegalArgumentException("Enter a title, subject and at least one day.");
            LocalTime from=LocalTime.parse(start.getText()), to=LocalTime.parse(end.getText());if(!to.isAfter(from))throw new IllegalArgumentException("End time must follow start time.");
            double price=price(rate);Course course=new Course(subject.getValue(),subject.getValue(),"Academic","Group");
            TutoringClass group=new TutoringClass(UUID.randomUUID().toString(),tutor,course,seats.getValue(),price);
            try{if(!link.getText().isBlank())group.setClassroomLink(link.getText().trim());}catch(Exception ex){throw new IllegalArgumentException(ex.getMessage());}
            if (store != null) {
                store.listings.add(new DemoStore.Listing(title.getText().trim(), course, tutor,
                        String.join(", ", selected) + " · " + from + "–" + to,
                        platform.getValue(), group, bannerKeyForSubject(subject.getValue())));
            } else {
                listings.add(new Listing(title.getText().trim(),course.getName(),String.join(", ",selected)+" "+from+"–"+to,platform.getValue(),price,group));
            }
            show(0);
        }); create.getStyleClass().add("primary");
        HBox times = new HBox(8,field("Start",start),field("End",end));
        HBox.setHgrow(times.getChildren().get(0),Priority.ALWAYS);
        HBox.setHgrow(times.getChildren().get(1),Priority.ALWAYS);
        start.setPrefColumnCount(5); end.setPrefColumnCount(5);
        HBox capacity = new HBox(10,field("Max tutees",seats),field("Rate / tutee (₱)",rate));
        VBox form = card("Create a class",field("Class title",title),field("Subject",subject),
                field("Schedule",days),times,capacity,field("Platform",platform),
                field("Classroom link",link),create);
        form.getStyleClass().add("class-form");
        form.setPrefWidth(335);
        VBox active=card("My classes");
        if (store != null) {
            for (DemoStore.Listing listing : store.listings) {
                if (listing.tutor() != tutor || listing.model().getStatus() == aralinks.model.enums.ClassStatus.CANCELLED) continue;
                Label titleLabel = new Label(listing.title()); titleLabel.getStyleClass().add("row-title");
                Label status = new Label(listing.model().getStatus() == aralinks.model.enums.ClassStatus.COMPLETED
                        ? "COMPLETED" : listing.model().isFull() ? "FULL" : "SCHEDULED");
                status.getStyleClass().add("status-pill");
                VBox className = new VBox(3,titleLabel,status); className.setPrefWidth(200);
                Label scheduleLabel = new Label(listing.schedule().replace(" · ","\n"));
                scheduleLabel.setPrefWidth(95);
                Label occupancy = new Label(listing.model().getParticipants().size()+"/"+listing.model().getMaxCapacity());
                occupancy.setPrefWidth(50);
                Button manage = action("Manage",() -> manageClass(listing));
                HBox row = new HBox(10,className,scheduleLabel,occupancy,manage);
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
        if(active.getChildren().size()==1)active.getChildren().add(empty("No classes yet","Create your first class on the left."));
        long pendingCount = store == null ? pending.size() : store.joinRequests.stream()
                .filter(request -> request.listing.tutor() == tutor
                        && request.status == DemoStore.JoinStatus.PENDING).count();
        VBox requestsCard=card("Join requests");
        if (store != null) store.joinRequests.stream().filter(r -> r.listing.tutor() == tutor
                && r.status == DemoStore.JoinStatus.PENDING).forEach(r -> {
            Label name = new Label(r.learner.getName()); name.getStyleClass().add("row-title");
            VBox info = new VBox(3,name,new Label(r.message),new Label(r.listing.title()));
            HBox row = new HBox(10,info,action("Accept",()->{store.accept(r);show(0);}),
                    action("Decline",()->{store.decline(r);show(0);}));
            row.setAlignment(Pos.CENTER_LEFT); row.getStyleClass().add("class-row");
            requestsCard.getChildren().add(row);
        });
        if (requestsCard.getChildren().size() == 1) requestsCard.getChildren().add(new Label("No new requests"));
        VBox right=box(active,requestsCard);
        right.getStyleClass().add("class-summary");
        HBox.setHgrow(right,Priority.ALWAYS);
        HBox columns=new HBox(18,form,right);
        columns.setAlignment(Pos.TOP_LEFT);
        classColumns = columns;
        return columns;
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
        VBox participants = card("Participants & attendance");
        for (Learner learner : listing.model().getParticipants()) {
            ToggleButton present = new ToggleButton("Present");
            present.setSelected(true);
            present.setDisable(status == aralinks.model.enums.ClassStatus.COMPLETED
                    || status == aralinks.model.enums.ClassStatus.CANCELLED);
            Button remove = action("Remove",()->{listing.model().removeLearner(learner);manageClass(listing);});
            remove.setDisable(!editable);
            HBox row = new HBox(12,new Label(learner.getName()),present,remove);
            row.setAlignment(Pos.CENTER_LEFT);
            participants.getChildren().add(row);
        }
        Button complete = action("Mark session completed",()->{
            completeClass(listing.model());
        }); complete.getStyleClass().add("primary");
        boolean terminal = status == aralinks.model.enums.ClassStatus.COMPLETED
                || status == aralinks.model.enums.ClassStatus.CANCELLED;
        complete.setDisable(terminal);
        if (status == aralinks.model.enums.ClassStatus.COMPLETED) complete.setText("Session completed");
        if (status == aralinks.model.enums.ClassStatus.CANCELLED) complete.setText("Class cancelled");
        Button cancel = action("Cancel class",()->{
            if (new Alert(Alert.AlertType.CONFIRMATION,"Cancel this class?").showAndWait().orElse(ButtonType.CANCEL)==ButtonType.OK) {
                listing.model().cancel(); show(0);
            }
        });
        cancel.setDisable(terminal);
        participants.getChildren().addAll(complete,cancel);
        ComboBox<String> platform = choice(List.of("Google Meet","Zoom","Discord","In person"),listing.platform());
        TextField link = new TextField(listing.model().getClassroomLink());
        link.setPromptText("https://...");
        Button save = action("Save link",()->{
            try { listing.model().setClassroomLink(link.getText().trim()); }
            catch (Exception error) { throw new IllegalArgumentException(error.getMessage()); }
            manageClass(listing);
        }); save.getStyleClass().add("blue-action");
        VBox classroom = card("Classroom info",new Label("AraLinks stores the link — the call itself happens on the external platform."),
                field("Platform",platform),field("Classroom link",link),save);
        HBox content = new HBox(18,participants,classroom);
        content.getStyleClass().add("detail-columns");
        showDetail("Class · " + listing.title(),listing.course().getName()+" · "+listing.schedule(),content);
    }

    private void completeClass(TutoringClass tutoringClass) {
        if (tutoringClass.getStatus() == aralinks.model.enums.ClassStatus.ONGOING) {
            tutoringClass.endClass();
        } else {
            tutoringClass.startClass();
            tutoringClass.endClass();
        }
        show(2);
    }

    private void showDetail(String title,String subtitle,Node content) {
        VBox main = new VBox(14,new Label(title),new Label(subtitle),content);
        main.getStyleClass().add("detail-main");
        Button back = action("← MY CLASSES",()->show(0));
        main.getChildren().add(0,back);
        HBox layout = new HBox(28,main,upNext());
        layout.getStyleClass().add("canvas");
        shell.setCenter(new ScrollPane(layout));
    }
    private Node requests(){
        if (store != null) {
            VBox list = new VBox(13);
            for (DemoStore.JoinRequest request : store.joinRequests) {
                if (request.listing.tutor() != tutor) continue;
                VBox row = card(request.learner.getName() + "     JOIN CLASS     " + request.status,
                        new Label(request.listing.title() + " · " + request.listing.model().getParticipants().size()
                                + "/" + request.listing.model().getMaxCapacity() + " filled"));
                if (!request.message.isBlank()) row.getChildren().add(new Label(request.message));
                if (request.status == DemoStore.JoinStatus.PENDING) {
                    row.getChildren().add(new HBox(8,
                            action("Accept", () -> { store.accept(request); show(1); }),
                            action("Decline", () -> { store.decline(request); show(1); })));
                }
                row.getStyleClass().add("class-row");
                list.getChildren().add(row);
            }
            for (Request request : store.privateRequests) {
                if (request.getTutor() != tutor) continue;
                VBox row = card(request.getLearner().getName() + "     PRIVATE     " + (request.isPending()?"PENDING":"ACCEPTED"),
                        new Label(request.getDetails()));
                if (request.isPending()) {
                    row.getChildren().add(new HBox(8,
                            action("Accept", () -> {
                                LocalDate date = LocalDate.now().with(
                                        java.time.temporal.TemporalAdjusters.nextOrSame(request.getDay()));
                                try { store.sessions.add(tutor.acceptRequest(request,
                                        UUID.randomUUID().toString(), date)); }
                                catch (Exception error) { throw new IllegalStateException(error.getMessage(), error); }
                                show(1);
                            }),
                            action("Decline", () -> {
                                try { tutor.declineRequest(request); }
                                catch (Exception error) { throw new IllegalStateException(error.getMessage(), error); }
                                show(1);
                            })));
                }
                row.getStyleClass().add("class-row");
                list.getChildren().add(row);
            }
            for (TutoringSession session : store.sessions) {
                if (session.getTutor() != tutor
                        || session.getStatus() != aralinks.model.enums.SessionStatus.SCHEDULED) continue;
                VBox row = card("Scheduled private session", new Label(session.getDetails()),
                        action("Mark completed", () -> { tutor.completeSession(session); show(2); }));
                row.getStyleClass().add("class-row");
                list.getChildren().add(row);
            }
            if (list.getChildren().isEmpty())
                list.getChildren().add(empty("No requests yet", "Learner requests will appear here."));
            return list;
        }
        VBox list=card("Join requests");if(pending.isEmpty())list.getChildren().add(empty("No requests yet","When learners request you, they show up here."));
        for(Listing l:pending)list.getChildren().add(box(new Label(guest.getName()+" · "+l.title()),new HBox(8,action("Accept",()->{l.model().addLearner(guest);pending.remove(l);show(1);}),action("Decline",()->{pending.remove(l);show(1);}))));
        return list;
    }
    private Node history(){
        if (store != null) {
            VBox list = card("Completed sessions");
            store.listings.stream().filter(item -> item.tutor() == tutor
                    && item.model().getStatus() == aralinks.model.enums.ClassStatus.COMPLETED)
                    .forEach(item -> list.getChildren().add(new Label(item.title() + " · "
                            + item.model().getParticipants().size() + " learners")));
            store.sessions.stream().filter(session -> session.getTutor() == tutor
                    && session.getStatus() == aralinks.model.enums.SessionStatus.COMPLETED)
                    .forEach(session -> list.getChildren().add(new Label(session.getDetails())));
            long reviewCount = store.reviews.stream()
                    .filter(review -> review.getTutor() == tutor).count();
            double averageRating = reviewCount == 0 ? 0 : tutor.computeAverageRating(store.reviews);
            String summary = reviewCount == 0 ? "★ — · 0 reviews"
                    : String.format("★ %.1f · %d reviews", averageRating, reviewCount);
            VBox ratings = card("Your rating",new Label(summary));
            store.reviews.stream().filter(review -> review.getTutor() == tutor)
                    .forEach(review -> ratings.getChildren().add(new Label(
                            "★".repeat(review.getRating()) + "☆".repeat(5 - review.getRating())
                                    + " · " + review.getAuthor().getName()
                                    + " · " + review.getComment())));
            if (ratings.getChildren().size() == 1)
                ratings.getChildren().add(new Label("No reviews yet."));
            if (list.getChildren().size() == 1)
                list.getChildren().add(empty("Nothing completed yet", "Complete a class from My Classes."));
            HBox columns = new HBox(18,list,ratings);
            columns.getStyleClass().add("history-columns");
            return columns;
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
        var subject=choice(subjects,subjects.get(0));VBox courses=card("Courses I teach",new Label(tutor.getCourses().isEmpty()?"None yet":tutor.getCourses().toString()),subject,action("Add course",()->{String s=subject.getValue();tutor.addCourse(new Course(s,s,"Academic","Group"));show(3);}));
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
