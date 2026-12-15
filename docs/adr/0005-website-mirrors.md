# 0005 · Website mirrors through a second, optional service

Daniel asked for website mirrors, and for installed web apps (PWAs) not to count as opening the browser. Android browsers share no extension API, and the only fast signal for "which site is open" is the browser's address bar, which needs `canRetrieveWindowContent`. docs/adr/0001-interception-mechanism.md promises that the main service can't read the screen, and that capability can't be requested at runtime.

**Decision:** a second accessibility service (`app/src/main/java/io/github/dasomji/impulsemirror/interception/WebsiteAccessibilityService.kt`) that is off until the user switches it on for a website mirror. The main service keeps `canRetrieveWindowContent="false"`.
- `packageNames` in `app/src/main/res/xml/website_service.xml` makes Android deliver events from known browsers only (and home screen taps when Firefox is installed, docs/adr/0007-web-app-mirrors.md); a unit test keeps it equal to `app/src/main/java/io/github/dasomji/impulsemirror/domain/AddressBar.kt#Browsers`.
- It looks up one element, the address bar, and reduces it to a host. It skips the bar while it has focus (typing) and does nothing while no website is mirrored. Only reaches for tracked domains are stored; other hosts are never written anywhere. Private tabs are not told apart.
- It is only a sensor. The main service still decides and shows everything, so pause, cooldown, styles and the shield work the same (`app/src/main/java/io/github/dasomji/impulsemirror/interception/MirrorAccessibilityService.kt#onPage`).

**Rejected:** window titles from the main service (pages choose their own titles, so they can't be matched to a domain); a local VPN or DNS filter (takes the VPN slot, sees every app's traffic, and can't tell a page from a background request); adding the capability to the main service (every user would grant screen access for an optional feature).

**Behaviour**
- A website is a row in the targets table keyed `site:<domain>` and covers subdomains, like iOS's domain scope (`app/src/main/java/io/github/dasomji/impulsemirror/domain/Website.kt`). Page-scoped rules are not ported. The export uses the domain as `appKey` and iOS's `website` trigger.
- An open is a transition to a tracked domain (`app/src/main/java/io/github/dasomji/impulsemirror/domain/SiteTracker.kt#onPage`). A browser brought up by a link shows its old tab for a few frames, so an address it may have been left on must stay for 300 ms; any other address counts at once.
- With the browser mirrored too, only one asks: a website that comes up within the cooldown of the browser's question is counted but not asked about.
- "Open" on a browser's or website's reflection closes it and reveals the page underneath. Launching the browser would swap a web app or an in-app page for the browser's last tab.

**Web apps:** they run in the browser's package, so the main service tells them apart by the activity class that comes with the window event (`app/src/main/java/io/github/dasomji/impulsemirror/domain/AddressBar.kt#BrowserWindow`); no extra access is needed. A browser's mirror skips them unless the user turns that off; a web app can have its own mirror (docs/adr/0007-web-app-mirrors.md). A splash window carries no activity class, so a browser's open waits for the next window, at most 400 ms.

**Limits**
- Address-bar ids are the browsers' internals and can change with an update; the mirror then stays silent. Checked on a device: Chrome 145, Brave 1.101, Firefox 162, DuckDuckGo 5.308. The other listed browsers follow their family's ids unchecked.
- Firefox shows web apps and pages opened from other apps in the same activity, so skipping one skips both.
- Store apps that wrap a website in a browser tab (Trusted Web Activities) still count as the browser.
