package org.distresssos

import android.app.*
import android.content.*
import android.os.Build
import android.telephony.SmsManager

/** Sends one SMS, reports the result and retries up to MAX_TRIES. */
object Delivery {
    const val MAX_TRIES = 4

    fun send(c: Context, number: String, text: String, attempt: Int = 1) {
        val id = System.nanoTime().toInt()
        val result = PendingIntent.getBroadcast(c, id, intent(c, "SENT", number, text, attempt),
            PendingIntent.FLAG_IMMUTABLE)
        try {
            val sms = if (Build.VERSION.SDK_INT >= 31) c.getSystemService(SmsManager::class.java)
                      else @Suppress("DEPRECATION") SmsManager.getDefault()
            val parts = sms.divideMessage(text)
            sms.sendMultipartTextMessage(number, null, parts, ArrayList(parts.map { result }), null)
        } catch (e: Exception) {
            failed(c, number, text, attempt)
        }
    }

    fun intent(c: Context, action: String, number: String, text: String, attempt: Int) =
        Intent(c, DeliveryReceiver::class.java).setAction(action)
            .putExtra("number", number).putExtra("text", text).putExtra("attempt", attempt)

    fun failed(c: Context, number: String, text: String, attempt: Int) {
        if (attempt >= MAX_TRIES) {
            tell(c, number.hashCode(), "NOT SENT to $number. Call them yourself.")
            return
        }
        tell(c, number.hashCode(), "Message to $number failed. Retrying.")
        val retry = PendingIntent.getBroadcast(c, System.nanoTime().toInt(),
            intent(c, "RETRY", number, text, attempt + 1), PendingIntent.FLAG_IMMUTABLE)
        Rules.alarm(c, System.currentTimeMillis() + attempt * 30_000L, retry)
    }

    fun tell(c: Context, id: Int, message: String) {
        val nm = c.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel("status", "Message status", NotificationManager.IMPORTANCE_HIGH))
        nm.notify(id, Notification.Builder(c, "status")
            .setSmallIcon(android.R.drawable.ic_dialog_alert)
            .setContentTitle("Guhar").setContentText(message).build())
    }
}

class DeliveryReceiver : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        val number = i.getStringExtra("number") ?: return
        val text = i.getStringExtra("text") ?: return
        val attempt = i.getIntExtra("attempt", 1)
        when {
            i.action == "RETRY" -> Delivery.send(c, number, text, attempt)
            resultCode == Activity.RESULT_OK ->
                Delivery.tell(c, number.hashCode(), "Message sent to $number")
            else -> Delivery.failed(c, number, text, attempt)
        }
    }
}

/** Warns the user if listening was wanted but the service has died. */
class Watchdog : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        if (!c.getSharedPreferences("sos", 0).getBoolean("want", false)) return
        if (!ListenService.alive) Delivery.tell(c, 3, "NOT listening. Open the app and start again.")
        schedule(c)
    }
    companion object {
        fun schedule(c: Context) = Rules.alarm(c, System.currentTimeMillis() + 15 * 60_000,
            PendingIntent.getBroadcast(c, 4, Intent(c, Watchdog::class.java),
                PendingIntent.FLAG_IMMUTABLE))
    }
}
