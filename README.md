# Impulse Mirror for Android

A native Android port of [Impulse Mirror](https://github.com/crs48/impulse-mirror),
the iOS/macOS app by Christopher Smothers and Ananta Pandey that puts a moment of
reflection between you and the apps you open on autopilot. Answer in your own
words, speak, or skip. Your mirror shows when you reach for each app and what you
wrote, without timers or lockouts.

This is an independent, community port. It follows the original's design and
product rules as closely as Android allows; Android-specific choices are
recorded in [`docs/adr/`](docs/adr). For the iOS and macOS apps, the website and
the original design history, see the
[original project](https://github.com/crs48/impulse-mirror).

## What it does

- **A mirror before the apps you pick.** Open one of them and Impulse Mirror asks
  what brought you there. Type, speak, tap a guided answer, or skip straight in.
- **Websites too.** Mirror `reddit.com` like an app. It works in Chrome, Brave,
  Firefox, DuckDuckGo and other common browsers, and has its own optional switch.
- **And web apps.** A site you installed on your home screen can have its own mirror;
  open it once and it shows up in the list.
- **Your mirror.** Each app gets a page with how often you reached for it today,
  the last two weeks, the hours you reach for it most, and your own words.
- **Four styles per app.** Standard (the full screen), Smart (the full screen once a
  day, then a notification each time you pick the phone back up), Minimal (a notification
  you can answer in place) or Silent (it only counts).
- **Pause** everything or one app for an hour, until tomorrow, or until you resume.
- **Private by construction.** Your reflections never leave your phone: no accounts,
  no analytics. The app goes online only when you add a website, to check that it
  exists and get its icon ([`docs/adr/0006-website-icons.md`](docs/adr/0006-website-icons.md)).
  Optional app lock, and an export in the same JSON format as the iPhone app.

## Install

Impulse Mirror isn't on Google Play. Install the APK directly:

1. Get the APK (a release build, or the `app-debug` artifact of the latest
   [CI run](https://github.com/dasomji/ImpulseMirrorAndroid/actions)) onto your phone.
2. Open it and allow your browser or file manager to install unknown apps when
   Android asks.
3. Open Impulse Mirror and follow the setup. It takes about a minute:
   pick your apps, choose a style, then turn on **Accessibility access**. The app
   opens the right settings page and brings you back when it's on.

**"App blocked to protect your device" (Google Play Protect).** On some phones
Play Protect refuses to install any app that asks for Accessibility when the APK
comes from a messenger, browser or file manager, and offers only **OK**. Either:

- install from a computer instead: `adb install ImpulseMirror.apk` (USB or
  wireless debugging) isn't subject to this check; or
- open the **Play Store → profile picture → Play Protect → ⚙**, turn
  **Scan apps with Play Protect** off, install, and turn it back on right away.

Impulse Mirror's source is all here; the
block is about the Accessibility permission, not about this app.

**"Restricted setting" on Android 13 and newer.** Android blocks accessibility
for apps installed from a file until you allow it. If the switch is greyed out:
open **App info** for Impulse Mirror (the setup screen has a button), tap **⋮**
in the top right, choose **Allow restricted settings**, confirm, and turn the
switch on again.

**Keep it running.** Some phones stop background services to save battery. Set
Impulse Mirror's battery usage to **Unrestricted** (the setup screen offers it),
and on Xiaomi, Huawei, Oppo, Vivo, OnePlus or Samsung check
[dontkillmyapp.com](https://dontkillmyapp.com/) for your model.

You can check every permission later in **Settings → Setup & permissions**.

### Why Accessibility?

It's the only way Android lets one app notice another app opening. Impulse
Mirror subscribes to window changes only, can't read screen content
(`canRetrieveWindowContent="false"`), and never sends what it sees anywhere. Website mirrors use a second service that stays off
until you want it: Android only wakes it in web browsers, and it reads only the
address bar ([`docs/adr/0005-website-mirrors.md`](docs/adr/0005-website-mirrors.md)). With Firefox installed it
also notices which home screen icon you tap, to recognise Firefox's web apps
([`docs/adr/0007-web-app-mirrors.md`](docs/adr/0007-web-app-mirrors.md)). Details in
[`docs/adr/0001-interception-mechanism.md`](docs/adr/0001-interception-mechanism.md).

## Build from source

Requirements: JDK 17 or newer and the Android SDK (platform 37.2, build tools 37).

```sh
./gradlew assembleDebug        # app/build/outputs/apk/debug/app-debug.apk
scripts/check.sh full          # format, unit tests, lint, debug + release builds
```

Contributor notes live in [`AGENTS.md`](AGENTS.md) and [`docs/agents/`](docs/agents).

## Differences from the iPhone app

The Mac app, Siri and Shortcuts, the weekly review and research
sharing are not part of this port. The full list and the reasons are in
[`docs/adr/0004-port-scope.md`](docs/adr/0004-port-scope.md).

## License

[MIT](LICENSE), the same license as the original project.
