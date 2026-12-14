# 0001 · Interception through an accessibility service

iOS intercepts through one Shortcuts automation per app. Android has no equivalent hook, so the port needed a way to notice a tracked app coming to the front.

**Decision:** an `AccessibilityService` that subscribes to `typeWindowStateChanged` only, with `canRetrieveWindowContent="false"` (`app/src/main/res/xml/accessibility_service.xml`). It reads the package name of the window that changed and nothing else (`app/src/main/java/io/github/dasomji/impulsemirror/interception/MirrorAccessibilityService.kt#onAccessibilityEvent`). The reflection is a full-screen activity in its own task (`app/src/main/java/io/github/dasomji/impulsemirror/reflection/ReflectionActivity.kt`), launched from the service; bound accessibility services are exempt from Android's background-activity-start limits, so no "display over other apps" permission is needed.

**Rejected:** polling `UsageStatsManager` from a foreground service. It needs usage access, the overlay permission, a permanent notification and usually a battery exemption, reacts in 0.5–2 s instead of tens of milliseconds, and OEM battery savers kill it.

**Consequences**
- Android reports every window change, including navigation inside an app, so an open is a *transition* into a tracked package; our own windows, the system UI and keyboards are transparent (`app/src/main/java/io/github/dasomji/impulsemirror/domain/ForegroundTracker.kt#onWindowChanged`). Unlocking straight back into an app is not an open, matching iOS.
- Sideloaded APKs on Android 13+ meet "Restricted settings" when enabling the service; onboarding walks people through allowing it.
- Play distribution would need the accessibility prominent disclosure; the onboarding disclosure is written to serve as one. The service is not declared an accessibility tool.
- Pause, cooldown and the gate are read synchronously on every open, which is why they live in `SharedPreferences` (`app/src/main/java/io/github/dasomji/impulsemirror/data/Settings.kt`) rather than DataStore.
- Some apps start a second activity right after opening (a splash hand-off, a permission prompt), which puts their task back over the reflection. While a reflection is unanswered, the guarded app reappearing within six seconds re-fronts it, keeping what was typed (`app/src/main/java/io/github/dasomji/impulsemirror/domain/ReassertGuard.kt`).
- Guided setup sets a flag before sending the user to system Settings; the service clears it and brings the app back when it binds (`app/src/main/java/io/github/dasomji/impulsemirror/interception/MirrorAccessibilityService.kt#onServiceConnected`).
