package io.github.dasomji.impulsemirror.ui.components

import android.text.format.DateUtils

/** "5 minutes ago", "yesterday", like iOS's relative named presentation. */
fun relativeTime(atMillis: Long, nowMillis: Long = System.currentTimeMillis()): String =
    DateUtils.getRelativeTimeSpanString(atMillis, nowMillis, DateUtils.MINUTE_IN_MILLIS, DateUtils.FORMAT_ABBREV_RELATIVE).toString()
