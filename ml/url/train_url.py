import json, math, re, joblib
import pandas as pd
from sklearn.model_selection import train_test_split
from sklearn.ensemble import RandomForestClassifier
from sklearn.metrics import classification_report, confusion_matrix

SHORTENERS = ("bit.ly", "tinyurl", "t.co", "goo.gl", "is.gd")
BAD_TLDS = ("xyz", "top", "click", "online", "info", "site", "live")
BRANDS = ["sbi", "hdfc", "icici", "axis", "paytm", "phonepe", "amazon", "flipkart", "irctc", "gpay"]
TRUSTED = ("sbi.co.in", "hdfcbank.com", "icicibank.com", "amazon.in", "flipkart.com",
           "irctc.co.in", "paytm.com", "gov.in", "google.com", "wikipedia.org", "github.com")

def entropy(s):
    if not s: return 0
    return -sum((s.count(c)/len(s)) * math.log2(s.count(c)/len(s)) for c in set(s))

def features(url):
    u = url.lower()
    host = re.sub(r"^https?://", "", u).split("/")[0].split("@")[-1]
    tld = host.split(".")[-1]
    trusted = any(host == t or host.endswith("." + t) for t in TRUSTED)
    return [
        len(u), len(host), u.count("."), u.count("-"), u.count("@"),
        sum(c.isdigit() for c in u),
        int(u.startswith("https")),
        int(bool(re.match(r"^\d+\.\d+\.\d+\.\d+$", host))),
        int(any(s in host for s in SHORTENERS)),
        int(tld in BAD_TLDS),
        int(any(b in host for b in BRANDS) and not trusted),
        int(trusted),
        host.count("."), round(entropy(host), 3),
    ]

df = pd.read_csv("data/synthetic/url.csv")
X = [features(u) for u in df.url]
y = (df.label == "scam").astype(int)
Xtr, Xte, ytr, yte = train_test_split(X, y, test_size=0.2, random_state=42, stratify=y)

clf = RandomForestClassifier(n_estimators=100, random_state=42)
clf.fit(Xtr, ytr)
pred = clf.predict(Xte)
print(classification_report(yte, pred, target_names=["safe", "scam"], digits=3))
print("Confusion matrix:\n", confusion_matrix(yte, pred))

names = ["length", "host_len", "dots", "hyphens", "at", "digits", "https", "is_ip",
         "shortener", "bad_tld", "brand_not_trusted", "trusted", "host_dots", "entropy"]
for n, imp in sorted(zip(names, clf.feature_importances_), key=lambda x: -x[1])[:6]:
    print(f"{n:20s} {imp:.3f}")

joblib.dump(clf, "ml/url/model/url_model.joblib")
print("Saved ml/url/model/url_model.joblib")
