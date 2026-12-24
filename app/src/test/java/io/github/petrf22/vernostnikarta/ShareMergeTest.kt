package io.github.petrf22.vernostnikarta

import io.github.petrf22.vernostnikarta.data.CardEntity
import io.github.petrf22.vernostnikarta.share.ShareCard
import io.github.petrf22.vernostnikarta.share.ShareMerge
import org.junit.Assert.assertEquals
import org.junit.Test

class ShareMergeTest {
    private val existing = listOf(CardEntity(id = 1, uuid = "a", name = "Moje", code = "123", format = "EAN_8", color = 0))

    private fun card(uuid: String, code: String, format: String = "EAN_8") =
        ShareCard(uuid = uuid, name = "X", code = code, barcodeFormat = format)

    private fun new(vararg cards: ShareCard) = ShareMerge.newIndices(existing, cards.toList())

    @Test
    fun knownUuidOrCodeIsNotNew() {
        assertEquals(setOf(2), new(card("a", "999"), card("b", "123"), card("c", "456")))
    }

    @Test
    fun sameCodeInAnotherFormatIsNew() {
        assertEquals(setOf(0), new(card("b", "123", "CODE_128")))
    }

    @Test
    fun repeatedCardsCountOnce() {
        assertEquals(setOf(0), new(card("b", "1"), card("b", "2"), card("c", "1")))
    }

    @Test
    fun cardsWithoutUuidAreToldApartByCode() {
        assertEquals(setOf(0, 1), new(card("", "1"), card("", "2"), card("", "2")))
    }
}
