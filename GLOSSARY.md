# Glossary

Terms shared with the upstream iOS app (https://github.com/crs48/impulse-mirror). Same words, same meaning.

- **Mirror** — the per-app view of when you reach for an app and what you wrote; also the whole app's home.
- **Tracked app (target)** — an installed app, a website or a web app the user chose to reflect on. Removing one keeps its row and history (tombstone), it only stops tracking.
- **Website** — a target that is a domain, subdomains included, seen in a browser's address bar by the optional website service.
- **Web app** — a site installed to the home screen (PWA). It runs inside a browser but is not an open of that browser; as a target it is known by its browser and name, once it has been opened.
- **Reach** — one distinct attempt to use a tracked app, bounded by the cooldown window. Re-opens inside the window are the same reach and record nothing new.
- **Cooldown window** — the 20-second window after a reach during which the same app does not prompt again.
- **Intercept** — the reflection screen shown when a tracked app comes to the foreground.
- **Reflection** — the user's own words for why they reached (typed, spoken, composed from guided buttons, or mixed). Empty means skipped.
- **Surface** — what started a reach (on Android: the accessibility interception of an app or a website, or a manual journal entry).
- **Pause** — silences the intercept globally or per app until a time; reaches are still counted (`intercepted = false`).
- **Mirror style** — how a mirror asks: Standard (screen), Minimal (notification) or Silent (count only). Android adds Smart: the screen at the first open of a day, the notification at the first open after the phone's screen was off, otherwise count only ([docs/adr/0008-smart-mirror-style.md](docs/adr/0008-smart-mirror-style.md)).
- **Journal** — reflections the user starts on purpose; never counted as reaches.
