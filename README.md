# Thoughts

A private Android journal app. Write text notes (optionally with a photo), star favourites, search them, schedule reminders, and keep everything encrypted and behind biometric authentication.

A visual walk-through of every screen (with layout mock-ups) lives in [docs/functionality.html](docs/functionality.html) — open it in a browser.

## Features

### Accounts
- Sign up with name, email and password; log in with email and password (Firebase Authentication).
- Email must match the standard pattern, password must be at least 6 characters.
- On sign-up / login the user record and FCM token are stored in Firebase Realtime Database and the user is cached locally in Room.
- If a Firebase session already exists, login is skipped automatically.

### Thoughts
- Create, edit, delete and copy thoughts.
- Attach one photo when creating a thought via the system Photo Picker (can't be changed when editing). Images are copied to the app's private `files/images` folder.
- Star / unstar from the list; "Starred Thoughts" menu item filters to starred only (toggles to "All Thoughts").
- Search by text from the top bar (case-insensitive, filters live as you type).
- Tap a thought to read it in full; web links, phone numbers and addresses are clickable.
- Long-press a thought for a contextual top bar: **Delete**, **Edit**, **Copy**.

### Privacy and security
- Thought text is encrypted with AES/GCM (128-bit tag). The key is generated inside the Android Keystore (alias `Thoughts_alias`); each entry stores `base64(iv):base64(ciphertext)`.
- The thoughts screen is covered and a biometric / device-credential prompt ("Show Thoughts") is required on launch and again after the app has been in the background (relocks on stop, prompts on resume). Navigating between in-app screens does not re-prompt. Cancelling closes the app.

### Reminders
- Add a reminder with text, date (Material 3 date picker) and time (Material 3 time picker, 12-hour with correct AM/PM).
- Validation: text required, time must be in the future.
- The `POST_NOTIFICATIONS` runtime permission is requested when adding a reminder.
- Scheduled with WorkManager; at the due time a high-importance notification appears with **Mark as done** and **Mark as missed** actions.
- Reminders list shows Pending (white), Done (green) or Missed (red) cards ordered by scheduled date.

### Import / Export
- **Import**: pick a ZIP containing `thoughts.txt` (JSON list of old thoughts) plus picture files. Thoughts are re-encrypted and inserted; images are copied into the images folder.
- **Export**: writes a ZIP (`thoughts.txt` JSON with decrypted text, plus `pictures/<name>` images) to a location you choose through the system file picker (Storage Access Framework). Export and import use the same format.

## Screens and navigation

| Screen | Purpose |
| --- | --- |
| Login | Start destination; email/password, link to sign-up, auto-login |
| Sign Up | Name, email, password |
| Thoughts | Home list, search, overflow menu, FABs (add thought / add reminder), biometric gate |
| Add / Edit Thought | Multiline text, optional photo, save |
| Describe Thought | Read-only view with links and image |
| Reminders | List of all reminders with status colours |
| Add Reminder | Text, date picker, time picker |

```
Login ──success──▶ Thoughts ──FAB──▶ Add Thought
  │                   │──FAB bell──▶ Add Reminder
  └─ Create one ─▶ Sign Up ─▶ Thoughts
                      │──tap card──▶ Describe Thought
                      └──menu──────▶ Reminders
```

Navigation is a single `NavHost` (Navigation Compose) inside `MainActivity`; ViewModels are activity-scoped and expose `StateFlow`.

Visual design: Jetpack Compose with a Material 3 theme (light/dark), white primary, accent `#D81B60`, Roboto SemiBold, centred 25sp top-bar title, card-based lists, accent-coloured error snackbars, and a dimmed spinner overlay during network calls.

## Data model (Room, version 2)

- `thought` — `tid`, `thought_text` (encrypted), `createdon`, `updatedon`, `img_src`, `starred`
- `reminder` — `id`, `reminder_about`, `date_when`, `createdon`, `tag`, `status`
- `user` — `uid`, `name`, `email_id`

## Project structure

```
app/src/main/java/com/beekay/thoughts/
├── MainActivity.kt          Compose host + NavHost (AppCompatActivity, needed for BiometricPrompt)
├── Thoughts.kt              Application; creates the Keystore key
├── dao/ db/ model/          Room DAOs (Flow), database, entities
├── receivers/               ShowNotification (WorkManager), NotificationReceiver (actions)
├── ui/theme/                Compose theme (colours, typography)
├── ui/screens/              Login, SignUp, Thoughts, AddThought, DescribeThought, Reminders, AddReminder
├── ui/thoughts/             Zip import / export
├── ui/auth/ util/           Firebase helpers, encryption, image store, linkify, biometric gate
└── viewmodel/               AndroidViewModels exposing StateFlow
```

There are no XML layouts, menus or navigation graphs; the UI is 100% Compose.

## Tech stack

Kotlin 2.2, Jetpack Compose (Material 3), Navigation Compose, Room 2.8 (KSP), StateFlow / coroutines, WorkManager, AndroidX Biometric, Coil 3, Gson, Firebase (Auth, Realtime Database, Cloud Messaging).

Build setup: Gradle 8.14 with Kotlin DSL and a version catalog (`gradle/libs.versions.toml`), AGP 8.13, JDK 17. The app targets **Android 16 only**: `minSdk`, `targetSdk` and `compileSdk` are all 36.

## Building

1. Open the project in Android Studio (JDK 17).
2. Add your own `google-services.json` to `app/` (Firebase project with Auth, Realtime Database and Messaging enabled).
3. Run `./gradlew assembleDebug`, or run the `app` configuration on an Android 16 device or emulator with a screen lock / biometrics set up.

## Known limitations

- Reminders can't be edited or deleted from the list.
- Thoughts can't have their photo changed after creation.
