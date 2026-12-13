import sys, pandas as pd
sys.path.insert(0, "ml")
from predict import analyse
d = pd.read_csv("data/real/eval_real.csv")
d["score"] = d.content.apply(lambda m: analyse(m)["score"])
d["flag"] = d.score >= 35
d["true"] = d.label == "scam"
tp = (d.flag & d.true).sum(); fp = (d.flag & ~d.true).sum()
fn = (~d.flag & d.true).sum(); tn = (~d.flag & ~d.true).sum()
print(f"Messages: {len(d)} | Correct: {tp+tn} | Missed scams: {fn} | False alarms: {fp}")
print(f"Scam recall: {tp/max(tp+fn,1):.2f} | Scam precision: {tp/max(tp+fp,1):.2f}")
print("\nWrong ones:")
print(d[d.flag != d.true][["label", "score", "content"]].to_string(index=False))
