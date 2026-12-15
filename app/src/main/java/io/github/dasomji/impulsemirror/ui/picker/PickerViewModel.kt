package io.github.dasomji.impulsemirror.ui.picker

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.dasomji.impulsemirror.AppContainer
import io.github.dasomji.impulsemirror.data.InstalledApp
import io.github.dasomji.impulsemirror.data.TargetEntity
import io.github.dasomji.impulsemirror.domain.AppSearch
import io.github.dasomji.impulsemirror.domain.SuggestedApps
import io.github.dasomji.impulsemirror.domain.Website
import io.github.dasomji.impulsemirror.interception.NeverIntercept
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** One row in the picker: an installed app, a tracked app that was since uninstalled, or a website. */
data class PickerRow(
    val packageName: String,
    val label: String,
    val targetId: Long?,
    val tracked: Boolean,
    val installed: Boolean,
    val website: Boolean = false
)

data class PickerSection(val title: String, val rows: List<PickerRow>)

data class PickerState(
    val loading: Boolean = true,
    val query: String = "",
    val sections: List<PickerSection> = emptyList(),
    val trackedCount: Int = 0
)

/** Backs "Add a Mirror" in Home, Settings and onboarding (iOS `TrackedAppsView`). */
class PickerViewModel(private val container: AppContainer, context: Context) : ViewModel() {
    private val installed = MutableStateFlow<List<InstalledApp>?>(null)
    private val query = MutableStateFlow("")
    private val never: Set<String> = NeverIntercept.packages(context.applicationContext)

    init {
        viewModelScope.launch { installed.value = container.installedApps.launchable() }
    }

    val state: StateFlow<PickerState> = combine(installed, container.db.targets().observeAll(), query) { apps, targets, q ->
        if (apps == null) PickerState(query = q) else build(apps, targets, q)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), PickerState())

    fun setQuery(q: String) {
        query.value = q
    }

    fun toggle(row: PickerRow, on: Boolean) = viewModelScope.launch {
        val now = System.currentTimeMillis()
        if (on) {
            container.db.targets().track(row.packageName, row.label, now)
        } else if (row.targetId != null) {
            container.db.targets().untrack(row.targetId, now)
            container.settings.forget(row.targetId)
        }
    }

    fun addWebsite(domain: String) = viewModelScope.launch {
        container.db.targets().track(Website.key(domain), domain, System.currentTimeMillis())
    }

    private fun build(apps: List<InstalledApp>, targets: List<TargetEntity>, q: String): PickerState {
        val byPkg = targets.associateBy { it.packageName }
        val installedPkgs = apps.map { it.packageName }.toSet()
        val rows = apps.filter { it.packageName !in never }.map { app ->
            val t = byPkg[app.packageName]
            PickerRow(app.packageName, app.label, t?.id, t?.isTracked == true, installed = true)
        } + targets.filter { it.isTracked && it.packageName !in installedPkgs }.map {
            PickerRow(it.packageName, it.displayName, it.id, tracked = true, installed = false, website = it.site != null)
        }
        val trackedCount = rows.count { it.tracked }
        if (q.isNotBlank()) {
            val hits = rows.filter { AppSearch.matches(it.label, q) }.sortedBy { it.label.lowercase() }
            return PickerState(
                loading = false,
                query = q,
                sections = listOf(PickerSection("Results", hits)).filter {
                    hits.isNotEmpty()
                },
                trackedCount = trackedCount
            )
        }
        val order = targets.associate { it.packageName to it.sortOrder }
        val mirrored = rows.filter { it.tracked }.sortedBy { order[it.packageName] ?: Int.MAX_VALUE }
        val suggested = rows.filter {
            !it.tracked && SuggestedApps.rank(it.packageName) != null
        }.sortedBy { SuggestedApps.rank(it.packageName) }
        val rest = rows.filter { !it.tracked && SuggestedApps.rank(it.packageName) == null }.sortedBy { it.label.lowercase() }
        return PickerState(
            loading = false,
            query = q,
            sections = listOf(
                PickerSection("Your mirrors", mirrored),
                PickerSection("Suggested", suggested),
                PickerSection("All apps", rest)
            ).filter {
                it.rows.isNotEmpty()
            },
            trackedCount = trackedCount
        )
    }
}
