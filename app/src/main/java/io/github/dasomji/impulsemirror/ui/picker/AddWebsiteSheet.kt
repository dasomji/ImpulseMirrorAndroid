package io.github.dasomji.impulsemirror.ui.picker

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import io.github.dasomji.impulsemirror.domain.Website
import io.github.dasomji.impulsemirror.setup.AccessState
import io.github.dasomji.impulsemirror.ui.components.PrimaryAction
import io.github.dasomji.impulsemirror.ui.components.SecondaryAction
import io.github.dasomji.impulsemirror.ui.setup.Need
import io.github.dasomji.impulsemirror.ui.setup.WebsitesCard
import io.github.dasomji.impulsemirror.ui.setup.rememberSetupHealth
import io.github.dasomji.impulsemirror.ui.theme.Dimens
import io.github.dasomji.impulsemirror.ui.theme.Im
import io.github.dasomji.impulsemirror.ui.theme.ImType
import io.github.dasomji.impulsemirror.ui.theme.Space
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

private enum class Check { Idle, Running, NoAnswer }

/**
 * Add a website by link or domain (iOS `AddWebTargetView`), then switch on website access if it's still off.
 * [check] looks for the site first; when nothing answers, the user fixes the address or adds it anyway.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddWebsiteSheet(
    initial: String,
    check: suspend (domain: String) -> Boolean,
    onAdd: (domain: String) -> Unit,
    onDismiss: () -> Unit
) {
    var input by rememberSaveable { mutableStateOf(initial) }
    var added by rememberSaveable { mutableStateOf<String?>(null) }
    val domain = Website.host(input)
    val health = rememberSetupHealth()
    val focus = remember { FocusRequester() }
    val scope = rememberCoroutineScope()
    var status by remember { mutableStateOf(Check.Idle) }
    var running by remember { mutableStateOf<Job?>(null) }

    fun add(site: String) {
        onAdd(site)
        if (health.websites == AccessState.Working) onDismiss() else added = site
    }

    fun checkThenAdd() {
        val site = domain ?: return
        if (status == Check.Running) return
        status = Check.Running
        running = scope.launch {
            if (check(site)) add(site) else status = Check.NoAnswer
        }
    }

    fun edit(text: String) {
        running?.cancel()
        status = Check.Idle
        input = text
    }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Im.colors.surface,
        contentColor = Im.colors.textPrimary
    ) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).imePadding()
                .padding(horizontal = Dimens.gutter).padding(bottom = Space.xl),
            verticalArrangement = Arrangement.spacedBy(Space.m)
        ) {
            val site = added
            if (site != null) {
                val ready = health.websites == AccessState.Working
                Text(if (ready) "The $site mirror is up" else "One more switch for websites", style = ImType.headline)
                WebsitesCard(health, Need.Required)
                if (ready) PrimaryAction("Done", onClick = onDismiss) else SecondaryAction("Set up later", onClick = onDismiss)
                return@Column
            }
            LaunchedEffect(Unit) { focus.requestFocus() }
            Text("Add a website", style = ImType.headline)
            OutlinedTextField(
                value = input,
                onValueChange = ::edit,
                modifier = Modifier.fillMaxWidth().focusRequester(focus),
                singleLine = true,
                placeholder = { Text("reddit.com or a full link", style = ImType.body) },
                shape = CircleShape,
                textStyle = ImType.body,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.None,
                    autoCorrectEnabled = false,
                    keyboardType = KeyboardType.Uri,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(onDone = { checkThenAdd() }),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Im.colors.textSecondary,
                    unfocusedBorderColor = Im.colors.outline,
                    cursorColor = Im.colors.cursor
                )
            )
            Text(
                when {
                    domain == null -> "Paste a link or type a domain."

                    status == Check.NoAnswer ->
                        "Can't reach $domain. Check the spelling and your connection. " +
                            "If the site isn't online yet, add it anyway."

                    else -> "Covers every page on $domain, and addresses that end in .$domain."
                },
                style = ImType.caption,
                color = if (status == Check.NoAnswer) Im.colors.destructive else Im.colors.textSecondary,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
            )
            PrimaryAction(
                when (status) {
                    Check.Idle -> "Add Mirror"
                    Check.Running -> "Checking…"
                    Check.NoAnswer -> "Try Again"
                },
                enabled = domain != null && status != Check.Running,
                onClick = ::checkThenAdd
            )
            if (domain != null && status == Check.NoAnswer) SecondaryAction("Add Anyway", onClick = { add(domain) })
        }
    }
}
