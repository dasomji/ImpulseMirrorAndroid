# 0010 · Mirrors sorted by opens, or by name

On iOS, Home lists the mirrors in the order they were added. With several mirrors, Daniel wanted the ones he reaches for most at the top, and the choice to list them alphabetically instead.

**Decision:** Home's mirrors card has a sort menu next to "Your mirrors", saved on the phone (`app/src/main/java/io/github/dasomji/impulsemirror/domain/MirrorSort.kt#MirrorSort`):
- **Most opened** (default): by opens on the day on screen, the same number each row shows, so the list reads top-down by it. Ties go to opens over the days Home shows, then to the name.
- **Name**: alphabetical in the phone's language, ignoring case and accents.

Swiping to another day can reorder the list, since the counts change with it. Other lists of mirrors (Settings → Mirror styles, the picker) keep the order they were added in.
