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
- Attach one photo when creating a thought (photo can't be changed when editing). Images are copied to the app's private `files/images` folder.
- Star / unstar from the list; "Starred Thoughts" menu item filters to starred only (toggles to "All Thoughts").
- Search by text from the toolbar (case-insensitive, applied on submit).
- Tap a thought to read it in full; web links, phone numbers and addresses are clickable.
- Long-press a thought for a contextual bar: **Delete**, **Edit**, **Copy**.

### Privacy and security
- Thought text is encrypted with AES/GCM (128-bit tag). The key is generated inside the Android Keystore (alias `Thoughts_alias`); each entry stores `base64(iv):base64(ciphertext)`.
- Every time the thoughts screen resumes, it is covered and a biometric prompt ("Show Thoughts") is required; cancelling closes the app.

### Reminders
- Add a reminder with text, date (calendar) and time (hour / minute / AM-PM).
- Validation: text required, time must be in the future.
- Scheduled with WorkManager; at the due time a high-importance notification appears with **Mark as done** and **Mark as missed** actions.
- Reminders list shows Pending (white), Done (green) or Missed (red) cards ordered by scheduled date.

### Import / Export
- **Import**: pick a ZIP containing `thoughts.txt` (JSON list of old thoughts) plus picture files. Thoughts are re-encrypted and inserted; images are copied into the images folder.
- **Export**: scaffolded (`exportThoughts()`), not yet implemented.

## Screens and navigation

| Screen | Purpose |
| --- | --- |
| Login | Start destination; email/password, link to sign-up, auto-login |
| Sign Up | Name, email, password |
| Thoughts | Home list, search, overflow menu, FABs (add thought / add reminder), biometric gate |
| Add / Edit Thought | Multiline text, optional photo, save |
| Describe Thought | Read-only view with links and image |
| Reminders | List of all reminders with status colours |
| Add Reminder | Text, calendar, time spinners |

```
Login ──success──▶ Thoughts ──FAB──▶ Add Thought
  │                   │──FAB bell──▶ Add Reminder
  └─ Create one ─▶ Sign Up ─▶ Thoughts
                      │──tap card──▶ Describe Thought
                      └──menu──────▶ Reminders
```

Visual design: Material 3 DayNight theme, white primary, accent `#D81B60`, Roboto SemiBold, centred 25sp bold toolbar title, card-based lists, accent-coloured error snackbars, and a dimmed spinner overlay during network calls.

## Data model (Room, version 2)

- `thought` — `tid`, `thought_text` (encrypted), `createdon`, `updatedon`, `img_src`, `starred`
- `reminder` — `id`, `reminder_about`, `date_when`, `createdon`, `tag`, `status`
- `user` — `uid`, `name`, `email_id`

## Project structure

```
app/src/main/java/com/beekay/thoughts/
├── MainActivity.java        single activity hosting the nav graph
├── Thoughts.kt              Application; creates the Keystore key
├── adapter/                 RecyclerView adapters, click + action-mode handling
├── dao/ db/ model/          Room DAOs, database, entities
├── receivers/               ShowNotification (WorkManager), NotificationReceiver (actions)
├── ui/auth/                 Login, Sign Up, Firebase helpers
├── ui/thoughts/             List, Add/Edit, Describe, import
├── ui/reminders/            List, Add
├── util/                    Encryption helpers, Firebase login util
└── viewmodel/               ViewModels and factories
```

## Tech stack

Kotlin, Jetpack (Navigation, Room, LiveData, ViewModel, WorkManager, Biometric), Material Components, Glide, Gson, Firebase (Auth, Realtime Database, Cloud Messaging).

## Building

1. Open the project in Android Studio.
2. Add your own `google-services.json` to `app/` (Firebase project with Auth, Realtime Database and Messaging enabled).
3. Run the `app` configuration on a device or emulator with a screen lock / biometrics set up.

## Known limitations

- Export is unfinished.
- Search triggers on submit only.
- Reminders can't be edited or deleted from the list.
- AM/PM conversion in the reminder form is simplistic (AM always maps to hour 0).
