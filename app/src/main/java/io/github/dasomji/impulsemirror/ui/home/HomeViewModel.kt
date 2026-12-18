package io.github.dasomji.impulsemirror.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.dasomji.impulsemirror.AppContainer
import io.github.dasomji.impulsemirror.data.ReachEntity
import io.github.dasomji.impulsemirror.data.TargetEntity
import io.github.dasomji.impulsemirror.domain.DayPhrase
import io.github.dasomji.impulsemirror.domain.DayWindow
import io.github.dasomji.impulsemirror.domain.MirrorSort
import io.github.dasomji.impulsemirror.domain.MirrorStats
import io.github.dasomji.impulsemirror.domain.PausePreset
import io.github.dasomji.impulsemirror.ui.ticker
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn

data class DayPageState(
    val day: LocalDate,
    val isToday: Boolean,
    val title: String,
    val headline: String,
    val hourly: List<Int>,
    val whenPhrase: String
)

data class MirrorRowState(val target: TargetEntity, val countsByDay: Map<LocalDate, Int>, val pausedUntil: Instant?) {
    val total: Int get() = countsByDay.values.sum()
}

/** The rows in [sort] order, counting opens on [day] (the page on screen). */
fun List<MirrorRowState>.sortedFor(sort: MirrorSort, day: LocalDate?): List<MirrorRowState> =
    sort.sort(this, name = { it.target.displayName }, opens = { r -> day?.let { r.countsByDay[it] } ?: 0 }, overall = { it.total })

data class HomeState(
    val loaded: Boolean = false,
    val now: Instant = Instant.now(),
    val today: LocalDate = LocalDate.now(),
    val greeting: String = "",
    val days: List<DayPageState> = emptyList(),
    val rows: List<MirrorRowState> = emptyList(),
    val globalPauseUntil: Instant? = null,
    val sort: MirrorSort = MirrorSort.Default
)

/** Home (iOS `TargetsListView`): the day pages and the mirrors card. */
@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModel(private val container: AppContainer, private val zone: ZoneId = ZoneId.systemDefault()) : ViewModel() {
    private val settings = container.settings

    val state: StateFlow<HomeState> = combine(
        ticker(),
        container.db.targets().observeTracked(),
        container.db.reaches().observeEarliest(),
        settings.changes
    ) { now, targets, earliest, _ -> Quad(now, targets, earliest) }
        .flatMapLatest { q ->
            val today = q.now.atZone(zone).toLocalDate()
            val window = DayWindow.days(q.earliest?.let { Instant.ofEpochMilli(it).atZone(zone).toLocalDate() }, today)
            val from = window.first().atStartOfDay(zone).toInstant().toEpochMilli()
            val to = today.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
            container.db.reaches().observeBetween(from, to).let { flow ->
                combine(flow, ticker(60_000)) { reaches, _ -> build(q.now, today, window, q.targets, reaches) }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeState())

    private fun build(
        now: Instant,
        today: LocalDate,
        window: List<LocalDate>,
        targets: List<TargetEntity>,
        all: List<ReachEntity>
    ): HomeState {
        val tracked = targets.map { it.id }.toSet()
        val counted = MirrorStats.reaches(all).filter { it.targetId in tracked }
        val byDay = window.associateWith { MirrorStats.onDay(counted, it, zone) }
        val pages = window.map { day ->
            val reaches = byDay[day].orEmpty()
            DayPageState(
                day = day,
                isToday = day == today,
                title = if (day == today) DayPhrase.greeting(now.atZone(zone).hour) else DayPhrase.display(day, today),
                headline = DayPhrase.headline(reaches.size, day, today),
                hourly = MirrorStats.byHour(reaches, zone),
                whenPhrase = DayPhrase.`when`(day, today)
            )
        }
        val rows = targets.map { t ->
            MirrorRowState(
                target = t,
                countsByDay = window.associateWith { d -> byDay[d].orEmpty().count { it.targetId == t.id } },
                pausedUntil = settings.appPauseUntil(t.id)?.takeIf { it.isAfter(now) }
            )
        }
        return HomeState(
            loaded = true,
            now = now,
            today = today,
            greeting = DayPhrase.greeting(now.atZone(zone).hour),
            days = pages,
            rows = rows,
            globalPauseUntil = settings.globalPauseUntil?.takeIf { it.isAfter(now) },
            sort = settings.mirrorSort
        )
    }

    fun sortBy(sort: MirrorSort) {
        settings.mirrorSort = sort
    }

    fun pauseAll(preset: PausePreset) {
        settings.globalPauseUntil = preset.endDate(Instant.now(), zone)
    }

    fun resumeAll() {
        settings.globalPauseUntil = null
    }

    fun pauseApp(targetId: Long, preset: PausePreset) = settings.setAppPauseUntil(targetId, preset.endDate(Instant.now(), zone))

    fun resumeApp(targetId: Long) = settings.setAppPauseUntil(targetId, null)

    private data class Quad(val now: Instant, val targets: List<TargetEntity>, val earliest: Long?)
}
