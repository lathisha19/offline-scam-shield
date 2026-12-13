package com.scamshield.app



import android.media.AudioAttributes
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.core.app.NotificationCompat
import java.util.Locale

object Alerts {
    private const val CH = "scam_alerts"

    val SHORT = mapOf(
        "en" to "Warning! Scam message received. Do not click any link or share your OTP.",
        "hi" to "सावधान! धोखाधड़ी वाला संदेश मिला है। किसी लिंक पर क्लिक न करें और ओटीपी साझा न करें।",
        "te" to "జాగ్రత్త! మోసపు సందేశం వచ్చింది. ఏ లింక్‌పై క్లిక్ చేయకండి, ఓటీపీ చెప్పకండి.",
        "kn" to "ಎಚ್ಚರಿಕೆ! ವಂಚನೆಯ ಸಂದೇಶ ಬಂದಿದೆ. ಯಾವುದೇ ಲಿಂಕ್ ಕ್ಲಿಕ್ ಮಾಡಬೇಡಿ, ಓಟಿಪಿ ಹೇಳಬೇಡಿ."
    )

    fun scriptLang(s: String): String = when {
        s.any { it in '\u0C00'..'\u0C7F' } -> "te"
        s.any { it in '\u0C80'..'\u0CFF' } -> "kn"
        s.any { it in '\u0900'..'\u097F' } -> "hi"
        else -> "en"
    }

    fun notify(ctx: Context, sender: String, r: Result) {
        val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.createNotificationChannel(
            NotificationChannel(CH, "Scam alerts", NotificationManager.IMPORTANCE_HIGH)
        )
        val id = (System.currentTimeMillis() % 100000).toInt()
        val flags = PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT

        val open = PendingIntent.getActivity(ctx, id, Intent(ctx, MainActivity::class.java), flags)
        val call = PendingIntent.getActivity(ctx, id + 1,
            Intent(Intent.ACTION_DIAL, Uri.parse("tel:1930")), flags)
        val report = PendingIntent.getActivity(ctx, id + 2,
            Intent(Intent.ACTION_VIEW, Uri.parse("https://cybercrime.gov.in")), flags)

        val title = if (r.level == "HIGH") "SCAM ALERT (risk ${r.score}/100)" else "Suspicious message (risk ${r.score}/100)"
        val text = "From $sender. " + (r.reasons.firstOrNull() ?: "Be careful.")
        val n = NotificationCompat.Builder(ctx, CH)
            .setSmallIcon(android.R.drawable.ic_dialog_alert)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text + "\n" + r.reasons.joinToString("\n• ", "• ")))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setContentIntent(open)
            .setAutoCancel(true)
            .addAction(0, "Call 1930", call)
            .addAction(0, "Report", report)
            .build()
        nm.notify(id, n)
    }

    fun speak(ctx: Context, lang: String, texts: Map<String, String> = SHORT) {
        val app = ctx.applicationContext
        var t: TextToSpeech? = null
        t = TextToSpeech(app) { status ->
            val engine = t ?: return@TextToSpeech
            if (status != TextToSpeech.SUCCESS) { engine.shutdown(); return@TextToSpeech }
            var useLang = lang
            val res = engine.setLanguage(Locale.forLanguageTag("$lang-IN"))
            if (res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED) {
                useLang = "en"; engine.setLanguage(Locale.forLanguageTag("en-IN"))
            }
            engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(id: String?) {}
                override fun onDone(id: String?) { engine.shutdown() }
                @Deprecated("Deprecated in Java")
                override fun onError(id: String?) { engine.shutdown() }
            })
            engine.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )
            android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
                engine.speak(texts[useLang] ?: texts["en"]!!, TextToSpeech.QUEUE_FLUSH, null, "alert")
            }, 1500)
        }
    }
}