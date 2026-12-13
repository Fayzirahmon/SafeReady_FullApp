# SafeReady

**A disaster preparedness e-learning app for high school students, built natively for Android in Kotlin, with accounts, roles and an SQLite database.**

SafeReady teaches students what to do before, during and after the hazards that matter in Malaysia: floods, fires, earthquakes, landslides, tsunamis and thunderstorms. Students learn from short illustrated lessons, practise with scenario-based exercises, write their own practice questions, pack a virtual Go-Bag, and watch a weighted preparedness score grow as they earn badges. Admins manage the users and the lessons from their own dashboard. Everything is stored on the phone in SQLite, so the app works offline, which matters when a flood takes the network down.

**[⬇ Download the APK](release/SafeReady.apk)** (Android 7.0 or newer) · **[▶ Watch the demo video](release/SafeReady-Demo.mp4)**

<p align="center">
  <img src="docs/screenshots/login.png" width="200" alt="Login">
  <img src="docs/screenshots/practice.png" width="200" alt="My Practice">
  <img src="docs/screenshots/admin_users.png" width="200" alt="Admin dashboard, users">
  <img src="docs/screenshots/admin_lessons.png" width="200" alt="Admin dashboard, lessons">
</p>

## What's new in this version

This version extends the first SafeReady app with a local SQLite database, accounts and two kinds of pages.

- **Sign up and log in:** one login page for everyone. New users sign up as a Student, Parent or Admin, and an admin account needs the school's admin code. Passwords are stored as salted SHA-256 hashes, never as plain text.
- **User page:** students and parents get a new **My Practice** tab where they add, edit and delete their own practice questions, then practise them. Their lessons, scores, badges and Go-Bag are now saved per account.
- **Admin page:** an admin dashboard with two tabs.
  - **Users:** list and filter every account, change a user's role, or delete an account. The last admin can't be demoted or deleted.
  - **Lessons:** add, edit and delete lessons, and manage each lesson's exercise questions. A new lesson appears in every student's Disasters tab straight away.
- **Database:** six tables (`users`, `lessons`, `questions`, `progress`, `kit_items`, `user_kit_items`) with foreign keys, `ON DELETE CASCADE` / `SET NULL` rules, CHECK constraints and indexes. The six built-in lessons, 30 questions and the Go-Bag items are added on first run.

## Features

- **Six disaster lessons, and more from the admin:** safety actions grouped under Before, During and After (12 in each built-in lesson), a safety video and the official guide.
- **Interactive exercises:** scenario questions with instant feedback and an explanation for every answer. Progress survives screen rotation, and leaving mid-exercise asks for confirmation.
- **My Practice:** a user's own questions, kept private to their account, run on the same exercise screen. Practice scores don't count towards the preparedness score.
- **Go-Bag checklist:** 12 emergency kit items, each tick saved straight away.
- **Preparedness score:** out of 100, weighted 60% exercises, 20% lessons and 20% Go-Bag, with four levels, a per-disaster bar chart and advice on what to work on next.
- **Rewards:** stars per exercise, unlockable badges and a shareable Safety Champion certificate at a score of 80.
- **Phone integration:** one-tap emergency dial (999), video and guide links, and sharing results through any app.
- **Polish:** spring animations and haptic feedback (skipped when the system turns animations off), Material fade-through tab transitions and a dark theme.

## Screenshots

| Sign up | Admin code | Disasters | Lesson |
|:-:|:-:|:-:|:-:|
| <img src="docs/screenshots/signup.png" width="180"> | <img src="docs/screenshots/signup_admin.png" width="180"> | <img src="docs/screenshots/disasters.png" width="180"> | <img src="docs/screenshots/lesson.png" width="180"> |
| **Practice question** | **Change role** | **Add lesson** | **Progress** |
| <img src="docs/screenshots/question_form.png" width="180"> | <img src="docs/screenshots/admin_role.png" width="180"> | <img src="docs/screenshots/lesson_form.png" width="180"> | <img src="docs/screenshots/progress.png" width="180"> |

## Test accounts

The database creates these accounts on first run.

| Role | Email | Password |
|---|---|---|
| Admin | admin@safeready.com | Admin@123 |
| Student | student@safeready.com | Student@123 |

To sign up a new admin, use the admin code `SAFEADMIN2026`.

## Tech stack

| Area | Used |
|---|---|
| Language | Kotlin 2.2, Java 17 target |
| Platform | Android SDK 24 to 35 (Android 7.0 and newer) |
| Build | Gradle 9.3 with the Android Gradle Plugin 9.1 |
| UI | XML layouts, Material Components, ConstraintLayout, CoordinatorLayout with CollapsingToolbarLayout, RecyclerView |
| Navigation | 13 activities; five user tabs and two admin tabs as fragments behind bottom navigation bars; explicit and implicit intents |
| Storage | SQLite through `SQLiteOpenHelper` (`SafeReady.db`); SharedPreferences only remembers who is logged in |
| Graphics and motion | A custom Canvas view (bar chart), AndroidX DynamicAnimation springs, haptics |

## Architecture

```
com.swe401.safeready
├── ui/              one activity per screen, plus helpers
│   ├── LoginActivity.kt, SignupActivity.kt   accounts
│   ├── AuthRouter.kt        sends each role to its own page, guards every screen
│   ├── QuestionFormActivity.kt               add and edit a question
│   ├── fragments/           Home, Disasters, Practice, Progress and Awards tabs
│   ├── admin/               admin dashboard, users and lessons tabs, lesson form
│   ├── ImplicitIntents.kt   dial, view and share intents
│   ├── Motion.kt            springs, count-ups and haptics
│   └── BarChartView.kt      custom-drawn progress chart
├── adapters/        RecyclerView adapters for lessons, questions, users and more
└── data/
    ├── DatabaseHelper.kt    SQLiteOpenHelper: tables, first-run data and every query
    ├── PasswordHasher.kt    salted SHA-256 password hashes
    ├── Session.kt           id of the logged-in user
    ├── ProgressStore.kt     the logged-in user's progress, read from the database
    ├── ScoreCalculator.kt   pure scoring rules (no Android classes)
    ├── ContentRepository.kt the built-in lessons, used once to fill the database
    └── Models.kt            data classes
```

All SQL lives in `DatabaseHelper`, and every query uses `?` arguments rather than joining user input into the SQL.

## Build and run

1. Clone the repository and open the folder in Android Studio.
2. Let Gradle sync.
3. Run on an emulator or a phone with Android 7.0 or newer, and log in with one of the test accounts.

To build an APK from the command line:

```bash
./gradlew assembleDebug
# output: app/build/outputs/apk/debug/app-debug.apk
```

To look inside the database while the app runs, open **App Inspection → Database Inspector** in Android Studio and pick `SafeReady.db`.

## Content sources

The safety actions are based on FEMA's *Be a Hero!* youth preparedness curriculum for grades 9 to 12 (Ready.gov). In a real emergency, always follow the instructions of local authorities.
