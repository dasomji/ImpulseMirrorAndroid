package io.github.dasomji.impulsemirror.ui.setup

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import io.github.dasomji.impulsemirror.ui.theme.Dimens
import io.github.dasomji.impulsemirror.ui.theme.Im
import io.github.dasomji.impulsemirror.ui.theme.ImType
import io.github.dasomji.impulsemirror.ui.theme.Space

/** Settings → Setup & permissions: every permission's live state and the button that fixes it. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SetupScreen(onBack: () -> Unit) {
    val health = rememberSetupHealth()
    Scaffold(
        containerColor = Im.colors.surface,
        topBar = {
            TopAppBar(
                title = { Text("Setup & permissions", style = ImType.headline) },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Im.colors.surface,
                    titleContentColor = Im.colors.textPrimary,
                    navigationIconContentColor = Im.colors.textPrimary
                )
            )
        }
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(
                padding
            ).verticalScroll(rememberScrollState()).padding(horizontal = Dimens.gutter).padding(bottom = Space.xl),
            verticalArrangement = Arrangement.spacedBy(Space.m)
        ) {
            Text(
                if (health.ready) "Everything the mirror needs is on." else "One thing is missing before the mirror can appear.",
                style = ImType.body,
                color = Im.colors.textSecondary,
                modifier = Modifier.padding(top = Space.s)
            )
            AccessibilityCard(health)
            WebsitesCard(health, if (health.hasWebsites) Need.Recommended else Need.Optional)
            NotificationsCard(health, Need.Optional)
            BatteryCard(health)
            MicrophoneCard(health)
        }
    }
}

/** Subtitle for the Settings row. */
fun setupSummary(health: io.github.dasomji.impulsemirror.setup.SetupHealth): String = when {
    !health.ready -> "Reflections are off. Tap to fix"
    health.suggestions > 0 -> "Working · ${health.suggestions} suggestion${if (health.suggestions == 1) "" else "s"}"
    else -> "All set"
}
