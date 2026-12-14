Native Android port of https://github.com/crs48/impulse-mirror in https://github.com/dasomji/ImpulseMirrorAndroid, delivered as stacked PRs (one child ticket each). Plan written by a Fable 5.2 (high) planning agent; deviations decided during implementation are listed first.

## Deviations from the plan (agent: Opus 5.5, high, Claude Code)
- **One `:app` module** with a pure-Kotlin `domain` package (no Android imports, JVM tests) instead of a separate `:core` module — same testability, simpler build.
- **System sans font** instead of bundling Nunito: native-first per Daniel's brief; one-line change in `ui/theme/Type.kt` if it reads wrong.
- **SharedPreferences** for pause/cooldown/onboarding instead of DataStore + StateFlow: the accessibility service reads them synchronously; a change Flow feeds the UI.
- **Mirror styles** (plan PR 13) folded into the interception and mirror PRs instead of an optional last PR.
- **PR order**: domain → design system → data → interception/reflection (incl. guided + speech + Minimal notification) → app shell/home → mirror/journal → mirrors picker → onboarding/permissions → lock/export/help.
- **Release signing**: v0.1 APK is signed with this machine's debug key; a real release key is a follow-up ticket.

---

# Impulse Mirror for Android: porting plan

Source: `/Users/ace/Development/impulse-mirror` (read-only reference). Target: `/Users/ace/Development/ImpulseMirrorAndroid`.

## 1. The iOS app in brief

### Product

Impulse Mirror puts a reflection screen between the user and apps they open on autopilot. The user answers in their own words, speaks, taps guided buttons, or skips. There are no timers, lockouts or time-in-app measurement. The app tracks reaches, reasons and times, and nothing else.

### Data model

Details: `CLAUDE.md`, `ImpulseMirror/Model/Reach.swift`, `Target.swift`, `TrackingPeriod.swift`, `MirrorStyle.swift`.

- **`Reach`** is one row per distinct attempt to use an app, bounded by the cooldown window.
  - Fields: `id`, `target`, `at`, `surface`, `intercepted`, `reflection`, `inputMethod`.
  - `intercepted == false` means the app slid open with no screen (paused or Silent).
  - `reflection` is nil when skipped; an empty string is never stored.
- **`Surface`** is a closed string vocabulary: `appIntent`, `safariExt`, `deepLink`, `macAppOpen`, `manual`, `closeIntent`, `preview`, `demoSeed`. `eventClass` maps each to `open`, `close` or `journal`.
- **`InputMethod`** is `typed`, `spoken`, `buttons` or `mixed`, decided by `InputMethod.resolve(voice:keyboard:guided:)`.
- **`Target`** is a tracked app. Removal sets `isTracked = false` and keeps the row and its history; rows are never deleted. `bundleIdentifier` is the macOS identity and the natural home for an Android package name.
- **`TrackingPeriod`** is an observation window: opened on track and re-track, closed on removal, untouched by pause. It lets a zero mean "did not reach" rather than "nobody was watching".
- **`MirrorStyle`** is `screen` (Standard), `notification` (Minimal) or `count` (Silent). Nil reads as `screen`. Minimal without notification permission behaves as Silent without rewriting the stored value.
- **Counting rule** (`MirrorStats.uncounted`): every reach counts except `manual` and `closeIntent`.
- **Privacy is flat**: one app-lock switch gates the mirror, journal and export.

### Interception rules

Details: `Core/InterceptionGate.swift`, `RetriggerGuard.swift`, `StampWindow.swift`, `InterceptionPause.swift`, `SilentOpen.swift`, `Intents/ReflectBeforeOpeningIntent.swift`, `ImpulseMirrorMac/MacActivationObserver.swift`.

A fire for a removed app is dropped before the gate: nothing shown, nothing recorded. The gate then decides in this order:

1. Inside the 20-second cooldown window: silent, nothing recorded (the same reach echoing).
2. Globally paused or app-paused: silent, records a reach with `intercepted = false`, and does not arm the cooldown. A burst while paused is N reaches.
3. Otherwise the style decides: `screen` presents, `notification` notifies, `count` records silently.

Other rules that must port exactly:

- Every live decision arms the cooldown (`Decision.armsCooldown`).
- The cooldown is stamped again on "Open X" and on ✕.
- A stamp in the future is treated as stale (fail open).
- Pause is device-local key-value state with lazy expiry. Presets: 1 hour, 8 hours, Until tomorrow (next 08:00 local), Until I unpause.

The macOS observer is the closest analogue to Android: activation event, match by bundle id, gate, stamp, record or present.

### Screens and flows

- **Onboarding** (`Onboarding/`): four-page carousel, pick an app, pick a style, per-app Shortcuts setup. Headlines: "Put a mirror in front of any app." / "Reflect on your impulse each time you open it." / "Find your unconscious patterns." / "Keep your apps. Break your loops." Rules in `OnboardingGate.swift`.
- **Intercept** (`Reflection/QuickReflectionView.swift`, about 1,300 lines):
  - Header: mark, "Impulse Mirror", ✕.
  - Prompt: "What impulse brought you to {App} just now?"
  - Main state is audio-first: a 104pt sand mic disc flanked by Quick Reflect (left) and keyboard (right), with a ghost "Skip & Open {App}" in the primary slot.
  - Typing state: editor with placeholder "type freely, this is just for you" and primary "Save Reflection".
  - Recording: warming dots, a 15-bar meter, "Transcribing…", and "Sorry, couldn't catch that." for four seconds.
  - Saved state: "You've reached for {App} N time(s) today.", ghost "See your {App} mirror", primary "Open {App}". On failure: "We couldn't open {App}. Your reflection is saved."
  - The reach row is written when the screen appears; words are written onto it on any exit.
- **Guided drawer** (`GuidedReflection.swift`, `GuidedDrawer.swift`): a three-question script that composes one first-person sentence into the draft. Back undoes the last clause. The result is tagged `buttons`, or `mixed` once the user edits it.
- **Home** (`Targets/TargetsListView.swift`, `DayStrip.swift`): no tab bar.
  - Toolbar: gear, pause, and "Today" when on a past day.
  - A pager over at most 14 days: date line, greeting or day name, sentence headline, dot plot.
  - "Your mirrors" card of letter-avatar rows ("14 today" or "Paused") plus an "Add a mirror" row. Long-press pauses one app.
  - Copy rules in `Mirror/DayPhrase.swift`.
- **Mirror** (`Mirror/MirrorView.swift`): today headline and dot plot, a 14-day bar chart with trend note, a by-hour line chart with peak-window note, up to three recent quotes with "See all entries for {App}", a style row, "Write a Reflection", and "Remove Mirror".
- **Journal** (`Journal/JournalsListView.swift`): per-app list of worded reaches, newest first. Delete clears the words and keeps the reach.
- **Settings** (`Settings/SettingsView.swift`): Mirrors (add, styles, pause), Privacy (app lock, export, diagnostics), Feedback.
- **Export** (`Core/ReflectionsExport.swift`, `Settings/ExportDataSheet.swift`): `schemaVersion` 8 with top-level `apps`, `days`, `exportedAt`, `reaches`, `schemaVersion`, `timeZone`. Pretty-printed, sorted keys, ISO-8601 dates, explicit nulls. Only `demoSeed` and `preview` rows are withheld.

### Design system

Details: `DesignSystem/Tokens.swift`, `Motion.swift`, `Haptics.swift` and the component files. Visual references: `ImpulseMirrorTests/ComponentSnapshots/*.png` (light and dark goldens) and `docs/design/onboarding-mocks/*.png`.

It is a closed paper-and-ink palette with no accent on canvas screens. Sand chips never darken at night. Dark mode is warm and has no shadows. Type is SF Rounded in six text styles. Motion is restrained: no bounce, loops or confetti.

## 2. iOS to Android mapping

| iOS concept | Android implementation | iOS source |
|---|---|---|
| `Reach`, `Target`, `TrackingPeriod` | Room entities `ReachEntity`, `TargetEntity` (domain name `MirrorTarget`, since `Target` collides with `kotlin.annotation.Target`), `TrackingPeriodEntity` | `Model/*.swift` |
| `Target.bundleIdentifier`, `catalogKey` | `packageName` (unique index) and optional `catalogKey` from a small `KnownApps` table | `Model/Target.swift`, `Core/SchemeRegistry.swift` |
| `Surface` | Same raw strings plus new `androidAppOpen` (event `open`, trigger "app open") | `Model/Reach.swift` |
| `InputMethod`, `MirrorStyle` | Kotlin enums with pinned raw values | `Model/Reach.swift`, `Model/MirrorStyle.swift` |
| `InterceptionGate`, `RetriggerGuard`, `StampWindow` | Pure `InterceptionGate.decide(target, style, notificationsAllowed, state, now)` over a `GateState` snapshot | `Core/InterceptionGate.swift`, `RetriggerGuard.swift`, `StampWindow.swift` |
| `InterceptionPause`, `TargetPause`, `PauseState`, `PausePreset`, `PausePhrase` | `PauseRules` and copy in `:core`; `GateStateStore` (DataStore plus in-memory `StateFlow`) in `:app` | `Core/InterceptionPause.swift` |
| `SilentOpen` | `ReachRepository.recordSilent`, `recordAsked`, `markUnasked` | `Core/SilentOpen.swift` |
| Shortcuts intent, Mac activation observer | `MirrorAccessibilityService`, `ForegroundSessionTracker`, `FireHandler` | `Intents/ReflectBeforeOpeningIntent.swift`, `ImpulseMirrorMac/MacActivationObserver.swift` |
| `ReflectionRouter`, full-screen cover, arrival shield | `InterceptActivity` in its own task with a paper `windowBackground` | `Reflection/ReflectionRouter.swift`, `App/ImpulseMirrorApp.swift` |
| `QuickReflectionView`, `ReflectionCopy` | `ReflectionScreen` and `ReflectionViewModel`; copy in `:core` | `Reflection/QuickReflectionView.swift`, `ReflectionCopy.swift` |
| `GuidedScript`, `GuidedAnswers`, `GuidedDrawer`, `Chip` | Same pure types; bottom-anchored drawer composable with `FlowRow` chips | `Reflection/GuidedReflection.swift`, `GuidedDrawer.swift`, `DesignSystem/Chip.swift` |
| `JournalRecorder`, `Transcriber`, `TapToSpeakMic`, `RecordingTrace` | `SpeechController` over `SpeechRecognizer`; meter driven by `onRmsChanged`; `TranscriptTidy` ported | `Journal/*.swift`, `Reflection/TapToSpeakMic.swift` |
| `TargetLauncher` (URL schemes) | Finishing the intercept reveals the app beneath; launch-intent fallback | `Core/TargetLauncher.swift` |
| `MirrorStats`, `DayPhrase`, `DayWindow`, `DaySnapshot` | Pure Kotlin on `java.time` with injected `Clock` and `ZoneId` | `Mirror/*.swift` |
| `TargetsListView`, `DayStrip`, `DotPlot` | `HomeScreen` with `HorizontalPager`; Canvas `DotPlot` | `Targets/TargetsListView.swift`, `DayStrip.swift`, `DesignSystem/DotPlot.swift` |
| `MirrorView` (Swift Charts) | `MirrorScreen` with hand-drawn Canvas bar and line charts | `Mirror/MirrorView.swift` |
| `JournalsListView` | `JournalScreen` with `SwipeToDismissBox` and an Undo snackbar | `Journal/JournalsListView.swift` |
| `PauseOptionsSheet`, `PausedBanner`, `RemoveMirrorSheet` | `ModalBottomSheet` drawers and banner | `Targets/PauseOptionsSheet.swift`, `PausedBanner.swift`, `Mirror/RemoveMirrorSheet.swift` |
| `TrackedAppsView`, `AppSearch`, `MirrorCreation` | "Your mirrors" picker over installed apps; `TargetRepository.track/retrack/remove` | `Targets/TrackedAppsView.swift`, `AppSearch.swift`, `MirrorCreation.swift` |
| `Onboarding*` | Carousel, app picker, guided permission flow, "Try it" | `Onboarding/*.swift` |
| `ShortcutSetupGuide`, `AutomationVerification` | Permission flow, "Setup health" screen, `FireLog` (last fire seen) | `Help/ShortcutSetupGuide.swift`, `Core/AutomationVerification.swift` |
| `AppLock`, `BiometricLock` | `AppLockStore` and `BiometricPrompt` (`BIOMETRIC_WEAK or DEVICE_CREDENTIAL`) | `Core/AppLock.swift`, `BiometricLock.swift` |
| `ReflectionsExport`, `ExportDataSheet` | `ExportBuilder` in `:core` (kotlinx.serialization), `FileProvider` share and "Save to device" | `Core/ReflectionsExport.swift`, `Settings/ExportDataSheet.swift` |
| `DiagnosticsView`, `BugReport` | Diagnostics rows inside Setup health; "Report a problem" opens the port's issue tracker | `Help/DiagnosticsView.swift`, `BugReport.swift` |
| `Tokens`, type, `Motion`, `Haptics`, components | `ImTheme` (Material 3 scheme plus `LocalImTokens`), `ImType`, `ImMotion`, `ImHaptics`, components | `DesignSystem/*.swift` |
| `AppDatabase`, `SchemaHistory` | Room with exported schemas and explicit migrations; quarantine on open failure | `Core/AppDatabase.swift`, `Model/SchemaHistory.swift` |
| `DemoSeed` | Debug-only seeder | `Core/DemoSeed.swift` |

## 3. Architecture

### Modules

Two Gradle modules. The purity of the ported logic is then enforced by the compiler, and "unit tests on the changed module" means something.

- **`:core`** is a Kotlin/JVM library with no Android dependency. It holds all ported domain logic and its tests.
- **`:app`** is the Android application: Room, DataStore, services, Compose UI.

```
:core  io.github.dasomji.impulsemirror.core
  model/       Surface, InputMethod, MirrorStyle, value types
  gate/        StampWindow, GateState, InterceptionGate, PauseRules, PausePreset, PausePhrase
  session/     ForegroundSessionTracker
  reflection/  ReflectionCopy, GuidedScript, GuidedAnswers, TranscriptTidy, CopyLint
  stats/       MirrorStats, DayPhrase, DayWindow, DaySnapshot, Observation, MirrorNotes, DotPlotSummary
  export/      ExportModels, ExportBuilder, ExportSummary
  search/      AppSearch
  onboarding/  OnboardingGate, OnboardingStep
:app   io.github.dasomji.impulsemirror
  ImpulseMirrorApp, AppContainer
  data/db, data/prefs, data/repo, data/apps, data/seed (debug)
  intercept/   MirrorAccessibilityService, FireHandler, InterceptGuards, InterceptLauncher
  reflection/  InterceptActivity, ReflectionViewModel, ReflectionScreen, GuidedDrawer, SpeechController
  permissions/ PermissionMonitor, SettingsIntents, RestrictedSettingsProbe, OemGuidance
  ui/          designsystem, nav, home, mirror, journal, mirrors, onboarding, setup, settings, lock, export, help
```

### Decisions

- **DI is manual.** One `AppContainer` on the `Application` holds roughly ten lazy singletons shared by two activities and one service. Hilt would add a plugin whose compatibility with AGP 9.5 and built-in Kotlin is a moving target, for no benefit at this size.
- **minSdk 26.** It gives `java.time` without desugaring (the day-axis maths is the heart of the domain), adaptive icons and notification channels, and matches the scaffold. Newer features degrade by API level: on-device speech (31+), restricted settings (33+), notification permission (33+).
- **English only in v1**, as on iOS. Sentence-building copy lives in `:core` as pure functions so the iOS copy tests port. Static labels go in `strings.xml`. Dates and hour labels go through an injected formatter that is locale-aware in `:app`.
- **Icons are vendored vector drawables** (Material Symbols Rounded, about 18 glyphs). Drop `material-icons-extended` from the catalog.

### Data layer

Room database `impulse-mirror.db`, version 1:

- **`targets`**: `id` (UUID string, primary key), `displayName`, `packageName` (unique index), `catalogKey` (nullable), `isTracked`, `sortOrder`, `trackedSince` (epoch ms), `style` (nullable).
- **`reaches`**: `id` (primary key), `targetId` (foreign key, nullable), `at` (epoch ms), `surface`, `intercepted`, `reflection` (nullable), `inputMethod` (nullable). Indexes on `at` and on `(targetId, at)`.
- **`tracking_periods`**: `id` (primary key), `targetId` (foreign key), `start`, `end` (nullable).

Deliberately not ported: `WebTarget`, `urlScheme`, `sfSymbol`, `isPro`. A unique index on `packageName` is a conscious deviation from the iOS "no unique constraints" rule, which exists only for CloudKit.

Migration policy, mirroring the iOS discipline:

- `exportSchema = true`, with JSON schemas committed under `app/schemas/`.
- Every schema change is a version bump, an explicit `Migration` and a `MigrationTestHelper` test.
- No destructive fallback in any build type.
- A database that cannot be opened is renamed aside (quarantined) and never deleted.

Preferences use DataStore and keep the iOS key names for traceability: `reflectCooldown.app.<uuid>`, `interceptionPause.until`, `interceptionPause.app.<uuid>`, `privacy.appLock`, `firstRun.step`, `firstRun.completed`, plus `fire.last`.

`GateStateStore` exposes the gate state as an eagerly loaded in-memory `StateFlow`. The service reads it synchronously and writes through: memory first, disk asynchronously. This is needed because DataStore is asynchronous while the gate must decide on the event thread.

Reach writes go through a single-writer dispatcher so a row's insert always precedes its words update.

### Interception: the recommendation

Use an **AccessibilityService** listening for window-state changes, and launch a **full-screen activity** for the reflection.

| | AccessibilityService (chosen) | UsageStats polling with a foreground service |
|---|---|---|
| Latency | Event-driven, tens of milliseconds | Poll interval plus event lag, often 0.5 to 2 seconds |
| Battery | Negligible: a few events per window change | Constant polling wake-ups |
| Required grants | One (Accessibility) | Usage access, display over other apps, a persistent notification, and in practice a battery exemption |
| Background launch | Documented exemption for system-bound accessibility services | Needs the overlay permission |
| Restricted settings (sideload) | One blocked setting | On Android 15+, usage access and overlay are both restricted, as I understand it |
| Reliability | Rebound by the system | Foreground service killed by OEM battery savers |
| Play policy | Allowed with prominent disclosure and `isAccessibilityTool="false"` | Allowed, with a foreground-service-type declaration |

The service declares the narrowest configuration that works. These attributes are load-bearing:

```xml
<accessibility-service
    android:accessibilityEventTypes="typeWindowStateChanged"
    android:accessibilityFeedbackType="feedbackGeneric"
    android:canRetrieveWindowContent="false"
    android:isAccessibilityTool="false"
    android:notificationTimeout="0"
    android:description="@string/a11y_service_description"
    android:settingsActivity="io.github.dasomji.impulsemirror.MainActivity" />
```

It sees package and class names of foreground windows and never screen content. It processes them in memory and stores only reaches for tracked apps. No "display over other apps" permission is needed.

**Activity over overlay.** The reflection needs a keyboard, a runtime microphone prompt, `SpeechRecognizer`, predictive back and edge-to-edge. All of those are native to an activity and awkward in an overlay window. `ReflectionScreen` stays host-agnostic so an accessibility overlay can host it if the spike shows background launches are blocked on API 37.

`InterceptActivity` must not be pulled into the main task, or finishing it would reveal Impulse Mirror instead of the tracked app:

```xml
<activity android:name=".reflection.InterceptActivity"
    android:exported="false"
    android:taskAffinity="io.github.dasomji.impulsemirror.intercept"
    android:launchMode="singleInstance"
    android:excludeFromRecents="true"
    android:windowSoftInputMode="adjustResize" />
```

### What counts as a fire

iOS gets one fire per app foregrounding from Shortcuts. Android gets a window event for every in-app screen change, so a pure `ForegroundSessionTracker` in `:core` reduces events to app-level transitions:

- Only events whose package and class resolve to an Activity of a visible package update the foreground app.
  - Visibility comes from `<queries>` for `MAIN/LAUNCHER` and `MAIN/HOME`. `QUERY_ALL_PACKAGES` is not needed.
  - This makes the notification shade, keyboards, permission dialogs, share sheets and other system windows transparent.
  - Lookups are cached.
- A fire is a change of foreground package into a tracked package. Navigation inside the app is ignored.
- `InterceptActivity` is transparent to the tracker, so "continue" produces no transition at all. The cooldown stamp is the second layer of defence if the service restarted in between.

`FireHandler` then runs these steps:

1. Drop packages on the never-intercept list: this app, all home apps, system Settings, the default dialer.
2. Drop untracked or removed targets, recording nothing.
3. Suppress when the keyguard is locked, the screen is off, or audio mode is not normal (a call). No reach, no screen.
4. Run the gate, ported verbatim.
5. On `present`: insert the reach, start `InterceptActivity` with the reach id, then stamp the cooldown. If the launch throws, mark the reach `intercepted = false`.
6. On silent paused or counting-only: record the reach per `SilentOpen`.
7. On cooldown: do nothing.

All of this runs inside a catch-all so the service never crashes.

Exits from the intercept:

- **"Skip & Open" / "Open {App}"**: save words, stamp, finish. The tracked app is revealed exactly where it was heading, deep links included. If it does not come forward, fall back to its launch intent.
- **✕ and system Back**: save words, stamp, go to the launcher. This is "put it down".
- **Leaving via Home or Recents**: the save net writes the words, stamps and finishes.
- **Screen off**: keeps the screen so unlocking returns to the reflection.

Unlocking straight back into a tracked app is not a fire in v1 (see risk 4).

### UI layer

- One `MainActivity` with Navigation Compose and type-safe routes: onboarding, home, mirror, journal, mirrors picker, settings, setup health, help.
- Settings is a full-screen destination, not a sheet. iOS has no tab bar, so there is no bottom navigation.
- ViewModels expose `StateFlow` built from Room flows through repositories.
- Edge-to-edge in both activities. Predictive back is enabled. Content column is capped at 600dp because target 36 ignores orientation locks on large screens.

### Permissions in the manifest

- Accessibility service binding (required).
- `RECORD_AUDIO` (asked at first mic tap).
- `POST_NOTIFICATIONS` (optional).
- `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` (optional).
- `USE_BIOMETRIC` (merged by the library).

**No `INTERNET` permission is needed**, and a check enforces that. Speech goes through the system recogniser, links open in the browser, and there is no telemetry. Also absent: overlay, usage access, foreground service, `QUERY_ALL_PACKAGES`, boot receiver. WorkManager is avoided because it merges network-state and boot permissions.

## 4. Design system port

### Colour tokens

Values are from `DesignSystem/Tokens.swift`.

| Token | Light | Dark | Material 3 role |
|---|---|---|---|
| `surface` | `#FBFAF7` | `#171614` | `background`, `surface` |
| `surfaceRaised` | `#FFFFFF` | `#211F1C` | all `surfaceContainer*` roles |
| `chip` | `#ECE5D8` | `#ECE5D8` | `primaryContainer`, `secondaryContainer` |
| `onChip` | `#1D1D1F` | `#1D1D1F` | `onPrimaryContainer`, `onSecondaryContainer` |
| `textPrimary` | `#1D1D1F` | `#F4F1EA` | `onBackground`, `onSurface`, `primary` |
| `onInk` | `#FFFFFF` | `#171614` | `onPrimary` |
| `textSecondary` | `#3C3C43` at 55% | `#EBE6DA` at 55% | `onSurfaceVariant`, `secondary` |
| `textTertiary` | `#3C3C43` at 45% | `#EBE6DA` at 40% | custom only |
| `cursor` | `#1D1D1F` at 60% | `#F4F1EA` at 60% | text selection colours |
| `divider` | `#3C3C43` at 12% | `#EBE6DA` at 10% | `outlineVariant` |
| `outline` | `#1D1D1F` at 35% | `#F4F1EA` at 32% | `outline` |
| `outlineOnChip` | `#1D1D1F` at 35% | `#1D1D1F` at 35% | custom only |
| `chartPrimary` | `#1D1D1F` | `#F4F1EA` | custom only |
| `chartMuted` | `#3C3C43` at 30% | `#EBE6DA` at 30% | custom only |
| `cardShadow` | `#1D1D1F` at 6%, radius 12, y 4 | none | custom only |

Three colours iOS takes from the system rather than from `Tokens`; the hex values are the standard iOS system colours, quoted from memory:

| Token | Light | Dark | Use |
|---|---|---|---|
| `accent` | `#007AFF` | `#0A84FF` | Paused banner, "See all entries" link; `tertiary` |
| `destructive` | `#FF3B30` | `#FF453A` | "Remove Mirror"; `error` |
| `positive` | `#34C759` | `#30D158` | Setup health "On" |

Set `surfaceTint` to transparent and tonal elevation to zero, or Material will tint the cards. Headline ink is `textPrimary` at 75% (stat headline, prompt, guided question).

Onboarding art palette, from `Onboarding/OnboardingArt.swift`:

- Tiles, pinned in both modes: `#E2DCEC`, `#F0D9D5`, `#EFD9E6`, `#E2E8EF`, `#D8E4EC`, `#E5DDD0`, `#F3E7C4`, `#DBE4D6`, `#E3D8B9`.
- Gold `#C9A227` / `#EDD79A`.
- Mirror disc `#F4F1E9` / `#262320`.
- Ghost fill `#F1F0EE` / `#232120`.
- Arc `#ECE5D8` / `#4A443A`.

**Material You dynamic colour: not offered, not even as a toggle.** The palette is the brand. It is a closed system with rules (sand never darkens, no accent on canvas) that wallpaper-derived hues would break. The monochrome themed launcher icon already in the scaffold is the Material You concession.

### Typography

Sizes are in sp so system font scaling works. The sp values are the standard iOS Dynamic Type sizes at the default setting, from memory; the weights are from `Tokens.swift`.

| iOS style | Size / line height | Weight | Material 3 slot |
|---|---|---|---|
| `amDisplay` (largeTitle) | 34 / 41 | Bold | `headlineLarge` |
| `amHeadline` (title2) | 22 / 28 | SemiBold | `titleLarge` |
| sheet title (title3) | 20 / 25 | SemiBold | `titleMedium` |
| `amBody` (body) | 17 / 22 | Regular | `bodyLarge` |
| `amAction` (callout) | 16 / 21 | SemiBold | `labelLarge` |
| `amLabel` (subheadline) | 15 / 20 | SemiBold | `titleSmall` |
| subheadline regular | 15 / 20 | Regular | `bodyMedium` |
| footnote | 13 / 18 | Regular | `labelMedium` |
| `amCaption` (caption) | 12 / 16 | Regular | `bodySmall` |

The prompt uses -0.4 tracking and 3 extra line spacing.

Typeface: bundle **Nunito** variable (OFL) as the stand-in for SF Rounded, listed in `THIRD_PARTY_NOTICES.md`. Switching to the system font is a one-line change if it reads wrong on device.

### Layout, shape, motion, haptics

- **Spacing**: 4, 8, 16, 24, 34. Gutter 16.
- **Radii**: card 20, banner 16, avatar chip 12 (44dp square).
- **Heights**: primary action 50, row 60 (divider inset 76), secondary action 44 on iOS, raised to **48dp** on Android for the minimum touch target.
- **Outline width**: 1.5.
- **Dot plot**: dot 7, gap 5, cap 8 per column, window 9:00 to 19:00, labels at 9, 14 and 19, muted gutter columns, fixed height.
- **Mic disc**: 104 (glyph 32) and 44 (glyph 18).
- **Guided drawer**: height 320 (scaled), chip spacing 10.
- **Recording meter**: 15 bars, width 3, gap 6, tallest 24.
- **Mirror charts**: height 120.
- **Page dots**: 7.
- **Motion**: 120ms instant, 220ms response, 300ms transition, 450ms content. No bounce or looping. The system animator scale stands in for Reduce Motion.
- **Press feedback**: ripple everywhere, plus a 0.97 press scale on the primary capsule and mic disc.
- **Haptics**: `View.performHapticFeedback`, no vibrate permission. Record start, mic live, stop, save confirm, chip pick.

### Components

`ActionStack`, `PrimaryAction`, `SecondaryAction`, `DestructiveAction`, `Card`, `CardDivider`, `AppRow`, `AddMirrorRow`, `Chip`, `SectionLabel`, `StatHeadline`, `PageDots`, `MirrorMark`, `DotPlot`, `BarChart14`, `HourLineChart`, `PausedBanner`, `NoticeCard`, `Drawer`.

- `MirrorMark` is a vector drawable from `Assets.xcassets/MirrorMark.imageset/mirror-mark.svg`.
- `NoticeCard` is the sand "refused note" look.
- `Drawer` is a `ModalBottomSheet` on the paper ground with no drag handle and a circled ✕.
- `Sparkline` is not ported: its only iOS caller is the parked Review Lab.

### Native substitutions

- Top app bar with back arrow instead of an inline navigation title.
- Long-press dropdown instead of a context menu.
- Material `Switch` in ink.
- Undo snackbar on journal delete.
- Real app icons in the picker only. Home and mirror rows keep the sand letter avatars: colourful logos are the cue this product is trying to defuse.

## 5. Onboarding and permissions

iOS needs a six-step Shortcuts walk per app. Android needs one required grant, once, for all apps.

### Onboarding screens

1. **Carousel.** The four iOS pages with the same headlines and art, redrawn in Compose from `OnboardingArtwork.swift`. A list fallback at large font scale. Primary "Create Your First Mirror" on the last page.
2. **Pick apps.** Title "Create Your First Mirror", subtitle "Pick the apps you open on autopilot. You can change this anytime." A searchable installed-apps list with icons and switches, with a "Suggested" section (installed apps among Reddit, Instagram, TikTok, YouTube, X) above "All apps" A to Z. "Continue" enables at one or more.
3. **Disclosure.** "Let Impulse Mirror notice when you open your apps." Plain-language body:
   - It uses Android's Accessibility service only to see which app is in front.
   - It never reads the screen or what the user types.
   - Nothing leaves the phone, and the app has no internet permission.

   Buttons "Continue" and "Not now". "Not now" finishes onboarding and leaves the setup banner on Home. This doubles as the prominent disclosure Play would require later.
4. **Turn on Accessibility.** Three numbered steps with a small drawn illustration of the settings rows:
   - Tap the button.
   - Under "Downloaded apps" (Samsung: "Installed apps"), tap Impulse Mirror.
   - Turn on the switch and tap Allow.

   Button "Open Accessibility settings". A "Waiting…" status chip and a link "It says 'Restricted setting'?".
5. **Restricted settings** (API 33+ and installed from a file only). "One extra step for apps installed outside Play." Steps:
   - Open App info with the button.
   - Tap ⋮ at the top right.
   - Tap "Allow restricted settings" and confirm with PIN or fingerprint.
   - Come back.

   A hint covers the common trap: the menu item only appears after Android has shown the "Restricted setting" message once, so the user must tap Impulse Mirror in Accessibility first. Then return to step 4.
6. **Success.** A sand check disc, "The mirror is on.", and "Impulse Mirror will ask before {apps} open."
7. **Notifications** (recommended, API 33+). "Let the mirror tell you if it stops working." "Allow notifications" or "Skip".
8. **Battery** (recommended). "Keep the mirror running." A button for the system exemption dialog, plus a card that appears only on known aggressive manufacturers:
   - Samsung: add to "Never sleeping apps".
   - Xiaomi, Redmi, POCO: turn on Autostart and set battery to "No restrictions".
   - Huawei and Honor: manage app launch manually.
   - Oppo, Realme, OnePlus: allow background activity.

   A link to dontkillmyapp.com. "Skip".
9. **Try it.** "Open {first app}" launches it and the intercept appears. Onboarding completes when the first fire is recorded or the user taps "Done".

A step counter shows progress. Each permission screen follows one template: title, why in one or two sentences, numbered steps, one button, live status.

### Mechanics

- **Deep links.** Try the accessibility details page for our component, fall back to the accessibility list with the highlight argument, then to top-level Settings. App info uses the application details intent. Notifications use the app notification settings intent.
- **Automatic detection**, three layers:
  - Re-check on resume.
  - A content observer on the enabled-services setting.
  - The service's own connect callback. If the user was sent to Settings in the last few minutes, the connect callback also brings the app back to the front on the success screen.
- **Restricted-settings detection** is best effort:
  - Install source: store and adb installs are exempt.
  - An app-ops probe on API 33 and 34.
  - The manual link is always available, because detection is unreliable on 15+.
- **Three service states.** Off; On; and "enabled but not connected" (crashed or killed), which gets its own guidance: "Turn it off and on again".
- **Microphone** is not in onboarding. It is requested at the first mic tap. Denial never blocks; the keyboard and guided buttons remain.

### Setup health (Settings, permanent)

One row per item with live status and a Fix button that reopens the same guided screen:

- Accessibility (Required).
- Restricted settings (shown when relevant).
- Notifications (Recommended).
- Battery (Recommended).
- Microphone (Optional).
- Screen lock (Optional, for app lock).

Below: "Last app open seen: {App}, {time ago}", a "Test the mirror" button, and the version.

### When something is revoked

- An in-app `NoticeCard` on Home and Mirror whenever onboarding is done, at least one app is tracked, and the service is not On: "Your mirror is switched off." / "Android turned off Impulse Mirror's access. Tap to turn it back on."
- A notification posted from the service's own shutdown callbacks, if notifications are allowed.

### Per-app setup

"Your mirrors" is reachable from Home's "Add a mirror" row and from Settings.

- Search field, then sections "Mirrored", "Suggested" and "All apps".
- Each row has an icon, a name and a switch.
- Switching on tracks or revives the app and opens an observation window.
- Switching off shows the iOS removal sheet when there is history, closes the window and clears that app's pause and cooldown keys. History is never deleted.
- The dialer, Settings, launchers and Impulse Mirror itself are never listed.
- Uninstalled tracked apps stay under "Mirrored" as "Not installed".

## 6. Stacked PR plan

Twelve PRs plus one optional. Each builds on the previous and is one Plane ticket in project IMA.

### PR 1: Scaffold, toolchain, checks and CI

- **Scope.** Land the existing uncommitted scaffold and add the `:core` module, check scripts, CI, hooks and two ADRs. Run a time-boxed spike (not committed) and record it in ADR-0002.
  - Gradle 9.9.2 wrapper, AGP 9.5.2, Kotlin 2.4.21, KSP 2.3.15, JDK 25 host, `jvmTarget` 17.
  - The spike proves, on emulator API 37: window events arrive with content retrieval off, the service can start an activity from the background, and finishing reveals the tracked app.
- **Files.**
  - `settings.gradle.kts`, `gradle/libs.versions.toml`, `core/build.gradle.kts`, `app/build.gradle.kts`.
  - `scripts/check`, `.githooks/pre-commit`, `.github/workflows/ci.yml`.
  - `docs/agents/development.md`, `docs/adr/0001-toolchain-and-modules.md`, `docs/adr/0002-interception-mechanism.md`, `docs/out-of-scope/README.md`, `THIRD_PARTY_NOTICES.md`.
- **Tests.** Existing `AppInfoTest`; one `:core` smoke test.
- **Acceptance.**
  - `./gradlew --version` reports 9.9.2 through the wrapper.
  - `scripts/check fast` and `scripts/check full` exit 0 on a clean checkout.
  - The debug APK installs on `emulator-5554` and shows "Impulse Mirror" on the paper ground in light and dark.
  - The merged debug and release manifests contain no `INTERNET` permission, checked by script.
  - No version literal appears outside the catalog.
  - CI runs `check full` on pull requests.
  - ADR-0002 records the spike result and, if background launch is blocked, switches the plan to the overlay host.

### PR 2: Core I, vocabulary, cooldown, pause, gate, guided script

- **Scope.** Port `Surface` (plus `androidAppOpen`), `InputMethod`, `MirrorStyle`, `StampWindow`, `GateState`, `InterceptionGate`, pause rules, presets and phrases, `ReflectionCopy`, `GuidedScript`, `GuidedAnswers`, `TranscriptTidy`, and a small `CopyLint` (em dash and banned vocabulary from `Review/ReviewLint.swift`).
- **Files.** `core/.../model`, `gate`, `reflection`.
- **Tests ported.**
  - `StoredValueTests`: surface, input-method and style raw values; the uncounted set.
  - `PauseTests`: all the pause, preset, gate and phrase cases.
  - `MirrorStyleTests`: the gate truth table, permission fallback and copy cases.
  - `GuidedReflectionTests`: all 15.
  - New tests for `TranscriptTidy`.
- **Acceptance.**
  - The cooldown window is 20 seconds, and a future stamp reads as stale.
  - Gate order is cooldown, then pause, then style.
  - A paused decision arms no cooldown; every other live decision does.
  - "Until tomorrow" is the next 08:00 local across a DST change.
  - Every raw string equals the iOS value.
  - No copy contains an em dash.
  - `:core` has no Android dependency.

### PR 3: Core II, stats, day axis, observation windows, export, search

- **Scope.** `MirrorStats`, `DayPhrase`, `DayWindow`, `DaySnapshot`, observation predicates, `MirrorNotes` (today headline, trend note, peak-window note, unobserved note), `DotPlotSummary`, `ExportBuilder`, `ExportSummary`, `AppSearch`, `OnboardingGate`.
- **Files.** `core/.../stats`, `export`, `search`, `onboarding`.
- **Tests ported.**
  - `DayAxisTests`: all 24.
  - The two counting cases from `PauseTests`.
  - `ObservationWindowTests`: the non-digest cases.
  - `ReflectionsExportTests`: all 26, adapted.
  - `AppSearchTests`: the generic ranking and sectioning cases.
  - `DesignSystemTests`: the six dot-plot summary cases.
  - `OnboardingGateTests`: the applicable cases.
  - New: a committed golden `export-v8-golden.json`.
- **Acceptance.**
  - `schemaVersion` is 8.
  - The top-level and row key sets are exactly the iOS ones, in alphabetical order, with explicit nulls for `text`, `appKey` and `to`.
  - Grid totals equal the counted rows of the raw log.
  - An unobserved day is absent and an observed quiet day is zero.
  - A same-day re-add does not duplicate a day.
  - Dates are ISO-8601 UTC without fractional seconds.
  - Ids are upper-case UUIDs.

### PR 4: Data layer, Room, DataStore, repositories, DI, debug seed

- **Scope.** Entities, DAOs, converters, schema v1, quarantine-on-failure, `GateStateStore`, settings and onboarding stores, `TargetRepository` (track, retrack, remove, style), `ReachRepository` (interception, silent, asked, unasked, save words, clear words, journal queries), `AppContainer`, debug `DemoSeed`.
- **Files.** `app/.../data/**`, `ImpulseMirrorApp.kt`, `AppContainer.kt`, `app/schemas/`.
- **Tests (instrumented, on the emulator).**
  - `RemovalTests`: 5.
  - `JournalScopeTests`: the applicable cases.
  - The store-backed `ObservationWindowTests` and `MirrorStyleTests` cases, including "a silent burst collapses to one reach but a paused burst does not".
  - `GateStateStore` survives re-creation.
  - Schema v1 opens through `MigrationTestHelper`.
- **Acceptance.**
  - Removing a target keeps its row, id and reaches.
  - Re-adding restores history and opens a second, disjoint window.
  - Clearing a journal entry nulls the words and keeps the reach.
  - Room, DataStore and Biometric versions in the catalog resolve.
  - `app/schemas/.../1.json` is committed.
  - No destructive-migration call exists in the code base.

### PR 5: Design system

- **Scope.** `ImTheme`, tokens, type with Nunito, motion, haptics, all components from section 4, vendored icons, and a debug-only gallery screen.
- **Files.** `app/.../ui/designsystem/**`, `res/font`, `res/drawable`, the debug source set.
- **Tests.** Every token has a light and a dark value; primary text on surface meets 7:1 contrast in both modes; previews are named after the iOS goldens.
- **Acceptance.**
  - Gallery screenshots in light and dark, side by side with `home-normal.png`, `chip-states.png`, `dot-plot.png` and `action-stack.png`, are attached as evidence.
  - No colour literal exists outside the token and onboarding-palette files.
  - Cards show no tint in dark mode.
  - All tap targets are at least 48dp.
  - The layout holds at font scale 2.0.

### PR 6: App shell, Home, pause controls, Settings shell

- **Scope.**
  - `MainActivity`, nav graph, edge-to-edge, predictive back.
  - Home: day pager, greeting, headline, dot plot, mirrors card, empty state, "Today" action.
  - Global and per-app pause drawers, banner, row state, long-press menu.
  - A Settings screen with the Mirrors section.
- **Files.** `ui/nav`, `ui/home`, `ui/settings`.
- **Tests.** ViewModel tests with fake repositories: day window and selection across midnight, row detail, paused row reads "Paused" on today only, pause expiry refresh.
- **Acceptance.**
  - With the debug seed, Home matches `home-normal.png` and `home-paused.png` in structure and copy.
  - Swiping reaches at most 14 days and never before the first reach.
  - A timed pause ends without restarting the app.
  - Resuming the global pause leaves per-app pauses standing.
  - System back from Settings returns Home with the predictive animation.

### PR 7: Mirror, Journal, Remove Mirror

- **Scope.** Mirror screen (headline, dot plot, 14-day bars with this-week and prior-week tones, by-hour line, notes, recent quotes, per-app pause, remove), Journal list with swipe-to-clear and Undo, the removal drawer.
- **Files.** `ui/mirror`, `ui/journal`.
- **Tests.** ViewModel tests: trend note withheld unless both weeks are fully observed; bars are hidden for unobserved days; recent words are the three newest worded reaches.
- **Acceptance.**
  - All mirror sentences equal the iOS strings for the same data.
  - Charts expose a spoken summary to TalkBack.
  - Removing returns Home and the app disappears from the card while its history remains in the database.

### PR 8: Your mirrors, the installed-apps picker

- **Scope.** `InstalledAppsSource` (launcher query and `<queries>` entries), icon loader with cache, `KnownApps`, picker screen with search, sections and switches, the never-intercept list.
- **Files.** `data/apps`, `ui/mirrors`, manifest `<queries>`.
- **Tests.** Section ordering and search through `AppSearch`; the exclusion list; toggle on then off then on yields one row and two windows; an uninstalled tracked app is still listed.
- **Acceptance.**
  - The list shows every launchable app on the emulator except this app, launchers, Settings and the dialer.
  - Typing a prefix ranks prefix matches first.
  - Toggling is instant and survives process death.
  - `QUERY_ALL_PACKAGES` is not in the manifest.

### PR 9: Interception service and reflection screen v1

- **Scope.**
  - `MirrorAccessibilityService`, `ForegroundSessionTracker`, `FireHandler`, guards, `InterceptActivity`.
  - `ReflectionScreen` with type, save, skip, saved confirmation, ✕ and back, and the save net.
  - "Write a Reflection" from the mirror (`manual` surface, no open actions).
  - `FireLog`.
  - A temporary debug row to open Accessibility settings.
- **Files.** `core/.../session`, `app/.../intercept`, `app/.../reflection`, `res/xml/accessibility_service_config.xml`, manifest.
- **Tests.**
  - Tracker: in-app navigation does not fire; system windows are transparent; the intercept is transparent; a launcher round trip fires.
  - `FireHandler` with fakes:
    - Present records one intercepted reach and stamps.
    - A burst inside 20 seconds records nothing.
    - Three paused opens record three unintercepted reaches and no stamp.
    - Removed, locked, in-call and never-intercept cases record nothing.
    - A launch failure marks the reach unintercepted.
  - Instrumented: save writes trimmed words and `typed`; skip leaves the reflection null.
- **Acceptance.**
  - On the emulator, opening a tracked app shows the reflection screen within about half a second.
  - "Skip & Open" and "Open {App}" return to the tracked app without re-intercepting.
  - ✕ and back land on the launcher.
  - Reopening within 20 seconds is silent.
  - Navigating inside the tracked app or pulling the notification shade does not re-intercept.
  - While paused, the app opens with no screen and the home count still rises.
  - The service survives a thrown exception in the handler.

### PR 10: Guided buttons and speech

- **Scope.**
  - The Quick Reflect drawer.
  - `SpeechController`: on-device recogniser where available, tap to start and stop, warming dots, live meter, "Transcribing…", the no-speech notice.
  - Just-in-time microphone permission.
  - Haptics and input-method provenance.
- **Files.** `app/.../reflection/GuidedDrawer.kt`, `SpeechController.kt`, `RecordingTrace.kt`, manifest (`RECORD_AUDIO`, recognition-service query).
- **Tests.** ViewModel state machine with a fake recogniser:
  - The drawer writes the sentence only while keyboard and voice are untouched.
  - Back removes one clause.
  - Typing after guided gives `mixed`.
  - Speech only gives `spoken`.
  - A stop during warm-up discards cleanly.
  - Denial leaves typing and guided working.
- **Acceptance.**
  - Completing the three questions fills the field with the exact iOS sentence.
  - Speaking appends tidied text.
  - The mic permission prompt appears only on the first mic tap.
  - Back closes the drawer or keyboard before leaving the screen.
  - Leaving mid-recording stops the microphone.

### PR 11: Onboarding, guided permissions, Setup health, revoked banner

- **Scope.** Everything in section 5: carousel art, app-picking step, `PermissionMonitor`, deep links with fallbacks, the restricted-settings probe and screens, auto-return on service connect, the notification and battery steps with OEM guidance, "Try it", Setup health, `NoticeCard` on Home and Mirror, the shutdown notification. Remove the PR 9 debug row.
- **Files.** `app/.../permissions`, `ui/onboarding`, `ui/setup`, manifest (`POST_NOTIFICATIONS`, battery permission).
- **Tests.** Gate rules; step raw values pinned; the health-status reducer for all combinations including "enabled but not connected"; the restricted heuristic by SDK and install source; the banner predicate.
- **Acceptance.**
  - A fresh install reaches a working mirror with one system toggle.
  - Enabling the service in Settings returns the user to the success screen without pressing back.
  - With the APK installed from the emulator's Files app on API 33+, the flow shows the restricted-settings step and completes.
  - Disabling the service shows the banner on next open and the Setup health row turns to Off with a working Fix.
  - Revoking notifications or battery exemption updates the rows on resume.
  - "Not now" leaves a usable app with the banner.

### PR 12: App lock, export, help, release readiness

- **Scope.**
  - App lock: toggle with authenticated disarm, fail-open availability rule, relock on background, `FLAG_SECURE` while armed, gating Mirror, Journal and Export. `MainActivity` moves to `FragmentActivity` for the biometric library.
  - Export: drawer with summary lines, "Save to device" and "Share", streamed off the main thread, cache cleaned on dismiss.
  - Help: how it works, what the service sees, troubleshooting, issue-tracker link.
  - Release: R8 release build, a real release keystore, README install guide including restricted settings, a manual QA matrix.
- **Files.** `ui/lock`, `ui/export`, `ui/help`, `res/xml/file_paths.xml`, `README.md`, `docs/agents/development.md`.
- **Tests.** Lock-state reducer (armed with no screen lock gates nothing); the export summary lines from the iOS tests; an instrumented export on seeded data that parses and matches the golden key set.
- **Acceptance.**
  - With the lock on, Mirror, Journal and Export require authentication and relock after backgrounding.
  - The lock cannot be turned off without authenticating.
  - The exported file validates against the PR 3 golden shape and its counted total equals the home total for the same span.
  - `./gradlew assembleRelease` succeeds and the release APK passes the PR 9 smoke test.
  - The release is not signed with the debug key.
  - A smoke run on one older AVD (API 29 or lower) is recorded.

### PR 13 (optional): Mirror styles

- **Scope.**
  - Style picker (Standard, Minimal, Silent) on the mirror and in Settings.
  - Minimal posts a heads-up notification with an inline reply action and a ten-minute timeout. The reply writes onto the reach minted at post time; a tap opens the reflection adopting that reach.
  - The "notifications are off, so this one is just counting" note.
- **Tests ported.** The remaining `MirrorStyleTests`: reply writes onto the posted reach, empty reply saves nothing, reply for a removed mirror is dropped, undelivered marks the reach unintercepted.
- **Acceptance.**
  - Silent counts once per burst and never shows a screen.
  - Minimal without permission behaves as Silent without changing the stored style.
  - Pause outranks every style.

## 7. Verification

Set `JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home"` and `ANDROID_SERIAL=emulator-5554`.

`check:fast` (format, lint, unit tests on the changed module), wrapped by `scripts/check fast`:

```sh
./gradlew spotlessCheck :core:test                              # changed :core
./gradlew spotlessCheck :app:lintDebug :app:testDebugUnitTest   # changed :app
python3 scripts/check_refs.py
```

`check:full` (everything CI runs), wrapped by `scripts/check full`:

```sh
./gradlew spotlessCheck lint test assembleDebug
./gradlew :app:processDebugMainManifest   # then fail if the merged manifest names android.permission.INTERNET
```

Device tests, run locally against the emulator and not in the fast path:

```sh
./gradlew :app:connectedDebugAndroidTest
```

Emulator smoke test (Pixel_10_API_37):

```sh
PKG=io.github.dasomji.impulsemirror
SVC=$PKG/$PKG.intercept.MirrorAccessibilityService
./gradlew :app:installDebug
adb shell am start -n $PKG/.MainActivity

# Enable the service without the Settings UI (adb only; the guided flow is tested separately)
adb shell settings put secure enabled_accessibility_services $SVC
adb shell settings put secure accessibility_enabled 1

# Open a tracked app and confirm the intercept is on top
adb shell monkey -p com.google.android.youtube -c android.intent.category.LAUNCHER 1
adb shell dumpsys activity activities | grep -E 'topResumedActivity|ResumedActivity'
adb exec-out screencap -p > evidence/intercept.png

# Appearance, font scale, lock, permissions
adb shell cmd uimode night yes
adb shell settings put system font_scale 1.5
adb shell input keyevent KEYCODE_SLEEP; adb shell input keyevent KEYCODE_WAKEUP
adb shell pm grant $PKG android.permission.RECORD_AUDIO
adb shell pm revoke $PKG android.permission.POST_NOTIFICATIONS

# Revocation: expect the banner on next open
adb shell settings delete secure enabled_accessibility_services

# Inspect the store
adb exec-out run-as $PKG cat databases/impulse-mirror.db > evidence/db.sqlite
```

To exercise the restricted-settings path, `adb install` will not do: as far as I know adb installs are exempt. Push the APK and install it from the emulator's Files app:

```sh
adb push app/build/outputs/apk/debug/app-debug.apk /sdcard/Download/
```

## 8. Risks and open questions

1. **Background activity launch from the service on API 37.**
   - Recommendation: the PR 1 spike decides. If blocked, host `ReflectionScreen` in an accessibility overlay window (no extra permission).
2. **Restricted settings vary by Android version and OEM, and cannot be detected reliably on 15+.**
   - Recommendation: always offer the manual branch, test with a file install, and document adb install as the power-user route in the README.
3. **Advanced Protection mode on recent Android may refuse accessibility services that are not accessibility tools.**
   - Recommendation: detect where the API allows and explain plainly that the mirror cannot run while it is on. Do not mislabel the service as a tool.
4. **Unlocking straight into a tracked app.** I believe iOS does not fire here; I could not confirm it.
   - Recommendation: do not fire in v1, for parity and fewer false intercepts. Keep it a single tracker policy flag with a test.
5. **Cross-app hops inside a session** (a browser tab, a third-party picker) re-fire after 20 seconds, as leaving for Safari does on iOS. Split-screen focus changes may flap.
   - Recommendation: accept in v1 and add specific transparent packages only on real reports.
6. **The tracked app flashes, or plays a blip of audio, before the screen covers it.**
   - Recommendation: paper `windowBackground` and a no-animation launch now. Add an instant accessibility-overlay shield after v1 if it is visible on real devices.
7. **OEM battery killers silently disable the service.**
   - Recommendation: the battery step, OEM cards, the banner and the shutdown notification ship in v1. Add an inexact-alarm watchdog only if field reports justify it.
8. **Speech may not be on-device** (below API 31, or no language pack).
   - Recommendation: prefer the on-device recogniser. Otherwise use the system recogniser with the offline preference and a one-time honest notice that the phone's speech service may process audio online.
9. **System Back on the intercept.**
   - Recommendation: Back means "put it down", the same as ✕. Skipping stays an explicit button so it is not a reflex.
10. **The scaffold signs release builds with the debug key, backups are disabled, and there is no import.** A key change or uninstall therefore loses all data.
    - Recommendation: create the release keystore in PR 12 before any public APK, and make JSON import the first post-v1 feature.
11. **Sideload distribution of an accessibility app.** Play Protect warnings are likely, and Google's developer-verification rollout may require registering the package.
    - Recommendation: register the package and signing key before public release, and say what the service does on the download page.
12. **Name and support channel.** This is an independent port using the upstream name and mark.
    - Recommendation: confirm with the upstream maintainers before a public release, and route support to the port's issue tracker, never to upstream's email address.
13. **minSdk 26 is untested below API 37.**
    - Recommendation: one older-AVD smoke run in PR 12. If API 26 to 28 misbehaves, raise minSdk to 29 rather than fix it.
14. **Export identity.** `appKey` is the catalog key where known, otherwise the package name.
    - Recommendation: add no Android-only fields in v1, so the key set stays exactly schema 8.

## 9. Non-goals

- AI weekly reviews, Wrapped cards, the desk and OpenRouter.
- Purchases and the Pro beta gate.
- Safari and web interception, `WebTarget`, the share extension.
- The research corpus.
- Sentry, TelemetryDeck, or any analytics or network call.
- macOS-specific code.
- "Reflect After Closing" (debug-only on iOS). The `closeIntent` surface stays in the vocabulary, unused.
- The Shortcuts catalog, frozen scheme keys, app requests and `impulsemirror://` deep links.
- CloudKit sync-readiness rules.
- Cloud backup, device transfer, and data import.
- Blocking, timers, streaks, or measuring time in apps.
- Material You dynamic colour.
- Localisation beyond English.
- Tablet-specific layouts beyond a capped content width; widgets; Wear.
- Work-profile and multi-user support.
- Screenshot-regression infrastructure.
- A Play Store listing.
- The usage-stats mechanism and the overlay permission.

### Critical Files for Implementation

- /Users/ace/Development/impulse-mirror/ImpulseMirror/Core/InterceptionGate.swift
- /Users/ace/Development/impulse-mirror/ImpulseMirror/Reflection/QuickReflectionView.swift
- /Users/ace/Development/impulse-mirror/ImpulseMirror/DesignSystem/Tokens.swift
- /Users/ace/Development/impulse-mirror/ImpulseMirror/Core/ReflectionsExport.swift
- /Users/ace/Development/ImpulseMirrorAndroid/app/build.gradle.kts