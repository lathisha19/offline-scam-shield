package com.scamshield.app



import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony

class SmsReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Telephony.Sms.Intents.SMS_RECEIVED_ACTION) return
        val p = Prefs.sp(context)
        if (!p.getBoolean("auto", true)) return

        val parts = Telephony.Sms.Intents.getMessagesFromIntent(intent)
        if (parts.isNullOrEmpty()) return
        val sender = parts[0].originatingAddress ?: "Unknown"
        val body = parts.joinToString("") { it.messageBody ?: "" }

        Scorer.load(context)
        val r = Scorer.analyse(body)
        if (r.level == "LOW") return

        Alerts.notify(context, sender, r)
        if (r.level == "HIGH" && p.getBoolean("voice", true)) {
            val vl = p.getString("voice_lang", "auto") ?: "auto"
            Alerts.speak(context, if (vl == "auto") Alerts.scriptLang(body) else vl)
        }
    }
}