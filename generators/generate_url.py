import csv, random
random.seed(42)

BRANDS = ["sbi", "hdfc", "icici", "axis", "paytm", "phonepe", "amazon", "flipkart", "irctc", "gpay"]
BAD_TLDS = ["xyz", "top", "click", "online", "info", "site", "live"]
WORDS = ["kyc", "update", "verify", "secure", "login", "reward", "claim", "refund", "offer"]

SAFE = [
    "https://www.google.com", "https://www.sbi.co.in", "https://www.hdfcbank.com",
    "https://www.icicibank.com", "https://www.amazon.in", "https://www.flipkart.com",
    "https://www.irctc.co.in", "https://paytm.com", "https://www.wikipedia.org",
    "https://www.youtube.com", "https://www.gov.in", "https://www.incometax.gov.in",
    "https://www.npci.org.in", "https://www.uidai.gov.in", "https://github.com",
    "https://www.bbc.com", "https://www.thehindu.com", "https://www.linkedin.com",
]

def lookalike(b):
    return b.replace("i", "1", 1).replace("a", "4", 1) if random.random() < 0.5 else b + "-" + random.choice(WORDS)

def make_bad():
    b = random.choice(BRANDS)
    w = random.choice(WORDS)
    kind = random.choice(["hyphen", "subdomain", "ip", "short", "lookalike", "at"])
    if kind == "hyphen":
        return f"http://{b}-{w}.{random.choice(BAD_TLDS)}/login", "fake_brand_domain"
    if kind == "subdomain":
        return f"http://{b}.{w}.secure-{random.randint(10,99)}.{random.choice(BAD_TLDS)}/{w}", "long_subdomain"
    if kind == "ip":
        ip = ".".join(str(random.randint(1, 254)) for _ in range(4))
        return f"http://{ip}/{b}/{w}", "ip_address"
    if kind == "short":
        code = "".join(random.choice("abcdefghijklmnopqrstuvwxyz0123456789") for _ in range(7))
        return f"http://bit.ly/{code}", "shortener"
    if kind == "lookalike":
        return f"http://{lookalike(b)}.{random.choice(BAD_TLDS)}/{w}", "lookalike"
    return f"http://{b}.com@{b}-{w}.{random.choice(BAD_TLDS)}/", "at_symbol_trick"

rows = []
for i in range(400):
    url, cat = make_bad()
    if random.random() < 0.4: url = url.replace("http://", "https://", 1)
    rows.append([url, "scam", cat, "synthetic"])

for i in range(400):
    base = random.choice(SAFE)
    path = random.choice(["", "", "/about", "/contact", "/help", "/products", "/news"])
    u = base + path
    if random.random() < 0.25: u = u.replace("https://", "http://", 1)
    rows.append([u, "safe", "none", "synthetic"])

random.shuffle(rows)
with open("data/synthetic/url.csv", "w", newline="", encoding="utf-8") as f:
    w = csv.writer(f)
    w.writerow(["url", "label", "category", "source"])
    w.writerows(rows)
print("Saved", len(rows), "rows")
