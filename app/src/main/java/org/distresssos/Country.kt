package org.distresssos

import android.content.*
import android.location.Geocoder
import android.location.LocationManager
import android.net.Uri
import android.telephony.TelephonyManager
import java.util.Locale
import kotlin.concurrent.thread

object Country {
    private fun prefs(c: Context) = c.getSharedPreferences("sos", 0)

    /** Uses location first, then the mobile network. Saves the result for offline use. */
    @Suppress("DEPRECATION", "MissingPermission")
    fun refresh(c: Context, done: () -> Unit = {}) = thread {
        val fromLocation = try {
            val lm = c.getSystemService(LocationManager::class.java)
            lm.getProviders(true).mapNotNull { lm.getLastKnownLocation(it) }
                .maxByOrNull { it.time }
                ?.let { Geocoder(c, Locale.US).getFromLocation(it.latitude, it.longitude, 1) }
                ?.firstOrNull()?.countryCode
        } catch (e: Exception) { null }
        val code = fromLocation
            ?: c.getSystemService(TelephonyManager::class.java).networkCountryIso
        if (code.isNotBlank()) prefs(c).edit().putString("country", code.uppercase()).apply()
        done()
    }

    fun code(c: Context) = prefs(c).getString("country", "").orEmpty()

    /** The user's own number wins. 112 is a last-resort guess. */
    fun police(c: Context) = prefs(c).getString("override", "").orEmpty()
        .ifBlank { Numbers.forCountry(code(c))?.police ?: "112" }

    fun dial(number: String) = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$number"))
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
}
