<div align="center">

  <img src="src/main/resources/logo/aralinks-logo.png" alt="AraLinks logo" width="220">

  <h1>⟡ AraLinks ⟡</h1>

  <h3>Find a peer tutor. Share what you know. Grow together.</h3>

  <p>. ݁₊ ⊹ 📚 Browse · Request · Learn · Rate ⭐ ⊹ ₊ ݁.</p>

  <p>
    <img src="https://img.shields.io/badge/Java-21%2B-E11D48?style=for-the-badge&logo=openjdk&logoColor=white" alt="Java 21+">
    <img src="https://img.shields.io/badge/JavaFX-21-F43F5E?style=for-the-badge" alt="JavaFX 21">
    <img src="https://img.shields.io/badge/Maven-Wrapper-FB7185?style=for-the-badge&logo=apachemaven&logoColor=white" alt="Maven wrapper">
    <img src="https://img.shields.io/badge/JUnit-5-FDA4AF?style=for-the-badge&logo=junit5&logoColor=white" alt="JUnit 5">
  </p>

  <p>
    <strong>Team WAP (<em>What A Pass</em>) · OOP 101 · CS-2102</strong><br>
    Instructor: <strong>Ms. Fatima Marie P. Agdon</strong><br>
    Batangas State University — The National Engineering University · Alangilan Campus
  </p>

  <p>
    <a href="#-a-little-tour-with-sparty">Tour the app</a> ·
    <a href="#-get-started">Run it</a> ·
    <a href="#-the-oop-behind-aralinks">See the OOP</a> ·
    <a href="#uml-class-diagram">View the UML</a>
  </p>

  <img src="docs/images/demo-learner-journey.gif" alt="A learner browsing classes, filtering by subject, opening Java Basics Bootcamp, and sending a join request" width="90%">
  <p><sub>⋆˚ A learner finds a class and asks to join, in under 20 seconds. ˚⋆</sub></p>

</div>

---

## 🍒 ┊ Hello from Sparty!

<img align="right" src="src/main/resources/mascot/sparty-waving.png" alt="Sparty waving hello" width="130">

Learning is easier when someone has your back. **AraLinks** is a desktop peer tutoring app that connects students who need a hand with classmates who are ready to teach, one-on-one or in group classes.

Learners browse classes and tutors, send a request, and rate the help they got. Tutors run their own classes, accept students, log every meeting, and watch their reviews grow. Administrators keep the whole community safe and tidy.

Along the way, **Sparty**, our little red study buddy, pops up on every screen with tips, cheers, and the occasional sleepy *zzz* when there is nothing to do yet.

> **Demo scope:** AraLinks runs locally and saves its data to a SQLite file, `aralinks.db`, in the folder you run it from, so your activity is still there after you close and reopen the app. Pressing **Reset demo** as the admin, or deleting `aralinks.db` while the app is closed, puts the demo data back. Prices are illustrative; the app does not process payments or host video calls. Meeting buttons open the external links (Google Meet, Zoom, Discord, and so on) that a tutor adds to a class.

<br clear="right">

---

## 🎒 ┊ What can you do? 𐙚

| | Role | Your corner of AraLinks |
|:---:|---|---|
| <img src="src/main/resources/icons/sparty/browse.svg" alt="" width="28"> | **Learner** | Browse group classes or tutors, filter by subject and day, request a class spot or a private session, follow upcoming meetings, open class call and chat links, and rate tutors after a class meeting or completed session. |
| <img src="src/main/resources/icons/sparty/classes.svg" alt="" width="28"> | **Tutor** | Create and edit classes, accept or decline requests, start and end a live session, mark meetings done with attendance, cancel a meeting, end a class run, complete private sessions, and manage courses, availability, and rate. |
| <img src="src/main/resources/icons/sparty/records.svg" alt="" width="28"> | **Administrator** | Review users, listings, and records; activate or deactivate accounts and take down listings. |

### ✨ Little things we're proud of

- <img src="src/main/resources/icons/sparty/star.svg" alt="" width="18"> **XP and levels.** Learners earn XP for joining classes and sending requests; tutors earn it for meetings held, sessions completed, and reviews received.
- <img src="src/main/resources/icons/sparty/calendar.svg" alt="" width="18"> **"Up next" at a glance.** Each dashboard shows the next meeting with a one-click link to join the call.
- <img src="src/main/resources/icons/sparty/reviews.svg" alt="" width="18"> **Honest ratings.** Learners can only rate after a meeting they attended or a session that was completed.
- <img src="src/main/resources/icons/sparty/profile.svg" alt="" width="18"> **Personal profiles.** Upload a profile photo, or keep the colorful initials avatar.
- <img src="src/main/resources/icons/sparty/users.svg" alt="" width="18"> **Two roles, one laptop.** Use **+ New login window** to sign in as a learner and a tutor side by side.

---

## 🤖 ┊ Meet Sparty

Sparty has a mood for every moment in the app.

<div align="center">

| <img src="src/main/resources/mascot/sparty-waving.png" alt="Sparty waving" width="80"> | <img src="src/main/resources/mascot/sparty-happy.png" alt="Sparty happy" width="80"> | <img src="src/main/resources/mascot/sparty-cheering.png" alt="Sparty cheering" width="80"> | <img src="src/main/resources/mascot/sparty-fired-up.png" alt="Sparty fired up" width="80"> | <img src="src/main/resources/mascot/sparty-pointing.png" alt="Sparty pointing" width="80"> |
|:---:|:---:|:---:|:---:|:---:|
| Waving | Happy | Cheering | Fired up | Pointing |
| <img src="src/main/resources/mascot/sparty-in-love.png" alt="Sparty in love" width="80"> | <img src="src/main/resources/mascot/sparty-surprised.png" alt="Sparty surprised" width="80"> | <img src="src/main/resources/mascot/sparty-worried.png" alt="Sparty worried" width="80"> | <img src="src/main/resources/mascot/sparty-sleepy.png" alt="Sparty sleepy" width="80"> | |
| In love | Surprised | Worried | Sleepy | |

</div>

---

## 📸 ┊ A little tour with Sparty

*⋆. 𐙚˚࿔ A peek at where the learning happens. 𝜗𝜚˚⋆*

<div align="center">
  <img src="docs/images/welcome.png" alt="AraLinks login screen with Sparty waving next to the tagline" width="90%">
  <p><strong>Say hello.</strong> Log in with your SR code, or pick a demo account from the list.</p>
</div>

### 📖 As a learner

<table>
  <tr>
    <td width="50%" align="center"><img src="docs/images/browse-classes.png" alt="Learner browsing a colorful catalog of group classes" width="100%"><br><strong>Browse classes</strong><br>Search by subject, tutor, or day.</td>
    <td width="50%" align="center"><img src="docs/images/class-details.png" alt="Java Basics Bootcamp class page with Request to join and Request private session buttons" width="100%"><br><strong>Class details</strong><br>Join the group or ask for a private session.</td>
  </tr>
  <tr>
    <td width="50%" align="center"><img src="docs/images/learner-my-classes.png" alt="My classes page with Sparty showing an empty state" width="100%"><br><strong>My classes</strong><br>Enrolled classes and requests waiting for a tutor.</td>
    <td width="50%" align="center"><img src="docs/images/learner-sessions.png" alt="Sessions page with a sleepy Sparty" width="100%"><br><strong>Sessions</strong><br>Upcoming meetings, private sessions, and reviews.</td>
  </tr>
</table>

<div align="center">
  <img src="docs/images/learner-profile.png" alt="Learner profile with a photo, account details, and study details" width="70%">
  <p><strong>My profile</strong><br>Your learning journey, all in one place, with your own profile photo.</p>
</div>

### 🧑‍🏫 As a tutor

<table>
  <tr>
    <td width="50%" align="center"><img src="docs/images/tutor-dashboard.png" alt="Tutor dashboard listing running classes, progress, and up next" width="100%"><br><strong>My classes</strong><br>Every class you run, plus XP, reviews, and what's next.</td>
    <td width="50%" align="center"><img src="docs/images/tutor-class.png" alt="Tutor class page with students, meetings, and a Start session button" width="100%"><br><strong>Manage a class</strong><br>Start a session, log meetings, or end the class run.</td>
  </tr>
  <tr>
    <td width="50%" align="center"><img src="docs/images/tutor-requests.png" alt="Tutor requests page for class join and private session requests" width="100%"><br><strong>Requests</strong><br>Accept or decline join and private session requests.</td>
    <td width="50%" align="center"><img src="docs/images/tutor-profile.png" alt="Tutor profile with courses taught and weekly availability" width="100%"><br><strong>Profile</strong><br>Your listing: courses, availability, rate, and mode.</td>
  </tr>
</table>

### 🛡️ As an administrator

<table>
  <tr>
    <td width="50%" align="center"><img src="docs/images/admin-users.png" alt="Admin Users page listing every account with its role, status, and a Deactivate button" width="100%"><br><strong>Users</strong><br>Activate or deactivate any account.</td>
    <td width="50%" align="center"><img src="docs/images/admin-listings.png" alt="Admin Listings page with each class, its tutor, seats, and a Remove button" width="100%"><br><strong>Listings</strong><br>Review classes and remove inappropriate ones.</td>
  </tr>
</table>

<div align="center">
  <img src="docs/images/admin-records.png" alt="Admin Records page with counts of users, tutors, learners, open classes, finished groups, pending requests, and reviews" width="70%">
  <p><strong>Records</strong><br>Live numbers for the current app session.</p>
</div>

### 🔁 Try one complete journey

`Browse a class` → `Request to join` → `Tutor accepts` → `Meeting is logged` → `Learner leaves a rating`

1. Log in as a learner (for example **Ella Mendoza**) and request a spot in a class.
2. Click **+ New login window** and log in as that class's tutor.
3. Accept the request under **Requests**, then open the class and mark a meeting done.
4. Back in the learner window, open **Sessions** to see the meeting and leave a rating.

---

## 🚀 ┊ Get started

**You'll need:** JDK 21 or newer, and internet access on the first run so the Maven wrapper can download dependencies. No separate Maven install is required. The team develops on JDK 25.

**Windows PowerShell**

```powershell
git clone https://github.com/Gilbert-Valdez/Aralinks-OOP101.git
cd Aralinks-OOP101
.\mvnw.cmd test
.\mvnw.cmd javafx:run
```

**macOS or Linux**

```bash
git clone https://github.com/Gilbert-Valdez/Aralinks-OOP101.git
cd Aralinks-OOP101
./mvnw test
./mvnw javafx:run
```

### 🔑 Demo accounts

On the login screen, choose an account from **Demo accounts** to fill in its SR code and role. Every seeded account uses the password **`demo123`**. You can also **Register** a new account; it lasts until the app closes or the demo is reset.

| Role | Account | SR code |
|---|---|---|
| Learner | Cara Lim | `25-11111` |
| Learner | Dan Cruz | `24-22222` |
| Learner | Ella Mendoza | `25-33333` |
| Learner | Felix Tan | `25-44444` |
| Tutor | Ben Reyes | `23-01234` |
| Tutor | Gia Santos | `22-04567` |
| Tutor | Marco Dizon | `23-07890` |
| Tutor | Princess Aifa Magracia | `25-00374` |
| Administrator | Admin Office | `00-00001` |

---

## 🧩 ┊ The OOP behind AraLinks

Sparty brings the personality; the model brings the rules.

| Principle | Where it lives in AraLinks |
|---|---|
| **Abstraction** | [`User`](src/main/java/aralinks/users/User.java) is an abstract class with abstract `getRole()` and `displayMenu()` methods. |
| **Inheritance** | [`Learner`](src/main/java/aralinks/users/Learner.java), [`Tutor`](src/main/java/aralinks/users/Tutor.java), and [`Administrator`](src/main/java/aralinks/users/Administrator.java) extend `User` and add their own data and actions. |
| **Polymorphism** | Login works with a plain `User` reference; each role answers `getRole()` and `displayMenu()` in its own way. |
| **Encapsulation** | [`TutoringClass`](src/main/java/aralinks/model/TutoringClass.java) keeps its participant list private and only changes it through rule-checking methods. |
| **Composition** | A `TutoringClass` owns its [`ClassMeeting`](src/main/java/aralinks/model/ClassMeeting.java) records and archives finished [`ClassRun`](src/main/java/aralinks/model/ClassRun.java)s. |
| **Exception handling** | Custom checked exceptions in [`exception/`](src/main/java/aralinks/exception) explain rejected actions in plain words. |

### 1. Abstraction — one contract for every account

```java
public abstract class User {
    private final String userId, srCode;
    private String name, email, password, university;
    private boolean active = true;

    public boolean login(String password) { return active && this.password.equals(password); }

    public abstract String getRole();
    public abstract List<String> displayMenu();
}
```

A `User` can never be created on its own. It holds what every account shares and leaves the role-specific parts to its subclasses.

### 2. Inheritance and polymorphism — same method, different role

```java
public class Tutor extends User {
    @Override
    public String getRole() { return "Tutor"; }

    @Override
    public List<String> displayMenu() {
        return List.of("My Classes", "Requests", "History", "Profile");
    }
}
```

| Class | `getRole()` | `displayMenu()` |
|---|---|---|
| `Learner` | `"Learner"` | Browse Classes · My Classes · Sessions · Profile |
| `Tutor` | `"Tutor"` | My Classes · Requests · History · Profile |
| `Administrator` | `"Administrator"` | Users · Listings · Records |

[`AuthScreen`](src/main/java/aralinks/AuthScreen.java) only knows it has a `User`, and Java picks the right `getRole()` at runtime:

```java
User account = store.account(sr.getText().trim());
if (account == null || !account.login(password.getText())
        || !account.getRole().equals(role.getValue())) { ... }
```

### 3. Encapsulation — the class guards its own seats

```java
public void addLearner(Learner learner) throws ClassFullException {
    if (status == ClassStatus.FULL || (isRunning() && isFull())) {
        throw new ClassFullException(participants.size(), maxCapacity);
    }
    if (status != ClassStatus.OPEN || learner == null || participants.contains(learner)) {
        throw new IllegalStateException("Cannot enroll");
    }
    participants.add(learner);
    if (isFull()) {
        status = ClassStatus.FULL;
    }
}
```

No screen can push a learner into a full or closed class, because `participants` is private and `addLearner()` is the only way in. The same idea guards meetings: a tutor can't log a meeting on a day the class doesn't meet, before it started, or twice.

### 4. Exception handling — errors that explain themselves

Every custom exception extends [`AralinksException`](src/main/java/aralinks/exception/AralinksException.java), so the UI can catch one type and show Sparty's message.

| Exception | When it happens |
|---|---|
| `ClassFullException` | "No slots left (5/5). Choose another class." |
| `DuplicateRequestException` | A learner already has a pending request with that tutor. |
| `InvalidLinkException` | A class link doesn't start with `http://` or `https://`. |
| `InvalidRateException` | A tutor rate falls outside ₱0 to ₱5,000. |
| `InvalidRatingException` | A rating isn't between 1 and 5. |
| `InvalidScheduleException` | A time range ends before it starts. |
| `UnavailableScheduleException` | "Ben Reyes isn't available then. Pick a time inside their hours." |
| `InvalidRequestStateException` | A request that is no longer pending is changed, or a private session would clash with another one. |

> Code snippets are trimmed excerpts from the source, not standalone programs.

### UML class diagram

<p align="center">
  <img src="docs/images/uml-class-diagram.png" alt="AraLinks UML class diagram: User with its Tutor, Learner and Administrator subclasses, Request, TutoringSession, TutoringClass, Review and their relationships, the status enums, and the AralinksException hierarchy, with a legend" width="100%">
</p>

The diagram shows each class's key attributes and methods, the relationships between classes (inheritance, association, aggregation, composition and dependency), the status enums, and the exception hierarchy. A legend explains the notation. Getters, setters and small helper methods are left out. A [PDF version](docs/AraLinks_UML_Class_Diagram.pdf) is also available for printing.

---

## 🗂️ ┊ Project structure

```text
Aralinks-OOP101/
├── src/main/java/aralinks/
│   ├── App.java                 ← starts JavaFX
│   ├── DemoStore.java           ← shared app data, seeded with demo accounts
│   ├── Database.java            ← saves and loads DemoStore to aralinks.db (SQLite)
│   ├── AuthScreen.java          ← login and register
│   ├── LearnerDashboard.java
│   ├── TutorDashboard.java
│   ├── AdminDashboard.java
│   ├── users/                   ← User, Learner, Tutor, Administrator
│   ├── model/                   ← TutoringClass, ClassMeeting, ClassRun, Request, Review, ...
│   │   └── enums/               ← ClassStatus, MeetingStatus, RequestStatus, SessionStatus
│   └── exception/               ← AralinksException and its subclasses
├── src/main/resources/
│   ├── logo/                    ← AraLinks logo and app icon
│   ├── mascot/                  ← Sparty's nine moods
│   ├── icons/sparty/            ← custom SVG icons
│   ├── background-cards/        ← class card artwork
│   ├── fonts/                   ← Nunito (SIL Open Font License)
│   └── *.css                    ← screen styles
├── src/test/java/aralinks/      ← JUnit 5 tests
├── docs/
│   ├── images/                  ← README screenshots, demo GIF, and UML diagram
│   ├── design/sparty-icons/     ← Sparty icon pack sources
│   ├── intro-video/             ← intro video drafts, voice-over clips, and scripts
│   └── AraLinks_UML_Class_Diagram.pdf  ← UML class diagram (printable)
├── pom.xml                      ← Maven build
└── mvnw, mvnw.cmd               ← Maven wrapper (no Maven install needed)
```

## 🛠️ ┊ Built with

| Technology | Job |
|---|---|
| Java 21+ | Application logic and OOP model |
| JavaFX 21 | Desktop screens and interactions |
| Maven (wrapper) | Dependencies, builds, and launching |
| SQLite (sqlite-jdbc) | Saves app data to aralinks.db between runs |
| JUnit 5 | Model, tutoring flow and database tests |
| Nunito | The friendly rounded font across the app |

---

## ⚡ ┊ Built by Team WAP (*What A Pass*) ۶ৎ

Crafted for **OOP 101 (Object-Oriented Programming), Section CS-2102** at **Batangas State University — The National Engineering University, Alangilan Campus**, under the guidance of **Ms. Fatima Marie P. Agdon**.

<table align="center">
  <tr>
    <td align="center" width="180"><a href="https://github.com/charlyz23"><img src="https://github.com/charlyz23.png" width="90" alt="Charlyz Gozo"><br><strong>Charlyz Gozo</strong></a><br><sub>@charlyz23</sub></td>
    <td align="center" width="180"><a href="https://github.com/aifaspamz"><img src="https://github.com/aifaspamz.png" width="90" alt="Princess Aifa Magracia"><br><strong>Princess Aifa Magracia</strong></a><br><sub>@aifaspamz</sub></td>
    <td align="center" width="180"><a href="https://github.com/Knab76"><img src="https://github.com/Knab76.png" width="90" alt="Kennard Alrey Deleña"><br><strong>Kennard Alrey Deleña</strong></a><br><sub>@Knab76</sub></td>
  </tr>
</table>

*Linking the grind so we can all say: What A Pass.*

---

<div align="center">
  <img src="src/main/resources/mascot/sparty-cheering.png" alt="Sparty cheering" width="110">

  <p>⋆. 𐙚˚࿔ <strong>AraLinks — every great learning journey starts with a connection.</strong> 𝜗𝜚˚⋆</p>
</div>
