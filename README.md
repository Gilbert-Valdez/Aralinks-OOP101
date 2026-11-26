# AraLinks runnable demo

This is an in-memory JavaFX demonstration of the tutoring workflow. Learner, tutor, and administrator screens share the same demo data. Changes reset when the app closes. Registration works for the current run only; there is no server or persistent database.

## Requirements

- JDK 25 (the current LTS) or later
- Internet access on the first Maven run so dependencies can download

## Run on Windows

Open PowerShell in this folder and run:

```powershell
.\mvnw.cmd test
.\mvnw.cmd javafx:run
```

After Sparty's intro, select a demo account on the login form. The password for every seeded account is `demo123`.

| Role | Demo account | SR code |
| --- | --- | --- |
| Learner | Cara Lim | `25-11111` |
| Learner | Dan Cruz | `24-22222` |
| Tutor | Ben Reyes | `23-01234` |
| Tutor | Gia Santos | `22-04567` |
| Tutor | Marco Dizon | `23-07890` |
| Tutor | Princess Aifa Magracia | `25-00374` |
| Administrator | Admin Office | `00-00001` |

To try the shared flow, sign in as Cara, request to join a class, log out, then sign in as its tutor to accept or decline the request. The administrator can review users, listings, and records. This is a local simulation: no real payments, messaging, or online accounts are connected.

To rate a tutor, have the tutor mark your joined class complete or complete a private session, then open the learner account's **Sessions** page to submit a star rating and optional comment. Ratings are limited to one review per completed class or session and reset when the demo is reset.

