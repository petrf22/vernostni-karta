package io.github.petrf22.vernostnikarta

import io.github.petrf22.vernostnikarta.data.CardEntity
import io.github.petrf22.vernostnikarta.ui.list.CardSort
import io.github.petrf22.vernostnikarta.ui.list.sortCards
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.util.Locale

class CardSortTest {
    private val czech = Locale.forLanguageTag("cs")

    private fun card(name: String, views: Int = 0, last: Long = 0) = CardEntity(
        uuid = name, name = name, code = "1", format = "CODE_128", color = 0, viewCount = views, lastViewedAt = last,
    )

    private fun names(sort: CardSort, vararg cards: CardEntity) =
        sortCards(cards.toList(), sort, czech).map { it.name }

    @Test
    fun customKeepsTheOrder() {
        assertEquals(listOf("b", "a"), names(CardSort.CUSTOM, card("b", 1, 1), card("a", 5, 5)))
    }

    @Test
    fun nameFollowsTheAlphabetOfTheLanguage() {
        assertEquals(
            listOf("Albert", "Billa", "Čedok", "dm", "Žabka"),
            names(CardSort.NAME, card("Žabka"), card("dm"), card("Čedok"), card("Billa"), card("Albert")),
        )
    }

    @Test
    fun mostUsedFirstAndTiesKeepTheCustomOrder() {
        assertEquals(
            listOf("c", "b", "a", "d"),
            names(CardSort.MOST_USED, card("b", 2), card("a", 2), card("d"), card("c", 7)),
        )
    }

    @Test
    fun recentFirstAndNeverOpenedLast() {
        assertEquals(
            listOf("c", "a", "d", "b"),
            names(CardSort.RECENT, card("d"), card("a", 9, 10), card("b"), card("c", 1, 20)),
        )
    }

    @Test
    fun unknownStoredNameIsNotASort() {
        assertNull(CardSort.fromName("SOMETHING"))
        assertNull(CardSort.fromName(null))
        assertEquals(CardSort.RECENT, CardSort.fromName("RECENT"))
    }
}
