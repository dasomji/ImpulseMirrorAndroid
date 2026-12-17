# 0008 · Smart mirror style

Daniel found Standard too intrusive: asked at every open, he skipped the screen without reading it. He asked for a fourth style that asks properly once a day, stays out of the way while he keeps using the phone, and asks lightly again when he comes back to it later.

**Decision:** a Smart style, Android's own (the iOS app has Standard, Minimal and Silent). For each Smart mirror, an open that gets past cooldown and pause:
- shows the reflection screen if this mirror hasn't shown it yet today (local midnight);
- otherwise posts the Minimal notification if the phone's screen has gone off since this mirror last asked;
- otherwise only counts.

The screen turning off is the boundary because putting the phone away is when someone may come back in a different state. The main accessibility service listens for `ACTION_SCREEN_OFF` while it runs and stores the time; each Smart mirror stores when it last showed the screen, last asked and last only counted (`app/src/main/java/io/github/dasomji/impulsemirror/data/Settings.kt#rememberSmartOpen`). The rule itself is `app/src/main/java/io/github/dasomji/impulsemirror/domain/Interception.kt#SmartMemory`. Every open is still a reach; only how it asks changes.

The style pickers show Smart as a switch above the other three, which it disables while on; four segmented buttons didn't fit on narrow screens or with large text, and Smart is a way of mixing the others rather than a fourth kind of prompt.

With notifications off, Smart keeps the daily screen and the rest only counts; the style screens say so.

**Rejected:** unlocking as the boundary (a phone without a lock screen never locks); a fixed time gap (a long sitting would ask again in the middle of it, and a quick glance after a short break would not).

**Limits**
- A screen-off while the service isn't running (just after an update, or while it is turned off) isn't noticed, so the next open counts instead of asking.
- The day starts at midnight, so a late night carries into the next day's screen.
