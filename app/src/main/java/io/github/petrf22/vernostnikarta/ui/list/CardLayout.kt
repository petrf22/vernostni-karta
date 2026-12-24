package io.github.petrf22.vernostnikarta.ui.list

/** Look of the cards in the list. The names are stored in the settings and in export files. */
enum class CardLayout {
    LIST,
    COMPACT,
    TILES,
    ;

    companion object {
        fun fromName(name: String?): CardLayout? = entries.firstOrNull { it.name == name }
    }
}
