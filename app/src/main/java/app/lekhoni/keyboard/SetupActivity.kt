package app.lekhoni.keyboard

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.view.inputmethod.InputMethodManager
import android.widget.*

class SetupActivity : Activity() {
    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; fitsSystemWindows = true; setPadding(48, 48, 48, 48)
        }
        fun button(t: String, f: () -> Unit) = box.addView(Button(this).apply { text = t; setOnClickListener { f() } })
        button("১. কিবোর্ড চালু করুন") { startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS)) }
        button("২. লেখনী বেছে নিন") { getSystemService(InputMethodManager::class.java).showInputMethodPicker() }
        val prefs = getSharedPreferences("lekhoni", MODE_PRIVATE)
        box.addView(CheckBox(this).apply {
            text = "আমি এআই বাটন চাপলে ঘরের লেখা লেখনীর সার্ভার ও Anthropic-এর কাছে পাঠাতে রাজি।"
            isChecked = prefs.getBoolean("consent", false)
            setOnCheckedChangeListener { _, on -> prefs.edit().putBoolean("consent", on).apply() }
        })
        box.addView(EditText(this).apply { hint = "এখানে লিখে পরীক্ষা করুন" })
        setContentView(ScrollView(this).apply { addView(box) })
    }
}
