package io.github.petrf22.vernostnikarta

import io.github.petrf22.vernostnikarta.stores.StoreCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

class StoreCatalogTest {
    private fun countries(network: String?, tag: String) =
        StoreCatalog.countriesFor(network, Locale.forLanguageTag(tag))

    @Test
    fun networkGoesBeforeTheLanguage() {
        assertEquals(listOf("DE", "CZ"), countries("DE", "cs"))
        assertEquals(listOf("SK"), countries("SK", "sk-SK"))
    }

    @Test
    fun withoutAKnownNetworkTheLanguageDecides() {
        assertEquals(listOf("CZ"), countries(null, "cs"))
        assertEquals(listOf("CZ"), countries("JP", "cs"))
        assertEquals(listOf("AT", "DE", "CH"), countries(null, "de-AT"))
        assertEquals(listOf("GB", "IE", "US"), countries(null, "ja"))
    }

    @Test
    fun everyAppLanguageHasStores() {
        val expected = mapOf(
            "en" to "GB", "cs" to "CZ", "sk" to "SK", "pl" to "PL", "hu" to "HU",
            "ro" to "RO", "de" to "DE", "es" to "ES", "fr" to "FR",
        )
        expected.forEach { (language, country) -> assertEquals(country, countries(null, language).first()) }
    }

    @Test
    fun browsingDoesNotRepeatStoresOfTheFirstCountry() {
        val groups = StoreCatalog.browse(listOf("DE", "CZ"))
        assertEquals(listOf("DE", "CZ"), groups.map { it.first })
        assertTrue("Lidl" in groups[0].second)
        assertTrue("Lidl" !in groups[1].second)
        assertTrue("Albert" in groups[1].second)
    }

    @Test
    fun noCountryListsAStoreTwice() {
        StoreCatalog.stores.forEach { (country, stores) ->
            assertEquals(country, stores, StoreCatalog.browse(listOf(country)).single().second)
        }
    }

    @Test
    fun suggestIgnoresCaseDiacriticsAndPunctuation() {
        assertEquals("Żabka", StoreCatalog.suggest(listOf("CZ"), "zab").first())
        assertEquals("H&M", StoreCatalog.suggest(listOf("CZ"), "hm").first())
        assertEquals("Dr. Max", StoreCatalog.suggest(listOf("CZ"), "drmax").first())
        assertTrue(StoreCatalog.suggest(listOf("CZ"), "xyzxyz").isEmpty())
        assertTrue(StoreCatalog.suggest(listOf("CZ"), "&").isNotEmpty())
        assertTrue(StoreCatalog.suggest(listOf("CZ"), " ").isEmpty())
    }

    @Test
    fun suggestPrefersTheGivenCountries() {
        assertEquals("Tesco", StoreCatalog.suggest(listOf("CZ"), "tes").first())
        assertEquals("Tesco Clubcard", StoreCatalog.suggest(listOf("GB"), "tes").first())
    }
}
