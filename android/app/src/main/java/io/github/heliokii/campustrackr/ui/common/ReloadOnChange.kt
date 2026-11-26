package io.github.heliokii.campustrackr.ui.common

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import io.github.heliokii.campustrackr.data.ChangeSignal
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Runs [reload] when this comes into view (screen opened, tab shown, app back in front) and each time [changes]
 * fires while it stays there; with [pollMillis], on that interval too. [key] changing starts over.
 */
@Composable
fun ReloadOnChange(
    changes: ChangeSignal,
    visible: Boolean = true,
    key: Any? = null,
    pollMillis: Long? = null,
    reload: suspend () -> Unit,
) {
    val owner = LocalLifecycleOwner.current
    val latest by rememberUpdatedState(reload)
    LaunchedEffect(owner, visible, key) {
        if (!visible) return@LaunchedEffect
        owner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            if (pollMillis != null) {
                launch {
                    while (true) {
                        delay(pollMillis)
                        latest()
                    }
                }
            }
            // a StateFlow: fires during a reload collapse into one more reload, never a cancelled one
            changes.version.collect { latest() }
        }
    }
}
