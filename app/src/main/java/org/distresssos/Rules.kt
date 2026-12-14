package org.distresssos

import android.app.*
import android.content.*
import java.util.Calendar

data class Rule(val id: Int, val label: String, val hour: Int, val minute: Int, val contact: String)

object Rules {
    const val GRACE = 30 * 60_000L
    private fun prefs(c: Context) = c.getSharedPreferences("rules", 0)

    fun all(c: Context) = prefs(c).getStringSet("list", emptySet())!!.map {
        val p = it.split("|")
        Rule(p[0].toInt(), p[1], p[2].toInt(), p[3].toInt(), p[4])
    }.sortedBy { it.hour * 60 + it.minute }

    private fun save(c: Context, rules: List<Rule>) = prefs(c).edit().putStringSet("list",
        rules.map { "${it.id}|${it.label}|${it.hour}|${it.minute}|${it.contact}" }.toSet()).apply()

    fun add(c: Context, r: Rule) { save(c, all(c) + r); schedule(c, r) }

    fun delete(c: Context, r: Rule) {
        save(c, all(c).filter { it.id != r.id })
        val am = c.getSystemService(AlarmManager::class.java)
        am.cancel(intent(c, "REMIND", r.id)); am.cancel(intent(c, "DEADLINE", r.id))
        done(c, r.id)
    }

    private fun intent(c: Context, action: String, id: Int) = PendingIntent.getBroadcast(c, id,
        Intent(c, RuleReceiver::class.java).setAction(action).putExtra("id", id),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)

    private fun setAlarm(c: Context, at: Long, pi: PendingIntent) {
        try {
            c.getSystemService(AlarmManager::class.java)
                .setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
        } catch (e: SecurityException) {
            c.getSystemService(AlarmManager::class.java)
                .setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
        }
    }

    fun schedule(c: Context, r: Rule) {
        val t = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, r.hour); set(Calendar.MINUTE, r.minute); set(Calendar.SECOND, 0)
            if (timeInMillis <= System.currentTimeMillis()) add(Calendar.DATE, 1)
        }
        setAlarm(c, t.timeInMillis, intent(c, "REMIND", r.id))
    }

    fun start(c: Context, r: Rule) {
        val minutes = c.getSharedPreferences("sos", 0).getString("grace", "")?.toLongOrNull()
            ?.coerceIn(1, 720) ?: 30L
        val deadline = System.currentTimeMillis() + minutes * 60_000
        prefs(c).edit().putLong("due${r.id}", deadline).apply()
        setAlarm(c, deadline, intent(c, "DEADLINE", r.id))
        val nm = c.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel("rules", "Reminders", NotificationManager.IMPORTANCE_HIGH))
        nm.notify(100 + r.id, Notification.Builder(c, "rules")
            .setSmallIcon(android.R.drawable.ic_popup_reminder)
            .setContentTitle(r.label)
            .setContentText("Press Done within $minutes minutes, or your contact is told")
            .setOngoing(true)
            .addAction(Notification.Action.Builder(null, "Done", intent(c, "DONE", r.id)).build())
            .build())
    }

    fun pending(c: Context, id: Int) = prefs(c).contains("due$id")

    fun done(c: Context, id: Int) {
        prefs(c).edit().remove("due$id").apply()
        c.getSystemService(NotificationManager::class.java).cancel(100 + id)
    }

    fun restore(c: Context) = all(c).forEach {
        schedule(c, it)
        val due = prefs(c).getLong("due${it.id}", 0)
        if (due > 0) setAlarm(c, due, intent(c, "DEADLINE", it.id))
    }
}

class RuleReceiver : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        val r = Rules.all(c).firstOrNull { it.id == i.getIntExtra("id", -1) } ?: return
        when (i.action) {
            "REMIND" -> { Rules.start(c, r); Rules.schedule(c, r) }
            "DONE" -> Rules.done(c, r.id)
            "DEADLINE" -> if (Rules.pending(c, r.id)) {
                Sos.send(c, "Check on me: \"${r.label}\" was not confirmed." + Sos.where(c), r.contact)
                Rules.done(c, r.id)
            }
        }
    }
}
