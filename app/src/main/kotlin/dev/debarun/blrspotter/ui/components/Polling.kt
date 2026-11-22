package dev.debarun.blrspotter.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.repeatOnLifecycle
import dev.debarun.blrspotter.SpotterViewModel
import dev.debarun.blrspotter.data.Settings
import kotlinx.coroutines.delay

/** Refreshes live traffic while the screen is visible, at the interval chosen in Settings. */
@Composable
fun TrafficPolling(vm: SpotterViewModel, s: Settings) {
    val owner = LocalLifecycleOwner.current
    val interval by rememberUpdatedState(s.pollSec)
    val auto by rememberUpdatedState(s.autoRefresh)
    LaunchedEffect(owner) {
        owner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            vm.refreshTraffic()
            while (true) {
                delay(interval * 1000L)
                if (auto) vm.refreshTraffic()
            }
        }
    }
}
