package io.github.dasomji.impulsemirror.ui.onboarding

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.SelfImprovement
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.dasomji.impulsemirror.AppContainer
import io.github.dasomji.impulsemirror.domain.MirrorStyle
import io.github.dasomji.impulsemirror.ui.components.CardDivider
import io.github.dasomji.impulsemirror.ui.components.ImCard
import io.github.dasomji.impulsemirror.ui.components.MirrorMark
import io.github.dasomji.impulsemirror.ui.components.MirrorStylePicker
import io.github.dasomji.impulsemirror.ui.components.PrimaryAction
import io.github.dasomji.impulsemirror.ui.components.ReflectionGuide
import io.github.dasomji.impulsemirror.ui.components.SecondaryAction
import io.github.dasomji.impulsemirror.ui.picker.AppPicker
import io.github.dasomji.impulsemirror.ui.picker.PickerViewModel
import io.github.dasomji.impulsemirror.ui.setup.AccessibilityCard
import io.github.dasomji.impulsemirror.ui.setup.BatteryCard
import io.github.dasomji.impulsemirror.ui.setup.Need
import io.github.dasomji.impulsemirror.ui.setup.NotificationsCard
import io.github.dasomji.impulsemirror.ui.setup.rememberSetupHealth
import io.github.dasomji.impulsemirror.ui.theme.Dimens
import io.github.dasomji.impulsemirror.ui.theme.Im
import io.github.dasomji.impulsemirror.ui.theme.ImType
import io.github.dasomji.impulsemirror.ui.theme.Space
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

private enum class Step { Intro, Pick, Style, Guide, Permissions, Try }

/**
 * First run (iOS `OnboardingHost`): the four-page carousel, picking apps, a mirror style, then the one
 * permission that matters. On iOS the third step builds a Shortcuts automation per app; Android needs a single
 * Accessibility switch for every app, so that step becomes a guided permission check instead.
 */
@Composable
fun OnboardingScreen(container: AppContainer, picker: PickerViewModel, onFinished: () -> Unit) {
    var step by rememberSaveable { mutableStateOf(Step.Intro) }
    // The guide only follows Standard, so Back from the permissions returns to the style choice.
    BackHandler(enabled = step != Step.Intro) { step = if (step == Step.Permissions) Step.Style else Step.entries[step.ordinal - 1] }
    Box(Modifier.fillMaxSize().background(Im.colors.surface).statusBarsPadding().navigationBarsPadding()) {
        AnimatedContent(step, transitionSpec = { fadeIn() togetherWith fadeOut() }, label = "onboarding") { s ->
            when (s) {
                Step.Intro -> Carousel(onStart = { step = Step.Pick })
                Step.Pick -> PickStep(picker, onNext = { step = Step.Style })
                Step.Style -> StyleStep(container, onNext = { standard ->
                    step = if (standard && !container.settings.reflectionGuideSeen) Step.Guide else Step.Permissions
                })
                Step.Guide -> GuideStep(onNext = {
                    container.settings.reflectionGuideSeen = true
                    step = Step.Permissions
                })
                Step.Permissions -> PermissionsStep(container, onNext = { step = Step.Try })
                Step.Try -> TryStep(container, onFinished)
            }
        }
    }
}

private data class Page(val headline: String, val icon: ImageVector, val art: String)

private val pages = listOf(
    Page("Put a mirror\nin front of any app.", Icons.Outlined.Apps, "A grid of apps, with a mirror over one of them"),
    Page("Reflect on your impulse\neach time you open it.", Icons.Outlined.Mic, "Spoken reasons travelling toward a microphone"),
    Page("Find your\nunconscious patterns.", Icons.Outlined.Insights, "A lens over a scatter of reaches"),
    Page("Keep your apps.\nBreak your loops.", Icons.Outlined.SelfImprovement, "Your apps held inside the mirror")
)

@Composable
private fun Carousel(onStart: () -> Unit) {
    val pager = rememberPagerState { pages.size }
    Column(Modifier.fillMaxSize().padding(horizontal = Dimens.gutter), horizontalAlignment = Alignment.CenterHorizontally) {
        MirrorMark(Im.colors.textPrimary, height = 18.dp, modifier = Modifier.padding(top = Space.l))
        HorizontalPager(pager, Modifier.weight(1f)) { i ->
            val p = pages[i]
            Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                Box(
                    Modifier.size(200.dp).clip(CircleShape).background(Im.colors.chip).semantics { contentDescription = p.art },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(p.icon, contentDescription = null, tint = Im.colors.onChip, modifier = Modifier.size(88.dp))
                }
                Spacer(Modifier.height(Space.xl))
                Text(
                    p.headline,
                    style = ImType.display,
                    color = Im.colors.textPrimary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.semantics { contentDescription = p.headline.replace("\n", " ") }
                )
            }
        }
        Row(Modifier.padding(vertical = Space.m), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            repeat(pages.size) { i ->
                val dot = if (pager.currentPage == i) Im.colors.textPrimary else Im.colors.outline
                Box(Modifier.size(8.dp).clip(CircleShape).background(dot))
            }
        }
        PrimaryAction("Create Your First Mirror", modifier = Modifier.padding(bottom = Space.l), onClick = onStart)
    }
}

@Composable
private fun Header(title: String, subtitle: String, modifier: Modifier = Modifier) {
    Column(
        modifier.padding(horizontal = Dimens.gutter).padding(top = Space.l, bottom = Space.s),
        verticalArrangement = Arrangement.spacedBy(Space.s)
    ) {
        Text(title, style = ImType.display, color = Im.colors.textPrimary, modifier = Modifier.semantics { heading() })
        Text(subtitle, style = ImType.body, color = Im.colors.textSecondary)
    }
}

@Composable
private fun PickStep(picker: PickerViewModel, onNext: () -> Unit) {
    val state by picker.state.collectAsStateWithLifecycle()
    Column(Modifier.fillMaxSize()) {
        AppPicker(picker, Modifier.weight(1f)) {
            item(key = "header") {
                Header("Create Your First Mirror", "Pick the apps you open without thinking. You can add more anytime.")
            }
        }
        PrimaryAction(
            if (state.trackedCount == 0) "Pick at least one app" else "Continue",
            enabled = state.trackedCount > 0,
            modifier = Modifier.padding(horizontal = Dimens.gutter, vertical = Space.m),
            onClick = onNext
        )
    }
}

@Composable
private fun StyleStep(container: AppContainer, onNext: (standard: Boolean) -> Unit) {
    var chosen by rememberSaveable { mutableStateOf(MirrorStyle.Default) }
    val scope = rememberCoroutineScope()
    Column(Modifier.fillMaxSize()) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            Header("Choose a Mirror Style", "How should the mirror ask? You can change it any time in Settings → Mirror styles.")
            MirrorStylePicker(
                app = "the app",
                picked = chosen,
                onPick = { chosen = it },
                modifier = Modifier.padding(horizontal = Dimens.gutter, vertical = Space.m)
            )
        }
        PrimaryAction("Continue", modifier = Modifier.padding(horizontal = Dimens.gutter, vertical = Space.m)) {
            scope.launch {
                container.db.targets().observeTracked().first().forEach { container.db.targets().update(it.copy(style = chosen.raw)) }
                onNext(chosen == MirrorStyle.Screen)
            }
        }
    }
}

/** How a reflection is answered, shown once after choosing Standard. */
@Composable
private fun GuideStep(onNext: () -> Unit) {
    Column(Modifier.fillMaxSize()) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            Header("How a reflection works", "Each time you open a mirrored app, one question appears first. Answer it however suits you:")
            ReflectionGuide(Modifier.padding(horizontal = Dimens.gutter, vertical = Space.m))
        }
        PrimaryAction("Continue", modifier = Modifier.padding(horizontal = Dimens.gutter, vertical = Space.m), onClick = onNext)
    }
}

@Composable
private fun PermissionsStep(container: AppContainer, onNext: () -> Unit) {
    val health = rememberSetupHealth()
    val scope = rememberCoroutineScope()
    var needsNotifications by rememberSaveable { mutableStateOf(false) }
    androidx.compose.runtime.LaunchedEffect(Unit) {
        needsNotifications = container.db.targets().observeTracked().first().any { it.mirrorStyle == MirrorStyle.Notification }
    }
    Column(Modifier.fillMaxSize()) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(Space.m)) {
            Header(
                "Let the mirror see the door",
                "One switch covers every app you mirror. Android keeps it under Accessibility, " +
                    "because that's the only way an app can notice another one opening."
            )
            AccessibilityCard(health, Modifier.padding(horizontal = Dimens.gutter))
            if (needsNotifications) NotificationsCard(health, Need.Recommended, Modifier.padding(horizontal = Dimens.gutter))
            BatteryCard(health, Modifier.padding(horizontal = Dimens.gutter))
        }
        Column(Modifier.padding(horizontal = Dimens.gutter, vertical = Space.m)) {
            PrimaryAction(if (health.ready) "Continue" else "Waiting for Accessibility…", enabled = health.ready, onClick = onNext)
            if (!health.ready) {
                SecondaryAction("Set up later") {
                    scope.launch {
                        container.settings.onboardingComplete = true
                        onNext()
                    }
                }
            }
        }
    }
}

@Composable
private fun TryStep(container: AppContainer, onFinished: () -> Unit) {
    val context = LocalContext.current
    var first by rememberSaveable { mutableStateOf<String?>(null) }
    var firstPkg by rememberSaveable { mutableStateOf<String?>(null) }
    androidx.compose.runtime.LaunchedEffect(Unit) {
        container.db.targets().observeTracked().first().firstOrNull()?.let {
            first = it.displayName
            firstPkg = it.packageName
        }
    }
    val health = rememberSetupHealth()
    fun finish() {
        container.settings.onboardingComplete = true
        onFinished()
    }
    Column(Modifier.fillMaxSize().padding(horizontal = Dimens.gutter), verticalArrangement = Arrangement.Center) {
        MirrorMark(Im.colors.textPrimary, height = 28.dp)
        Spacer(Modifier.height(Space.l))
        Text(if (health.ready) "Your mirror is up." else "Almost there.", style = ImType.display, color = Im.colors.textPrimary)
        Text(
            if (health.ready) {
                "Try it: open ${first ?: "the app"} the way you normally would. The mirror will be there first."
            } else {
                "Your apps are picked. Reflections start once Accessibility is on; Home will remind you."
            },
            style = ImType.body,
            color = Im.colors.textSecondary,
            modifier = Modifier.padding(top = Space.s)
        )
        Spacer(Modifier.height(Space.xl))
        val pkg = firstPkg
        if (health.ready && pkg != null) {
            PrimaryAction("Open ${first ?: "it"} now") {
                finish()
                container.installedApps.launchIntent(pkg)?.let { context.startActivity(it) }
            }
            SecondaryAction("See my mirrors", onClick = ::finish)
        } else {
            PrimaryAction("See my mirrors", onClick = ::finish)
        }
    }
}
