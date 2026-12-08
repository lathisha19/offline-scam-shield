import re, shutil
from collections import Counter

BACKUP = "data/templates/templates_backup.txt"   # your original pasted file
OUT = "data/templates/templates.txt"
shutil.copy(OUT, "data/templates/templates_after_fix1.txt")   # safety copy

# split glued lines wherever a new "id|lang|label|" starts
START = re.compile(r"(?=[a-z][a-z_]*_\d+\|(?:en|hi|te|kn|hinglish)\|(?:scam|safe)\|)")
HINGLISH = {"aap","aapka","aapki","hai","hain","hoga","kar","karo","karein","nahi","main",
            "mein","yaar","abhi","kal","aaj","bahut","accha","theek","liye","aur","kya",
            "tumse","mera","meri","bhai","didi","raha","rahi","bhej","bhejo","paise","hum","tum"}

def script_of(text):
    te = sum('\u0c00' <= c <= '\u0c7f' for c in text)
    kn = sum('\u0c80' <= c <= '\u0cff' for c in text)
    hi = sum('\u0900' <= c <= '\u097f' for c in text)
    n, lang = max((te, "te"), (kn, "kn"), (hi, "hi"))
    return lang if n >= 3 else "latin"

good, rejected, seen = [], [], set()
for n, line in enumerate(open(BACKUP, encoding="utf-8"), 1):
    line = line.strip()
    if not line or line.startswith("#"):
        continue
    for piece in START.split(line):
        piece = piece.strip()
        if not piece:
            continue
        parts = piece.split("|")
        if len(parts) != 5:
            rejected.append(f"line {n}: wrong number of | -> {piece}")
            continue
        tid, lang, label, cat, text = [p.strip() for p in parts]
        if label not in ("scam", "safe") or not text:
            rejected.append(f"line {n}: bad label or empty -> {piece}")
            continue
        s = script_of(text)
        if s != "latin":
            lang = s
        else:
            words = re.findall(r"[a-z]+", text.lower())
            lang = "hinglish" if sum(w in HINGLISH for w in words) >= 2 else "en"
        if text in seen:
            continue
        seen.add(text)
        good.append((lang, label, cat, text))

counter = Counter()
with open(OUT, "w", encoding="utf-8") as f:
    f.write("# id|lang|label|category|text\n")
    for lang, label, cat, text in good:
        counter[(lang, label, cat)] += 1
        f.write(f"{label}_{cat}_{lang}_{counter[(lang, label, cat)]}|{lang}|{label}|{cat}|{text}\n")

open("data/templates/rejected.txt", "w", encoding="utf-8").write("\n".join(rejected))
print("Kept:", len(good), "| Rejected:", len(rejected))
by = Counter((l, lb) for l, lb, _, _ in good)
for k in sorted(by):
    print(" ", k, by[k])
