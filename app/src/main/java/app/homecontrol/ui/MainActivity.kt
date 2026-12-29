package app.homecontrol.ui

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import app.homecontrol.automation.Scheduler

class MainActivity : ComponentActivity() {
    private val vm: HomeViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        Scheduler.rescheduleAll(this)
        setContent {
            HomeTheme { App(vm) }
        }
    }

    override fun onResume() {
        super.onResume()
        vm.reload()
        vm.refreshStates() // lights may have been switched by hand or by another app meanwhile
        Scheduler.rescheduleAll(this) // picks up a newly granted exact-alarm permission
    }
}

@Composable
fun App(vm: HomeViewModel) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(vm.message) {
        vm.message?.let { snackbar.showSnackbar(it); vm.message = null }
    }
    Scaffold(
        snackbarHost = { SnackbarHost(snackbar) },
        bottomBar = {
            NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
                val colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = MaterialTheme.colorScheme.onPrimary,
                    indicatorColor = MaterialTheme.colorScheme.primary,
                    selectedTextColor = MaterialTheme.colorScheme.primary,
                )
                NavigationBarItem(tab == 0, { tab = 0 }, { GlyphIcon(Glyph.HOUSE, LocalContentColor.current, Modifier.size(IconSize.Medium)) }, label = { Text("Home") }, colors = colors)
                NavigationBarItem(tab == 1, { tab = 1 }, { GlyphIcon(Glyph.CLOCK, LocalContentColor.current, Modifier.size(IconSize.Medium)) }, label = { Text("Automations") }, colors = colors)
                NavigationBarItem(tab == 2, { tab = 2 }, { GlyphIcon(Glyph.SLIDERS, LocalContentColor.current, Modifier.size(IconSize.Medium)) }, label = { Text("Setup") }, colors = colors)
            }
        },
    ) { padding ->
        val m = Modifier.padding(padding)
        // Tabs slide in from the side they sit on, so moving around feels physical.
        AnimatedContent(
            targetState = tab,
            transitionSpec = {
                val dir = if (targetState > initialState) 1 else -1
                (slideInHorizontally(tween(280)) { it / 6 * dir } + fadeIn(tween(280)))
                    .togetherWith(slideOutHorizontally(tween(200)) { -it / 6 * dir } + fadeOut(tween(200)))
            },
            label = "tabs",
        ) { t ->
            when (t) {
                0 -> DevicesScreen(vm, m, onOpenSetup = { tab = 2 })
                1 -> AutomationsScreen(vm, m)
                else -> SetupScreen(vm, m)
            }
        }
    }
}
