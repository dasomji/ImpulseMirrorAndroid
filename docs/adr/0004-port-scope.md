# 0004 · What v0.1 ports, and how it differs

The port follows the iOS app's product rules (reach-only model, 20 s cooldown, gate order, mirror styles, copy) and leaves out what depends on Apple platforms.

**Decision:** port the phone app only: onboarding, picker, interception and reflection (typed, spoken, guided), Home, mirror, journal, pause, styles, app lock, export. Implementation choices that differ from the porting plan:
- One `:app` module; the pure-Kotlin `domain` package (no Android imports, JVM-tested) stands in for a separate `:core` module (`app/src/main/java/io/github/dasomji/impulsemirror/domain/MirrorStats.kt`).
- The system sans font instead of bundling Nunito (`app/src/main/java/io/github/dasomji/impulsemirror/ui/theme/Type.kt`).
- Onboarding swaps iOS's per-app Shortcuts step for a single guided permission step; everything else in the flow matches (`app/src/main/java/io/github/dasomji/impulsemirror/ui/onboarding/OnboardingScreen.kt`).
- App lock relocks after ten seconds away instead of immediately, because Android leaves the app for the share sheet and for system Settings (`app/src/main/java/io/github/dasomji/impulsemirror/lock/AppLock.kt`).
- The export writes iOS schema 8 with no Android-only fields, so files from both platforms read the same (`app/src/main/java/io/github/dasomji/impulsemirror/domain/ReflectionsExport.kt`).

**Not ported:** website targets (Safari extension), the macOS app, Siri and Shortcuts intents, the weekly review ("Wrapped"), research sharing, JSON import, and the demo data seed.

**Consequences**
- v0.1 APKs are signed with a debug key; a release key is needed before publishing builds people update over time.
- Website mirroring would need a browser-specific approach on Android and is the largest gap to iOS.
