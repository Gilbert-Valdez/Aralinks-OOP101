package aralinks;

import aralinks.model.Course;
import aralinks.model.Request;
import aralinks.model.Review;
import aralinks.model.TutoringClass;
import aralinks.model.TutoringClass.SavedMeeting;
import aralinks.model.TutoringClass.SavedRun;
import aralinks.model.TutoringSession;
import aralinks.model.enums.ClassStatus;
import aralinks.model.enums.MeetingStatus;
import aralinks.model.enums.RequestStatus;
import aralinks.model.enums.SessionStatus;
import aralinks.model.Availability;
import aralinks.model.ClassMeeting;
import aralinks.model.ClassRun;
import aralinks.users.Administrator;
import aralinks.users.Learner;
import aralinks.users.Tutor;
import aralinks.users.User;

import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * Keeps AraLinks data in a SQLite file so it survives closing the app.
 *
 * <p>Saving writes a full copy of the {@link DemoStore} in one transaction, and is skipped when nothing
 * changed since the last save. Loading rebuilds every object and puts it back in the store.
 */
final class Database implements AutoCloseable {
    /** The database file, in the folder the app is started from. Tests pass their own path. */
    static final String DEFAULT_FILE = "aralinks.db";
    private static final String SCHEMA_VERSION = "1";

    /** One table: its name, columns in insert order, and the SQL that creates it. */
    private record Table(String name, List<String> columns, String create) {}

    private static final List<Table> TABLES = List.of(
            table("subjects", "pos INTEGER PRIMARY KEY, name TEXT NOT NULL"),
            table("courses", "id TEXT PRIMARY KEY, name TEXT NOT NULL, category TEXT, type TEXT,"
                    + " in_catalog INTEGER NOT NULL"),
            table("users", "pos INTEGER PRIMARY KEY, id TEXT NOT NULL UNIQUE, role TEXT NOT NULL,"
                    + " sr_code TEXT NOT NULL, name TEXT NOT NULL, email TEXT NOT NULL, password TEXT NOT NULL,"
                    + " university TEXT NOT NULL, active INTEGER NOT NULL, photo_uri TEXT NOT NULL,"
                    + " year_level INTEGER, program TEXT, hourly_rate REAL, bio TEXT, mode TEXT, admin_id TEXT"),
            table("tutor_courses", "tutor_id TEXT NOT NULL, pos INTEGER NOT NULL, course_id TEXT NOT NULL,"
                    + " PRIMARY KEY (tutor_id, pos)"),
            table("availability", "tutor_id TEXT NOT NULL, pos INTEGER NOT NULL, day TEXT NOT NULL,"
                    + " start_time TEXT NOT NULL, end_time TEXT NOT NULL, PRIMARY KEY (tutor_id, pos)"),
            table("classes", "pos INTEGER PRIMARY KEY, id TEXT NOT NULL UNIQUE, title TEXT NOT NULL,"
                    + " course_id TEXT NOT NULL, tutor_id TEXT NOT NULL, platform TEXT NOT NULL,"
                    + " banner_key TEXT NOT NULL, max_capacity INTEGER NOT NULL, rate REAL NOT NULL,"
                    + " status TEXT NOT NULL, classroom_link TEXT NOT NULL, address TEXT NOT NULL,"
                    + " chat_link TEXT NOT NULL, days TEXT NOT NULL, start_time TEXT, end_time TEXT,"
                    + " start_date TEXT NOT NULL, created_on TEXT NOT NULL, live_date TEXT, live_since TEXT,"
                    + " listed INTEGER NOT NULL"),
            table("class_members", "class_id TEXT NOT NULL, pos INTEGER NOT NULL, learner_id TEXT NOT NULL,"
                    + " PRIMARY KEY (class_id, pos)"),
            table("class_runs", "class_id TEXT NOT NULL, number INTEGER NOT NULL, ended_on TEXT,"
                    + " PRIMARY KEY (class_id, number)"),
            table("run_members", "class_id TEXT NOT NULL, run_number INTEGER NOT NULL, pos INTEGER NOT NULL,"
                    + " learner_id TEXT NOT NULL, PRIMARY KEY (class_id, run_number, pos)"),
            // run_number 0 holds the meetings of the run that is still going.
            table("meetings", "class_id TEXT NOT NULL, run_number INTEGER NOT NULL, pos INTEGER NOT NULL,"
                    + " date TEXT NOT NULL, status TEXT NOT NULL, note TEXT NOT NULL,"
                    + " PRIMARY KEY (class_id, run_number, pos)"),
            table("meeting_attendees", "class_id TEXT NOT NULL, run_number INTEGER NOT NULL,"
                    + " meeting_pos INTEGER NOT NULL, pos INTEGER NOT NULL, learner_id TEXT NOT NULL,"
                    + " PRIMARY KEY (class_id, run_number, meeting_pos, pos)"),
            table("join_requests", "pos INTEGER PRIMARY KEY, learner_id TEXT NOT NULL, class_id TEXT NOT NULL,"
                    + " message TEXT NOT NULL, status TEXT NOT NULL"),
            table("requests", "pos INTEGER PRIMARY KEY, id TEXT NOT NULL UNIQUE, learner_id TEXT NOT NULL,"
                    + " tutor_id TEXT NOT NULL, course_id TEXT NOT NULL, day TEXT NOT NULL,"
                    + " start_time TEXT NOT NULL, end_time TEXT NOT NULL, message TEXT NOT NULL, status TEXT NOT NULL"),
            table("sessions", "pos INTEGER PRIMARY KEY, id TEXT NOT NULL UNIQUE, tutor_id TEXT NOT NULL,"
                    + " learner_id TEXT NOT NULL, course_id TEXT NOT NULL, date TEXT NOT NULL,"
                    + " start_time TEXT NOT NULL, end_time TEXT NOT NULL, hourly_rate REAL NOT NULL,"
                    + " status TEXT NOT NULL, platform TEXT NOT NULL, meeting_link TEXT NOT NULL,"
                    + " chat_link TEXT NOT NULL, live_since TEXT"),
            table("reviews", "pos INTEGER PRIMARY KEY, id TEXT NOT NULL UNIQUE, author_id TEXT NOT NULL,"
                    + " session_id TEXT, class_id TEXT, rating INTEGER NOT NULL, comment TEXT NOT NULL,"
                    + " date_submitted TEXT NOT NULL, edited_on TEXT"));

    private final Connection connection;
    /** What was last written, so an autosave with no changes does nothing. */
    private Map<String, List<List<Object>>> lastSaved;

    Database(Path file) throws SQLException {
        connection = DriverManager.getConnection("jdbc:sqlite:" + file.toAbsolutePath());
        try (Statement statement = connection.createStatement()) {
            statement.execute("CREATE TABLE IF NOT EXISTS meta (key TEXT PRIMARY KEY, value TEXT NOT NULL)");
            for (Table table : TABLES) statement.execute(table.create());
        }
    }

    @Override
    public void close() throws SQLException {
        connection.close();
    }

    // ================================================================ Saving

    /** Writes the store to the file. Returns false when nothing changed since the last save. */
    boolean save(DemoStore store) throws SQLException {
        Map<String, List<List<Object>>> snapshot = snapshot(store);
        if (snapshot.equals(lastSaved)) return false;
        connection.setAutoCommit(false);
        try {
            try (Statement statement = connection.createStatement()) {
                for (Table table : TABLES) statement.execute("DELETE FROM " + table.name());
            }
            for (Table table : TABLES) insertAll(table, snapshot.get(table.name()));
            try (PreparedStatement meta = connection.prepareStatement(
                    "INSERT OR REPLACE INTO meta (key, value) VALUES ('schema_version', ?)")) {
                meta.setString(1, SCHEMA_VERSION);
                meta.executeUpdate();
            }
            connection.commit();
        } catch (SQLException | RuntimeException error) {
            connection.rollback();
            throw error;
        } finally {
            connection.setAutoCommit(true);
        }
        lastSaved = snapshot;
        return true;
    }

    private void insertAll(Table table, List<List<Object>> rows) throws SQLException {
        String marks = table.columns().stream().map(column -> "?").collect(Collectors.joining(", "));
        String sql = "INSERT INTO " + table.name() + " (" + String.join(", ", table.columns()) + ") VALUES (" + marks + ")";
        try (PreparedStatement insert = connection.prepareStatement(sql)) {
            for (List<Object> row : rows) {
                for (int i = 0; i < row.size(); i++) insert.setObject(i + 1, row.get(i));
                insert.addBatch();
            }
            insert.executeBatch();
        }
    }

    /** Every table's rows, built from the store. Values are Strings, Integers, Doubles or null. */
    static Map<String, List<List<Object>>> snapshot(DemoStore store) {
        Map<String, List<List<Object>>> rows = new LinkedHashMap<>();
        for (Table table : TABLES) rows.put(table.name(), new ArrayList<>());

        for (int i = 0; i < store.subjects.size(); i++) rows.get("subjects").add(row(i, store.subjects.get(i)));

        // Courses: the store's catalog plus any course a tutor or class uses.
        Map<String, Course> allCourses = new HashMap<>();
        store.courses.values().forEach(course -> allCourses.put(course.courseId(), course));
        store.users.stream().filter(user -> user instanceof Tutor)
                .flatMap(user -> ((Tutor) user).getCourses().stream())
                .forEach(course -> allCourses.putIfAbsent(course.courseId(), course));
        store.listings.forEach(listing -> allCourses.putIfAbsent(listing.course().courseId(), listing.course()));
        allCourses.values().stream().sorted(Comparator.comparing(Course::courseId)).forEach(course ->
                rows.get("courses").add(row(course.courseId(), course.name(), course.category(), course.type(),
                        store.courses.containsValue(course) ? 1 : 0)));

        for (int i = 0; i < store.users.size(); i++) {
            User user = store.users.get(i);
            Integer year = null;
            String program = null, bio = null, mode = null, adminId = null;
            Double rate = null;
            if (user instanceof Learner learner) {
                year = learner.getYearLevel();
                program = learner.getProgram();
            } else if (user instanceof Tutor tutor) {
                year = tutor.getYearLevel();
                program = tutor.getProgram();
                rate = tutor.getHourlyRate();
                bio = tutor.getBio();
                mode = tutor.getMode();
                List<Course> courses = tutor.getCourses();
                for (int c = 0; c < courses.size(); c++) {
                    rows.get("tutor_courses").add(row(tutor.getUserId(), c, courses.get(c).courseId()));
                }
                List<Availability> blocks = tutor.getAvailableSchedules();
                for (int b = 0; b < blocks.size(); b++) {
                    Availability block = blocks.get(b);
                    rows.get("availability").add(row(tutor.getUserId(), b, block.day().name(),
                            text(block.startTime()), text(block.endTime())));
                }
            } else if (user instanceof Administrator admin) {
                adminId = admin.getAdminId();
            }
            rows.get("users").add(row(i, user.getUserId(), user.getRole(), user.getSrCode(), user.getName(),
                    user.getEmail(), user.getPassword(), user.getUniversity(), user.isActive() ? 1 : 0,
                    user.getPhotoUri(), year, program, rate, bio, mode, adminId));
        }

        // Classes: the listed ones, then deleted classes that reviews still point to, so ratings survive.
        List<DemoStore.Listing> classes = new ArrayList<>(store.listings);
        store.reviews.stream().map(Review::getTutoringClass).filter(Objects::nonNull).distinct()
                .filter(model -> store.listings.stream().noneMatch(listing -> listing.model() == model))
                .forEach(model -> classes.add(new DemoStore.Listing(model.getCourse().getName(), model.getCourse(),
                        model.getTutor(), "", model, DemoStore.CUSTOM_BANNER)));
        for (int i = 0; i < classes.size(); i++) {
            DemoStore.Listing listing = classes.get(i);
            TutoringClass model = listing.model();
            String id = model.getId();
            String days = model.getDays().stream().map(DayOfWeek::name).collect(Collectors.joining(","));
            rows.get("classes").add(row(i, id, listing.title(), listing.course().courseId(),
                    listing.tutor().getUserId(), listing.platform(), listing.bannerKey(), model.getMaxCapacity(),
                    model.getRate(), model.getStatus().name(), model.getClassroomLink(), model.getAddress(),
                    model.getChatLink(), days, text(model.getStartTime()), text(model.getEndTime()),
                    text(model.getStartDate()), text(model.getCreatedOn()), text(model.getLiveDate()),
                    text(model.getLiveSince()), i < store.listings.size() ? 1 : 0));
            List<Learner> members = model.getParticipants();
            for (int m = 0; m < members.size(); m++) rows.get("class_members").add(row(id, m, members.get(m).getUserId()));
            addMeetings(rows, id, 0, model.getMeetings());
            for (ClassRun run : model.getPastRuns()) {
                rows.get("class_runs").add(row(id, run.getNumber(), text(run.getEndedOn())));
                for (int m = 0; m < run.getMembers().size(); m++) {
                    rows.get("run_members").add(row(id, run.getNumber(), m, run.getMembers().get(m).getUserId()));
                }
                addMeetings(rows, id, run.getNumber(), run.getMeetings());
            }
        }

        for (int i = 0; i < store.joinRequests.size(); i++) {
            DemoStore.JoinRequest request = store.joinRequests.get(i);
            rows.get("join_requests").add(row(i, request.learner.getUserId(), request.listing.model().getId(),
                    request.message, request.status.name()));
        }

        for (int i = 0; i < store.privateRequests.size(); i++) {
            Request request = store.privateRequests.get(i);
            rows.get("requests").add(row(i, request.getId(), request.getLearner().getUserId(),
                    request.getTutor().getUserId(), request.getCourse().courseId(), request.getDay().name(),
                    text(request.getStart()), text(request.getEnd()), request.getMessage(),
                    request.getStatus().name()));
        }

        for (int i = 0; i < store.sessions.size(); i++) {
            TutoringSession session = store.sessions.get(i);
            rows.get("sessions").add(row(i, session.getId(), session.getTutor().getUserId(),
                    session.getLearner().getUserId(), session.getCourse().courseId(), text(session.getDate()),
                    text(session.getStart()), text(session.getEnd()), session.getHourlyRate(),
                    session.getStatus().name(), session.getPlatform(), session.getMeetingLink(),
                    session.getChatLink(), text(session.getLiveSince())));
        }

        for (int i = 0; i < store.reviews.size(); i++) {
            Review review = store.reviews.get(i);
            rows.get("reviews").add(row(i, review.getId(), review.getAuthor().getUserId(),
                    review.getSession() == null ? null : review.getSession().getId(),
                    review.getTutoringClass() == null ? null : review.getTutoringClass().getId(),
                    review.getRating(), review.getComment(), text(review.getDateSubmitted()),
                    text(review.getEditedOn())));
        }
        return rows;
    }

    private static void addMeetings(Map<String, List<List<Object>>> rows, String classId, int run,
                                    List<ClassMeeting> meetings) {
        for (int m = 0; m < meetings.size(); m++) {
            ClassMeeting meeting = meetings.get(m);
            rows.get("meetings").add(row(classId, run, m, text(meeting.getDate()), meeting.getStatus().name(),
                    meeting.getNote()));
            List<Learner> attendees = meeting.getAttendees();
            for (int a = 0; a < attendees.size(); a++) {
                rows.get("meeting_attendees").add(row(classId, run, m, a, attendees.get(a).getUserId()));
            }
        }
    }

    // ================================================================ Loading

    /**
     * Replaces the store's contents with the saved data. Returns false, leaving the store as it was,
     * when the file has nothing saved yet.
     */
    boolean load(DemoStore store) throws SQLException {
        if (!hasData()) return false;
        try {
            store.clear();
            readInto(store);
        } catch (SQLException error) {
            throw error;
        } catch (Exception error) {
            throw new SQLException("The saved data could not be loaded: " + error.getMessage(), error);
        }
        lastSaved = snapshot(store);
        return true;
    }

    private boolean hasData() throws SQLException {
        try (Statement statement = connection.createStatement();
             ResultSet result = statement.executeQuery("SELECT value FROM meta WHERE key = 'schema_version'")) {
            return result.next() && SCHEMA_VERSION.equals(result.getString(1));
        }
    }

    private void readInto(DemoStore store) throws Exception {
        for (Map<String, Object> row : rows("subjects", "pos")) store.subjects.add(str(row, "name"));

        Map<String, Course> courses = new HashMap<>();
        for (Map<String, Object> row : rows("courses", "id")) {
            Course course = new Course(str(row, "id"), str(row, "name"), str(row, "category"), str(row, "type"));
            courses.put(course.courseId(), course);
            if (num(row, "in_catalog") == 1) store.courses.put(course.name(), course);
        }

        Map<String, User> users = new HashMap<>();
        List<User> deactivated = new ArrayList<>();
        for (Map<String, Object> row : rows("users", "pos")) {
            String id = str(row, "id");
            User user = switch (str(row, "role")) {
                case "Administrator" -> {
                    // The store always has its one admin; saved profile changes go onto it.
                    store.admin.updateProfile(str(row, "name"), str(row, "email"), str(row, "university"));
                    yield store.admin;
                }
                case "Tutor" -> {
                    Tutor tutor = new Tutor(id, str(row, "sr_code"), str(row, "name"), str(row, "email"),
                            str(row, "password"), str(row, "university"), dbl(row, "hourly_rate"), str(row, "bio"));
                    tutor.setProgram(str(row, "program"));
                    tutor.setYearLevel(num(row, "year_level"));
                    tutor.setMode(str(row, "mode"));
                    yield tutor;
                }
                case "Learner" -> new Learner(id, str(row, "sr_code"), str(row, "name"), str(row, "email"),
                        str(row, "password"), str(row, "university"), num(row, "year_level"), str(row, "program"));
                default -> throw new IllegalStateException("Unknown role " + str(row, "role"));
            };
            user.setPhotoUri(str(row, "photo_uri"));
            if (num(row, "active") == 0) deactivated.add(user);
            users.put(id, user);
            store.users.add(user);
        }
        for (User user : deactivated) store.admin.manageUser(user, false);

        for (Map<String, Object> row : rows("tutor_courses", "tutor_id, pos")) {
            ((Tutor) users.get(str(row, "tutor_id"))).addCourse(courses.get(str(row, "course_id")));
        }
        for (Map<String, Object> row : rows("availability", "tutor_id, pos")) {
            ((Tutor) users.get(str(row, "tutor_id"))).addAvailability(DayOfWeek.valueOf(str(row, "day")),
                    LocalTime.parse(str(row, "start_time")), LocalTime.parse(str(row, "end_time")));
        }

        Map<String, DemoStore.Listing> classes = new HashMap<>();
        for (Map<String, Object> row : rows("classes", "pos")) {
            String id = str(row, "id");
            Tutor tutor = (Tutor) users.get(str(row, "tutor_id"));
            Course course = courses.get(str(row, "course_id"));
            TutoringClass model = new TutoringClass(id, tutor, course, num(row, "max_capacity"), dbl(row, "rate"));
            String days = str(row, "days");
            if (!days.isEmpty()) {
                model.setSchedule(Arrays.stream(days.split(",")).map(DayOfWeek::valueOf).toList(),
                        LocalTime.parse(str(row, "start_time")), LocalTime.parse(str(row, "end_time")));
            }
            model.setStartDate(LocalDate.parse(str(row, "start_date")));
            model.setCreatedOn(LocalDate.parse(str(row, "created_on")));
            if (!str(row, "classroom_link").isEmpty()) model.setClassroomLink(str(row, "classroom_link"));
            if (!str(row, "address").isBlank()) model.setAddress(str(row, "address"));
            model.setChatLink(str(row, "chat_link"));
            for (Map<String, Object> member : rows("class_members", "pos", "class_id = ?", id)) {
                model.addLearner((Learner) users.get(str(member, "learner_id")));
            }
            List<SavedRun> runs = new ArrayList<>();
            for (Map<String, Object> run : rows("class_runs", "number", "class_id = ?", id)) {
                int number = num(run, "number");
                List<Learner> members = rows("run_members", "pos", "class_id = ? AND run_number = ?", id, number)
                        .stream().map(member -> (Learner) users.get(str(member, "learner_id"))).toList();
                runs.add(new SavedRun(number, members, date(run, "ended_on"), savedMeetings(users, id, number)));
            }
            String liveSince = str(row, "live_since");
            model.restoreSaved(savedMeetings(users, id, 0), runs, ClassStatus.valueOf(str(row, "status")),
                    date(row, "live_date"), liveSince == null ? null : LocalDateTime.parse(liveSince));
            DemoStore.Listing listing = new DemoStore.Listing(str(row, "title"), course, tutor,
                    str(row, "platform"), model, str(row, "banner_key"));
            classes.put(id, listing);
            if (num(row, "listed") == 1) store.listings.add(listing);
        }

        for (Map<String, Object> row : rows("join_requests", "pos")) {
            DemoStore.JoinRequest request = new DemoStore.JoinRequest((Learner) users.get(str(row, "learner_id")),
                    classes.get(str(row, "class_id")), str(row, "message"));
            request.status = DemoStore.JoinStatus.valueOf(str(row, "status"));
            store.joinRequests.add(request);
        }

        for (Map<String, Object> row : rows("requests", "pos")) {
            Learner learner = (Learner) users.get(str(row, "learner_id"));
            Request request = new Request(str(row, "id"), learner, (Tutor) users.get(str(row, "tutor_id")),
                    courses.get(str(row, "course_id")), DayOfWeek.valueOf(str(row, "day")),
                    LocalTime.parse(str(row, "start_time")), LocalTime.parse(str(row, "end_time")), str(row, "message"));
            switch (RequestStatus.valueOf(str(row, "status"))) {
                case ACCEPTED -> request.accept();
                case DECLINED -> request.decline();
                case CANCELLED -> request.cancel();
                case PENDING -> { }
            }
            learner.restoreRequest(request);
            store.privateRequests.add(request);
        }

        Map<String, TutoringSession> sessions = new HashMap<>();
        for (Map<String, Object> row : rows("sessions", "pos")) {
            Tutor tutor = (Tutor) users.get(str(row, "tutor_id"));
            TutoringSession session = new TutoringSession(str(row, "id"), tutor,
                    (Learner) users.get(str(row, "learner_id")), courses.get(str(row, "course_id")),
                    LocalDate.parse(str(row, "date")), LocalTime.parse(str(row, "start_time")),
                    LocalTime.parse(str(row, "end_time")), dbl(row, "hourly_rate"));
            session.setMeeting(str(row, "platform"), str(row, "meeting_link"), str(row, "chat_link"));
            switch (SessionStatus.valueOf(str(row, "status"))) {
                case COMPLETED -> session.markCompleted();
                case CANCELLED -> session.cancel();
                case SCHEDULED -> {
                    if (str(row, "live_since") != null) session.startSession(LocalDateTime.parse(str(row, "live_since")));
                }
            }
            tutor.restoreSession(session);
            sessions.put(session.getId(), session);
            store.sessions.add(session);
        }

        for (Map<String, Object> row : rows("reviews", "pos")) {
            Learner author = (Learner) users.get(str(row, "author_id"));
            Review review = str(row, "session_id") != null
                    ? new Review(str(row, "id"), sessions.get(str(row, "session_id")), author,
                            num(row, "rating"), str(row, "comment"))
                    : new Review(str(row, "id"), classes.get(str(row, "class_id")).model(), author,
                            num(row, "rating"), str(row, "comment"));
            review.restoreDates(LocalDate.parse(str(row, "date_submitted")), date(row, "edited_on"));
            store.reviews.add(review);
        }
    }

    private List<SavedMeeting> savedMeetings(Map<String, User> users, String classId, int run) throws SQLException {
        List<SavedMeeting> meetings = new ArrayList<>();
        for (Map<String, Object> row : rows("meetings", "pos", "class_id = ? AND run_number = ?", classId, run)) {
            List<Learner> attendees = rows("meeting_attendees", "pos",
                    "class_id = ? AND run_number = ? AND meeting_pos = ?", classId, run, num(row, "pos"))
                    .stream().map(attendee -> (Learner) users.get(str(attendee, "learner_id"))).toList();
            meetings.add(new SavedMeeting(LocalDate.parse(str(row, "date")),
                    MeetingStatus.valueOf(str(row, "status")), attendees, str(row, "note")));
        }
        return meetings;
    }

    // ================================================================ Helpers

    private static Table table(String name, String columns) {
        List<String> names = Arrays.stream(columns.replaceAll(",\\s*PRIMARY KEY \\([^)]*\\)", "").split(","))
                .map(column -> column.trim().split("\\s+")[0])
                .toList();
        return new Table(name, names, "CREATE TABLE IF NOT EXISTS " + name + " (" + columns + ")");
    }

    private List<Map<String, Object>> rows(String table, String orderBy) throws SQLException {
        return rows(table, orderBy, null);
    }

    /** Reads a table's rows as column → value maps, optionally filtered by a WHERE clause with ? values. */
    private List<Map<String, Object>> rows(String table, String orderBy, String where, Object... values)
            throws SQLException {
        String sql = "SELECT * FROM " + table + (where == null ? "" : " WHERE " + where) + " ORDER BY " + orderBy;
        try (PreparedStatement query = connection.prepareStatement(sql)) {
            for (int i = 0; i < values.length; i++) query.setObject(i + 1, values[i]);
            try (ResultSet result = query.executeQuery()) {
                List<Map<String, Object>> rows = new ArrayList<>();
                int columns = result.getMetaData().getColumnCount();
                while (result.next()) {
                    Map<String, Object> row = new HashMap<>();
                    for (int c = 1; c <= columns; c++) row.put(result.getMetaData().getColumnName(c), result.getObject(c));
                    rows.add(row);
                }
                return rows;
            }
        }
    }

    private static List<Object> row(Object... values) {
        return Arrays.asList(values);
    }

    private static String text(Object value) {
        return value == null ? null : value.toString();
    }

    private static String str(Map<String, Object> row, String column) {
        Object value = row.get(column);
        return value == null ? null : value.toString();
    }

    private static int num(Map<String, Object> row, String column) {
        return ((Number) row.get(column)).intValue();
    }

    private static double dbl(Map<String, Object> row, String column) {
        return ((Number) row.get(column)).doubleValue();
    }

    private static LocalDate date(Map<String, Object> row, String column) {
        String value = str(row, column);
        return value == null ? null : LocalDate.parse(value);
    }
}
