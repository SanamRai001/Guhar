package org.distresssos

import android.Manifest.permission.*
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.text.InputType
import android.widget.*

class MainActivity : Activity() {
    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        val number = EditText(this).apply {
            hint = "SOS contacts with country code, comma separated"
            inputType = InputType.TYPE_CLASS_PHONE
            setText(Sos.contact(context))
        }
        fun button(label: String, action: () -> Unit) =
            Button(this).apply { text = label; setOnClickListener { action() } }
        val service = Intent(this, ListenService::class.java)

        val prefs = getSharedPreferences("sos", 0)
        val test = CheckBox(this).apply {
            text = "Test mode (messages start with [TEST])"
            isChecked = prefs.getBoolean("test", false)
            setOnCheckedChangeListener { _, on -> prefs.edit().putBoolean("test", on).apply() }
        }
        val label = EditText(this).apply { hint = "Rule, e.g. Take medicine / Reach home" }
        val who = EditText(this).apply {
            hint = "Who to tell (number)"; inputType = InputType.TYPE_CLASS_PHONE
        }

        val screen = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            fitsSystemWindows = true
            setPadding(48, 48, 48, 48)
            addView(button("SEND SOS NOW") { Sos.alert(context, "SOS: I pressed the emergency button.") })
            val call = button("Call emergency") { startActivity(Country.dial(Country.police(context))) }
            fun showNumber() {
                val e = Numbers.forCountry(Country.code(context))
                call.text = "Call police: ${Country.police(context)} ${Country.code(context)}" +
                    (e?.let { " (ambulance ${it.ambulance}, fire ${it.fire})" } ?: " - please check this number")
            }
            showNumber()
            Country.refresh(context) { runOnUiThread { showNumber() } }
            addView(call)
            addView(button("Settings") { startActivity(Intent(context, SettingsActivity::class.java)) })
            addView(number)
            addView(test)
            addView(button("Save and start") {
                getSharedPreferences("sos", 0).edit()
                    .putString("contact", number.text.toString().trim()).apply()
                val needed = arrayOf(RECORD_AUDIO, SEND_SMS, ACCESS_FINE_LOCATION)
                if (needed.all { checkSelfPermission(it) == PackageManager.PERMISSION_GRANTED }
                    && Sos.contact(context).isNotBlank()) startForegroundService(service)
                else {
                    requestPermissions(needed + ACCESS_COARSE_LOCATION + POST_NOTIFICATIONS, 1)
                    Toast.makeText(context, "Add a number, allow access, tap again", Toast.LENGTH_LONG).show()
                }
            })
            addView(button("Allow running in background") {
                startActivity(Intent(android.provider.Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                    android.net.Uri.parse("package:$packageName")))
            })
            addView(button("I'm safe") { Sos.send(context, "I'm safe. The earlier SOS can be ignored.") })
            addView(button("Stop") {
                prefs.edit().putBoolean("want", false).apply()
                stopService(service)
            })
            addView(label)
            addView(who)
            addView(button("Choose time and add daily rule") {
                val name = label.text.toString().replace("|", " ").trim()
                val to = who.text.toString().replace("|", "").trim()
                if (name.isEmpty() || to.isEmpty() || checkSelfPermission(SEND_SMS) != PackageManager.PERMISSION_GRANTED) {
                    requestPermissions(arrayOf(SEND_SMS, POST_NOTIFICATIONS), 2)
                    Toast.makeText(context, "Fill both boxes, allow access, try again", Toast.LENGTH_LONG).show()
                } else android.app.TimePickerDialog(context, { _, h, m ->
                    Rules.add(context, Rule((System.currentTimeMillis() % 1_000_000).toInt(), name, h, m, to))
                    Sos.send(context, "I added you to my Guhar rule \"$name\". You get a text if I don't confirm it.", to)
                    recreate()
                }, 20, 0, true).show()
            })
            Rules.all(context).forEach { r ->
                addView(button("%02d:%02d %s -> %s (tap to delete)".format(r.hour, r.minute, r.label, r.contact)) {
                    Rules.delete(context, r); recreate()
                })
            }
        }
        setContentView(ScrollView(this).apply { addView(screen) })
    }
}
