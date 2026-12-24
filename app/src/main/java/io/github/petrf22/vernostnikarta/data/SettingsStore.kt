package io.github.petrf22.vernostnikarta.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import io.github.petrf22.vernostnikarta.ui.list.CardLayout
import io.github.petrf22.vernostnikarta.ui.list.CardSort
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "settings")

class SettingsStore(private val context: Context) {
    /** Remember where cards are used (needs the location permission as well). */
    val locationEnabled: Flow<Boolean> = context.dataStore.data.map { it[LOCATION_ENABLED] ?: false }

    /** Turn the brightness up while a card is shown. */
    val maxBrightness: Flow<Boolean> = context.dataStore.data.map { it[MAX_BRIGHTNESS] ?: true }

    /** Order of the "All cards" section. */
    val cardSort: Flow<CardSort> = context.dataStore.data.map { CardSort.fromName(it[CARD_SORT]) ?: CardSort.CUSTOM }

    /** Look of the cards in the whole list. */
    val cardLayout: Flow<CardLayout> =
        context.dataStore.data.map { CardLayout.fromName(it[CARD_LAYOUT]) ?: CardLayout.LIST }

    suspend fun setLocationEnabled(value: Boolean) {
        context.dataStore.edit { it[LOCATION_ENABLED] = value }
    }

    suspend fun setMaxBrightness(value: Boolean) {
        context.dataStore.edit { it[MAX_BRIGHTNESS] = value }
    }

    suspend fun setCardSort(value: CardSort) {
        context.dataStore.edit { it[CARD_SORT] = value.name }
    }

    suspend fun setCardLayout(value: CardLayout) {
        context.dataStore.edit { it[CARD_LAYOUT] = value.name }
    }

    private companion object {
        val LOCATION_ENABLED = booleanPreferencesKey("location_enabled")
        val MAX_BRIGHTNESS = booleanPreferencesKey("max_brightness")
        val CARD_SORT = stringPreferencesKey("card_sort")
        val CARD_LAYOUT = stringPreferencesKey("card_layout")
    }
}
