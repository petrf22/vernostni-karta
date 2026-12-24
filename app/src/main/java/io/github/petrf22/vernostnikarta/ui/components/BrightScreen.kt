package io.github.petrf22.vernostnikarta.ui.components

import android.view.Window
import android.view.WindowManager
import androidx.activity.compose.LocalActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import java.util.WeakHashMap

/** Keeps the screen on and, when [maxBrightness] is set, at full brightness while the card is visible. */
@Composable
fun BrightScreen(maxBrightness: Boolean) {
    val window = LocalActivity.current?.window ?: return
    DisposableEffect(window, maxBrightness) {
        val request = BrightRequest(maxBrightness)
        update(window) { add(request) }
        onDispose { update(window) { remove(request) } }
    }
}

private class BrightRequest(val maxBrightness: Boolean)

/**
 * During a transition two screens ask at once, and the one that leaves must not switch off what the
 * other one still needs. So the window follows all current requests, not the last change.
 */
private val requests = WeakHashMap<Window, MutableList<BrightRequest>>()

private fun update(window: Window, change: MutableList<BrightRequest>.() -> Unit) {
    val current = requests.getOrPut(window) { mutableListOf() }.apply(change)
    if (current.isEmpty()) {
        window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    } else {
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    }
    window.attributes = window.attributes.apply {
        screenBrightness = if (current.any { it.maxBrightness }) {
            WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_FULL
        } else {
            WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
        }
    }
}
