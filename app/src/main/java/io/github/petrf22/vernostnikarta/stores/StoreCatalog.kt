package io.github.petrf22.vernostnikarta.stores

import io.github.petrf22.vernostnikarta.util.matchRank
import io.github.petrf22.vernostnikarta.util.normalizeForSearch
import java.util.Locale

/**
 * Well-known chains with a loyalty card or app, offered as the name of a new card. Works offline.
 * Names only — no logos. The order within a country is roughly how common the cards are.
 */
object StoreCatalog {
    private const val MAX_MATCHES = 12

    /** Key: ISO 3166 country code. */
    val stores: Map<String, List<String>> = mapOf(
        "CZ" to listOf(
            "Albert", "Billa", "Tesco", "Lidl", "Kaufland", "Penny", "dm", "Teta", "Rossmann", "Dr. Max", "BENU",
            "Globus", "COOP", "Makro", "IKEA", "JYSK", "Decathlon", "Sportisimo", "H&M", "Deichmann", "CCC", "OBI",
            "Hornbach", "Bauhaus", "Mountfield", "Datart", "Sephora", "FAnn", "Yves Rocher", "Knihy Dobrovský",
            "Luxor", "Super zoo", "Orlen", "Shell", "MOL", "OMV",
        ),
        "SK" to listOf(
            "Tesco", "Billa", "Lidl", "Kaufland", "COOP Jednota", "dm", "Teta", "Dr. Max", "BENU", "Terno", "Kraj",
            "Fresh", "Metro", "101 Drogerie", "IKEA", "JYSK", "Decathlon", "Sportisimo", "H&M", "Deichmann", "CCC",
            "OBI", "Hornbach", "Nay", "Martinus", "Panta Rhei", "FAnn", "Yves Rocher", "Slovnaft", "OMV", "Shell",
        ),
        "PL" to listOf(
            "Biedronka", "Lidl", "Żabka", "Kaufland", "Rossmann", "Carrefour", "Auchan", "Dino", "Stokrotka",
            "Makro", "Hebe", "Super-Pharm", "Sephora", "Douglas", "IKEA", "JYSK", "Decathlon", "H&M", "CCC",
            "Deichmann", "Castorama", "Leroy Merlin", "OBI", "Media Markt", "Empik", "Smyk", "Orlen", "BP", "Shell",
        ),
        "HU" to listOf(
            "Tesco", "Lidl", "SPAR", "Aldi", "Penny", "Auchan", "dm", "Rossmann", "Müller", "CBA", "Coop", "Metro",
            "BENU", "IKEA", "JYSK", "Decathlon", "H&M", "Deichmann", "CCC", "OBI", "Praktiker", "Media Markt",
            "Libri", "Líra", "Douglas", "MOL", "OMV", "Shell",
        ),
        "RO" to listOf(
            "Kaufland", "Lidl", "Carrefour", "ZECE", "Mega Image", "Auchan", "Penny", "Profi", "Selgros", "Metro",
            "dm", "Catena", "Dr. Max", "Help Net", "Sensiblu", "IKEA", "JYSK", "Decathlon", "H&M", "Deichmann",
            "CCC", "Dedeman", "Leroy Merlin", "Hornbach", "Altex", "Cărturești", "Sephora", "Douglas", "Petrom",
            "OMV", "MOL", "Rompetrol",
        ),
        "DE" to listOf(
            "Payback", "Lidl", "REWE", "Edeka", "Kaufland", "Penny", "Netto", "dm", "Rossmann", "Müller", "Globus",
            "Metro", "Douglas", "IKEA", "JYSK", "Decathlon", "H&M", "Deichmann", "C&A", "OBI", "Hornbach",
            "Bauhaus", "toom", "Media Markt", "Saturn", "Thalia", "Fressnapf", "Aral", "Shell",
        ),
        "AT" to listOf(
            "jö Bonus Club", "Billa", "SPAR", "Interspar", "Hofer", "Lidl", "Penny", "dm", "Bipa", "Müller", "Metro",
            "Douglas", "IKEA", "JYSK", "Decathlon", "H&M", "Deichmann", "Hervis", "Intersport", "OBI", "Hornbach",
            "Bauhaus", "XXXLutz", "Media Markt", "Thalia", "Libro", "Fressnapf", "OMV", "Shell",
        ),
        "CH" to listOf(
            "Migros Cumulus", "Coop Supercard", "Lidl", "Aldi", "Denner", "SPAR", "Volg", "Manor", "Müller", "IKEA",
            "JYSK", "Decathlon", "H&M", "Ochsner Sport", "Jumbo", "Hornbach", "Bauhaus", "Media Markt",
            "Interdiscount", "Orell Füssli", "Payot", "Fressnapf", "Qualipet",
        ),
        "ES" to listOf(
            "Carrefour", "Lidl", "Dia", "Alcampo", "Consum", "Eroski", "El Corte Inglés", "Caprabo", "BM", "Gadis",
            "Druni", "Primor", "Sephora", "Douglas", "IKEA", "Decathlon", "H&M", "Leroy Merlin", "MediaMarkt",
            "Fnac", "Casa del Libro", "Kiwoko", "Repsol", "Moeve", "BP",
        ),
        "FR" to listOf(
            "Carrefour", "E.Leclerc", "Intermarché", "Super U", "Auchan", "Monoprix", "Franprix", "Lidl", "Picard",
            "Biocoop", "Sephora", "Nocibé", "Marionnaud", "Yves Rocher", "IKEA", "Decathlon", "Intersport", "H&M",
            "Leroy Merlin", "Castorama", "Fnac", "Darty", "Boulanger", "Cultura", "TotalEnergies",
        ),
        "GB" to listOf(
            "Tesco Clubcard", "Nectar", "Boots", "Lidl", "Sainsbury's", "Asda", "Morrisons", "Waitrose", "Co-op",
            "Iceland", "M&S", "Superdrug", "Holland & Barrett", "IKEA", "Decathlon", "H&M", "B&Q", "Waterstones",
            "Pets at Home", "Costa Coffee", "Shell", "BP",
        ),
        "IE" to listOf(
            "Tesco Clubcard", "SuperValu", "Dunnes Stores", "Lidl", "Centra", "SPAR", "Boots", "Holland & Barrett",
            "IKEA", "Decathlon", "H&M", "Woodie's", "Eason", "Applegreen", "Circle K",
        ),
        "US" to listOf(
            "Kroger", "Safeway", "Albertsons", "Costco", "Sam's Club", "Target", "CVS", "Walgreens", "Sephora",
            "Ulta Beauty", "Best Buy", "Barnes & Noble", "PetSmart", "Petco", "IKEA", "H&M", "Shell", "Exxon",
        ),
    )

    private val countriesByLanguage = mapOf(
        "cs" to listOf("CZ"),
        "sk" to listOf("SK"),
        "pl" to listOf("PL"),
        "hu" to listOf("HU"),
        "ro" to listOf("RO"),
        "de" to listOf("DE", "AT", "CH"),
        "es" to listOf("ES"),
        "fr" to listOf("FR"),
        "en" to listOf("GB", "IE", "US"),
    )

    /**
     * Countries whose stores to offer, the best guess first: where the phone is, the region of the
     * [locale], then the countries where its language is spoken. Never empty.
     */
    fun countriesFor(networkCountry: String?, locale: Locale): List<String> =
        (listOfNotNull(networkCountry, locale.country) + countriesByLanguage[locale.language].orEmpty())
            .filter { it in stores }
            .distinct()
            .ifEmpty { countriesByLanguage.getValue("en") }

    /** Everything to offer before the user types: country to its stores, without repeating a store. */
    fun browse(countries: List<String>): List<Pair<String, List<String>>> {
        val seen = mutableSetOf<String>()
        return countries.map { country -> country to stores[country].orEmpty().filter { seen.add(compact(it)) } }
            .filter { it.second.isNotEmpty() }
    }

    /**
     * Stores matching [query], ignoring case, diacritics and punctuation ("hm" finds "H&M").
     * Better matches first, then stores of [countries], then the rest of the world.
     */
    fun suggest(countries: List<String>, query: String): List<String> {
        val q = normalizeForSearch(query)
        if (q.isEmpty()) return emptyList()
        val compactQuery = compact(query)
        return browse((countries + stores.keys).distinct())
            .flatMap { it.second }
            .mapNotNull { name ->
                val rank = matchRank(normalizeForSearch(name), q)
                    ?: if (compactQuery.isNotEmpty() && compact(name).startsWith(compactQuery)) 1 else null
                rank?.let { it to name }
            }
            .sortedBy { it.first }
            .map { it.second }
            .take(MAX_MATCHES)
    }

    private fun compact(name: String): String = normalizeForSearch(name).filter { it.isLetterOrDigit() }
}
