package io.github.dasomji.impulsemirror.ui.components

import android.text.format.DateUtils

/** "Just now", "5 min. ago", "Yesterday", like iOS's relative named presentation. */
fun relativeTime(atMillis: Long, nowMillis: Long = System.currentTimeMillis()): String = if (nowMillis - atMillis <
    DateUtils.MINUTE_IN_MILLIS
) {
    "Just now"
} else {
    DateUtils.getRelativeTimeSpanString(atMillis, nowMillis, DateUtils.MINUTE_IN_MILLIS, DateUtils.FORMAT_ABBREV_RELATIVE).toString()
}
