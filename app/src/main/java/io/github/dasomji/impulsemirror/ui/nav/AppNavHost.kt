package io.github.dasomji.impulsemirror.ui.nav

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import io.github.dasomji.impulsemirror.AppContainer
import io.github.dasomji.impulsemirror.reflection.ReflectionActivity
import io.github.dasomji.impulsemirror.ui.components.SettingsRow
import io.github.dasomji.impulsemirror.ui.components.SettingsSection
import io.github.dasomji.impulsemirror.ui.help.HelpScreen
import io.github.dasomji.impulsemirror.ui.home.HomeScreen
import io.github.dasomji.impulsemirror.ui.home.HomeViewModel
import io.github.dasomji.impulsemirror.ui.mirror.JournalScreen
import io.github.dasomji.impulsemirror.ui.mirror.JournalViewModel
import io.github.dasomji.impulsemirror.ui.mirror.MirrorScreen
import io.github.dasomji.impulsemirror.ui.mirror.MirrorViewModel
import io.github.dasomji.impulsemirror.ui.picker.PickerScreen
import io.github.dasomji.impulsemirror.ui.picker.PickerViewModel
import io.github.dasomji.impulsemirror.ui.settings.MirrorStylesScreen
import io.github.dasomji.impulsemirror.ui.settings.PrivacySection
import io.github.dasomji.impulsemirror.ui.settings.SettingsScreen
import io.github.dasomji.impulsemirror.ui.setup.SetupBanner
import io.github.dasomji.impulsemirror.ui.setup.SetupScreen
import io.github.dasomji.impulsemirror.ui.setup.rememberSetupHealth
import io.github.dasomji.impulsemirror.ui.setup.setupSummary
import io.github.dasomji.impulsemirror.ui.theme.Im
import io.github.dasomji.impulsemirror.ui.theme.Space

object Routes {
    const val HOME = "home"
    const val SETTINGS = "settings"
    const val STYLES = "styles"
    const val PICKER = "picker"
    const val SETUP = "setup"
    const val HELP = "help"
    const val MIRROR = "mirror/{id}"
    const val JOURNAL = "journal/{id}"

    fun mirror(id: Long) = "mirror/$id"

    fun journal(id: Long) = "journal/$id"
}

private val PushSpec = tween<IntOffset>(durationMillis = 350, easing = FastOutSlowInEasing)
private val FadeSpec = tween<Float>(durationMillis = 350, easing = FastOutSlowInEasing)

/** The app's single navigation graph. No bottom bar: like iOS, Home is the hub and everything else is pushed. */
@Composable
fun AppNavHost(container: AppContainer, openMirror: Long?, onMirrorOpened: () -> Unit, nav: NavHostController = rememberNavController()) {
    val home: HomeViewModel = viewModel { HomeViewModel(container) }
    val context = LocalContext.current
    val write = { id: Long -> context.startActivity(ReflectionActivity.intent(context, id, reachId = null)) }
    LaunchedEffect(openMirror) {
        if (openMirror != null) {
            nav.navigate(Routes.mirror(openMirror)) { popUpTo(Routes.HOME) }
            onMirrorOpened()
        }
    }
    // Pages arrive from the trailing edge, so right-to-left layouts mirror every slide.
    val forward = if (LocalLayoutDirection.current == LayoutDirection.Rtl) -1 else 1
    NavHost(
        nav,
        startDestination = Routes.HOME,
        // Push and pop slide sideways, as on iOS; the back gesture scrubs the same slide, so the page follows the
        // finger and the one beneath slides back in.
        enterTransition = { slideInHorizontally(PushSpec) { forward * it } },
        exitTransition = { slideOutHorizontally(PushSpec) { -forward * it / 4 } + fadeOut(FadeSpec, targetAlpha = 0.6f) },
        popEnterTransition = { slideInHorizontally(PushSpec) { -forward * it / 4 } + fadeIn(FadeSpec, initialAlpha = 0.6f) },
        popExitTransition = { slideOutHorizontally(PushSpec) { forward * it } },
        // The library's own gesture defaults shrink the page to 70%, which clipped it; use the same slide.
        predictivePopEnterTransition = { _ -> slideInHorizontally(PushSpec) { -forward * it / 4 } + fadeIn(FadeSpec, initialAlpha = 0.6f) },
        predictivePopExitTransition = { _ -> slideOutHorizontally(PushSpec) { forward * it } }
    ) {
        composable(Routes.HOME) {
            HomeScreen(
                vm = home,
                onOpenMirror = { nav.navigate(Routes.mirror(it)) },
                onAddMirror = { nav.navigate(Routes.PICKER) },
                onSettings = { nav.navigate(Routes.SETTINGS) },
                iconFor = container.installedApps::icon,
                banner = {
                    SetupBanner(rememberSetupHealth(), onFix = {
                        nav.navigate(Routes.SETUP)
                    }, Modifier.padding(top = Space.s, bottom = Space.m))
                }
            )
        }
        composable(Routes.SETTINGS) {
            SettingsScreen(
                home = home,
                onBack = { nav.popBackStack() },
                onMirrors = { nav.navigate(Routes.PICKER) },
                onStyles = { nav.navigate(Routes.STYLES) },
                setupSection = {
                    val health = rememberSetupHealth()
                    SettingsSection("Setup") {
                        SettingsRow(
                            "Setup & permissions",
                            icon = Icons.Outlined.Tune,
                            subtitle = setupSummary(health),
                            tint = if (health.ready) Im.colors.textPrimary else Im.colors.destructive,
                            onClick = { nav.navigate(Routes.SETUP) }
                        )
                    }
                },
                privacySection = { PrivacySection(onHelp = { nav.navigate(Routes.HELP) }) }
            )
        }
        composable(Routes.STYLES) {
            MirrorStylesScreen(container, onBack = { nav.popBackStack() })
        }
        composable(Routes.HELP) {
            HelpScreen(onBack = { nav.popBackStack() }, onSetup = { nav.navigate(Routes.SETUP) })
        }
        composable(Routes.SETUP) {
            SetupScreen(onBack = { nav.popBackStack() })
        }
        composable(Routes.PICKER) {
            val vm: PickerViewModel = viewModel { PickerViewModel(container, context) }
            PickerScreen(vm, onDone = { nav.popBackStack() })
        }
        composable(Routes.MIRROR, arguments = listOf(navArgument("id") { type = NavType.LongType })) { entry ->
            val id = entry.arguments!!.getLong("id")
            val vm: MirrorViewModel = viewModel { MirrorViewModel(container, id) }
            MirrorScreen(
                vm,
                onBack = { nav.popBackStack() },
                onJournal = { nav.navigate(Routes.journal(id)) },
                onWrite = { write(id) },
                banner = {
                    SetupBanner(rememberSetupHealth(), onFix = {
                        nav.navigate(Routes.SETUP)
                    }, Modifier.padding(top = Space.s, bottom = Space.m))
                }
            )
        }
        composable(Routes.JOURNAL, arguments = listOf(navArgument("id") { type = NavType.LongType })) { entry ->
            val id = entry.arguments!!.getLong("id")
            val vm: JournalViewModel = viewModel { JournalViewModel(container, id) }
            JournalScreen(vm, onBack = { nav.popBackStack() }, onWrite = { write(id) })
        }
    }
}
