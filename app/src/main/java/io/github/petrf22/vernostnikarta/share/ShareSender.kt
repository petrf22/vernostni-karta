package io.github.petrf22.vernostnikarta.share

import android.content.ClipData
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import io.github.petrf22.vernostnikarta.MainActivity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.time.LocalDate

/** Hands a file with cards over to an app the user picks; this app itself sends nothing. */
object ShareSender {
    private const val MIME_TYPE = "application/json"
    private const val KEEP_MILLIS = 24 * 60 * 60 * 1000L

    suspend fun send(context: Context, cards: List<ShareCard>, chooserTitle: String) {
        val uri = withContext(Dispatchers.IO) { writeFile(context, ShareCodec.encodeFile(cards)) }
        val intent = Intent(Intent.ACTION_SEND)
            .setType(MIME_TYPE)
            .putExtra(Intent.EXTRA_STREAM, uri)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        intent.clipData = ClipData.newRawUri(null, uri)
        val chooser = Intent.createChooser(intent, chooserTitle)
            .putExtra(Intent.EXTRA_EXCLUDE_COMPONENTS, arrayOf(ComponentName(context, MainActivity::class.java)))
        context.startActivity(chooser)
    }

    private fun writeFile(context: Context, json: String): Uri {
        val now = System.currentTimeMillis()
        val root = File(context.cacheDir, "shared")
        // The receiving app may still be reading a file shared a moment ago.
        root.listFiles()?.filter { now - it.lastModified() > KEEP_MILLIS }?.forEach { it.deleteRecursively() }
        val folder = File(root, now.toString()).apply { mkdirs() }
        val file = File(folder, "vernostni-karta-sdileni-${LocalDate.now()}.json")
        file.writeText(json)
        return FileProvider.getUriForFile(context, "${context.packageName}.share", file)
    }
}
