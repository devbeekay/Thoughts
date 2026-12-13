# Android 16 + Compose migration TODO

Branch: `feature/android16-compose`. Target: Android 16 (API 36) only (`minSdk = 36`). Testing comes last.

## 1. Baseline
- [x] Create branch, add this TODO
- [x] Regenerate broken `gradlew` / `gradlew.bat`

## 2. Toolchain
- [x] Gradle 8.14.3, AGP 8.13, Kotlin 2.2 (Kotlin DSL + version catalog)
- [x] Replace kapt with KSP (Room), drop Glide compiler
- [x] `namespace`, minSdk/targetSdk/compileSdk 36, remove Jetifier + legacy-support
- [x] Update all dependencies; convert `MainActivity` to Kotlin
- [x] Build passes (`assembleDebug`) on the new toolchain

## 3. API 36 compatibility and bug fixes
- [x] `POST_NOTIFICATIONS` permission + runtime request
- [x] Immutable PendingIntents with unique request codes
- [x] Biometric authenticators + device-credential fallback
- [x] Replace `GlobalScope` / `runBlocking` usage
- [x] Fix image copy loop and zip import loop
- [x] Fix AM/PM conversion in reminders
- [x] Room `exportSchema` configured

## 4. Compose foundation
- [x] Compose BOM, Material 3, Navigation Compose, Coil dependencies
- [x] Theme (colors, typography, shapes from design tokens)
- [x] `MainActivity` with `NavHost`, edge-to-edge
- [x] ViewModels to StateFlow (no ViewModelFactory classes)

## 5. Screens
- [x] Login
- [x] Sign Up
- [x] Reminders list
- [x] Add Reminder
- [x] Describe Thought
- [x] Add / Edit Thought
- [x] Thoughts list (search, starred filter, FAB menu, long-press actions, biometric gate, import)
- [x] Export implemented (Storage Access Framework)

## 6. Cleanup
- [x] Remove XML layouts, menus, nav graph, adapters, binding build features
- [ ] Update README and `docs/functionality.html`

## 7. Testing (last)
- [x] Unit tests (reminder status, date swap, search filter) - 10 pass
- [x] Compose UI + crypto instrumented tests (compiled, not run: no emulator)
- [x] Final build: testDebugUnitTest, compileDebugAndroidTestKotlin, lintDebug all pass

## 8. Add a thought by voice from anywhere (custom wake word, fully offline, no Google/LLM)
- [x] Mic button on the Add Thought screen: offline dictation into the text field (Vosk, `RECORD_AUDIO`)
- [x] Add Vosk (Apache-2.0); the small English model (~40 MB) is downloaded on first use, SHA-256 verified, with a progress dialog (nothing bundled in the APK)
- [x] `WakeWordService`: foreground service (type `microphone`) running a grammar-restricted Vosk recognizer that only listens for the wake phrase (default "hey thoughts", configurable); ongoing notification with Stop action
- [x] On wake: beep/vibrate, switch to full-vocabulary dictation, stop on ~2s silence or "that's it", save thought encrypted via Room, confirm with a short tone, return to listening
- [x] Start/stop controls: Settings switch on the Thoughts screen overflow menu, Quick Settings tile, launcher shortcut (Android 16 only lets a microphone service start from a visible app / user action, so it can NOT auto-start on boot; you tap the tile once after a reboot)
- [x] Manual one-shot mode (tile and shortcut capture a single thought, then stop; always-listening is optional), borrowed from the Voyager design
- [x] Handle audio focus (pause during calls/music), headset/Bluetooth mic, battery optimisation exemption prompt, `RECORD_AUDIO` + `FOREGROUND_SERVICE_MICROPHONE` + `POST_NOTIFICATIONS`
- [x] Privacy: audio never leaves the device or is stored; only the final text is saved
- [x] Tests for wake phrase matching and stop phrases (silence endpointing and save flow are not covered; need a device) and update README / docs
