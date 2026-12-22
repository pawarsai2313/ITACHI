package com.itachi.ai

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import android.view.Gravity
import android.view.View
import android.view.inputmethod.InputMethodManager
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.widget.*
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import java.util.concurrent.Executors

class MainActivity : Activity(), TextToSpeech.OnInitListener {
    private val red = Color.rgb(229, 57, 69)
    private val bg = Color.rgb(9, 9, 13)
    private val panel = Color.rgb(22, 22, 29)
    private lateinit var messages: LinearLayout
    private lateinit var input: EditText
    private lateinit var status: TextView
    private lateinit var tts: TextToSpeech
    private val executor = Executors.newSingleThreadExecutor()
    private val history = JSONArray()
    private val prefs by lazy { getSharedPreferences("itachi", MODE_PRIVATE) }
    private val apiKey by lazy { prefs.getString("gemini_key", "") ?: "" }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        tts = TextToSpeech(this, this)
        buildUi()
        addMessage("ITACHI AI", "System online. Gemini connection ready. Add your Gemini API key in Settings to begin.", false)
    }

    private fun buildUi() {
        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setBackgroundColor(bg); setPadding(16, 18, 16, 12) }
        val header = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        val title = TextView(this).apply { text = "ITACHI AI"; textSize = 25f; typeface = Typeface.DEFAULT_BOLD; setTextColor(Color.WHITE) }
        val settings = Button(this).apply { text = "SETTINGS"; setTextColor(Color.WHITE); setBackgroundTintList(android.content.res.ColorStateList.valueOf(panel)); setOnClickListener { settingsDialog() } }
        header.addView(title, LinearLayout.LayoutParams(0, -2, 1f)); header.addView(settings)
        status = TextView(this).apply { text = "● GEMINI • READY"; textSize = 11f; setTextColor(red); setPadding(0, 5, 0, 12) }
        messages = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val scroll = ScrollView(this).apply { isFillViewport = true; addView(messages) }
        input = EditText(this).apply { hint = "Message ITACHI..."; setHintTextColor(0xff888888.toInt()); setTextColor(Color.WHITE); textSize = 16f; setPadding(14, 10, 14, 10); setBackgroundColor(panel); minLines = 1; maxLines = 4 }
        val send = Button(this).apply { text = "SEND"; setTextColor(Color.WHITE); setBackgroundTintList(android.content.res.ColorStateList.valueOf(red)); setOnClickListener { sendMessage() } }
        val mic = Button(this).apply { text = "🎙"; setTextColor(Color.WHITE); setBackgroundTintList(android.content.res.ColorStateList.valueOf(panel)); setOnClickListener { startVoice() } }
        val bottom = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL; setPadding(0, 10, 0, 0) }
        bottom.addView(input, LinearLayout.LayoutParams(0, -2, 1f)); bottom.addView(mic); bottom.addView(send)
        root.addView(header); root.addView(status); root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f)); root.addView(bottom)
        setContentView(root)
    }

    private fun addMessage(who: String, text: String, user: Boolean) {
        val card = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(14, 10, 14, 10); setBackgroundColor(if (user) 0xff29202a.toInt() else panel) }
        val label = TextView(this).apply { this.text = who; textSize = 11f; typeface = Typeface.DEFAULT_BOLD; setTextColor(red) }
        val body = TextView(this).apply { this.text = text; textSize = 15f; setTextColor(Color.WHITE); setPadding(0, 5, 0, 0) }
        card.addView(label); card.addView(body)
        val lp = LinearLayout.LayoutParams(-1, -2); lp.setMargins(0, 5, 0, 9); messages.addView(card, lp)
    }

    private fun sendMessage() {
        val prompt = input.text.toString().trim(); if (prompt.isEmpty()) return
        input.setText(""); addMessage("YOU", prompt, true)
        try { history.put(JSONObject().put("role", "user").put("parts", JSONArray().put(JSONObject().put("text", prompt)))) } catch (_: Exception) {}
        if (apiKey.isBlank()) { addMessage("ITACHI", "Open SETTINGS and save your Gemini API key first.", false); return }
        status.text = "● THINKING..."
        executor.execute {
            try {
                val endpoint = URL("https://generativelanguage.googleapis.com/v1beta/models/gemini-2.0-flash:generateContent?key=$apiKey")
                val conn = (endpoint.openConnection() as HttpURLConnection).apply { requestMethod = "POST"; connectTimeout = 20000; readTimeout = 30000; doOutput = true; setRequestProperty("Content-Type", "application/json") }
                val body = JSONObject().put("contents", history)
                conn.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
                val stream = if (conn.responseCode in 200..299) conn.inputStream else conn.errorStream
                val response = stream.bufferedReader().use { it.readText() }
                if (conn.responseCode !in 200..299) throw Exception("Gemini API error ${conn.responseCode}: $response")
                val text = JSONObject(response).getJSONArray("candidates").getJSONObject(0).getJSONObject("content").getJSONArray("parts").getJSONObject(0).getString("text")
                history.put(JSONObject().put("role", "model").put("parts", JSONArray().put(JSONObject().put("text", text))))
                runOnUiThread { status.text = "● GEMINI • ONLINE"; addMessage("ITACHI", text, false) }
            } catch (e: Exception) { runOnUiThread { status.text = "● CONNECTION ERROR"; addMessage("ITACHI", e.message ?: "Request failed", false) } }
        }
    }

    private fun settingsDialog() {
        val box = EditText(this).apply { hint = "Paste Gemini API key"; setText(prefs.getString("gemini_key", "")); setSingleLine(true); inputType = 129 }
        AlertDialogCompat.show(this, box) { key -> prefs.edit().putString("gemini_key", key.trim()).apply(); addMessage("ITACHI", "Gemini API key saved on this device.", false) }
    }

    private fun startVoice() {
        try {
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply { putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM); putExtra(RecognizerIntent.EXTRA_LANGUAGE, "en-IN"); putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak to ITACHI AI") }
            startActivityForResult(intent, 42)
        } catch (_: Exception) { addMessage("ITACHI", "Speech recognition is not available on this device.", false) }
    }
    @Deprecated("Deprecated Android callback kept for broad device compatibility")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) { super.onActivityResult(requestCode, resultCode, data); if (requestCode == 42 && resultCode == Activity.RESULT_OK) { val spoken = data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull(); if (!spoken.isNullOrBlank()) { input.setText(spoken); sendMessage() } } }
    override fun onInit(statusCode: Int) { if (statusCode == TextToSpeech.SUCCESS) tts.language = Locale("en", "IN") }
    override fun onDestroy() { tts.shutdown(); executor.shutdownNow(); super.onDestroy() }
}

private object AlertDialogCompat {
    fun show(activity: Activity, field: EditText, save: (String) -> Unit) {
        android.app.AlertDialog.Builder(activity).setTitle("Gemini API Key").setMessage("Key is stored locally on this device. Do not share it.").setView(field)
            .setPositiveButton("SAVE") { _, _ -> save(field.text.toString()) }.setNegativeButton("CANCEL", null).show()
    }
}
