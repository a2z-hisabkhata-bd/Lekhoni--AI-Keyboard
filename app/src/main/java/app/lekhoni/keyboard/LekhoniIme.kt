package app.lekhoni.keyboard

import android.inputmethodservice.InputMethodService
import android.text.InputType
import android.view.View
import android.view.WindowInsets
import android.view.inputmethod.EditorInfo
import android.widget.*
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import kotlin.concurrent.thread

class LekhoniIme : InputMethodService() {
    private var bangla = true
    private var caps = false
    private var symbols = false
    private var buf = ""
    private var session = 0
    private lateinit var root: LinearLayout
    private lateinit var status: TextView
    private var apply: (() -> Unit)? = null

    override fun onCreateInputView(): View {
        root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        root.setOnApplyWindowInsetsListener { view, insets ->
            val bottom = if (android.os.Build.VERSION.SDK_INT >= 30)
                insets.getInsets(WindowInsets.Type.navigationBars()).bottom else 0
            view.setPadding(0, 0, 0, bottom)
            insets
        }
        draw()
        return root
    }

    override fun onStartInput(info: EditorInfo?, restarting: Boolean) {
        super.onStartInput(info, restarting)
        buf = ""; session++; apply = null
        if (::status.isInitialized) status.text = ""
    }

    override fun onUpdateSelection(a: Int, b: Int, s: Int, e: Int, cs: Int, ce: Int) {
        super.onUpdateSelection(a, b, s, e, cs, ce)
        if (buf.isNotEmpty() && (s != ce || e != ce)) finish()
    }

    private fun secret(): Boolean {
        val t = currentInputEditorInfo?.inputType ?: return false
        val cls = t and InputType.TYPE_MASK_CLASS
        val va = t and InputType.TYPE_MASK_VARIATION
        return (cls == InputType.TYPE_CLASS_TEXT && va in listOf(
            InputType.TYPE_TEXT_VARIATION_PASSWORD, InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD,
            InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD)) ||
            (cls == InputType.TYPE_CLASS_NUMBER && va == InputType.TYPE_NUMBER_VARIATION_PASSWORD)
    }

    private fun finish() { currentInputConnection?.finishComposingText(); buf = "" }

    private fun type(ch: String) {
        val ic = currentInputConnection ?: return
        if (bangla && !symbols && !secret() && ch[0].isLetter()) {
            buf += ch
            ic.setComposingText(Phonetic.convert(buf), 1)
        } else {
            finish()
            ic.commitText(if (bangla && ch[0] in '0'..'9') "০১২৩৪৫৬৭৮৯"[ch[0] - '0'].toString() else ch, 1)
        }
    }

    private fun delete() {
        val ic = currentInputConnection ?: return
        if (buf.isNotEmpty()) {
            buf = buf.dropLast(1)
            ic.setComposingText(Phonetic.convert(buf), 1)
        } else if (!ic.getSelectedText(0).isNullOrEmpty()) ic.commitText("", 1)
        else sendDownUpKeyEvents(android.view.KeyEvent.KEYCODE_DEL)
    }

    private fun row(parent: LinearLayout = root) = LinearLayout(this).also { parent.addView(it) }

    private fun key(row: LinearLayout, label: String, weight: Float = 1f, action: () -> Unit) {
        row.addView(Button(this).apply {
            text = label; isAllCaps = false; textSize = 17f
            minWidth = 0; minimumWidth = 0; setPadding(0, 0, 0, 0)
            setOnClickListener { action() }
        }, LinearLayout.LayoutParams(0, (52 * resources.displayMetrics.density).toInt(), weight))
    }

    private fun draw() {
        root.removeAllViews()
        val ai = row()
        key(ai, "বানান ঠিক") { ask("fix") }
        key(ai, "ভদ্র") { ask("polite") }
        key(ai, "অনুবাদ") { ask("translate") }
        key(ai, "বাকিটা") { ask("continue") }
        status = TextView(this).apply {
            setPadding(24, 8, 24, 8); maxLines = 4; textSize = 15f
            setOnClickListener { apply?.invoke(); apply = null; text = "" }
        }
        root.addView(status)
        val rows = if (symbols) listOf("1234567890", "@#৳%&-+()", ",?!\"';:/")
            else listOf("qwertyuiop", "asdfghjkl", "zxcvbnm")
        rows.forEachIndexed { n, letters ->
            val r = row()
            if (n == 2) key(r, "⇧", 1.5f) { caps = !caps; draw() }
            for (l in letters) {
                val s = if (caps && !symbols) l.uppercase() else l.toString()
                key(r, s) { type(s); if (caps) { caps = false; draw() } }
            }
            if (n == 2) key(r, "⌫", 1.5f) { delete() }
        }
        val r = row()
        key(r, if (symbols) "abc" else "১২৩", 1.5f) { finish(); symbols = !symbols; draw() }
        key(r, if (bangla) "বাংলা" else "EN", 1.5f) { finish(); bangla = !bangla; draw() }
        key(r, "স্পেস", 4f) { type(" ") }
        key(r, if (bangla) "।" else ".") { type(if (bangla) "।" else ".") }
        key(r, "↵", 1.5f) { finish(); sendKeyChar('\n') }
    }

    private fun ask(task: String) {
        val ic = currentInputConnection ?: return
        finish(); apply = null
        if (secret()) { status.text = "পাসওয়ার্ডের ঘরে এআই বন্ধ"; return }
        if (!getSharedPreferences("lekhoni", MODE_PRIVATE).getBoolean("consent", false)) {
            status.text = "লেখনী অ্যাপ খুলে আগে এআই ব্যবহারের সম্মতি দিন"; return
        }
        val selected = ic.getSelectedText(0)?.toString().orEmpty()
        val before = ic.getTextBeforeCursor(2000, 0)?.toString().orEmpty()
        val after = ic.getTextAfterCursor(2000, 0)?.toString().orEmpty()
        if (selected.isEmpty() && (before.length >= 2000 || after.length >= 2000)) {
            status.text = "লেখা বড়, একটি অংশ বেছে নিন"; return
        }
        val text = selected.ifEmpty { before + after }
        if (text.isBlank()) { status.text = "আগে কিছু লিখুন"; return }
        val mine = ++session
        status.text = "এআই লিখছে…"
        thread {
            val result = runCatching {
                val con = URL(BuildConfig.AI_URL).openConnection() as HttpURLConnection
                con.requestMethod = "POST"; con.doOutput = true
                con.connectTimeout = 10000; con.readTimeout = 30000
                con.setRequestProperty("Content-Type", "application/json")
                con.outputStream.use { it.write(JSONObject().put("task", task).put("text", text).toString().toByteArray()) }
                JSONObject(con.inputStream.bufferedReader().use { it.readText() }).getString("result")
            }
            root.post {
                if (mine != session) return@post
                result.onFailure { status.text = "এআই সাড়া দেয়নি, ইন্টারনেট দেখে আবার চেষ্টা করুন" }
                result.onSuccess { out ->
                    status.text = "বসাতে চাপুন: $out"
                    apply = apply@{
                        val now = currentInputConnection ?: return@apply
                        val same = now.getSelectedText(0)?.toString().orEmpty() == selected &&
                            now.getTextBeforeCursor(2000, 0)?.toString().orEmpty() == before
                        if (!same) return@apply
                        if (task == "continue") {
                            now.commitText(if (selected.isEmpty()) " $out" else "$selected $out", 1)
                        } else {
                            if (selected.isEmpty()) now.deleteSurroundingText(before.length, after.length)
                            now.commitText(out, 1)
                        }
                    }
                }
            }
        }
    }
}
