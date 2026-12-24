package io.github.petrf22.vernostnikarta.share

import android.content.ContentResolver
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.IntentCompat
import io.github.petrf22.vernostnikarta.backup.BackupException
import java.io.ByteArrayOutputStream
import java.io.IOException

/** Reads a file that another app opened or shared with this one. */
object ShareReader {
    /** @return whether the intent brings a file (even an unusable one) */
    fun accepts(intent: Intent): Boolean =
        intent.action == Intent.ACTION_VIEW || intent.action == Intent.ACTION_SEND

    /** Blocking. @return null when there is no readable file with cards */
    fun read(context: Context, intent: Intent): IncomingCards? {
        val uri = when (intent.action) {
            Intent.ACTION_SEND -> IntentCompat.getParcelableExtra(intent, Intent.EXTRA_STREAM, Uri::class.java)
            else -> intent.data
        } ?: return null
        // Never a file:// path, which could point into the app's own private storage.
        if (uri.scheme != ContentResolver.SCHEME_CONTENT) return null
        return try {
            readLimited(context, uri)?.let(ShareCodec::decodeFile)
        } catch (e: BackupException) {
            null
        } catch (e: IOException) {
            null
        } catch (e: RuntimeException) {
            // SecurityException and whatever else a foreign content provider throws.
            null
        }
    }

    private fun readLimited(context: Context, uri: Uri): String? =
        context.contentResolver.openInputStream(uri)?.use { input ->
            val out = ByteArrayOutputStream()
            val buffer = ByteArray(16 * 1024)
            while (true) {
                val count = input.read(buffer)
                if (count < 0) break
                out.write(buffer, 0, count)
                if (out.size() > ShareCodec.MAX_FILE_BYTES) return null
            }
            out.toByteArray().toString(Charsets.UTF_8)
        }
}
