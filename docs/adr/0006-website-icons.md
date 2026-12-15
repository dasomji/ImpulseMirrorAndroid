# 0006 · Going online to check a website and fetch its icon

Daniel asked that adding a website checks that it exists, warns about a likely typo without blocking sites that aren't online yet, and fetches the site's icon. Until now the app had no `INTERNET` permission, which by itself proved that nothing could leave the phone. Android has no narrower permission, and no other way to fetch an icon.

**Decision:** request `INTERNET` and use it in one place, `app/src/main/java/io/github/dasomji/impulsemirror/network/SiteLookup.kt`.
- It runs only when the user taps Add Mirror (or Try Again) for a website. Opening mirrors, reflecting and everything in the background stay offline.
- It receives a domain and nothing else, and asks that site directly over HTTPS: no icon service, no cookies, no app name or phone model. The site, whatever hosts its icon, and the network see a request, as they would for a visit.
- `scripts/check_network.py` fails the checks when any other source file uses a network API, or when this one uses another part of the app besides the link parser.
- Any answer counts as "exists", including an error page or a bad certificate; plain-HTTP sites are recognised by their open port, without sending anything. Otherwise the sheet warns and offers Try Again and Add Anyway (`app/src/main/java/io/github/dasomji/impulsemirror/ui/picker/AddWebsiteSheet.kt`).
- Icons are stored as small PNGs in the app's private files (`app/src/main/java/io/github/dasomji/impulsemirror/data/SiteIcons.kt`). Without one, the row keeps its letter.

**Rejected:** Google's or DuckDuckGo's icon services (they would learn which sites people mirror); icons only from installed apps (covers few sites, no typo check); bundled icons (upkeep, trademarks).

**Consequences**
- The promise is now "reflections never leave the phone" by code that can be checked, no longer by a missing permission. A library that went online by itself would not be caught by the source check, so new dependencies need a look.
- Websites added before this have no icon until they are added again, which keeps their history.
- Sites that offer only SVG icons, or hide everything behind a cookie page, keep their letter.
