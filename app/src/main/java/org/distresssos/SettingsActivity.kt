package org.distresssos

import android.app.Activity
import android.os.Bundle
import android.widget.*

class SettingsActivity : Activity() {
    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        val p = getSharedPreferences("sos", 0)
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; fitsSystemWindows = true
            setPadding(48, 48, 48, 48)
        }
        fun field(label: String, key: String) = EditText(this).apply {
            hint = label; setText(p.getString(key, "")); box.addView(this)
        }
        fun toggle(label: String, key: String, default: Boolean) = CheckBox(this).apply {
            text = label; isChecked = p.getBoolean(key, default); box.addView(this)
        }
        val number = field("Emergency number (blank = by country)", "override")
        val message = field("Your SOS message, e.g. medical details", "message")
        val grace = field("Minutes to confirm a reminder (default 30)", "grace")
        val falls = toggle("Fall detection (experimental)", "falls", false)
        val scream = toggle("Scream detection (experimental)", "scream", false)
        val sensitive = toggle("Higher scream sensitivity (more false alarms)", "sensitive", false)
        box.addView(Button(this).apply {
            text = "Save (restart listening to apply)"
            setOnClickListener {
                p.edit().putString("override", number.text.toString().trim())
                    .putString("message", message.text.toString().trim())
                    .putString("grace", grace.text.toString().trim())
                    .putBoolean("falls", falls.isChecked)
                    .putBoolean("scream", scream.isChecked)
                    .putBoolean("sensitive", sensitive.isChecked).apply()
                finish()
            }
        })
        setContentView(ScrollView(this).apply { addView(box) })
    }
}
