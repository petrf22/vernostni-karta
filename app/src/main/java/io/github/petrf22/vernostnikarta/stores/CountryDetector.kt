package io.github.petrf22.vernostnikarta.stores

import android.content.Context
import android.telephony.TelephonyManager

/**
 * Country of the mobile network the phone is connected to right now ("DE"), or null when there is none.
 * Needs no permission and no internet access; the value is only used to order the store names.
 */
fun networkCountry(context: Context): String? =
    context.getSystemService(TelephonyManager::class.java)
        ?.networkCountryIso
        ?.takeIf { it.isNotBlank() }
        ?.uppercase()
