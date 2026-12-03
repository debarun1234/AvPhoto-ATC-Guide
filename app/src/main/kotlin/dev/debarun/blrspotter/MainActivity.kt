package dev.debarun.blrspotter

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import dev.debarun.blrspotter.ui.components.AppIcons
import dev.debarun.blrspotter.ui.screens.AboutScreen
import dev.debarun.blrspotter.ui.screens.HomeScreen
import dev.debarun.blrspotter.ui.screens.MapScreen
import dev.debarun.blrspotter.ui.screens.PlanScreen
import dev.debarun.blrspotter.ui.screens.SavedScreen
import dev.debarun.blrspotter.ui.screens.SettingsScreen
import dev.debarun.blrspotter.ui.screens.WelcomeScreen
import dev.debarun.blrspotter.ui.theme.SpotterTheme
import dev.debarun.blrspotter.ui.theme.isDark

class MainActivity : ComponentActivity() {
    private val vm: SpotterViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        val splash = installSplashScreen()
        super.onCreate(savedInstanceState)
        splash.setKeepOnScreenCondition { !vm.ready }
        enableEdgeToEdge()
        setContent { AppRoot(vm) }
    }
}

private data class Tab(val route: String, val label: String, val icon: ImageVector)

private val tabs = listOf(
    Tab("home", "Now", AppIcons.Sun),
    Tab("map", "Map", Icons.Default.Place),
    Tab("plan", "Plan", Icons.Default.DateRange),
    Tab("saved", "Saved", Icons.Default.Star),
)

@Composable
private fun AppRoot(vm: SpotterViewModel) {
    val s by vm.settings.collectAsStateWithLifecycle()
    SpotterTheme(s.theme, s.dynamicColor) {
        val dark = isDark(s.theme)
        val act = LocalContext.current as ComponentActivity
        DisposableEffect(dark) {
            val style = if (dark) SystemBarStyle.dark(Color.TRANSPARENT) else SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
            act.enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
            onDispose { }
        }
        if (!s.loaded) {
            Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background))
            return@SpotterTheme
        }
        val nav = rememberNavController()
        val entry by nav.currentBackStackEntryAsState()
        val route = entry?.destination?.route
        val showBar = tabs.any { it.route == route }
        fun go(r: String) = nav.navigate(r) {
            popUpTo(nav.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            bottomBar = {
                if (showBar) NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainer) {
                    tabs.forEach { t ->
                        NavigationBarItem(
                            selected = route == t.route, onClick = { go(t.route) },
                            icon = { Icon(t.icon, t.label) }, label = { Text(t.label) },
                        )
                    }
                }
            },
        ) { inner ->
            val pad = if (showBar) PaddingValues(bottom = inner.calculateBottomPadding()) else PaddingValues()
            NavHost(
                nav, startDestination = if (s.onboarded) "home" else "welcome", modifier = Modifier.fillMaxSize(),
                enterTransition = { EnterTransition.None },
                exitTransition = { ExitTransition.None },
                popEnterTransition = { EnterTransition.None },
                popExitTransition = { ExitTransition.None },
                predictivePopEnterTransition = { EnterTransition.None },
                predictivePopExitTransition = { ExitTransition.None },
            ) {
                composable("welcome") {
                    WelcomeScreen(vm) { nav.navigate("home") { popUpTo("welcome") { inclusive = true } } }
                }
                composable("home") { HomeScreen(vm, pad, goPlan = { go("plan") }, goMap = { go("map") }, goSettings = { nav.navigate("settings") }) }
                composable("map") { MapScreen(vm, pad) }
                composable("plan") { PlanScreen(vm, pad, goMap = { go("map") }) }
                composable("saved") { SavedScreen(vm, pad, goMap = { go("map") }) }
                composable("settings") {
                    SettingsScreen(
                        vm, onBack = { nav.popBackStack() }, onAbout = { nav.navigate("about") },
                        onWelcome = { nav.navigate("welcome") },
                    )
                }
                composable("about") { AboutScreen(onBack = { nav.popBackStack() }) }
            }
        }
    }
}
