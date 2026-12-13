package com.aileen.assistant

import android.Manifest
import android.app.*
import android.content.*
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import android.view.Gravity
import android.view.View
import android.widget.*
import java.text.SimpleDateFormat
import java.util.*

class MainActivity : Activity(), TextToSpeech.OnInitListener {
    private lateinit var tts: TextToSpeech
    private lateinit var input: EditText
    private lateinit var output: TextView
    private lateinit var notes: TextView
    private var ttsReady = false
    private val prefs by lazy { getSharedPreferences("aileen", MODE_PRIVATE) }
    private val requestSpeech = 101
    private val requestAudio = 102
    private val requestNotifications = 103

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        tts = TextToSpeech(this, this)
        createNotificationChannel()
        buildScreen()
        refreshNotes()
        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), requestNotifications)
        }
    }

    private fun buildScreen() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(22, 26, 22, 18)
            setBackgroundColor(0xFFF5F2FA.toInt())
        }
        val title = TextView(this).apply {
            text = "Aileen"
            textSize = 30f
            setTextColor(0xFF33204F.toInt())
            gravity = Gravity.CENTER
        }
        val subtitle = TextView(this).apply {
            text = "Your free phone assistant • دستیار شخصی شما"
            textSize = 14f
            gravity = Gravity.CENTER
            setPadding(0, 4, 0, 18)
        }
        input = EditText(this).apply {
            hint = "Ask or type in Dari or English…"
            minLines = 2
            textSize = 17f
            setPadding(14, 10, 14, 10)
            setBackgroundColor(0xFFFFFFFF.toInt())
        }
        output = TextView(this).apply {
            text = "Hello! I am Aileen. Tap the microphone or type a command."
            textSize = 16f
            setTextColor(0xFF27232D.toInt())
            setPadding(8, 14, 8, 14)
        }
        val talk = button("🎙  Speak") { startSpeech() }
        val ask = button("Ask Aileen") { handle(input.text.toString().trim()) }
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            addView(talk, LinearLayout.LayoutParams(0, -2, 1f))
            addView(ask, LinearLayout.LayoutParams(0, -2, 1f))
        }
        val actions = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        actions.addView(button("Search Google / جستجو در گوگل") { searchGoogle(input.text.toString()) })
        actions.addView(button("Save note / یادداشت") { saveNote(input.text.toString()) })
        actions.addView(button("Set reminder / یادآوری") { scheduleReminder(input.text.toString()) })
        actions.addView(button("WhatsApp message") { shareWhatsApp(input.text.toString()) })
        actions.addView(button("Make a phone call") { openDialer(input.text.toString()) })
        notes = TextView(this).apply {
            textSize = 13f
            setTextColor(0xFF514B59.toInt())
            setPadding(8, 10, 8, 4)
        }
        root.addView(title)
        root.addView(subtitle)
        root.addView(input, LinearLayout.LayoutParams(-1, -2))
        root.addView(row)
        root.addView(output)
        root.addView(actions)
        root.addView(TextView(this).apply { text = "Your saved notes"; textSize = 17f; setPadding(8, 12, 8, 2) })
        root.addView(notes)
        val scroll = ScrollView(this).apply { addView(root) }
        setContentView(scroll)
    }

    private fun button(label: String, action: () -> Unit): Button =
        Button(this).apply {
            text = label
            isAllCaps = false
            textSize = 14f
            setOnClickListener { action() }
        }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            ttsReady = true
            // Prefer Dari/Persian when available; fall back to English.
            val fa = tts.setLanguage(Locale("fa", "AF"))
            if (fa == TextToSpeech.LANG_MISSING_DATA || fa == TextToSpeech.LANG_NOT_SUPPORTED) {
                tts.setLanguage(Locale.US)
            }
            // Android's installed voice may differ; use a female-sounding voice if one is available.
            val candidate = tts.voices?.firstOrNull {
                val v = it.name.lowercase(Locale.ROOT)
                (v.contains("female") || v.contains("woman")) && !it.isNetworkConnectionRequired
            }
            if (candidate != null) tts.voice = candidate
        }
    }

    private fun say(message: String) {
        output.text = message
        if (ttsReady) tts.speak(message, TextToSpeech.QUEUE_FLUSH, null, "aileen_reply")
    }

    private fun startSpeech() {
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), requestAudio)
            return
        }
        try {
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, "fa-AF")
                putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak in Dari or English")
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "fa-AF")
            }
            startActivityForResult(intent, requestSpeech)
        } catch (_: Exception) {
            say("Speech recognition is not available on this phone. You can type instead.")
        }
    }

    @Deprecated("Deprecated Android callback retained for broad device compatibility")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == requestSpeech && resultCode == RESULT_OK) {
            val spoken = data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull().orEmpty()
            input.setText(spoken)
            handle(spoken)
        }
    }

    private fun handle(text: String) {
        val q = text.lowercase(Locale.ROOT)
        when {
            q.isBlank() -> say("Please type or speak a command.")
            q.contains("search") || q.contains("google") || q.contains("جستجو") || q.contains("سرچ") ->
                searchGoogle(text)
            q.contains("note") || q.contains("یادداشت") || q.contains("یادداشت کن") ->
                saveNote(text)
            q.contains("remind") || q.contains("یادآوری") || q.contains("یادم") ->
                say("To set a reminder, use the Set reminder button. Enter the reminder and choose how many minutes from now in the next prompt.")
            q.contains("whatsapp") || q.contains("واتساپ") ->
                shareWhatsApp(text)
            q.contains("call") || q.contains("تماس") || q.contains("زنگ") ->
                openDialer(text)
            q.contains("hello") || q.contains("hi") || q.contains("سلام") ->
                say("Hello! سلام! How can I help you?")
            else -> say("I can save notes, set reminders, search Google, prepare WhatsApp messages, and open the phone dialer. For general questions, use Google Search.")
        }
    }

    private fun searchGoogle(query: String) {
        val q = query.trim().ifBlank { "Google" }
        val url = "https://www.google.com/search?q=" + Uri.encode(q)
        try { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
        catch (_: Exception) { say("No browser app is available.") }
    }

    private fun saveNote(text: String) {
        val value = text.trim()
        if (value.isBlank()) { say("Type a note first."); return }
        val old = prefs.getString("notes", "").orEmpty()
        val stamp = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date())
        prefs.edit().putString("notes", "• $stamp: $value\n$old").apply()
        input.text.clear()
        refreshNotes()
        say("Your note has been saved.")
    }

    private fun refreshNotes() {
        notes.text = prefs.getString("notes", "No notes saved yet.").orEmpty().ifBlank { "No notes saved yet." }
    }

    private fun scheduleReminder(text: String) {
        if (text.isBlank()) { say("Please type what I should remind you about."); return }
        val minutes = EditText(this).apply {
            inputType = android.text.InputType.TYPE_CLASS_NUMBER
            hint = "Minutes from now (for example 10)"
        }
        AlertDialog.Builder(this)
            .setTitle("When should I remind you?")
            .setView(minutes)
            .setPositiveButton("Set reminder") { _, _ ->
                val delay = (minutes.text.toString().toLongOrNull() ?: 10L).coerceIn(1, 10080)
                val intent = Intent(this, ReminderReceiver::class.java).putExtra("message", text)
                val pending = PendingIntent.getBroadcast(
                    this, (System.currentTimeMillis() % Int.MAX_VALUE).toInt(), intent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                val alarm = getSystemService(ALARM_SERVICE) as AlarmManager
                alarm.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, System.currentTimeMillis() + delay * 60_000, pending)
                say("Reminder set for $delay minutes from now.")
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= 26) {
            val channel = NotificationChannel("aileen_reminders", "Aileen reminders", NotificationManager.IMPORTANCE_DEFAULT)
            (getSystemService(NOTIFICATION_SERVICE) as NotificationManager).createNotificationChannel(channel)
        }
    }

    private fun shareWhatsApp(text: String) {
        val message = text.trim().ifBlank { "Hello" }
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, message)
            setPackage("com.whatsapp")
        }
        try { startActivity(intent) }
        catch (_: Exception) {
            val fallback = Intent(Intent.ACTION_SEND).apply { type = "text/plain"; putExtra(Intent.EXTRA_TEXT, message) }
            try { startActivity(Intent.createChooser(fallback, "Share message")) }
            catch (_: Exception) { say("WhatsApp or another sharing app is not installed.") }
        }
    }

    private fun openDialer(text: String) {
        val number = text.filter { it.isDigit() || it == '+' }
        val uri = if (number.isBlank()) Uri.parse("tel:") else Uri.parse("tel:$number")
        try { startActivity(Intent(Intent.ACTION_DIAL, uri)) }
        catch (_: Exception) { say("The phone dialer is not available.") }
    }

    override fun onDestroy() {
        if (::tts.isInitialized) { tts.stop(); tts.shutdown() }
        super.onDestroy()
    }
}
