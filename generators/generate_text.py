import csv, random
from faker import Faker

fake = Faker("en_IN")
random.seed(42)

BANKS = ["SBI", "HDFC", "ICICI", "Axis", "PNB", "Canara", "Union Bank"]
TLDS = ["xyz", "top", "click", "online", "info", "site"]
PER_TEMPLATE = 10

GOOD_LINKS = [
    "https://www.sbi.co.in", "https://www.hdfcbank.com", "https://www.icicibank.com",
    "https://www.axisbank.com", "https://www.amazon.in/orders", "https://www.flipkart.com",
    "https://www.irctc.co.in", "https://www.incometax.gov.in", "https://www.npci.org.in",
    "https://paytm.com", "https://www.uidai.gov.in", "https://www.bescom.karnataka.gov.in",
]
GOOD_PREFIX = ["Details: ", "Visit ", "More info: ", "Track here: ", "Official site: ", ""]

def bad_link(brand):
    b = brand.lower().replace(" ", "")
    link = random.choice([
        f"http://{b}-kyc-update.{random.choice(TLDS)}/login",
        f"http://{b}.secure-verify.{random.choice(TLDS)}/{random.randint(100,999)}",
        f"http://bit.ly/{fake.lexify('???????')}",
        f"http://bill-pay-{random.randint(10,99)}.{random.choice(TLDS)}/pay",
    ])
    if random.random() < 0.3:
        link = link.replace("http://", "https://")   # scams also use https
    return link

templates = []
with open("data/templates/templates.txt", encoding="utf-8") as f:
    for line in f:
        line = line.strip()
        if not line or line.startswith("#"):
            continue
        templates.append(line.split("|", 4))

rows = []
for tid, lang, label, cat, text in templates:
    for i in range(PER_TEMPLATE):
        bank = random.choice(BANKS)
        msg = text.format(
            bank=bank, bad=bad_link(bank), name=fake.first_name(),
            amt=random.choice([2000, 5000, 10000, 25000, 50000, 100000]),
            small=random.choice([25, 49, 99, 450, 1200]),
            otp=random.randint(100000, 999999),
            date=fake.date_this_month().strftime("%d-%b"),
            place=fake.city(),
        )
        if label == "safe" and random.random() < 0.4:      # genuine messages often have real links
            msg = msg + " " + random.choice(GOOD_PREFIX) + random.choice(GOOD_LINKS)
        rows.append([f"{tid}_{i}", "text", msg, lang, label, cat, "synthetic", tid])

random.shuffle(rows)
with open("data/synthetic/text.csv", "w", newline="", encoding="utf-8") as f:
    w = csv.writer(f)
    w.writerow(["id", "modality", "content", "language", "label", "category", "source", "template_id"])
    w.writerows(rows)

print("Templates:", len(templates), "| Rows saved:", len(rows))
