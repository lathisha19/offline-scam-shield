from collections import Counter

ALLOWED = {"bank", "bad", "name", "amt", "small", "otp", "date", "place"}
LANGS = {"en", "hi", "te", "kn", "hinglish"}
seen, ok, counts = set(), True, Counter()

for n, line in enumerate(open("data/templates/templates.txt", encoding="utf-8"), 1):
    line = line.strip()
    if not line or line.startswith("#"):
        continue
    parts = line.split("|")
    if len(parts) != 5:
        print(f"Line {n}: needs 5 parts separated by |, found {len(parts)}"); ok = False; continue
    tid, lang, label, cat, text = parts
    if tid in seen:
        print(f"Line {n}: duplicate id {tid}"); ok = False
    seen.add(tid)
    if lang not in LANGS:
        print(f"Line {n}: unknown language '{lang}'"); ok = False
    if label not in ("scam", "safe"):
        print(f"Line {n}: label must be scam or safe, found '{label}'"); ok = False
    try:
        text.format(**{k: "x" for k in ALLOWED})
    except Exception as e:
        print(f"Line {n}: bad placeholder or brace -> {e}"); ok = False
    counts[(lang, label)] += 1

print("\nTemplates per language/label:")
for k in sorted(counts):
    print(" ", k, counts[k])
print("\nAll good" if ok else "\nFix the lines above, then run again")
