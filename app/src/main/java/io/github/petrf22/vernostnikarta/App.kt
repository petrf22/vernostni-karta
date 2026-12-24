package io.github.petrf22.vernostnikarta

import android.app.Application
import android.content.Context
import io.github.petrf22.vernostnikarta.backup.BackupManager
import io.github.petrf22.vernostnikarta.data.AppDatabase
import io.github.petrf22.vernostnikarta.data.CardRepository
import io.github.petrf22.vernostnikarta.data.SettingsStore
import io.github.petrf22.vernostnikarta.location.LocationProvider
import io.github.petrf22.vernostnikarta.share.IncomingCards
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class App : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}

/** @property incoming null when the file could not be read */
class PendingShare(val incoming: IncomingCards?)

/** Hand-made dependency injection; the app is small. */
class AppContainer(context: Context) {
    /** Outlives screens — for work that must finish after the user navigates away. */
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    val repository = CardRepository(AppDatabase.build(context))
    val settings = SettingsStore(context)
    val location = LocationProvider(context)
    val backup = BackupManager(repository, settings)

    /** Cards read from a file, waiting for the receive screen; too large for a navigation argument. */
    val pendingShare = MutableStateFlow<PendingShare?>(null)

    /**
     * Counts that the card was shown and, only if the user turned this on and location is available,
     * remembers where.
     */
    fun recordUsage(cardId: Long) {
        appScope.launch {
            repository.recordView(cardId, System.currentTimeMillis())
            if (!settings.locationEnabled.first()) return@launch
            val here = location.current() ?: return@launch
            repository.addUsage(cardId, here.latitude, here.longitude, System.currentTimeMillis())
        }
    }
}
