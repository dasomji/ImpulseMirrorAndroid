package io.github.dasomji.impulsemirror.ui.nav

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import io.github.dasomji.impulsemirror.AppContainer
import io.github.dasomji.impulsemirror.reflection.ReflectionActivity
import io.github.dasomji.impulsemirror.ui.home.HomeScreen
import io.github.dasomji.impulsemirror.ui.home.HomeViewModel
import io.github.dasomji.impulsemirror.ui.mirror.JournalScreen
import io.github.dasomji.impulsemirror.ui.mirror.JournalViewModel
import io.github.dasomji.impulsemirror.ui.mirror.MirrorScreen
import io.github.dasomji.impulsemirror.ui.mirror.MirrorViewModel
import io.github.dasomji.impulsemirror.ui.picker.PickerScreen
import io.github.dasomji.impulsemirror.ui.picker.PickerViewModel
import io.github.dasomji.impulsemirror.ui.settings.SettingsScreen

object Routes {
    const val HOME = "home"
    const val SETTINGS = "settings"
    const val PICKER = "picker"
    const val MIRROR = "mirror/{id}"
    const val JOURNAL = "journal/{id}"

    fun mirror(id: Long) = "mirror/$id"

    fun journal(id: Long) = "journal/$id"
}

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
    NavHost(nav, startDestination = Routes.HOME) {
        composable(Routes.HOME) {
            HomeScreen(
                vm = home,
                onOpenMirror = { nav.navigate(Routes.mirror(it)) },
                onAddMirror = { nav.navigate(Routes.PICKER) },
                onSettings = { nav.navigate(Routes.SETTINGS) }
            )
        }
        composable(Routes.SETTINGS) {
            SettingsScreen(home = home, onBack = { nav.popBackStack() }, onMirrors = { nav.navigate(Routes.PICKER) })
        }
        composable(Routes.PICKER) {
            val vm: PickerViewModel = viewModel { PickerViewModel(container, context) }
            PickerScreen(vm, onDone = { nav.popBackStack() })
        }
        composable(Routes.MIRROR, arguments = listOf(navArgument("id") { type = NavType.LongType })) { entry ->
            val id = entry.arguments!!.getLong("id")
            val vm: MirrorViewModel = viewModel { MirrorViewModel(container, id) }
            MirrorScreen(vm, onBack = { nav.popBackStack() }, onJournal = { nav.navigate(Routes.journal(id)) }, onWrite = { write(id) })
        }
        composable(Routes.JOURNAL, arguments = listOf(navArgument("id") { type = NavType.LongType })) { entry ->
            val id = entry.arguments!!.getLong("id")
            val vm: JournalViewModel = viewModel { JournalViewModel(container, id) }
            JournalScreen(vm, onBack = { nav.popBackStack() }, onWrite = { write(id) })
        }
    }
}
