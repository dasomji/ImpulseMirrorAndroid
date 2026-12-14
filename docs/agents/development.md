# Development

Requirements: JDK 17+ (Android Studio's bundled JBR works), Android SDK with platform `android-37.2` and build-tools 37, and an emulator or device on Android 8.0+ (API 26). The Gradle wrapper pins Gradle; versions live in `gradle/libs.versions.toml`.

```sh
scripts/install-hooks.sh          # once per clone: pre-commit runs check:fast
./gradlew assembleDebug           # writes the debug APK under the app build outputs
./gradlew installDebug            # onto the running emulator/device
```

Release builds (`./gradlew assembleRelease`) are minified and, until a release key exists, signed with the debug key so the APK can be sideloaded (`app/build.gradle.kts`, `release` build type).

## Gotchas

- Current AndroidX and Compose releases require compileSdk 37.2; AGP 9 expresses it as `release(37) { minorApiLevel = 2 }` in `app/build.gradle.kts`.
- AGP 9 compiles Kotlin itself (built-in Kotlin), so there is no `org.jetbrains.kotlin.android` plugin; the Compose and serialization compiler plugins still come from the version catalog.
