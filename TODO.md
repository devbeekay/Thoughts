# Android 16 + Compose migration TODO

Branch: `feature/android16-compose`. Target: Android 16 (API 36) only (`minSdk = 36`). Testing comes last.

## 1. Baseline
- [x] Create branch, add this TODO
- [x] Regenerate broken `gradlew` / `gradlew.bat`

## 2. Toolchain
- [ ] Gradle 8.14.3, AGP 8.13, Kotlin 2.2 (Kotlin DSL + version catalog)
- [ ] Replace kapt with KSP (Room), drop Glide compiler
- [ ] `namespace`, minSdk/targetSdk/compileSdk 36, remove Jetifier + legacy-support
- [ ] Update all dependencies; convert `MainActivity` to Kotlin
- [ ] Build passes (`assembleDebug`) on the new toolchain

## 3. API 36 compatibility and bug fixes
- [ ] `POST_NOTIFICATIONS` permission + runtime request
- [ ] Immutable PendingIntents with unique request codes
- [ ] Biometric authenticators + device-credential fallback
- [ ] Replace `GlobalScope` / `runBlocking` usage
- [ ] Fix image copy loop and zip import loop
- [ ] Fix AM/PM conversion in reminders
- [ ] Room `exportSchema` configured

## 4. Compose foundation
- [ ] Compose BOM, Material 3, Navigation Compose, Coil dependencies
- [ ] Theme (colors, typography, shapes from design tokens)
- [ ] `MainActivity` with `NavHost`, edge-to-edge
- [ ] ViewModels to StateFlow (no ViewModelFactory classes)

## 5. Screens
- [ ] Login
- [ ] Sign Up
- [ ] Reminders list
- [ ] Add Reminder
- [ ] Describe Thought
- [ ] Add / Edit Thought
- [ ] Thoughts list (search, starred filter, FAB menu, long-press actions, biometric gate, import)
- [ ] Export implemented (Storage Access Framework)

## 6. Cleanup
- [ ] Remove XML layouts, menus, nav graph, adapters, binding build features
- [ ] Update README and `docs/functionality.html`

## 7. Testing (last)
- [ ] Unit tests (encryption, date parsing, import parsing)
- [ ] Compose UI tests
- [ ] Final `assembleDebug` + `lintDebug`
