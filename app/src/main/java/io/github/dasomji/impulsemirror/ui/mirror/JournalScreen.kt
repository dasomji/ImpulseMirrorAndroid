package io.github.dasomji.impulsemirror.ui.mirror

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.dasomji.impulsemirror.data.ReachEntity
import io.github.dasomji.impulsemirror.domain.DayPhrase
import io.github.dasomji.impulsemirror.domain.InputMethod
import io.github.dasomji.impulsemirror.domain.ReflectionCopy
import io.github.dasomji.impulsemirror.ui.components.OutlineAction
import io.github.dasomji.impulsemirror.ui.theme.Dimens
import io.github.dasomji.impulsemirror.ui.theme.Im
import io.github.dasomji.impulsemirror.ui.theme.ImType
import io.github.dasomji.impulsemirror.ui.theme.Space
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import kotlinx.coroutines.launch

/** All entries for one app. Swipe an entry away to clear its words; the reach stays counted. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun JournalScreen(vm: JournalViewModel, onBack: () -> Unit, onWrite: () -> Unit) {
    val state by vm.state.collectAsStateWithLifecycle()
    val app = state.target?.displayName ?: ""
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    fun clear(entry: ReachEntity) {
        vm.clear(entry)
        scope.launch {
            snackbar.currentSnackbarData?.dismiss()
            val r = snackbar.showSnackbar("Entry cleared", actionLabel = "Undo", duration = SnackbarDuration.Short)
            if (r == SnackbarResult.ActionPerformed) vm.restore(entry)
        }
    }

    Scaffold(
        containerColor = Im.colors.surface,
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            TopAppBar(
                title = { Text("Why you reach for $app", style = ImType.headline, maxLines = 1) },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") }
                },
                actions = { IconButton(onClick = onWrite) { Icon(Icons.Outlined.EditNote, contentDescription = "Write a Reflection") } },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Im.colors.surface,
                    titleContentColor = Im.colors.textPrimary,
                    navigationIconContentColor = Im.colors.textPrimary,
                    actionIconContentColor = Im.colors.textPrimary
                )
            )
        }
    ) { padding ->
        if (state.loaded && state.entries.isEmpty()) {
            Column(
                Modifier.fillMaxSize().padding(padding).padding(Dimens.gutter),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("No entries yet", style = ImType.headline, color = Im.colors.textPrimary)
                Text(
                    "Your answers to \u201C${ReflectionCopy.prompt(app)}\u201D land here.",
                    style = ImType.body,
                    color = Im.colors.textSecondary,
                    modifier = Modifier.padding(top = Space.s)
                )
                OutlineAction(
                    "Write a Reflection",
                    icon = Icons.Outlined.EditNote,
                    modifier = Modifier.padding(top = Space.l),
                    onClick = onWrite
                )
            }
            return@Scaffold
        }
        LazyColumn(
            Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(horizontal = Dimens.gutter, vertical = Space.s),
            verticalArrangement = Arrangement.spacedBy(Space.s)
        ) {
            items(state.entries, key = {
                it.id
            }) { entry -> JournalEntry(entry, onClear = { clear(entry) }, modifier = Modifier.animateItem()) }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun JournalEntry(entry: ReachEntity, onClear: () -> Unit, modifier: Modifier = Modifier) {
    val dismiss = rememberSwipeToDismissBoxState()
    val shape = RoundedCornerShape(Dimens.cardRadius)
    SwipeToDismissBox(
        state = dismiss,
        modifier = modifier,
        enableDismissFromStartToEnd = false,
        onDismiss = { onClear() },
        backgroundContent = {
            val a by animateFloatAsState(if (dismiss.targetValue == SwipeToDismissBoxValue.EndToStart) 1f else 0.4f, label = "clear")
            Box(
                Modifier.fillMaxSize().background(Im.colors.destructive, shape).padding(horizontal = Space.l).alpha(a),
                contentAlignment = Alignment.CenterEnd
            ) {
                Icon(Icons.Outlined.Delete, contentDescription = null, tint = Im.colors.surface)
            }
        }
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .background(Im.colors.surfaceRaised, shape)
                .padding(Space.m)
                .semantics {
                    customActions = listOf(
                        CustomAccessibilityAction("Clear entry") {
                            onClear()
                            true
                        }
                    )
                },
            verticalArrangement = Arrangement.spacedBy(Space.xs)
        ) {
            Text("“${entry.reflection}”", style = ImType.body, color = Im.colors.textPrimary)
            Text(meta(entry), style = ImType.caption, color = Im.colors.textSecondary)
        }
    }
}

private val timeFormat = DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT)

private fun meta(entry: ReachEntity): String {
    val zone = ZoneId.systemDefault()
    val at = Instant.ofEpochMilli(entry.atMillis).atZone(zone)
    val day = DayPhrase.display(at.toLocalDate(), LocalDate.now(zone)).trimEnd('.')
    val how = when (InputMethod.from(entry.inputMethod)) {
        InputMethod.Spoken -> " · spoken"
        InputMethod.Buttons -> " · guided"
        else -> ""
    }
    return "$day, ${at.format(timeFormat)}$how"
}
