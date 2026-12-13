import re, math, sys, joblib, numpy as np

vec, text_clf = joblib.load("ml/text/model/text_model.joblib")
url_clf = joblib.load("ml/url/model/url_model.joblib")

URL_RE = re.compile(r"https?://[^\s]+|www\.[^\s]+|bit\.ly/[^\s]+")
SHORTENERS = ("bit.ly", "tinyurl", "t.co", "goo.gl", "is.gd")
BAD_TLDS = ("xyz", "top", "click", "online", "info", "site", "live")
BRANDS = ["sbi", "hdfc", "icici", "axis", "paytm", "phonepe", "amazon", "flipkart", "irctc", "gpay"]
TRUSTED = ("sbi.co.in", "hdfcbank.com", "icicibank.com", "amazon.in", "flipkart.com",
           "irctc.co.in", "paytm.com", "gov.in", "google.com", "wikipedia.org", "github.com")

def entropy(s):
    if not s: return 0
    return -sum((s.count(c)/len(s)) * math.log2(s.count(c)/len(s)) for c in set(s))

def url_features(url):
    u = url.lower()
    host = re.sub(r"^https?://", "", u).split("/")[0].split("@")[-1]
    tld = host.split(".")[-1]
    trusted = any(host == t or host.endswith("." + t) for t in TRUSTED)
    return [
        len(u), len(host), u.count("."), u.count("-"), u.count("@"),
        sum(c.isdigit() for c in u), int(u.startswith("https")),
        int(bool(re.match(r"^\d+\.\d+\.\d+\.\d+$", host))),
        int(any(s in host for s in SHORTENERS)), int(tld in BAD_TLDS),
        int(any(b in host for b in BRANDS) and not trusted), int(trusted),
        host.count("."), round(entropy(host), 3),
    ]

TACTICS = {
    "Urgency or threat": ["today", "immediately", "urgent", "now", "blocked", "suspended", "cut",
                          "तुरंत", "आज", "बंद", "వెంటనే", "ఈరోజు", "బ్లాక్", "ತಕ್ಷಣ", "ಇಂದು", "ಬ್ಲಾಕ್",
                          "abhi", "turant", "band ho"],
    "Asks for OTP / PIN": ["otp", "pin", "ओटीपी", "पिन"],
    "Mentions KYC / account update": ["kyc", "update", "अपडेट", "అప్‌డేట్", "ಅಪ್‌ಡೇಟ್"],
    "Promises money or prize": ["won", "lottery", "reward", "refund", "loan", "जीती", "लॉटरी",
                                "లాటరీ", "ಲಾಟರಿ", "jeeti", "kamayein"],
    "Impersonates authority": ["cbi", "cyber crime", "police", "aadhaar", "साइबर"],
}

def analyse(message):
    urls = [u.rstrip(".,;)") for u in URL_RE.findall(message)]
    clean = URL_RE.sub(" ", message)
    text_p = float(text_clf.predict_proba(vec.transform([clean]))[0][1])
    url_p = max([float(url_clf.predict_proba([url_features(u)])[0][1]) for u in urls], default=0.0)

    if urls:
        score = max(0.5 * text_p + 0.5 * url_p, url_p if url_p > 0.9 else 0)
    else:
        score = text_p
    low0 = message.lower()
    extra = []
    asks_code = re.search(r"(tell|give|send|read out)\s+me.{0,40}(code|otp|pin|cvv)", low0)
    authority = any(w in low0 for w in ["police", "cbi", "cyber crime", "customs", "court", "aadhaar", "पुलिस", "साइबर"])
    wants_money = re.search(r"(send|transfer|pay|bhejein|भेजें).{0,40}\d{3,}", low0)
    if asks_code:
        score = max(score, 0.85); extra.append("Asks you to reveal a code / OTP")
    if authority and wants_money:
        score = max(score, 0.85); extra.append("Authority figure demanding money")
    score = round(score * 100)
    level = "HIGH" if score >= 70 else "MEDIUM" if score >= 35 else "LOW"

    low = message.lower()
    reasons = [name for name, words in TACTICS.items() if any(w in low for w in words)] if score >= 35 else []
    reasons += extra
    if urls and url_p > 0.5:
        reasons.append("Suspicious link: " + urls[0])
    return {"score": score, "level": level, "text_prob": round(text_p, 2),
            "url_prob": round(url_p, 2), "reasons": reasons}

if __name__ == "__main__":
    tests = sys.argv[1:] or [
        "Dear customer, your SBI account will be blocked today. Update KYC now: http://sbi-kyc-update.xyz/login",
        "123456 is your OTP for HDFC login. Do not share it with anyone.",
        "Hi Ravi, are we meeting at 6 pm today?",
        "మీ విద్యుత్ బిల్లు చెల్లించలేదు. ఈ రాత్రి 9:30కి కనెక్షన్ కట్ అవుతుంది. వెంటనే చెల్లించండి: http://bill-pay-44.xyz/pay",
        "आपका बिजली बिल बकाया है। तुरंत भुगतान करें: http://bill-pay-12.top/pay",
        "Rs 2000 debited from your SBI A/c on 05-Dec. Details: https://www.sbi.co.in",
    ]
    for m in tests:
        print(m[:70], "\n  ->", analyse(m), "\n")
