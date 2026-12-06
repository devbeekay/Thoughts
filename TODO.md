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
- [ ] Unit tests (encryption, date parsing, import parsing)
- [ ] Compose UI tests
- [ ] Final `assembleDebug` + `lintDebug`
