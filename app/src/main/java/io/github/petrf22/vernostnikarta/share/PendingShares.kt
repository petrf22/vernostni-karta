package io.github.petrf22.vernostnikarta.share

import androidx.lifecycle.ViewModel
import java.util.UUID

/** @property incoming null when the file could not be read */
class PendingShare(val incoming: IncomingCards?)

/**
 * Cards read from files, waiting for their previews; they are too large for a navigation argument.
 * Every file has its own id, because more previews can be open at once (an app that opens a file gets
 * its own activity). Main thread only.
 */
class PendingShares {
    private val shares = HashMap<String, PendingShare>()

    /** @return id that is never reused, not even after the process is restarted */
    fun add(incoming: IncomingCards?): String {
        val id = UUID.randomUUID().toString()
        shares[id] = PendingShare(incoming)
        return id
    }

    operator fun get(id: String): PendingShare? = shares[id]

    fun release(id: String) {
        shares.remove(id)
    }
}

/**
 * Lives as long as the receive screen is on the back stack — longer than its composition, which a
 * rotation throws away — and then releases the file.
 */
class PendingShareOwner : ViewModel() {
    private var release: (() -> Unit)? = null
    private var id: String? = null

    fun own(shares: PendingShares, newId: String) {
        if (newId == id) return
        // Another file has replaced the previous one on the same screen.
        release?.invoke()
        id = newId
        release = { shares.release(newId) }
    }

    override fun onCleared() {
        release?.invoke()
    }
}
