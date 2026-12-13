package com.scamshield.app

import android.app.role.RoleManager
import android.os.Build
import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.speech.tts.TextToSpeech
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationCompat
import kotlinx.coroutines.delay
import java.util.Locale

object Str {
    private fun m(en: String, hi: String, te: String, kn: String) =
        mapOf("en" to en, "hi" to hi, "te" to te, "kn" to kn)

    private val all = mapOf(
        "title" to m("Offline Scam Shield", "ऑफ़लाइन स्कैम शील्ड", "ఆఫ్‌లైన్ స్కామ్ షీల్డ్", "ಆಫ್‌ಲೈನ್ ಸ್ಕ್ಯಾಮ್ ಶೀಲ್ಡ್"),
        "tagline" to m("Works without internet", "इंटरनेट के बिना काम करता है", "ఇంటర్నెట్ లేకుండా పనిచేస్తుంది", "ಇಂಟರ್ನೆಟ್ ಇಲ್ಲದೆ ಕೆಲಸ ಮಾಡುತ್ತದೆ"),
        "login" to m("Login / Sign up", "लॉगिन / साइन अप", "లాగిన్ / సైన్ అప్", "ಲಾಗಿನ್ / ಸೈನ್ ಅಪ್"),
        "phone" to m("Mobile number", "मोबाइल नंबर", "మొబైల్ నంబర్", "ಮೊಬೈಲ್ ಸಂಖ್ಯೆ"),
        "sendotp" to m("Send OTP", "ओटीपी भेजें", "ఓటీపీ పంపండి", "ಓಟಿಪಿ ಕಳುಹಿಸಿ"),
        "enterotp" to m("Enter OTP", "ओटीपी दर्ज करें", "ఓటీపీ నమోదు చేయండి", "ಓಟಿಪಿ ನಮೂದಿಸಿ"),
        "verify" to m("Verify", "सत्यापित करें", "ధృవీకరించండి", "ಪರಿಶೀಲಿಸಿ"),
        "wrongotp" to m("Wrong OTP", "गलत ओटीपी", "తప్పు ఓటీపీ", "ತಪ್ಪು ಓಟಿಪಿ"),
        "badphone" to m("Enter a 10-digit mobile number", "10 अंकों का मोबाइल नंबर दर्ज करें", "10 అంకెల మొబైల్ నంబర్ నమోదు చేయండి", "10 ಅಂಕಿಯ ಮೊಬೈಲ್ ಸಂಖ್ಯೆ ನಮೂದಿಸಿ"),
        "applang" to m("Choose app language", "ऐप की भाषा चुनें", "యాప్ భాషను ఎంచుకోండి", "ಆ್ಯಪ್ ಭಾಷೆಯನ್ನು ಆಯ್ಕೆಮಾಡಿ"),
        "voicelang" to m("Choose voice language", "आवाज़ की भाषा चुनें", "వాయిస్ భాషను ఎంచుకోండి", "ಧ್ವನಿ ಭಾಷೆಯನ್ನು ಆಯ್ಕೆಮಾಡಿ"),
        "auto" to m("Same as the message", "संदेश की भाषा में", "సందేశం భాషలో", "ಸಂದೇಶದ ಭಾಷೆಯಲ್ಲಿ"),
        "continue" to m("Continue", "आगे बढ़ें", "కొనసాగించండి", "ಮುಂದುವರಿಸಿ"),
        "paste" to m("Paste the message here", "संदेश यहाँ पेस्ट करें", "సందేశాన్ని ఇక్కడ అతికించండి", "ಸಂದೇಶವನ್ನು ಇಲ್ಲಿ ಅಂಟಿಸಿ"),
        "check" to m("Check message", "संदेश जांचें", "సందేశాన్ని తనిఖీ చేయండి", "ಸಂದೇಶವನ್ನು ಪರಿಶೀಲಿಸಿ"),
        "speak" to m("Speak warning", "चेतावनी बोलें", "హెచ్చరికను వినిపించు", "ಎಚ್ಚರಿಕೆ ಹೇಳಿ"),
        "autosms" to m("Auto-check incoming SMS", "आने वाले एसएमएस अपने आप जांचें", "వచ్చే SMS ను ఆటోమేటిక్‌గా తనిఖీ చేయి", "ಬರುವ SMS ಅನ್ನು ಸ್ವಯಂ ಪರಿಶೀಲಿಸಿ"),
        "voicealert" to m("Voice alert for high-risk SMS", "उच्च जोखिम वाले एसएमएस पर आवाज़ अलर्ट", "ఎక్కువ ప్రమాదం ఉన్న SMS కు వాయిస్ అలర్ట్", "ಹೆಚ್ಚು ಅಪಾಯದ SMS ಗೆ ಧ್ವನಿ ಎಚ್ಚರಿಕೆ"),
        "why" to m("Why:", "कारण:", "కారణాలు:", "ಕಾರಣಗಳು:"),
        "todo" to m("What to do:", "क्या करें:", "ఏమి చేయాలి:", "ಏನು ಮಾಡಬೇಕು:"),
        "risk" to m("Risk score", "जोखिम स्कोर", "ప్రమాద స్కోరు", "ಅಪಾಯ ಅಂಕ"),
        "scam" to m("Likely SCAM", "धोखाधड़ी की संभावना", "మోసం అయ్యే అవకాశం", "ವಂಚನೆಯ ಸಾಧ್ಯತೆ"),
        "susp" to m("Suspicious", "संदिग्ध", "అనుమానాస్పదం", "ಸಂಶಯಾಸ್ಪದ"),
        "safe" to m("Looks safe", "सुरक्षित लगता है", "సురక్షితంగా ఉంది", "ಸುರಕ್ಷಿತವಾಗಿದೆ"),
        "nosigns" to m("No suspicious signs found", "कोई संदिग्ध संकेत नहीं मिला", "అనుమానాస్పద సంకేతాలు లేవు", "ಯಾವುದೇ ಸಂಶಯಾಸ್ಪದ ಸೂಚನೆ ಇಲ್ಲ"),
        "again" to m("Speak again", "फिर से सुनें", "మళ్ళీ వినండి", "ಮತ್ತೆ ಕೇಳಿ"),
        "call" to m("Call 1930", "1930 पर कॉल करें", "1930 కి కాల్ చేయండి", "1930 ಗೆ ಕರೆ ಮಾಡಿ"),
        "report" to m("Report cybercrime", "साइबर अपराध रिपोर्ट करें", "సైబర్ నేరాన్ని నివేదించండి", "ಸೈಬರ್ ಅಪರಾಧ ವರದಿ ಮಾಡಿ"),
        "changelang" to m("Change languages", "भाषाएँ बदलें", "భాషలు మార్చండి", "ಭಾಷೆಗಳನ್ನು ಬದಲಿಸಿ"),
        "logout" to m("Log out", "लॉग आउट", "లాగ్ అవుట్", "ಲಾಗ್ ಔಟ್")
    )

    fun t(k: String, l: String): String = all[k]?.get(l) ?: all[k]?.get("en") ?: k
}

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

    private fun speak(text: String, lang: String): String {
        val engine = tts ?: return "Voice not ready yet"
        val res = engine.setLanguage(Locale.forLanguageTag("$lang-IN"))
        return if (res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED) {
            "No $lang voice installed on this device (Settings > Text-to-speech)."
        } else {
            engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, "warn"); ""
        }
    }

    private fun showOtp(otp: String) {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.createNotificationChannel(NotificationChannel("otp", "Login OTP", NotificationManager.IMPORTANCE_HIGH))
        val n = NotificationCompat.Builder(this, "otp")
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("ScamShield login OTP")
            .setContentText("Your OTP is $otp")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true).build()
        nm.notify(777, n)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Scorer.load(this)
        tts = TextToSpeech(this) { }
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { }
            .launch(arrayOf(Manifest.permission.RECEIVE_SMS, Manifest.permission.POST_NOTIFICATIONS))
        if (Build.VERSION.SDK_INT >= 29) {
            val rm = getSystemService(RoleManager::class.java)
            if (rm.isRoleAvailable(RoleManager.ROLE_CALL_SCREENING) && !rm.isRoleHeld(RoleManager.ROLE_CALL_SCREENING)) {
                registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { }
                    .launch(rm.createRequestRoleIntent(RoleManager.ROLE_CALL_SCREENING))
            }
        }



        setContent { MaterialTheme { App() } }
    }

    override fun onDestroy() { tts?.shutdown(); super.onDestroy() }

    // ------------------------------------------------------------------ screens
    @Composable
    fun Logo(dp: Dp) {
        Canvas(Modifier.size(dp)) {
            val w = size.width; val h = size.height
            val p = Path().apply {
                moveTo(w * 0.5f, h * 0.05f); lineTo(w * 0.9f, h * 0.2f); lineTo(w * 0.9f, h * 0.55f)
                lineTo(w * 0.5f, h * 0.95f); lineTo(w * 0.1f, h * 0.55f); lineTo(w * 0.1f, h * 0.2f); close()
            }
            drawPath(p, Color(0xFFB3261E))
            drawRect(Color.White, topLeft = Offset(w * 0.46f, h * 0.28f), size = Size(w * 0.08f, h * 0.3f))
            drawCircle(Color.White, radius = w * 0.05f, center = Offset(w * 0.5f, h * 0.7f))
        }
    }

    @Composable
    fun App() {
        val sp = Prefs.sp(this)
        var screen by remember { mutableStateOf("splash") }
        var appLang by remember { mutableStateOf(sp.getString("app_lang", "en") ?: "en") }
        var voiceLang by remember { mutableStateOf(sp.getString("voice_lang", "auto") ?: "auto") }

        LaunchedEffect(Unit) {
            delay(1800)
            screen = when {
                !sp.getBoolean("logged_in", false) -> "login"
                !sp.getBoolean("lang_set", false) -> "lang"
                else -> "home"
            }
        }

        when (screen) {
            "splash" -> Splash(appLang)
            "login" -> Login(appLang) {
                sp.edit().putBoolean("logged_in", true).apply()
                screen = if (sp.getBoolean("lang_set", false)) "home" else "lang"
            }
            "lang" -> LanguageScreen(appLang, voiceLang) { a, v ->
                appLang = a; voiceLang = v
                sp.edit().putString("app_lang", a).putString("voice_lang", v).putBoolean("lang_set", true).apply()
                screen = "home"
            }
            else -> Home(appLang, voiceLang,
                onLang = { screen = "lang" },
                onLogout = { sp.edit().putBoolean("logged_in", false).apply(); screen = "login" })
        }
    }

    @Composable
    fun Splash(l: String) {
        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Logo(120.dp)
            Spacer(Modifier.height(16.dp))
            Text(Str.t("title", l), fontSize = 26.sp, fontWeight = FontWeight.Bold)
            Text(Str.t("tagline", l), fontSize = 14.sp, color = Color.Gray)
        }
    }

    @Composable
    fun Login(l: String, onDone: () -> Unit) {
        var phone by remember { mutableStateOf("") }
        var sent by remember { mutableStateOf<String?>(null) }
        var entered by remember { mutableStateOf("") }
        var err by remember { mutableStateOf("") }
        Column(
            Modifier.fillMaxSize().statusBarsPadding().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center
        ) {
            Logo(80.dp)
            Spacer(Modifier.height(12.dp))
            Text(Str.t("login", l), fontSize = 22.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(16.dp))
            OutlinedTextField(
                value = phone, onValueChange = { phone = it.filter { c -> c.isDigit() }.take(10) },
                label = { Text(Str.t("phone", l)) }, prefix = { Text("+91 ") }, singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                enabled = sent == null, modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(12.dp))
            if (sent == null) {
                Button(onClick = {
                    if (phone.length == 10) {
                        val otp = (100000..999999).random().toString()
                        sent = otp; err = ""; showOtp(otp)
                    } else err = Str.t("badphone", l)
                }, modifier = Modifier.fillMaxWidth()) { Text(Str.t("sendotp", l)) }
            } else {
                OutlinedTextField(
                    value = entered, onValueChange = { entered = it.filter { c -> c.isDigit() }.take(6) },
                    label = { Text(Str.t("enterotp", l)) }, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Demo mode: OTP generated on the device = $sent", fontSize = 12.sp, color = Color.Gray)
                Spacer(Modifier.height(12.dp))
                Button(onClick = {
                    if (entered == sent) { Prefs.sp(this@MainActivity).edit().putString("phone", phone).apply(); onDone() }
                    else err = Str.t("wrongotp", l)
                }, modifier = Modifier.fillMaxWidth()) { Text(Str.t("verify", l)) }
            }
            if (err.isNotEmpty()) Text(err, color = Color(0xFFB3261E), modifier = Modifier.padding(top = 8.dp))
        }
    }

    @Composable
    fun LangChoice(options: List<Pair<String, String>>, selected: String, onSelect: (String) -> Unit) {
        options.forEach { (code, label) ->
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                RadioButton(selected = selected == code, onClick = { onSelect(code) })
                Text(label, fontSize = 17.sp)
            }
        }
    }

    @Composable
    fun LanguageScreen(appLang: String, voiceLang: String, onDone: (String, String) -> Unit) {
        var a by remember { mutableStateOf(appLang) }
        var v by remember { mutableStateOf(voiceLang) }
        val names = listOf("en" to "English", "hi" to "हिन्दी", "te" to "తెలుగు", "kn" to "ಕನ್ನಡ")
        Column(Modifier.fillMaxSize().statusBarsPadding().padding(24.dp).verticalScroll(rememberScrollState())) {
            Text(Str.t("applang", a), fontSize = 20.sp, fontWeight = FontWeight.Bold)
            LangChoice(names, a) { a = it }
            Spacer(Modifier.height(20.dp))
            Text(Str.t("voicelang", a), fontSize = 20.sp, fontWeight = FontWeight.Bold)
            LangChoice(listOf("auto" to Str.t("auto", a)) + names, v) { v = it }
            Spacer(Modifier.height(24.dp))
            Button(onClick = { onDone(a, v) }, modifier = Modifier.fillMaxWidth()) { Text(Str.t("continue", a)) }
        }
    }

    @Composable
    fun Home(l: String, voiceLang: String, onLang: () -> Unit, onLogout: () -> Unit) {
        val sp = Prefs.sp(this)
        var msg by remember { mutableStateOf("") }
        var result by remember { mutableStateOf<Result?>(null) }
        var spoken by remember { mutableStateOf("") }
        var voiceNote by remember { mutableStateOf("") }
        var voiceOn by remember { mutableStateOf(true) }
        var auto by remember { mutableStateOf(sp.getBoolean("auto", true)) }
        var autoVoice by remember { mutableStateOf(sp.getBoolean("voice", true)) }

        Column(Modifier.fillMaxSize().statusBarsPadding().padding(16.dp).verticalScroll(rememberScrollState())) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Logo(40.dp)
                Spacer(Modifier.width(10.dp))
                Column {
                    Text(Str.t("title", l), fontSize = 22.sp, fontWeight = FontWeight.Bold)
                    Text(Str.t("tagline", l), fontSize = 12.sp, color = Color.Gray)
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Switch(checked = auto, onCheckedChange = { auto = it; sp.edit().putBoolean("auto", it).apply() })
                Text("  " + Str.t("autosms", l))
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Switch(checked = autoVoice, onCheckedChange = { autoVoice = it; sp.edit().putBoolean("voice", it).apply() })
                Text("  " + Str.t("voicealert", l))
            }
            Row {
                OutlinedButton(onClick = onLang) { Text(Str.t("changelang", l), fontSize = 12.sp) }
                Spacer(Modifier.width(8.dp))
                OutlinedButton(onClick = onLogout) { Text(Str.t("logout", l), fontSize = 12.sp) }
            }
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = msg, onValueChange = { msg = it },
                label = { Text(Str.t("paste", l)) },
                modifier = Modifier.fillMaxWidth().height(140.dp)
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = voiceOn, onCheckedChange = { voiceOn = it })
                Text(Str.t("speak", l))
            }
            Button(onClick = {
                if (msg.isNotBlank()) {
                    val r = Scorer.analyse(msg)
                    result = r
                    val sl = if (voiceLang == "auto") Alerts.scriptLang(msg) else voiceLang
                    spoken = advice[r.level]!![sl]!!
                    sp.edit().putString("last_speak_lang", sl).apply()
                    voiceNote = if (voiceOn) speak(spoken, sl) else ""
                }
            }, modifier = Modifier.fillMaxWidth()) { Text(Str.t("check", l)) }

            result?.let { r ->
                val color = when (r.level) {
                    "HIGH" -> Color(0xFFB3261E); "MEDIUM" -> Color(0xFFB26A00); else -> Color(0xFF1B7F3B)
                }
                Spacer(Modifier.height(14.dp))
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp)) {
                        Text(
                            when (r.level) { "HIGH" -> Str.t("scam", l); "MEDIUM" -> Str.t("susp", l); else -> Str.t("safe", l) },
                            fontSize = 24.sp, fontWeight = FontWeight.Bold, color = color
                        )
                        Text("${Str.t("risk", l)}: ${r.score} / 100")
                        LinearProgressIndicator(progress = { r.score / 100f }, color = color,
                            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp))
                        Text(Str.t("why", l), fontWeight = FontWeight.Bold)
                        if (r.reasons.isEmpty()) Text("• " + Str.t("nosigns", l))
                        r.reasons.forEach { Text("• $it") }
                        Spacer(Modifier.height(8.dp))
                        Text(Str.t("todo", l), fontWeight = FontWeight.Bold)
                        Text(advice[r.level]!![l]!!)
                        if (voiceNote.isNotEmpty()) Text(voiceNote, fontSize = 12.sp, color = Color.Gray)
                        Spacer(Modifier.height(8.dp))
                        OutlinedButton(onClick = {
                            val sl = sp.getString("last_speak_lang", "en") ?: "en"
                            voiceNote = speak(spoken, sl)
                        }) { Text(Str.t("again", l)) }
                        if (r.level != "LOW") {
                            Row {
                                Button(onClick = { startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:1930"))) }) {
                                    Text(Str.t("call", l), fontSize = 13.sp)
                                }
                                Spacer(Modifier.width(8.dp))
                                OutlinedButton(onClick = {
                                    startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://cybercrime.gov.in")))
                                }) { Text(Str.t("report", l), fontSize = 13.sp) }
                            }
                        }
                    }
                }
            }
        }
    }
}