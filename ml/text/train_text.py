import json, joblib
import numpy as np, pandas as pd
from sklearn.model_selection import GroupShuffleSplit
from sklearn.feature_extraction.text import TfidfVectorizer
from sklearn.linear_model import LogisticRegression
from sklearn.metrics import classification_report, confusion_matrix, precision_score, recall_score

df = pd.read_csv("data/synthetic/text.csv")
df["y"] = (df.label == "scam").astype(int)
import re
URL_RE = re.compile(r"https?://\S+|www\.\S+|bit\.ly/\S+")
df["content"] = df["content"].apply(lambda t: URL_RE.sub(" <URL> ", t))

# Split by TEMPLATE: test messages come from templates the model never saw
gss = GroupShuffleSplit(n_splits=1, test_size=0.2, random_state=42)
tr_idx, te_idx = next(gss.split(df, df.y, groups=df.template_id))
train, test = df.iloc[tr_idx], df.iloc[te_idx]
print("Train rows:", len(train), "| Test rows:", len(test))

vec = TfidfVectorizer(analyzer="char_wb", ngram_range=(2, 5), max_features=20000)
Xtr = vec.fit_transform(train.content)
clf = LogisticRegression(max_iter=1000, class_weight="balanced")
clf.fit(Xtr, train.y)

pred = clf.predict(vec.transform(test.content))
print("\n=== Overall (unseen templates) ===")
print(classification_report(test.y, pred, target_names=["safe", "scam"], digits=3))
print("Confusion matrix [rows=true safe/scam, cols=predicted]:")
print(confusion_matrix(test.y, pred))

print("\n=== Per language (scam precision / scam recall / rows) ===")
for lang, g in test.assign(pred=pred).groupby("language"):
    p = precision_score(g.y, g.pred, zero_division=0)
    r = recall_score(g.y, g.pred, zero_division=0)
    print(f"{lang:9s} precision={p:.3f} recall={r:.3f} n={len(g)}")

# Explainability: strongest scam / safe patterns
names = np.array(vec.get_feature_names_out())
order = np.argsort(clf.coef_[0])
print("\nTop SCAM patterns:", list(names[order[-15:]][::-1]))
print("Top SAFE patterns:", list(names[order[:15]]))

# Retrain on ALL data for the final app model
Xall = vec.fit_transform(df.content)
clf.fit(Xall, df.y)
joblib.dump((vec, clf), "ml/text/model/text_model.joblib")

# Export as JSON so the Android app can read it with no ML library
export = {
    "vocabulary": {k: int(v) for k, v in vec.vocabulary_.items()},
    "idf": vec.idf_.tolist(),
    "coef": clf.coef_[0].tolist(),
    "intercept": float(clf.intercept_[0]),
    "ngram_range": [2, 5], "analyzer": "char_wb",
}
with open("ml/text/model/text_model.json", "w", encoding="utf-8") as f:
    json.dump(export, f, ensure_ascii=False)
print("\nSaved model files in ml/text/model/")
