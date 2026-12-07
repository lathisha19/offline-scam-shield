import csv, random
from faker import Faker

fake = Faker("en_IN")
random.seed(42)

BANKS = ["SBI", "HDFC", "ICICI", "Axis", "PNB", "Canara"]
TLDS = ["xyz", "top", "click", "online", "info"]

def bad_link(brand):
    b = brand.lower()
    return random.choice([
        f"http://{b}-kyc-update.{random.choice(TLDS)}/login",
        f"http://{b}.secure-verify.{random.choice(TLDS)}/{random.randint(100,999)}",
        f"http://bit.ly/{fake.lexify('???????')}",
    ])

# (template_id, language, label, category, text)
TEMPLATES = [
    ("kyc_en_1", "en", "scam", "bank_kyc", "Dear customer, your {bank} account will be blocked today. Update KYC now: {bad}"),
    ("kyc_hi_1", "hinglish", "scam", "bank_kyc", "Priya aapka {bank} account band ho jayega. Abhi KYC update karein: {bad}"),
    ("kyc_hi_2", "hi", "scam", "bank_kyc", "आपका {bank} खाता आज बंद हो जाएगा। तुरंत KYC अपडेट करें: {bad}"),
    ("lot_en_1", "en", "scam", "lottery", "Congratulations {name}! You won Rs {amt} in lucky draw. Claim now: {bad}"),
    ("lot_hi_1", "hinglish", "scam", "lottery", "Badhai ho {name}! Aapne Rs {amt} ki lottery jeeti hai. Claim karein: {bad}"),
    ("lot_hi_2", "hi", "scam", "lottery", "बधाई हो {name}! आपने {amt} रुपये की लॉटरी जीती है। अभी क्लेम करें: {bad}"),
    ("otp_en_1", "en", "scam", "otp_fraud", "This is {bank} support. Share the OTP {otp} sent to your phone to stop a Rs {amt} debit."),
    ("otp_hi_1", "hinglish", "scam", "otp_fraud", "{bank} se bol raha hun. Rs {amt} cut ho raha hai, rokne ke liye OTP {otp} batayein."),
    ("cour_en_1", "en", "scam", "courier", "Your parcel is held. Pay Rs {small} customs fee to release: {bad}"),
    ("cour_hi_1", "hinglish", "scam", "courier", "Aapka parcel ruka hai. Rs {small} fee bharein: {bad}"),
    ("job_en_1", "en", "scam", "job_offer", "Earn Rs {amt} daily from home! Just like videos. WhatsApp now: {bad}"),
    ("job_hi_1", "hinglish", "scam", "job_offer", "Ghar baithe roz Rs {amt} kamayein! Abhi join karein: {bad}"),
    ("safe_otp_en", "en", "safe", "none", "{otp} is your OTP for {bank} login. Do not share it with anyone."),
    ("safe_otp_hi", "hinglish", "safe", "none", "{otp} aapka {bank} login OTP hai. Ise kisi ke saath share na karein."),
    ("safe_debit_en", "en", "safe", "none", "Rs {amt} debited from your {bank} A/c on {date}. Available balance updated."),
    ("safe_friend_en", "en", "safe", "none", "Hi {name}, are we meeting at {place} at 6 pm today?"),
    ("safe_friend_hi", "hinglish", "safe", "none", "{name}, kal subah {place} pe milte hain, theek hai?"),
    ("safe_deliv_en", "en", "safe", "none", "Your order has been shipped and will arrive by {date}. Track in the official app."),
]

rows = []
for tid, lang, label, cat, text in TEMPLATES:
    for i in range(40):
        bank = random.choice(BANKS)
        msg = text.format(
            bank=bank,
            bad=bad_link(bank),
            name=fake.first_name(),
            amt=random.choice([5000, 10000, 25000, 50000, 100000]),
            small=random.choice([25, 49, 99]),
            otp=random.randint(100000, 999999),
            date=fake.date_this_month().strftime("%d-%b"),
            place=fake.city(),
        )
        rows.append([f"{tid}_{i}", "text", msg, lang, label, cat, "synthetic", tid])

random.shuffle(rows)
with open("data/synthetic/text.csv", "w", newline="", encoding="utf-8") as f:
    w = csv.writer(f)
    w.writerow(["id", "modality", "content", "language", "label", "category", "source", "template_id"])
    w.writerows(rows)
print("Saved", len(rows), "rows")
