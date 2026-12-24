package io.github.petrf22.vernostnikarta

import io.github.petrf22.vernostnikarta.backup.BackupCard
import io.github.petrf22.vernostnikarta.backup.BackupCodec
import io.github.petrf22.vernostnikarta.backup.BackupException
import io.github.petrf22.vernostnikarta.backup.BackupFile
import io.github.petrf22.vernostnikarta.backup.BackupUsage
import io.github.petrf22.vernostnikarta.barcode.BarcodeRenderer
import io.github.petrf22.vernostnikarta.barcode.CodeFormat
import io.github.petrf22.vernostnikarta.data.CardEntity
import io.github.petrf22.vernostnikarta.share.Base45
import io.github.petrf22.vernostnikarta.share.IncomingCards
import io.github.petrf22.vernostnikarta.share.ShareCard
import io.github.petrf22.vernostnikarta.share.ShareCodec
import io.github.petrf22.vernostnikarta.share.toShareCard
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.util.zip.Deflater
import java.util.zip.DeflaterOutputStream
import kotlin.random.Random

class ShareCodecTest {
    private val cards = listOf(
        ShareCard("a-1", "Žabka „u nádraží“", "rodinná", "2401234567890", "EAN_13", "#008C45"),
        ShareCard("a-2", "GS1", "", "010950110153000310AB123\u001d17251231", "GS1_128", "#112233"),
    )

    private fun manyCards(count: Int): List<ShareCard> {
        val random = Random(1)
        return List(count) {
            ShareCard("", "Obchod $it", "", random.nextLong(1_000_000_000_000, 9_999_999_999_999).toString(), "EAN_13", "#%06X".format(random.nextInt(0xFFFFFF)))
        }
    }

    @Test
    fun fileRoundTrip() {
        assertEquals(IncomingCards(cards), ShareCodec.decodeFile(ShareCodec.encodeFile(cards)))
    }

    @Test
    fun qrRoundTripKeepsAllButUuid() {
        val text = ShareCodec.encodeQr(cards)!!
        assertTrue(ShareCodec.isShareCode(text))
        assertEquals(IncomingCards(cards.map { it.copy(uuid = "") }), ShareCodec.decodeQr(text))
    }

    @Test
    fun noteIsSharedOnlyOnRequestAndUsageNever() {
        val entity = CardEntity(
            id = 1, uuid = "u", name = "Lidl", note = "tajne", code = "123", format = "CODE_128",
            color = 0xFF0050AA.toInt(), position = 4, createdAt = 777_001, viewCount = 777_002, lastViewedAt = 777_003,
        )
        assertEquals("tajne", entity.toShareCard(includeNote = true).note)
        val file = ShareCodec.encodeFile(listOf(entity.toShareCard(includeNote = false)))
        for (secret in listOf("tajne", "777", "position", "viewCount", "usages")) assertFalse(secret, file.contains(secret))
    }

    @Test
    fun tooManyCardsDoNotFitIntoQr() {
        assertNull(ShareCodec.encodeQr(manyCards(200)))
    }

    /** What the sender's screen shows must be readable by the scanner, even at the size limit. */
    @Test
    fun largestQrReadsBack() {
        val count = (1..200).last { ShareCodec.encodeQr(manyCards(it)) != null }
        println("Cards in the largest QR: $count")
        assertTrue("$count", count >= 10)
        val text = ShareCodec.encodeQr(manyCards(count))!!
        assertEquals(text to CodeFormat.QR_CODE, readBack(text, CodeFormat.QR_CODE))
        // Version 20 at most, i.e. 97 modules.
        val full = "VKARTA1:" + "A".repeat(ShareCodec.MAX_QR_LENGTH - 8)
        assertEquals(97, BarcodeRenderer.encode(full, CodeFormat.QR_CODE)!!.width)
    }

    @Test
    fun sharedFileIsNotABackup() {
        assertThrows(BackupException::class.java) { BackupCodec.decode(ShareCodec.encodeFile(cards)) }
    }

    @Test
    fun backupGivesItsCardsOnly() {
        val backup = BackupCodec.encode(
            BackupFile(
                BackupCodec.FORMAT, BackupCodec.VERSION,
                cards = listOf(
                    BackupCard("b", "Druhá", "", "2", "EAN_8", "#000000", position = 1),
                    BackupCard("a", "První", "n", "1", "EAN_8", "#FFFFFF", usages = listOf(BackupUsage(1.0, 2.0, 3))),
                ),
            ),
        )
        val incoming = ShareCodec.decodeFile(backup)
        assertTrue(incoming.fromBackup)
        assertEquals(listOf("První", "Druhá"), incoming.cards.map { it.name })
    }

    @Test
    fun badFilesAreRejected() {
        val valid = ShareCodec.encodeFile(cards)
        val bad = listOf(
            "", "hello", "[]", "{}", valid.dropLast(10),
            valid.replace("\"version\": 1", "\"version\": 2"),
            valid.replace(ShareCodec.FORMAT, "something-else"),
            ShareCodec.encodeFile(emptyList()),
        )
        for (text in bad) assertThrows(text, BackupException::class.java) { ShareCodec.decodeFile(text) }
    }

    @Test
    fun badCodesAreRejected() {
        val valid = ShareCodec.encodeQr(cards)!!
        val bad = listOf("", "123", "VKARTA1:", "VKARTA1:abc", "VKARTA1::::", valid.dropLast(9), valid.replace("VKARTA1", "VKARTA2"))
        for (text in bad) assertThrows(text, BackupException::class.java) { ShareCodec.decodeQr(text) }
        assertTrue(ShareCodec.isShareCode("VKARTA2:X"))
        assertFalse(ShareCodec.isShareCode("https://example.com/VKARTA1:"))
    }

    @Test
    fun compressionBombIsRejected() {
        val out = ByteArrayOutputStream()
        DeflaterOutputStream(out, Deflater(9, true)).use { stream -> repeat(8) { stream.write(ByteArray(1024 * 1024) { ' '.code.toByte() }) } }
        val error = assertThrows(BackupException::class.java) { ShareCodec.decodeQr("VKARTA1:" + Base45.encode(out.toByteArray())) }
        assertEquals("Too much data", error.cause?.message)
    }

    @Test
    fun unusableCardsAreDropped() {
        val good = cards[0]
        val file = ShareCodec.encodeFile(
            listOf(good, good.copy(name = " "), good.copy(code = ""), good.copy(note = "x".repeat(20_000)), good.copy(barcodeFormat = "FUTURE")),
        )
        assertEquals(listOf(good, good.copy(barcodeFormat = "QR_CODE")), ShareCodec.decodeFile(file).cards)
    }

    @Test
    fun base45MatchesRfc9285() {
        assertEquals("BB8", Base45.encode("AB".toByteArray()))
        assertEquals("%69 VD92EX0", Base45.encode("Hello!!".toByteArray()))
        assertArrayEquals("ietf!".toByteArray(), Base45.decode("QED8WEX0"))
        for (bad in listOf("A", "GGW", ":::", "ab8")) {
            assertNotNull(assertThrows(bad, IllegalArgumentException::class.java) { Base45.decode(bad) })
        }
    }
}
