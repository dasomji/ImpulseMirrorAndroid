package io.github.dasomji.impulsemirror.ui.home

import android.graphics.drawable.Drawable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Sort
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.dasomji.impulsemirror.domain.DayPhrase
import io.github.dasomji.impulsemirror.domain.MirrorSort
import io.github.dasomji.impulsemirror.domain.PausePhrase
import io.github.dasomji.impulsemirror.ui.components.AddMirrorRow
import io.github.dasomji.impulsemirror.ui.components.AppRow
import io.github.dasomji.impulsemirror.ui.components.CardDivider
import io.github.dasomji.impulsemirror.ui.components.DotPlot
import io.github.dasomji.impulsemirror.ui.components.ImCard
import io.github.dasomji.impulsemirror.ui.components.PauseSheet
import io.github.dasomji.impulsemirror.ui.components.PausedBanner
import io.github.dasomji.impulsemirror.ui.components.PrimaryAction
import io.github.dasomji.impulsemirror.ui.components.SectionLabel
import io.github.dasomji.impulsemirror.ui.components.StatHeadline
import io.github.dasomji.impulsemirror.ui.components.Zzz
import io.github.dasomji.impulsemirror.ui.theme.Dimens
import io.github.dasomji.impulsemirror.ui.theme.Im
import io.github.dasomji.impulsemirror.ui.theme.ImType
import io.github.dasomji.impulsemirror.ui.theme.Space
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.launch

/** Home: greeting, a pager over the last 14 days, and the mirrors card (iOS `TargetsListView` + `DayStrip`). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    vm: HomeViewModel,
    onOpenMirror: (Long) -> Unit,
    onAddMirror: () -> Unit,
    onSettings: () -> Unit,
    iconFor: (String) -> Drawable? = { null },
    banner: @Composable () -> Unit = {}
) {
    val state by vm.state.collectAsStateWithLifecycle()
    var pausingAll by remember { mutableStateOf(false) }
    var pausingApp by remember { mutableStateOf<Pair<Long, String>?>(null) }
    val zone = ZoneId.systemDefault()
    val describe = { until: java.time.Instant -> PausePhrase.describe(until, state.now, zone) }

    val pagerState = rememberPagerState(initialPage = (state.days.size - 1).coerceAtLeast(0)) { state.days.size }
    val scope = rememberCoroutineScope()
    // Follow midnight and new days: when the window grows, stay on (or move to) today.
    LaunchedEffect(state.days.size) { if (state.days.isNotEmpty()) pagerState.scrollToPage(state.days.lastIndex) }
    val selected = state.days.getOrNull(pagerState.currentPage)
    val showingToday = selected?.isToday ?: true

    Scaffold(
        containerColor = Im.colors.surface,
        topBar = {
            TopAppBar(
                title = {},
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Im.colors.surface,
                    actionIconContentColor = Im.colors.textPrimary
                ),
                actions = {
                    if (!showingToday && state.rows.isNotEmpty()) {
                        TextButton(onClick = { scope.launch { pagerState.animateScrollToPage(state.days.lastIndex) } }) {
                            Text("Today", style = ImType.action, color = Im.colors.textPrimary)
                        }
                    }
                    IconButton(onClick = {
                        pausingAll = true
                    }) { Icon(Icons.Outlined.Zzz, contentDescription = "Pause all reflections") }
                    IconButton(onClick = onSettings) { Icon(Icons.Outlined.Settings, contentDescription = "Settings") }
                }
            )
        }
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Dimens.gutter)
                .padding(bottom = Space.l)
        ) {
            banner()
            state.globalPauseUntil?.let { until ->
                PausedBanner("${describe(until)}", modifier = Modifier.padding(top = Space.s)) { vm.resumeAll() }
            }
            if (!state.loaded) return@Column
            if (state.rows.isEmpty()) {
                EmptyState(onAddMirror)
                return@Column
            }
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxWidth(),
                pageSpacing = Dimens.gutter,
                key = { state.days[it].day.toEpochDay() }
            ) { page ->
                val day = state.days[page]
                Column(Modifier.fillMaxWidth()) {
                    Box(Modifier.height(20.dp).padding(top = Space.xs)) {
                        if (day.isToday) {
                            Text(
                                DateTimeFormatter.ofPattern("EEEE, MMMM d", LocalLocale.current.platformLocale).format(day.day),
                                style = ImType.label,
                                color = Im.colors.textSecondary
                            )
                        }
                    }
                    Text(day.title, style = ImType.display, color = Im.colors.textPrimary, modifier = Modifier.padding(top = Space.xs))
                    StatHeadline(day.headline, modifier = Modifier.padding(top = Space.l).height(64.dp))
                    DotPlot(day.hourly, modifier = Modifier.padding(top = Space.m), `when` = day.whenPhrase)
                }
            }
            Row(Modifier.padding(top = Space.xl), verticalAlignment = Alignment.CenterVertically) {
                SectionLabel("Your mirrors", modifier = Modifier.weight(1f))
                SortMenu(state.sort, vm::sortBy)
            }
            ImCard(Modifier.padding(top = 4.dp)) {
                state.rows.sortedFor(state.sort, selected?.day).forEach { row ->
                    MirrorRow(
                        row = row,
                        icon = remember(row.target.packageName) { iconFor(row.target.packageName) },
                        day = selected?.day,
                        showingToday = showingToday,
                        describe = describe,
                        onOpen = { onOpenMirror(row.target.id) },
                        onPause = { pausingApp = row.target.id to row.target.displayName },
                        onResume = { vm.resumeApp(row.target.id) }
                    )
                    CardDivider(inset = Dimens.rowDividerInset)
                }
                AddMirrorRow(onAddMirror)
            }
        }
    }

    if (pausingAll) {
        PauseSheet(app = null, onDismiss = { pausingAll = false }) {
            vm.pauseAll(it)
            pausingAll = false
        }
    }
    pausingApp?.let { (id, name) ->
        PauseSheet(app = name, onDismiss = { pausingApp = null }) {
            vm.pauseApp(id, it)
            pausingApp = null
        }
    }
}

/** The order of the mirrors card: a small button naming the current order, with a menu of both. */
@Composable
private fun SortMenu(sort: MirrorSort, onSort: (MirrorSort) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        TextButton(
            onClick = { open = true },
            modifier = Modifier.semantics { contentDescription = "Sort mirrors: ${sort.label}" }
        ) {
            Icon(
                Icons.AutoMirrored.Outlined.Sort,
                contentDescription = null,
                tint = Im.colors.textSecondary,
                modifier = Modifier.size(18.dp)
            )
            Text(sort.label, style = ImType.label, color = Im.colors.textSecondary, modifier = Modifier.padding(start = Space.xs))
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            MirrorSort.entries.forEach { option ->
                DropdownMenuItem(
                    text = { Text(option.label) },
                    trailingIcon = { if (option == sort) Icon(Icons.Outlined.Check, contentDescription = "Selected") },
                    onClick = {
                        open = false
                        onSort(option)
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MirrorRow(
    row: MirrorRowState,
    icon: Drawable?,
    day: java.time.LocalDate?,
    showingToday: Boolean,
    describe: (java.time.Instant) -> String,
    onOpen: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit
) {
    var menu by remember { mutableStateOf(false) }
    val haptics = LocalHapticFeedback.current
    val count = day?.let { row.countsByDay[it] } ?: 0
    val detail = if (row.pausedUntil != null && showingToday) PausePhrase.PAUSED_ROW_DETAIL else DayPhrase.rowDetail(count, showingToday)
    val name = row.target.displayName
    Box {
        AppRow(
            name = name,
            icon = icon,
            detail = detail,
            modifier = Modifier
                .combinedClickable(
                    onClick = onOpen,
                    onLongClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        menu = true
                    },
                    onLongClickLabel = "Pause or resume"
                )
                .semantics {
                    customActions = listOf(
                        if (row.pausedUntil != null) {
                            CustomAccessibilityAction("Resume reflections") {
                                onResume()
                                true
                            }
                        } else {
                            CustomAccessibilityAction("Pause $name") {
                                onPause()
                                true
                            }
                        }
                    )
                }
        )
        DropdownMenu(expanded = menu, onDismissRequest = {
            menu = false
        }, offset = androidx.compose.ui.unit.DpOffset(Dimens.rowDividerInset, 0.dp)) {
            if (row.pausedUntil != null) {
                Text(
                    "Paused ${describe(row.pausedUntil)}",
                    style = ImType.caption,
                    color = Im.colors.textSecondary,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
                DropdownMenuItem(text = { Text("Resume reflections") }, onClick = {
                    menu = false
                    onResume()
                })
            } else {
                DropdownMenuItem(text = { Text("Pause $name…") }, onClick = {
                    menu = false
                    onPause()
                })
            }
        }
    }
}

@Composable
private fun EmptyState(onAdd: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().padding(top = 120.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Space.m)
    ) {
        Text("No apps yet", style = ImType.headline, color = Im.colors.textPrimary)
        Text("Add the apps and websites you want to reflect on before opening.", style = ImType.body, color = Im.colors.textSecondary)
        PrimaryAction("Add a mirror", modifier = Modifier.padding(top = Space.m), onClick = onAdd)
    }
}
