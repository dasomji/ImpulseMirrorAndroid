# 0002 · iOS look on Material 3

Daniel asked for a port that stays close to the iOS design but is native where Android's design system differs.

**Decision:** the iOS paper-and-ink tokens, light and dark, are the colour source (`app/src/main/java/io/github/dasomji/impulsemirror/ui/theme/Tokens.kt#LightImColors`, `app/src/main/java/io/github/dasomji/impulsemirror/ui/theme/Tokens.kt#DarkImColors`) and are mapped onto a Material 3 `ColorScheme` so system components (switches, dialogs, bottom sheets, menus, snackbars) render in the brand palette (`app/src/main/java/io/github/dasomji/impulsemirror/ui/theme/Theme.kt#ImpulseMirrorTheme`). Navigation, sheets, back, ripples, haptics and touch targets are Android-native.

**Choices**
- **No Material You dynamic colour.** The palette is the brand and has rules (the sand chip never darkens, no accent on canvas screens) that wallpaper colours would break. The themed monochrome launcher icon is the Material You concession.
- **System sans instead of a bundled rounded face.** iOS uses SF Rounded; Android has no system equivalent, and bundling one would make the app look less native. The iOS type scale is kept in sp (`app/src/main/java/io/github/dasomji/impulsemirror/ui/theme/Type.kt#ImType`).
- **48dp secondary actions** instead of iOS's 44pt, for Android's minimum touch target (`app/src/main/java/io/github/dasomji/impulsemirror/ui/theme/Tokens.kt#Dimens`).
- **Monogram avatars on Home and mirrors, real icons in the picker.** Colourful logos are the cue the product tries to defuse; the picker needs icons to be scannable.
- **Original launcher mark.** Upstream's icon artwork is outside its MIT grant, so the launcher icon is a phone outline drawn here (`app/src/main/res/drawable/ic_launcher_foreground.xml`).
