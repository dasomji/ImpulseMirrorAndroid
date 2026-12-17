# 0009 · The reflection hands straight back to the app

On iOS, saving a reflection shows how often you reached for the app today, with buttons to open it or see its mirror, and ✕ leaves for Impulse Mirror. Daniel found both got in the way: once he has written why he came, he wants the app he came for.

**Decision:** on Android, Save Reflection opens the app at once, and ✕ on an intercept saves any words given and opens the app too (`app/src/main/java/io/github/dasomji/impulsemirror/reflection/QuickReflectionScreen.kt`). The day's count stays in the mirror. Back still puts the phone down, to the home screen, so there is still a way out without opening the app.

The count screen remains only for when the app can't be opened any more (uninstalled meanwhile): it says so and offers the mirror. ✕ in that case goes to Impulse Mirror. A journal entry is unchanged: ✕ and Save return to the mirror it was started from.
