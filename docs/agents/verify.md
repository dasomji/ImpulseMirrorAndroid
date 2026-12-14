# Verification toolbox

Run from the repository root. Each `scripts/check.sh` mode prints one `PASS:`/`FAIL:` line with its runtime and writes the full Gradle output to `.check-logs/<mode>.log` (git-ignored). A failure prints the last 40 log lines, or the whole log when `CI` is set (`scripts/check.sh`).

| Check | Command | Covers | Runtime / output | Recommended |
| --- | --- | --- | --- | --- |
| Focused unit test | `./gradlew testDebugUnitTest --tests '<Class>'` | One JVM test class | 5–30 s; Gradle output | While editing the code it tests |
| `check:fast` | `scripts/check.sh fast` (also `.githooks/pre-commit`) | Reference check, ktlint via Spotless, all JVM unit tests | 10–60 s warm; one line + log | Every commit (automatic once hooks are installed) |
| `check:full` | `scripts/check.sh full` | `check:fast` plus Android lint, debug and minified release builds, and a guard that no merged manifest requests `INTERNET` | 1–4 min; one line + log | Before hand-off; CI runs it on every PR and on `main` |
| Reference check | `python3 scripts/check_refs.py` | References in `AGENTS.md`, `GLOSSARY.md` and `docs/` (except `docs/work/`) point at existing files and symbols | Under 1 s | Inside both checks; alone after renames |
| Format fix | `./gradlew spotlessApply` | Rewrites Kotlin and Gradle files to ktlint style | 5–20 s | When `check:fast` fails on formatting |
| Emulator smoke | `./gradlew installDebug` then the steps in [Emulator smoke](#emulator-smoke) | Real interception, overlay and permission flows on a device | Minutes; manual | Before hand-off when interception, onboarding or permissions change |

The pre-commit hook exports the staged index to a temporary directory whenever there are unstaged edits or untracked files, so they cannot mask staged content; that run builds from scratch and takes 1–3 minutes (`.githooks/pre-commit`).

## Emulator smoke

The accessibility service and overlay cannot be exercised by JVM tests. On an emulator or device:

1. `./gradlew installDebug`, open Impulse Mirror and finish onboarding (grant each permission from its step).
2. Track an app (for example Settings or Chrome), open it from the launcher: the reflection screen must appear before it.
3. Continue to the app, leave and reopen within 20 s: no second prompt. Reopen after the window: prompt again.
4. Pause all reflections, reopen the app: no prompt, and the mirror counts the reach as slid by.

`adb shell settings get secure enabled_accessibility_services` shows whether the service is enabled.

## Coverage this repo does not have yet

- **Instrumented (on-device) tests**: none in CI. Interception depends on a user-granted accessibility service that GitHub's hosted emulators cannot grant through the UI; the emulator smoke above covers it manually.
- **Screenshot tests**: none; design parity with iOS is reviewed by eye on the emulator.
- **Database/migrations**: the first schema ships with Room schema export; migration tests start with the first schema change.
