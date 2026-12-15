package io.github.dasomji.impulsemirror.ui.mirror

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.dasomji.impulsemirror.AppContainer
import io.github.dasomji.impulsemirror.data.ReachEntity
import io.github.dasomji.impulsemirror.data.TargetEntity
import io.github.dasomji.impulsemirror.domain.MirrorStats
import io.github.dasomji.impulsemirror.domain.MirrorStyle
import io.github.dasomji.impulsemirror.domain.Observation
import io.github.dasomji.impulsemirror.domain.PausePreset
import io.github.dasomji.impulsemirror.ui.ticker
import java.time.Instant
import java.time.ZoneId
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class MirrorState(
    val target: TargetEntity? = null,
    val now: Instant = Instant.now(),
    val todayCount: Int = 0,
    val todayHourly: List<Int> = List(24) { 0 },
    val hasReaches: Boolean = false,
    val daily: List<Int> = emptyList(),
    val thisWeekFrom: Int = 7,
    val trendNote: String = "",
    val unobservedNote: String? = null,
    val hourly: List<Int> = List(24) { 0 },
    val peakNote: String? = null,
    val recentWords: List<ReachEntity> = emptyList(),
    val pausedUntil: Instant? = null,
    /** For a browser: whether its installed web apps are let through. Null for anything else. */
    val skipsWebApps: Boolean? = null
)

/** One app's mirror (iOS `MirrorView`). */
class MirrorViewModel(
    private val container: AppContainer,
    private val targetId: Long,
    private val zone: ZoneId = ZoneId.systemDefault()
) : ViewModel() {
    private val browsers = container.installedApps.browserPackages()

    val state: StateFlow<MirrorState> = combine(
        container.db.targets().observe(targetId),
        container.db.reaches().observeForTarget(targetId),
        container.db.targets().observePeriods(targetId),
        container.settings.changes,
        ticker()
    ) { target, all, periods, _, now ->
        build(
            target,
            all,
            periods.map {
                Observation.Window(Instant.ofEpochMilli(it.startMillis), it.endMillis?.let(Instant::ofEpochMilli))
            },
            now
        )
    }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), MirrorState())

    private fun build(target: TargetEntity?, all: List<ReachEntity>, windows: List<Observation.Window>, now: Instant): MirrorState {
        target ?: return MirrorState()
        val reaches = MirrorStats.reaches(all)
        val today = now.atZone(zone).toLocalDate()
        val todays = MirrorStats.onDay(reaches, today, zone)
        val series = MirrorStats.dailySeries(reaches, 14, now, zone)
        val firstTracked = Instant.ofEpochMilli(target.trackedSince).atZone(zone).toLocalDate()
        val blank = series.count { (day, _) -> !day.isBefore(firstTracked) && !Observation.observed(day, windows, zone) }
        val hourly = MirrorStats.byHour(reaches, zone)
        val w = MirrorStats.weekOverWeek(reaches, now, zone, Observation.watchingSince(windows))
        return MirrorState(
            target = target,
            now = now,
            todayCount = todays.size,
            todayHourly = MirrorStats.byHour(todays, zone),
            hasReaches = reaches.isNotEmpty(),
            daily = series.map { (day, n) -> if (Observation.observed(day, windows, zone)) n else 0 },
            thisWeekFrom = 7,
            trendNote = MirrorStats.trendNote(target.displayName, w),
            unobservedNote = Observation.unobservedNote(blank),
            hourly = hourly,
            peakNote = MirrorStats.peakWindowNote(target.displayName, hourly),
            recentWords = all.filter { !it.reflection.isNullOrBlank() }.sortedByDescending { it.atMillis }.take(3),
            pausedUntil = container.settings.appPauseUntil(targetId)?.takeIf { it.isAfter(now) },
            skipsWebApps = if (target.packageName in browsers) !container.settings.countsWebApps(targetId) else null
        )
    }

    fun setStyle(style: MirrorStyle) = viewModelScope.launch {
        val t = container.db.targets().get(targetId) ?: return@launch
        container.db.targets().update(t.copy(style = style.raw))
    }

    fun setSkipsWebApps(skips: Boolean) = container.settings.setCountsWebApps(targetId, !skips)

    fun pause(preset: PausePreset) = container.settings.setAppPauseUntil(targetId, preset.endDate(Instant.now(), zone))

    fun resume() = container.settings.setAppPauseUntil(targetId, null)

    fun remove(onDone: () -> Unit) = viewModelScope.launch {
        container.db.targets().untrack(targetId, System.currentTimeMillis())
        container.settings.forget(targetId)
        onDone()
    }
}
