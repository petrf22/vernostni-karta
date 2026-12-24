package io.github.petrf22.vernostnikarta.share

import io.github.petrf22.vernostnikarta.backup.BackupCodec
import io.github.petrf22.vernostnikarta.backup.BackupException
import io.github.petrf22.vernostnikarta.barcode.CodeFormat
import io.github.petrf22.vernostnikarta.data.CardEntity
import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.ByteArrayOutputStream
import java.util.zip.DataFormatException
import java.util.zip.Deflater
import java.util.zip.Inflater

/** Cards handed over to somebody else. Unlike a backup it never holds places, counters or settings. */
@Serializable
data class ShareFile(
    val format: String,
    val version: Int,
    val cards: List<ShareCard> = emptyList(),
)

@Serializable
data class ShareCard(
    val uuid: String = "",
    val name: String,
    val note: String = "",
    val code: String,
    val barcodeFormat: String,
    /** "#RRGGBB" */
    val color: String = "",
)

/** [ShareCard] in a QR code, where every character counts. */
@Serializable
private data class QrCard(
    @SerialName("n") val name: String,
    @SerialName("c") val code: String,
    @SerialName("f") val format: String,
    @SerialName("b") val color: String = "",
    @SerialName("t") val note: String = "",
)

/** @property fromBackup the cards were taken out of a complete backup file */
data class IncomingCards(val cards: List<ShareCard>, val fromBackup: Boolean = false)

fun CardEntity.toShareCard(includeNote: Boolean) = ShareCard(
    uuid = uuid,
    name = name,
    note = if (includeNote) note else "",
    code = code,
    barcodeFormat = format,
    color = BackupCodec.colorToHex(color),
)

object ShareCodec {
    /** Differs from [BackupCodec.FORMAT] so that no version ever restores a shared file as a backup. */
    const val FORMAT = "vernostni-karta-share"
    const val VERSION = 1

    /** Capacity of QR version 20-L in alphanumeric mode; a denser code is hard to read off a screen. */
    const val MAX_QR_LENGTH = 1249

    /** Larger files are not read at all. */
    const val MAX_FILE_BYTES = 4 * 1024 * 1024

    private const val MAX_INFLATED_BYTES = 1024 * 1024

    /** A row that does not fit into SQLite's cursor window could never be read back. */
    const val MAX_FIELD_LENGTH = 10_000

    private const val QR_PREFIX = "VKARTA$VERSION:"
    private val ANY_QR_PREFIX = Regex("^VKARTA\\d+:")

    private val fileJson = Json {
        prettyPrint = true
        encodeDefaults = true
        ignoreUnknownKeys = true
    }
    private val qrJson = Json { ignoreUnknownKeys = true }
    private val qrSerializer: KSerializer<List<QrCard>> =
        kotlinx.serialization.builtins.ListSerializer(QrCard.serializer())

    /** Whether the recipient accepts the card. The sender asks first, so that no card gets lost silently. */
    fun isShareable(card: ShareCard): Boolean = card.name.isNotBlank() && card.code.isNotBlank() &&
        listOf(card.uuid, card.name, card.note, card.code).all { it.length <= MAX_FIELD_LENGTH }

    /** @throws BackupException when the recipient would refuse the file or some of its cards */
    fun encodeFile(cards: List<ShareCard>): String {
        if (!cards.all(::isShareable)) throw BackupException("Some cards cannot be shared")
        val text = fileJson.encodeToString(ShareFile.serializer(), ShareFile(FORMAT, VERSION, cards))
        if (text.toByteArray().size > MAX_FILE_BYTES) throw BackupException("Too many cards")
        return text
    }

    /**
     * Reads a shared file, or just the cards of a complete backup.
     * @throws BackupException when the text is neither, or has no usable card
     */
    fun decodeFile(text: String): IncomingCards {
        val file = try {
            fileJson.decodeFromString(ShareFile.serializer(), text)
        } catch (e: IllegalArgumentException) {
            throw BackupException("Not a valid file", e)
        }
        if (file.format == BackupCodec.FORMAT) {
            val cards = BackupCodec.decode(text).cards.sortedBy { it.position }
                .map { ShareCard(it.uuid, it.name, it.note, it.code, it.barcodeFormat, it.color) }
            return IncomingCards(usable(cards), fromBackup = true)
        }
        if (file.format != FORMAT) throw BackupException("Unknown format: ${file.format}")
        if (file.version !in 1..VERSION) throw BackupException("Unsupported version: ${file.version}")
        return IncomingCards(usable(file.cards))
    }

    /**
     * Compressed JSON in Base45, whose alphabet QR stores most compactly.
     * @return null when the cards do not fit into one code or the recipient would refuse some of them
     */
    fun encodeQr(cards: List<ShareCard>): String? {
        if (!cards.all(::isShareable)) return null
        val short = cards.map { QrCard(it.name, it.code, it.barcodeFormat, it.color.removePrefix("#"), it.note) }
        val json = qrJson.encodeToString(qrSerializer, short)
        return (QR_PREFIX + Base45.encode(deflate(json.toByteArray()))).takeIf { it.length <= MAX_QR_LENGTH }
    }

    /**
     * True also for codes of newer versions, which [decodeQr] then refuses.
     * @param format name of a [CodeFormat]; the same text in e.g. Code 128 is an ordinary card
     */
    fun isShareCode(text: String, format: String): Boolean =
        format == CodeFormat.QR_CODE.name && ANY_QR_PREFIX.containsMatchIn(text)

    /** @throws BackupException when the text is not a code made by [encodeQr] */
    fun decodeQr(text: String): IncomingCards {
        if (!text.startsWith(QR_PREFIX)) throw BackupException("Not a supported share code")
        val cards = try {
            val json = inflate(Base45.decode(text.removePrefix(QR_PREFIX))).toString(Charsets.UTF_8)
            qrJson.decodeFromString(qrSerializer, json)
        } catch (e: IllegalArgumentException) {
            throw BackupException("Damaged share code", e)
        } catch (e: DataFormatException) {
            throw BackupException("Damaged share code", e)
        }
        return IncomingCards(
            usable(
                cards.map {
                    ShareCard(
                        name = it.name, note = it.note, code = it.code, barcodeFormat = it.format,
                        color = if (it.color.isEmpty()) "" else "#" + it.color,
                    )
                },
            ),
        )
    }

    /** The input comes from outside: drops cards that could not be shown or stored. */
    private fun usable(cards: List<ShareCard>): List<ShareCard> = cards
        .filter(::isShareable)
        .map { it.copy(barcodeFormat = (CodeFormat.fromName(it.barcodeFormat) ?: CodeFormat.QR_CODE).name) }
        .ifEmpty { throw BackupException("No cards") }

    private fun deflate(data: ByteArray): ByteArray {
        val deflater = Deflater(Deflater.BEST_COMPRESSION, true)
        try {
            deflater.setInput(data)
            deflater.finish()
            val out = ByteArrayOutputStream()
            val buffer = ByteArray(4096)
            while (!deflater.finished()) out.write(buffer, 0, deflater.deflate(buffer))
            return out.toByteArray()
        } finally {
            deflater.end()
        }
    }

    private fun inflate(data: ByteArray): ByteArray {
        val inflater = Inflater(true)
        try {
            // A raw stream may need one extra byte to finish, see Inflater(boolean).
            inflater.setInput(data + 0)
            val out = ByteArrayOutputStream()
            val buffer = ByteArray(4096)
            while (!inflater.finished()) {
                val count = inflater.inflate(buffer)
                if (count == 0 && !inflater.finished()) throw DataFormatException("Truncated data")
                out.write(buffer, 0, count)
                if (out.size() > MAX_INFLATED_BYTES) throw DataFormatException("Too much data")
            }
            return out.toByteArray()
        } finally {
            inflater.end()
        }
    }
}
