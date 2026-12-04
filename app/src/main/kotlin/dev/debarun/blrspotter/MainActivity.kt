package dev.debarun.blrspotter

import androidx.compose.ui.unit.dp
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.ui.unit.IntOffset
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.navigation.NavBackStackEntry
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.WindowInsets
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.launch
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import dev.debarun.blrspotter.ui.components.AppIcons
import dev.debarun.blrspotter.ui.components.GlassScreen
import dev.debarun.blrspotter.ui.components.GlassBackdrop
import dev.debarun.blrspotter.ui.screens.AboutScreen
import dev.debarun.blrspotter.ui.screens.HomeScreen
import dev.debarun.blrspotter.ui.screens.MapScreen
import dev.debarun.blrspotter.ui.screens.PlanScreen
import dev.debarun.blrspotter.ui.screens.PrivacyScreen
import dev.debarun.blrspotter.ui.screens.ProScreen
import dev.debarun.blrspotter.ui.screens.SavedScreen
import dev.debarun.blrspotter.ui.screens.SettingsScreen
import dev.debarun.blrspotter.ui.screens.TermsScreen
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
        lifecycleScope.launch { repeatOnLifecycle(Lifecycle.State.STARTED) { vm.keepFresh() } }
    }
}

private data class Tab(val route: String, val label: String, val icon: AppIcons.NavIcon)

private val tabs = listOf(
    Tab("home", "Now", AppIcons.NavNow),
    Tab("map", "Map", AppIcons.NavMap),
    Tab("plan", "Plan", AppIcons.NavPlan),
    Tab("settings", "Settings", AppIcons.NavSettings),
)

/** Set while a bottom-bar tap is navigating, so only a real back (button or gesture) slides the page away. */
private class TabSwitch { var active = false }

/** Going back slides the page off to the right like a card. */
private fun AnimatedContentTransitionScope<NavBackStackEntry>.cardOut(sw: TabSwitch): ExitTransition =
    if (sw.active) ExitTransition.None else slideOutHorizontally(tween<IntOffset>(260, easing = FastOutSlowInEasing)) { it }

@Composable
private fun AppRoot(vm: SpotterViewModel) {
    val s by vm.settings.collectAsStateWithLifecycle()
    SpotterTheme(s.theme) {
        val dark = isDark(s.theme)
        val act = LocalContext.current as ComponentActivity
        DisposableEffect(dark) {
            val style = if (dark) SystemBarStyle.dark(android.graphics.Color.TRANSPARENT) else SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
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
        val sw = remember { TabSwitch() }
        LaunchedEffect(route) { sw.active = false }
        fun go(r: String) {
            sw.active = true
            nav.navigate(r) {
                popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
        }
        Box(Modifier.fillMaxSize()) {
        GlassBackdrop()
        Scaffold(
            containerColor = Color.Transparent,
            contentColor = MaterialTheme.colorScheme.onBackground,
            bottomBar = {
                if (showBar) NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.94f),
                    modifier = Modifier.drawBehind {
                        drawLine(Color.White.copy(alpha = 0.18f), Offset(0f, 0f), Offset(size.width, 0f), strokeWidth = 1.dp.toPx())
                    },
                ) {
                    val cs = MaterialTheme.colorScheme
                    tabs.forEach { t ->
                        val sel = route == t.route
                        NavigationBarItem(
                            selected = sel, onClick = { go(t.route) },
                            icon = { Icon(if (sel) t.icon.active else t.icon.line, t.label) }, label = { Text(t.label) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = cs.onPrimaryContainer, selectedTextColor = cs.onSurface,
                                indicatorColor = cs.primaryContainer,
                                unselectedIconColor = cs.onSurfaceVariant, unselectedTextColor = cs.onSurfaceVariant,
                            ),
                        )
                    }
                }
            },
        ) { inner ->
            val pad = if (showBar) PaddingValues(bottom = inner.calculateBottomPadding()) else PaddingValues()
            Box(Modifier.fillMaxSize()) {
                NavHost(
                    nav, startDestination = if (s.onboarded) "home" else "welcome", modifier = Modifier.fillMaxSize(),
                    enterTransition = { EnterTransition.None },
                    exitTransition = { ExitTransition.None },
                    popEnterTransition = { EnterTransition.None },
                    popExitTransition = { cardOut(sw) },
                    predictivePopEnterTransition = { EnterTransition.None },
                    predictivePopExitTransition = { cardOut(sw) },
                ) {
                    composable("welcome") {
                        GlassScreen { WelcomeScreen(vm) { nav.navigate("home") { popUpTo("welcome") { inclusive = true } } } }
                    }
                    composable("home") { GlassScreen { HomeScreen(vm, pad, goPlan = { go("plan") }, goMap = { go("map") }, goSaved = { nav.navigate("saved") { launchSingleTop = true } }) } }
                    composable("map") { GlassScreen { MapScreen(vm, pad) } }
                    composable("plan") { GlassScreen { PlanScreen(vm, pad, goMap = { go("map") }) } }
                    composable("saved") { GlassScreen { SavedScreen(vm, pad, goMap = { go("map") }, onBack = { nav.popBackStack() }) } }
                    composable("settings") {
                        GlassScreen { SettingsScreen(vm, pad, onAbout = { nav.navigate("about") }, onWelcome = { nav.navigate("welcome") }, onPro = { nav.navigate("pro") }) }
                    }
                    composable("about") { GlassScreen { AboutScreen(onBack = { nav.popBackStack() }, onPrivacy = { nav.navigate("privacy") }, onTerms = { nav.navigate("terms") }) } }
                    composable("pro") { GlassScreen { ProScreen(onBack = { nav.popBackStack() }) } }
                    composable("privacy") { GlassScreen { PrivacyScreen(onBack = { nav.popBackStack() }) } }
                    composable("terms") { GlassScreen { TermsScreen(onBack = { nav.popBackStack() }) } }
                }
                // Solid status bar, so scrolling content never runs under the clock and icons.
                Box(Modifier.fillMaxWidth().windowInsetsTopHeight(WindowInsets.statusBars).background(MaterialTheme.colorScheme.background))
            }
        }
        }
    }
}
