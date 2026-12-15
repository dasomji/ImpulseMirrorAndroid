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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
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

/** Add a website by link or domain (iOS `AddWebTargetView`), then switch on website access if it's still off. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddWebsiteSheet(initial: String, onAdd: (domain: String) -> Unit, onDismiss: () -> Unit) {
    var input by rememberSaveable { mutableStateOf(initial) }
    var added by rememberSaveable { mutableStateOf<String?>(null) }
    val domain = Website.host(input)
    val health = rememberSetupHealth()
    val focus = remember { FocusRequester() }

    fun add() {
        val site = domain ?: return
        onAdd(site)
        if (health.websites == AccessState.Working) onDismiss() else added = site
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
                onValueChange = { input = it },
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
                keyboardActions = KeyboardActions(onDone = { add() }),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Im.colors.textSecondary,
                    unfocusedBorderColor = Im.colors.outline,
                    cursorColor = Im.colors.cursor
                )
            )
            Text(
                if (domain == null) {
                    "Paste a link or type a domain."
                } else {
                    "Covers every page on $domain, and addresses that end in .$domain."
                },
                style = ImType.caption,
                color = Im.colors.textSecondary
            )
            PrimaryAction("Add Mirror", enabled = domain != null, onClick = ::add)
        }
    }
}
