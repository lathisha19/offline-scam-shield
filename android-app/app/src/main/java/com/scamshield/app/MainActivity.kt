package com.scamshield.app
import android.Manifest
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import android.speech.tts.TextToSpeech
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Locale

class MainActivity : ComponentActivity() {
    private var tts: TextToSpeech? = null

    private val advice = mapOf(
        "HIGH" to mapOf(
            "en" to "Warning! This message looks like a scam. Do not click the link, do not share your OTP, and do not send money. Call 1930 to report.",
            "hi" to "सावधान! यह संदेश धोखाधड़ी लग रहा है। लिंक पर क्लिक न करें, ओटीपी साझा न करें और पैसे न भेजें। शिकायत के लिए 1930 पर कॉल करें।",
            "te" to "జాగ్రత్త! ఈ సందేశం మోసంలా ఉంది. లింక్‌పై క్లిక్ చేయకండి, ఓటీపీ చెప్పకండి, డబ్బు పంపకండి. ఫిర్యాదు కోసం 1930 కి కాల్ చేయండి.",
            "kn" to "ಎಚ್ಚರಿಕೆ! ಈ ಸಂದೇಶ ವಂಚನೆಯಂತೆ ಕಾಣುತ್ತಿದೆ. ಲಿಂಕ್ ಕ್ಲಿಕ್ ಮಾಡಬೇಡಿ, ಓಟಿಪಿ ಹೇಳಬೇಡಿ, ಹಣ ಕಳುಹಿಸಬೇಡಿ. ದೂರು ನೀಡಲು 1930 ಗೆ ಕರೆ ಮಾಡಿ."
        ),
        "MEDIUM" to mapOf(
            "en" to "Be careful. This message may be a scam. Verify with your bank or the official app before acting.",
            "hi" to "सावधान रहें। यह संदेश धोखाधड़ी हो सकता है। कुछ भी करने से पहले बैंक या आधिकारिक ऐप से जांच करें।",
            "te" to "జాగ్రత్తగా ఉండండి. ఈ సందేశం మోసం కావచ్చు. ఏదైనా చేసే ముందు బ్యాంక్ లేదా అధికారిక యాప్‌లో నిర్ధారించుకోండి.",
            "kn" to "ಎಚ್ಚರದಿಂದಿರಿ. ಈ ಸಂದೇಶ ವಂಚನೆಯಾಗಿರಬಹುದು. ಏನಾದರೂ ಮಾಡುವ ಮೊದಲು ಬ್ಯಾಂಕ್ ಅಥವಾ ಅಧಿಕೃತ ಆ್ಯಪ್‌ನಲ್ಲಿ ಪರಿಶೀಲಿಸಿ."
        ),
        "LOW" to mapOf(
            "en" to "This message looks safe, but never share your OTP or PIN with anyone.",
            "hi" to "यह संदेश सुरक्षित लगता है, लेकिन ओटीपी या पिन किसी से साझा न करें।",
            "te" to "ఈ సందేశం సురక్షితంగా కనిపిస్తోంది, కానీ ఓటీపీ లేదా పిన్ ఎవరికీ చెప్పకండి.",
            "kn" to "ಈ ಸಂದೇಶ ಸುರಕ್ಷಿತವಾಗಿ ಕಾಣುತ್ತಿದೆ, ಆದರೆ ಓಟಿಪಿ ಅಥವಾ ಪಿನ್ ಯಾರಿಗೂ ಹೇಳಬೇಡಿ."
        )
    )

    private fun scriptLang(s: String): String = when {
        s.any { it in '\u0C00'..'\u0C7F' } -> "te"
        s.any { it in '\u0C80'..'\u0CFF' } -> "kn"
        s.any { it in '\u0900'..'\u097F' } -> "hi"
        else -> "en"
    }

    private fun speak(text: String, lang: String): String {
        val engine = tts ?: return "Voice not ready yet"
        val res = engine.setLanguage(Locale.forLanguageTag(lang + "-IN"))
        return if (res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED) {
            "No $lang voice installed on this device. Install it in Settings > Text-to-speech."
        } else {
            engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, "warn")
            ""
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Scorer.load(this)
        tts = TextToSpeech(this) { }
        val ctx = this
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { }
            .launch(arrayOf(Manifest.permission.RECEIVE_SMS, Manifest.permission.POST_NOTIFICATIONS))

        setContent {
            MaterialTheme {
                var msg by remember { mutableStateOf("") }
                var result by remember { mutableStateOf<Result?>(null) }
                var adviceText by remember { mutableStateOf("") }
                var voiceNote by remember { mutableStateOf("") }
                var lang by remember { mutableStateOf("en") }
                var voiceOn by remember { mutableStateOf(true) }

                Column(
                    Modifier.fillMaxSize().statusBarsPadding().padding(16.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    Text("Offline Scam Shield", fontSize = 24.sp, fontWeight = FontWeight.Bold)
                    Text("Works without internet", fontSize = 13.sp)
                    Spacer(Modifier.height(12.dp))
                    var auto by remember { mutableStateOf(Prefs.sp(ctx).getBoolean("auto", true)) }
                    var autoVoice by remember { mutableStateOf(Prefs.sp(ctx).getBoolean("voice", true)) }
                    Row {
                        Switch(checked = auto, onCheckedChange = { auto = it; Prefs.sp(ctx).edit().putBoolean("auto", it).apply() })
                        Text("  Auto-check incoming SMS", Modifier.align(androidx.compose.ui.Alignment.CenterVertically))
                    }
                    Row {
                        Switch(checked = autoVoice, onCheckedChange = { autoVoice = it; Prefs.sp(ctx).edit().putBoolean("voice", it).apply() })
                        Text("  Voice alert for high-risk SMS", Modifier.align(androidx.compose.ui.Alignment.CenterVertically))
                    }
                    Spacer(Modifier.height(12.dp))

                    OutlinedTextField(
                        value = msg, onValueChange = { msg = it },
                        label = { Text("Paste the message here") },
                        modifier = Modifier.fillMaxWidth().height(150.dp)
                    )
                    Row {
                        Checkbox(checked = voiceOn, onCheckedChange = { voiceOn = it })
                        Text("Speak warning", Modifier.align(androidx.compose.ui.Alignment.CenterVertically))
                    }
                    Button(
                        onClick = {
                            if (msg.isNotBlank()) {
                                val r = Scorer.analyse(msg)
                                result = r
                                lang = scriptLang(msg)
                                adviceText = advice[r.level]!![lang]!!
                                voiceNote = if (voiceOn) speak(adviceText, lang) else ""
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Check message") }

                    result?.let { r ->
                        val color = when (r.level) {
                            "HIGH" -> Color(0xFFB3261E); "MEDIUM" -> Color(0xFFB26A00); else -> Color(0xFF1B7F3B)
                        }
                        Spacer(Modifier.height(16.dp))
                        Card(Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(16.dp)) {
                                Text(
                                    when (r.level) { "HIGH" -> "Likely SCAM"; "MEDIUM" -> "Suspicious"; else -> "Looks safe" },
                                    fontSize = 24.sp, fontWeight = FontWeight.Bold, color = color
                                )
                                Text("Risk score: ${r.score} / 100")
                                LinearProgressIndicator(
                                    progress = { r.score / 100f }, color = color,
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)
                                )
                                Text("Why:", fontWeight = FontWeight.Bold)
                                if (r.reasons.isEmpty()) Text("• No suspicious signs found")
                                r.reasons.forEach { Text("• $it") }
                                Spacer(Modifier.height(8.dp))
                                Text("What to do:", fontWeight = FontWeight.Bold)
                                Text(adviceText)
                                if (voiceNote.isNotEmpty()) Text(voiceNote, fontSize = 12.sp, color = Color.Gray)
                                Spacer(Modifier.height(8.dp))
                                OutlinedButton(onClick = { voiceNote = speak(adviceText, lang) }) { Text("Speak again") }
                            }
                        }
                    }
                }
            }
        }
    }

    override fun onDestroy() {
        tts?.shutdown()
        super.onDestroy()
    }
}