package com.scamshield.app



import android.os.Build
import android.telecom.Call
import android.telecom.CallScreeningService

object CallRisk {
    // Demo blocklist: in production this would be updated from a hosted file when online
    private val BLOCKLIST = setOf("9999900000", "8888800000", "7777700000")
    private val RISKY_CODES = listOf("+92", "+84", "+62", "+60", "+234")

    fun check(raw: String): Result {
        val n = raw.filter { it.isDigit() || it == '+' }
        val local = n.removePrefix("+91")
        val reasons = ArrayList<String>()
        var score = 10
        if (BLOCKLIST.contains(local)) { score = 95; reasons.add("Number is in the scam blocklist") }
        else if (local.startsWith("140")) { score = 75; reasons.add("Telemarketing number (140 series)") }
        else if (n.startsWith("+") && !n.startsWith("+91")) {
            if (RISKY_CODES.any { n.startsWith(it) }) { score = 75; reasons.add("International number from a frequently reported country code") }
            else { score = 55; reasons.add("International number you may not know") }
        }
        val level = if (score >= 70) "HIGH" else if (score >= 35) "MEDIUM" else "LOW"
        return Result(score, level, reasons)
    }
}

class CallScreener : CallScreeningService() {
    private val CALL_SHORT = mapOf(
        "en" to "Warning! This incoming call may be a scam. Do not share your OTP or send money.",
        "hi" to "सावधान! यह कॉल धोखाधड़ी हो सकती है। ओटीपी साझा न करें और पैसे न भेजें।",
        "te" to "జాగ్రత్త! ఈ కాల్ మోసం కావచ్చు. ఓటీపీ చెప్పకండి, డబ్బు పంపకండి.",
        "kn" to "ಎಚ್ಚರಿಕೆ! ಈ ಕರೆ ವಂಚನೆಯಾಗಿರಬಹುದು. ಓಟಿಪಿ ಹೇಳಬೇಡಿ, ಹಣ ಕಳುಹಿಸಬೇಡಿ."
    )

    override fun onScreenCall(details: Call.Details) {
        val incoming = Build.VERSION.SDK_INT < 29 || details.callDirection == Call.Details.DIRECTION_INCOMING
        val p = Prefs.sp(this)
        if (incoming && p.getBoolean("auto", true)) {
            val number = details.handle?.schemeSpecificPart ?: ""
            val r = CallRisk.check(number)
            if (r.level != "LOW") {
                Alerts.notify(this, number.ifEmpty { "Unknown" }, r)
                if (r.level == "HIGH" && p.getBoolean("voice", true)) {
                    val vl = p.getString("voice_lang", "auto") ?: "auto"
                    Alerts.speak(this, if (vl == "auto") p.getString("app_lang", "en") ?: "en" else vl, CALL_SHORT)
                }
            }
        }
        respondToCall(details, CallResponse.Builder().build())   // never blocks the call, only warns
    }
}