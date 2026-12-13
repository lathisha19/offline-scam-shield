# Offline Scam Shield

Offline-first, multilingual scam detection app for Android. It detects scam SMS, suspicious links and risky calls on the phone, explains why, and speaks warnings in the user's chosen language.

## Works fully offline
All detection (text model, URL model, risk score, voice alerts) runs on the phone with no internet. No message leaves the device.

## Features
- Automatic check of incoming SMS, with a notification (and a voice alert for high risk if enabled)
- Manual check: paste a message and get a risk score (0-100), reasons and precautions
- Languages: English, Hindi, Telugu, Kannada (and Hinglish text)
- App language and voice language are chosen separately
- Call alerts based on the caller's number (blocklist and number patterns)
- Follow-up actions: call 1930, report at cybercrime.gov.in
- Login with mobile number and OTP (demo mode)
- Download the Android App : https://github.com/lathisha19/offline-scam-shield/releases/tag/v1.0

## How it works
Message -> remove links -> text model (TF-IDF character n-grams + logistic regression)
Links -> URL model (random forest on lexical features)
Both + rule checks -> risk engine -> score, level, reasons -> notification / voice

## Dataset
About 730 templates in 5 languages across 9 scam types, expanded to about 7,300 messages with random fake names, amounts, OTPs and links. Templates were drafted with AI assistance. See data/README.md. No real personal data.

## Results
- Text model: 94.6% accuracy on templates unseen in training; scam recall 97.3%
- URL model: ~100% on synthetic URLs (patterns are simple; real-world testing pending)
- Explainability check found the model first learned a link shortcut; fixed by removing links from the text model input
- Hand-written test set: see ml/eval_real.py

## Limitations
- Training data is synthetic; large-scale real-world testing is future work
- Telugu and Kannada templates need native-speaker review
- Call alerts use the number only; Android does not allow call audio access
- Login OTP is generated on the device (demo); production would use Firebase Phone Auth
- SMS reading works on Android only (iOS does not allow it)
- Image OCR not yet implemented

## Folders
data/ datasets and templates, generators/ data scripts, ml/ models and risk engine, android-app/ Android Studio project, webapp/ offline web version for iPhone

## Run
Open android-app in Android Studio and run on a phone or emulator.
