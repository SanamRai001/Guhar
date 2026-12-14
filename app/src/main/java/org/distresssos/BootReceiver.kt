package org.distresssos

import android.app.*
import android.content.*

/** Android 14+ blocks starting the microphone at boot, so ask the user to tap. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(c: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED &&
            intent.action != Intent.ACTION_MY_PACKAGE_REPLACED) return
        Rules.restore(c)
        if (Sos.contact(c).isBlank()) return
        val nm = c.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel("boot", "Restart reminder", NotificationManager.IMPORTANCE_HIGH))
        val open = PendingIntent.getActivity(c, 0, Intent(c, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE)
        nm.notify(2, Notification.Builder(c, "boot")
            .setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .setContentTitle("Guhar is NOT listening")
            .setContentText("Tap, then press Save and start")
            .setContentIntent(open).setAutoCancel(true).build())
    }
}
