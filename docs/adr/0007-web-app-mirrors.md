# 0007 · Mirrors for installed web apps

Daniel asked for mirrors of specific web apps (PWAs). Brave and Firefox add them to the home screen as shortcuts: no package, and Android shows an app's pinned shortcuts only to that app and the home screen. They run in the browser's process, so a window says which browser it is, not which web app.

**Decision:** a web app is known by its browser and its name, as a row in the targets table keyed `webapp:<browser>/<name>` (`app/src/main/java/io/github/dasomji/impulsemirror/domain/WebApp.kt`). It can't be listed up front, so the app remembers the name and browser of each web app that opens, on the phone only, and offers it under Add a Mirror from then on (`app/src/main/java/io/github/dasomji/impulsemirror/data/Settings.kt#seenWebApps`).
- **Chromium browsers** put the name in the window's title. The main service reads the title of web-app windows only; it needs no new access.
- **Firefox** titles every window "Firefox", but starts web apps from the home screen through an activity of their own. The label of the icon tapped just before names the web app (`app/src/main/java/io/github/dasomji/impulsemirror/domain/WebApp.kt#WebAppNames`). Taps come from the optional website service, which adds the home screen to its packages only when Firefox or a fork is installed. A label is held in memory for seconds and kept only if a web app follows.
- A web app's own mirror wins over its browser's: only the web app asks and counts. Other web apps still follow the browser's Skip web apps switch (`app/src/main/java/io/github/dasomji/impulsemirror/domain/WebApp.kt#BrowserMirrors`).

**Rejected:** listing shortcuts (`LauncherApps` answers only the default home app); Firefox's page title (it changes with the page, and reading it means reading into the page); taps through the main service (it can't be limited to the home screen, so every tap in every app would reach it).

**Limits**
- A Firefox web app resumed from the recent apps list doesn't ask: there is no tap to name it, and it looks the same as a link opened inside another app.
- A web app renamed by its site counts as a new one. A removed web app stays in the list.
- Web apps show a letter, as their icon isn't available to other apps.
- Checked on an emulator: Brave 1.101 and Firefox 162 with the Pixel launcher. Other launchers, and web apps Chrome installs as real packages, are unchecked.
- Brave's "Create shortcut" opens a normal tab; that is a website mirror's job.
