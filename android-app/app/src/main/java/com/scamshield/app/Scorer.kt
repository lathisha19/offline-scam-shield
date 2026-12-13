package com.scamshield.app


import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.sqrt

data class Result(val score: Int, val level: String, val reasons: List<String>)

object Scorer {
    private class Tree(val l: IntArray, val r: IntArray, val f: IntArray, val t: DoubleArray, val p: DoubleArray)

    private val vocab = HashMap<String, Int>()
    private var idf = DoubleArray(0)
    private var coef = DoubleArray(0)
    private var intercept = 0.0
    private val trees = ArrayList<Tree>()
    private var loaded = false

    private val URL_RE = Regex("https?://[^\\s]+|www\\.[^\\s]+|bit\\.ly/[^\\s]+")
    private val SHORT = listOf("bit.ly", "tinyurl", "t.co", "goo.gl", "is.gd")
    private val BAD_TLDS = listOf("xyz", "top", "click", "online", "info", "site", "live")
    private val BRANDS = listOf("sbi", "hdfc", "icici", "axis", "paytm", "phonepe", "amazon", "flipkart", "irctc", "gpay")
    private val TRUSTED = listOf("sbi.co.in", "hdfcbank.com", "icicibank.com", "amazon.in", "flipkart.com",
        "irctc.co.in", "paytm.com", "gov.in", "google.com", "wikipedia.org", "github.com")

    private val TACTICS = linkedMapOf(
        "Urgency or threat" to listOf("today", "immediately", "urgent", "now", "blocked", "suspended", "cut",
            "तुरंत", "आज", "बंद", "వెంటనే", "ఈరోజు", "బ్లాక్", "ತಕ್ಷಣ", "ಇಂದು", "ಬ್ಲಾಕ್", "abhi", "turant", "band ho"),
        "Asks for OTP / PIN" to listOf("otp", "pin", "ओटीपी", "पिन"),
        "Mentions KYC / account update" to listOf("kyc", "update", "अपडेट", "అప్‌డేట్", "ಅಪ್‌ಡೇಟ್"),
        "Promises money or prize" to listOf("won", "lottery", "reward", "refund", "loan", "जीती", "लॉटरी", "లాటరీ", "ಲಾಟರಿ", "jeeti", "kamayein"),
        "Impersonates authority" to listOf("cbi", "cyber crime", "police", "aadhaar", "साइबर")
    )

    private fun readAsset(ctx: Context, name: String): String =
        ctx.assets.open(name).bufferedReader(Charsets.UTF_8).use { it.readText() }

    private fun dArr(a: JSONArray) = DoubleArray(a.length()) { a.getDouble(it) }
    private fun iArr(a: JSONArray) = IntArray(a.length()) { a.getInt(it) }

    @Synchronized
    fun load(ctx: Context) {
        if (loaded) return
        val tm = JSONObject(readAsset(ctx, "text_model.json"))
        val v = tm.getJSONObject("vocabulary")
        val keys = v.keys()
        while (keys.hasNext()) { val k = keys.next(); vocab[k] = v.getInt(k) }
        idf = dArr(tm.getJSONArray("idf"))
        coef = dArr(tm.getJSONArray("coef"))
        intercept = tm.getDouble("intercept")

        val ut = JSONArray(readAsset(ctx, "url_model.json"))
        for (i in 0 until ut.length()) {
            val o = ut.getJSONObject(i)
            trees.add(Tree(iArr(o.getJSONArray("l")), iArr(o.getJSONArray("r")), iArr(o.getJSONArray("f")),
                dArr(o.getJSONArray("t")), dArr(o.getJSONArray("p"))))
        }
        loaded = true
    }

    // ---- text model: char_wb n-grams (2..5) + TF-IDF + logistic regression ----
    private fun ngrams(text: String): List<String> {
        val out = ArrayList<String>()
        for (word in text.lowercase().split(Regex("\\s+")).filter { it.isNotEmpty() }) {
            val w = " $word "
            for (n in 2..5) {
                var off = 0
                out.add(w.substring(0, minOf(n, w.length)))
                while (off + n < w.length) { off++; out.add(w.substring(off, off + n)) }
                if (off == 0) break
            }
        }
        return out
    }

    private fun textProb(msg: String): Double {
        val counts = HashMap<Int, Int>()
        for (g in ngrams(msg)) vocab[g]?.let { counts[it] = (counts[it] ?: 0) + 1 }
        var norm = 0.0
        val vals = ArrayList<Pair<Int, Double>>()
        for ((i, c) in counts) { val x = c * idf[i]; vals.add(i to x); norm += x * x }
        norm = sqrt(norm); if (norm == 0.0) norm = 1.0
        var z = intercept
        for ((i, x) in vals) z += coef[i] * x / norm
        return 1.0 / (1.0 + exp(-z))
    }

    // ---- URL model: random forest ----
    private fun entropy(s: String): Double {
        if (s.isEmpty()) return 0.0
        var e = 0.0
        for (c in s.toSet()) { val p = s.count { it == c }.toDouble() / s.length; e -= p * (ln(p) / ln(2.0)) }
        return e
    }

    private fun urlFeatures(url: String): DoubleArray {
        val u = url.lowercase()
        val host = u.replace(Regex("^https?://"), "").split("/")[0].split("@").last()
        val tld = host.split(".").last()
        val trusted = TRUSTED.any { host == it || host.endsWith(".$it") }
        fun cnt(ch: Char) = u.count { it == ch }.toDouble()
        val isIp = Regex("^\\d+\\.\\d+\\.\\d+\\.\\d+$").matches(host)
        return doubleArrayOf(
            u.length.toDouble(), host.length.toDouble(), cnt('.'), cnt('-'), cnt('@'),
            u.count { it.isDigit() }.toDouble(),
            if (u.startsWith("https")) 1.0 else 0.0,
            if (isIp) 1.0 else 0.0,
            if (SHORT.any { host.contains(it) }) 1.0 else 0.0,
            if (tld in BAD_TLDS) 1.0 else 0.0,
            if (BRANDS.any { host.contains(it) } && !trusted) 1.0 else 0.0,
            if (trusted) 1.0 else 0.0,
            host.count { it == '.' }.toDouble(),
            Math.round(entropy(host) * 1000) / 1000.0
        )
    }

    private fun urlProb(url: String): Double {
        val x = urlFeatures(url)
        var s = 0.0
        for (t in trees) {
            var n = 0
            while (t.l[n] != -1) n = if (x[t.f[n]] <= t.t[n]) t.l[n] else t.r[n]
            s += t.p[n]
        }
        return s / trees.size
    }

    // ---- risk engine ----
    fun analyse(msg: String): Result {
        val urls = URL_RE.findAll(msg).map { it.value.trimEnd('.', ',', ';', ')') }.toList()
        val clean = URL_RE.replace(msg, " ")
        val tp = textProb(clean)
        val up = if (urls.isEmpty()) 0.0 else urls.maxOf { urlProb(it) }
        var score = if (urls.isNotEmpty()) max(0.5 * tp + 0.5 * up, if (up > 0.9) up else 0.0) else tp

        val low = msg.lowercase()
        val extra = ArrayList<String>()
        val asksCode = Regex("(tell|give|send|read out)\\s+me.{0,40}(code|otp|pin|cvv)").containsMatchIn(low)
        val authority = listOf("police", "cbi", "cyber crime", "customs", "court", "aadhaar", "पुलिस", "साइबर").any { low.contains(it) }
        val wantsMoney = Regex("(send|transfer|pay|bhejein|भेजें).{0,40}\\d{3,}").containsMatchIn(low)
        if (asksCode) { score = max(score, 0.85); extra.add("Asks you to reveal a code / OTP") }
        if (authority && wantsMoney) { score = max(score, 0.85); extra.add("Authority figure demanding money") }

        val s = Math.round(score * 100).toInt()
        val level = if (s >= 70) "HIGH" else if (s >= 35) "MEDIUM" else "LOW"
        val reasons = ArrayList<String>()
        if (s >= 35) {
            for ((name, words) in TACTICS) if (words.any { low.contains(it) }) reasons.add(name)
            reasons.addAll(extra)
        }
        if (urls.isNotEmpty() && up > 0.5) reasons.add("Suspicious link: " + urls[0])
        return Result(s, level, reasons)
    }
}