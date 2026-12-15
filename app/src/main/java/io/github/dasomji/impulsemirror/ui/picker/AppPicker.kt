package io.github.dasomji.impulsemirror.ui.picker

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.dasomji.impulsemirror.container
import io.github.dasomji.impulsemirror.domain.Website
import io.github.dasomji.impulsemirror.ui.components.AddRow
import io.github.dasomji.impulsemirror.ui.components.AppRow
import io.github.dasomji.impulsemirror.ui.components.RowAccessory
import io.github.dasomji.impulsemirror.ui.components.SectionLabel
import io.github.dasomji.impulsemirror.ui.theme.Dimens
import io.github.dasomji.impulsemirror.ui.theme.Im
import io.github.dasomji.impulsemirror.ui.theme.ImType
import io.github.dasomji.impulsemirror.ui.theme.Space

/** "Add a Mirror": a full screen with a back arrow and Done. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PickerScreen(vm: PickerViewModel, onDone: () -> Unit) {
    // The text the sheet starts with; null while it is closed.
    var addingWebsite by rememberSaveable { mutableStateOf<String?>(null) }
    Scaffold(
        containerColor = Im.colors.surface,
        topBar = {
            TopAppBar(
                title = { Text("Add a Mirror", style = ImType.headline) },
                navigationIcon = {
                    IconButton(onClick = onDone) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") }
                },
                actions = { TextButton(onClick = onDone) { Text("Done", style = ImType.action, color = Im.colors.textPrimary) } },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Im.colors.surface,
                    titleContentColor = Im.colors.textPrimary,
                    navigationIconContentColor = Im.colors.textPrimary
                )
            )
        }
    ) { padding -> AppPicker(vm, Modifier.padding(padding), onAddWebsite = { addingWebsite = it }) }
    addingWebsite?.let {
        AddWebsiteSheet(initial = it, check = vm::checkWebsite, onAdd = vm::addWebsite, onDismiss = { addingWebsite = null })
    }
}

/** Search + sectioned toggle list. Reused by onboarding's "Pick your apps" step, which leaves out [onAddWebsite]. */
@Composable
fun AppPicker(
    vm: PickerViewModel,
    modifier: Modifier = Modifier,
    onAddWebsite: ((initial: String) -> Unit)? = null,
    header: (LazyListScope.() -> Unit)? = null
) {
    val state by vm.state.collectAsStateWithLifecycle()
    val container = LocalContext.current.container
    LazyColumn(modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = Space.xl)) {
        header?.invoke(this)
        item(key = "search") { SearchField(state.query, vm::setQuery) }
        // An address typed into the search field is most likely a website to add.
        val searchedSite = if (onAddWebsite == null) null else Website.host(state.query)
        if (onAddWebsite != null) {
            item(key = "website") {
                AddRow(
                    searchedSite?.let { "Add $it" } ?: "Add a website",
                    icon = Icons.Outlined.Language,
                    modifier = Modifier.padding(horizontal = Space.s).padding(top = Space.s),
                    onClick = { onAddWebsite(searchedSite.orEmpty()) }
                )
            }
        }
        if (state.loading) {
            item(key = "loading") {
                Box(Modifier.fillMaxWidth().padding(Space.xl), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = Im.colors.textSecondary)
                }
            }
        } else if (state.sections.isEmpty() && searchedSite == null) {
            item(key = "none") {
                Text(
                    "No apps match “${state.query.trim()}”." +
                        if (onAddWebsite != null) " ${PickerViewModel.WEB_APPS_NOTE}" else "",
                    style = ImType.body,
                    color = Im.colors.textSecondary,
                    modifier = Modifier.padding(horizontal = Dimens.gutter, vertical = Space.l)
                )
            }
        }
        state.sections.forEach { section ->
            // Onboarding comes before anything could have been noticed, so it has no use for the explanation.
            val note = section.note.takeIf { onAddWebsite != null }
            if (section.rows.isEmpty() && note == null) return@forEach
            item(key = "h:${section.title}") {
                SectionLabel(
                    section.title,
                    strong = true,
                    modifier = Modifier.padding(horizontal = Dimens.gutter).padding(top = Space.l, bottom = Space.s)
                )
            }
            if (note != null) {
                item(key = "n:${section.title}") {
                    Text(
                        note,
                        style = ImType.caption,
                        color = Im.colors.textSecondary,
                        modifier = Modifier.padding(horizontal = Dimens.gutter).padding(bottom = Space.s)
                    )
                }
            }
            items(section.rows, key = { "${section.title}:${it.packageName}" }) { row ->
                AppRow(
                    name = row.label,
                    icon = container.iconFor(row.packageName),
                    subtitle = row.kind,
                    accessory = RowAccessory.None,
                    modifier = Modifier
                        .padding(horizontal = Space.s)
                        .toggleable(value = row.tracked, role = Role.Switch) { vm.toggle(row, it) },
                    trailing = {
                        Switch(
                            checked = row.tracked,
                            onCheckedChange = null,
                            colors = SwitchDefaults.colors(
                                checkedTrackColor = Im.colors.textPrimary,
                                checkedThumbColor = Im.colors.onInk,
                                uncheckedBorderColor = Im.colors.outline,
                                uncheckedTrackColor = Im.colors.surface,
                                uncheckedThumbColor = Im.colors.textTertiary
                            )
                        )
                    }
                )
            }
        }
    }
}

@Composable
private fun SearchField(query: String, onChange: (String) -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = Dimens.gutter).padding(top = Space.s),
        horizontalArrangement = Arrangement.spacedBy(Space.s)
    ) {
        OutlinedTextField(
            value = query,
            onValueChange = onChange,
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            placeholder = { Text("Search apps", style = ImType.body) },
            leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = {
                        onChange("")
                    }) { Icon(Icons.Outlined.Close, contentDescription = "Clear search") }
                }
            },
            shape = CircleShape,
            textStyle = ImType.body,
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = Im.colors.textSecondary,
                unfocusedBorderColor = Im.colors.outline,
                cursorColor = Im.colors.cursor,
                focusedLeadingIconColor = Im.colors.textSecondary,
                unfocusedLeadingIconColor = Im.colors.textSecondary
            )
        )
    }
}
