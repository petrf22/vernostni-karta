package io.github.petrf22.vernostnikarta.ui.list

import io.github.petrf22.vernostnikarta.data.CardEntity
import java.text.Collator
import java.util.Locale

/** Order of the "All cards" section. The names are stored in the settings and in export files. */
enum class CardSort {
    /** Arranged by the user with drag and drop. */
    CUSTOM,
    NAME,
    MOST_USED,
    RECENT,
    ;

    companion object {
        fun fromName(name: String?): CardSort? = entries.firstOrNull { it.name == name }
    }
}

/**
 * @param cards in the custom order, which also decides between equal cards and cards never opened
 * @param locale its alphabet is used for [CardSort.NAME]
 */
fun sortCards(cards: List<CardEntity>, sort: CardSort, locale: Locale): List<CardEntity> = when (sort) {
    CardSort.CUSTOM -> cards
    CardSort.NAME -> {
        val collator = Collator.getInstance(locale)
        cards.sortedWith { a, b -> collator.compare(a.name, b.name) }
    }
    CardSort.MOST_USED -> cards.sortedByDescending { it.viewCount }
    CardSort.RECENT -> cards.sortedByDescending { it.lastViewedAt }
}
