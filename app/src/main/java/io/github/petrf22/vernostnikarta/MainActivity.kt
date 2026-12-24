package io.github.petrf22.vernostnikarta

import android.content.Intent
import android.content.pm.ApplicationInfo
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.lifecycleScope
import io.github.petrf22.vernostnikarta.share.ShareReader
import io.github.petrf22.vernostnikarta.ui.AppNavigation
import io.github.petrf22.vernostnikarta.ui.Routes
import io.github.petrf22.vernostnikarta.ui.theme.AppTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    /** A screen to jump to: a received file, or ADB in debug builds. */
    private var requestedRoute by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        acceptDebugRoute(intent)
        // A recreated activity gets the same intent again, but the user has already dealt with the file.
        if (savedInstanceState == null) acceptFile(intent)
        setContent {
            AppTheme {
                AppNavigation(requestedRoute = requestedRoute, onRouteConsumed = { requestedRoute = null })
            }
        }
    }

    // `ui.py open` sends the intent with --activity-single-top, so a running app receives it here.
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        acceptDebugRoute(intent)
        acceptFile(intent)
    }

    /** Reads the file right away: the permission to its URI does not outlive this activity. */
    private fun acceptFile(intent: Intent) {
        if (!ShareReader.accepts(intent)) return
        if (intent.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY != 0) return
        lifecycleScope.launch {
            val incoming = withContext(Dispatchers.IO) { ShareReader.read(applicationContext, intent) }
            (application as App).container.pendingShare.value = PendingShare(incoming)
            requestedRoute = Routes.receive()
        }
    }

    /**
     * Jump to a screen from ADB (`tools/mobile/ui.py open "edit/0?code=123"`), so the app can be
     * checked in the emulator as text, without clicking through and without screenshots.
     * Read in debuggable builds only — a released app ignores the extra.
     */
    private fun acceptDebugRoute(intent: Intent?) {
        if (applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE == 0) return
        val route = intent?.getStringExtra(EXTRA_ROUTE)?.takeIf { it.isNotBlank() } ?: return
        intent.removeExtra(EXTRA_ROUTE)
        requestedRoute = route
    }

    private companion object {
        const val EXTRA_ROUTE = "route"
    }
}
