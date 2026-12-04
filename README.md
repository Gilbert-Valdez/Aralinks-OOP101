<h1 align="center">✨ AraLinks — Learn Together 📚</h1>

<p align="center">
  <img src="src/main/resources/logo/aralinks-logo.png" alt="AraLinks logo" width="220">
  <br>
  <strong>A JavaFX peer-tutoring demo built with Java 25</strong>
  <br>
  Browse group classes, request private tutoring, and share feedback with student tutors.
</p>

<h2>‧₊˚ ┊ About this Project</h2>

AraLinks is an in-memory tutoring platform demonstration. Learners, tutors, and administrators use role-specific screens backed by the same demo data. It showcases object-oriented programming through a familiar student-learning workflow.

<h2>‧₊˚ ┊ What AraLinks Does</h2>

| Role | Main actions |
|---|---|
| **Learner** | Browse classes, request to join, request a private session, track learning activity, join class video calls and group chats, and rate tutors once a class has held its first meeting or a session is completed. |
| **Tutor** | Create classes, respond to requests, manage participants, log each class meeting with attendance, cancel single meetings, end a run to start fresh with new students, delete classes, complete private sessions, and view tutor reviews. |
| **Administrator** | Review users, listings, and records; activate or deactivate accounts and remove listings. |

Data is saved to a local SQLite file, `aralinks.db`, in the folder you run the app from, so accounts, classes, requests and reviews are still there after you close and reopen the app. The app saves changes automatically every second. To start over, log in as the admin and choose **Reset demo**, or delete `aralinks.db` while the app is closed. This is a local simulation: it has no server, real payments, or live video calls.

<h2>‧₊˚ ┊ OOP Concepts Demonstrated</h2>

| Concept | How it appears in AraLinks |
|---|---|
| **Encapsulation** | Model state is kept in private fields and changed through methods. For example, `TutoringClass` controls enrollment and class-status transitions. |
| **Abstraction** | The abstract `User` class defines common account data and requires roles to provide `getRole()` and `displayMenu()`. |
| **Inheritance** | `Learner`, `Tutor`, and `Administrator` extend `User` and reuse its shared account behavior. |
| **Polymorphism** | The user collection stores different `User` subclasses, while overridden role and menu methods provide role-specific behavior. |
| **Object relationships** | Courses, tutors, learners, classes, requests, sessions, and reviews are connected in the tutoring workflow. |
| **Composition** | A `TutoringClass` is made up of many `ClassMeeting` objects. The class keeps running with the same students while each meeting records its date, whether it was held or cancelled, and who attended. Ending a run archives the students and meetings as a `ClassRun`, so the class starts fresh while its history and ratings remain. |

<h2>‧₊˚ ┊ Demo Accounts</h2>

Choose an account from the login screen to fill in its student code. The password for every seeded account is **`demo123`**.

| Role | Account | Student code |
|---|---|---|
| Administrator | Admin Office | `00-00001` |
| Tutor | Ben Reyes | `23-01234` |
| Tutor | Gia Santos | `22-04567` |
| Tutor | Marco Dizon | `23-07890` |
| Tutor | Princess Aifa Magracia | `25-00374` |
| Learner | Cara Lim | `25-11111` |
| Learner | Dan Cruz | `24-22222` |
| Learner | Ella Mendoza | `25-33333` |
| Learner | Felix Tan | `25-44444` |

<h2>‧₊˚ ┊ Requirements</h2>

- JDK 21 or later (the team develops on JDK 25)
- Internet access on the first run so Maven can download dependencies
- Windows PowerShell or Git Bash

<h2>‧₊˚ ┊ How to Run</h2>

From the project root, run the tests and launch the JavaFX app.

**Windows PowerShell**

```powershell
.\mvnw.cmd test
.\mvnw.cmd javafx:run
```

**Git Bash**

```bash
./mvnw.cmd test
./mvnw.cmd javafx:run
```

After the intro, sign in with one of the demo accounts above. For a sample flow, sign in as a learner, request to join a class, sign in as that class's tutor to accept the request, then open the class from **My Classes** and choose **Mark meeting done**. Return to the learner's **Sessions** page to join the class call or chat and leave a star rating.

<h2>‧₊˚ ┊ Project Structure</h2>

```text
Aralinks/
├── src/
│   ├── main/
│   │   ├── java/aralinks/
│   │   │   ├── App.java
│   │   │   ├── AuthScreen.java
│   │   │   ├── DemoStore.java
│   │   │   ├── LearnerDashboard.java
│   │   │   ├── TutorDashboard.java
│   │   │   ├── AdminDashboard.java
│   │   │   ├── model/
│   │   │   ├── users/
│   │   │   └── exception/
│   │   └── resources/
│   │       ├── background-cards/
│   │       ├── fonts/
│   │       ├── icons/
│   │       ├── logo/
│   │       └── mascot/
│   └── test/java/aralinks/
│       ├── DemoStoreTest.java
│       └── TutoringFlowTest.java
├── pom.xml
├── mvnw
├── mvnw.cmd
├── README.md
└── README.html
```

<h2>‧₊˚ ┊ Learning Purpose</h2>

AraLinks is an educational demo for practicing Java OOP, JavaFX user interfaces, and basic Maven workflows. The HTML version of this guide is available in [`README.html`](README.html).
