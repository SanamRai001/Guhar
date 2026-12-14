package org.distresssos

import android.annotation.SuppressLint
import android.content.Context
import android.location.Location
import android.location.LocationManager
import android.util.Log
import androidx.core.location.LocationManagerCompat
import androidx.core.content.ContextCompat

@SuppressLint("MissingPermission")
object Sos {
    fun contact(c: Context) = c.getSharedPreferences("sos", 0).getString("contact", "").orEmpty()

    fun send(c: Context, text: String, to: String = contact(c)) {
        val test = c.getSharedPreferences("sos", 0).getBoolean("test", false)
        val body = if (test) "[TEST] $text" else text
        val numbers = to.split(",").map { it.trim() }.filter { it.isNotEmpty() }
        val allowed = c.checkSelfPermission(android.Manifest.permission.SEND_SMS) ==
            android.content.pm.PackageManager.PERMISSION_GRANTED
        if (numbers.isEmpty() || !allowed) {
            Delivery.tell(c, 5, if (numbers.isEmpty()) "NOT SENT: no contact saved."
                else "NOT SENT: SMS permission is off.")
            return
        }
        numbers.forEach { Delivery.send(c, it, body) }
    }

    private fun link(l: Location?) =
        l?.let { "https://maps.google.com/?q=${it.latitude},${it.longitude}" } ?: "location unknown"

    fun where(c: Context): String = " Last location: " + link(try {
        val lm = c.getSystemService(LocationManager::class.java)
        lm.getProviders(true).mapNotNull { lm.getLastKnownLocation(it) }.maxByOrNull { it.time }
    } catch (e: SecurityException) { null })

    fun alert(c: Context, reason: String = "SOS: possible scream detected.") {
        val lm = c.getSystemService(LocationManager::class.java)
        val last = try {
            lm.getProviders(true).mapNotNull { lm.getLastKnownLocation(it) }.maxByOrNull { it.time }
        } catch (e: SecurityException) { null }
        // Send at once, then follow with a fresh fix.
        val own = c.getSharedPreferences("sos", 0).getString("message", "").orEmpty()
        send(c, "$reason $own Please call me or get help. Last location: ${link(last)}")
        try {
            val provider = if (lm.isProviderEnabled(LocationManager.GPS_PROVIDER))
                LocationManager.GPS_PROVIDER else LocationManager.NETWORK_PROVIDER
            LocationManagerCompat.getCurrentLocation(lm, provider,
                null as android.os.CancellationSignal?, ContextCompat.getMainExecutor(c)) {
                if (it != null) send(c, "SOS update, current location: ${link(it)}")
            }
        } catch (e: Exception) {
            Log.e("SOS", "Location failed", e)
        }
    }
}
