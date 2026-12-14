package io.github.dasomji.impulsemirror.ui.nav

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import io.github.dasomji.impulsemirror.AppContainer
import io.github.dasomji.impulsemirror.ui.home.HomeScreen
import io.github.dasomji.impulsemirror.ui.home.HomeViewModel
import io.github.dasomji.impulsemirror.ui.settings.SettingsScreen

object Routes {
    const val HOME = "home"
    const val SETTINGS = "settings"
}

/** The app's single navigation graph. No bottom bar: like iOS, Home is the hub and everything else is pushed. */
@Composable
fun AppNavHost(container: AppContainer, openMirror: Long?, onMirrorOpened: () -> Unit, nav: NavHostController = rememberNavController()) {
    val home: HomeViewModel = viewModel { HomeViewModel(container) }
    LaunchedEffect(openMirror) { if (openMirror != null) onMirrorOpened() }
    NavHost(nav, startDestination = Routes.HOME) {
        composable(Routes.HOME) {
            HomeScreen(
                vm = home,
                onOpenMirror = {},
                onAddMirror = {},
                onSettings = { nav.navigate(Routes.SETTINGS) }
            )
        }
        composable(Routes.SETTINGS) {
            SettingsScreen(home = home, onBack = { nav.popBackStack() }, onMirrors = {})
        }
    }
}
