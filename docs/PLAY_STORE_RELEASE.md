# Google Play Store Release Checklist — Disha - Rajasthan GK

> **Package ID:** `com.disha.app`  
> **Version:** `1.0.0` (`versionCode = 4`)  
> **Min SDK:** 24 (Android 7.0) · **Target SDK:** 35 (Android 15)  
> **Contains Ads:** **No (100% Ad-Free)**  
> **Founder & Support:** Samyak Panchori · [https://t.me/its4samyak](https://t.me/its4samyak)

---

## 1. Release Build & Signing Setup

Release signing is configured in [`app/build.gradle.kts`](../app/build.gradle.kts) via `keystore.properties` (gitignored) or environment variables.

### Step A — Generate Your Upload Keystore (Run Once Locally, Back Up Safely!)
```bash
keytool -genkeypair -v \
  -keystore disha-upload-key.jks \
  -keyalg RSA -keysize 2048 -validity 10000 \
  -alias disha-upload
```
> Keep `disha-upload-key.jks` and its passwords offline in a password manager. **Never commit `.jks` or `keystore.properties` to git.**

### Step B — Configure Signing Credentials
Create a local `keystore.properties` file in the repository root (already gitignored):
```properties
storeFile=/absolute/path/to/disha-upload-key.jks
storePassword=YOUR_STORE_PASSWORD
keyAlias=disha-upload
keyPassword=YOUR_KEY_PASSWORD
```
Or supply them via CI environment variables:
- `RELEASE_STORE_FILE`
- `RELEASE_STORE_PASSWORD`
- `RELEASE_KEY_ALIAS`
- `RELEASE_KEY_PASSWORD`

Also ensure production `SUPABASE_URL`, `SUPABASE_ANON_KEY`, and `R2_MANIFEST_BASE_URL` are provided in `local.properties` or CI secrets before building the Play Store `.aab`.

### Step C — Build Signed Android App Bundle (`.aab`)
```bash
./gradlew clean testDebugUnitTest bundleRelease
```
Output bundle:
`app/build/outputs/bundle/release/app-release.aab`

> **Target SDK Note:** `compileSdk = 35` and `targetSdk = 35` are paired with Android Gradle Plugin `8.7.3`. If Google Play enforces API 36 for new submissions after August 31, 2026, upgrade AGP in root `build.gradle.kts` to `8.9.1+` and bump `compileSdk` / `targetSdk` to `36`.

---

## 2. Store Listing Copy (English + Hindi)

### App Name (Max 30 characters)
- **English (`en-US` / `en-IN`):** `Disha - Rajasthan GK` (20 chars)
- **Hindi (`hi-IN`):** `दिशा - Rajasthan GK` (19 chars)

### Short Description (Max 80 characters)
- **English:** `100% ad-free Rajasthan GK MCQs, CBT mocks, notes & flashcards for RPSC & RSSB.` (78 chars)
- **Hindi:** `RPSC व RSSB परीक्षाओं के लिए 100% विज्ञापन-मुक्त राजस्थान GK प्रश्न, मॉक व नोट्स।` (80 chars)

### Full Description — English (`en-US` / `en-IN`)
```text
Disha - Rajasthan GK is a 100% ad-free, offline-first study companion built specifically for Rajasthan state competitive examinations (RPSC & RSSB).

Built with a calm, paper-like study notebook interface so you can focus strictly on accuracy, speed, and revision—with zero ads and zero distractions.

KEY FEATURES
• Exact Rajasthan GK Syllabus Index: Study strictly Subject-wise → Topic-wise across Geography (41 Districts / 7 Divisions), Economy (Economic Review 2025-26 & Budget 2026-27), Polity & Administration, History, Art & Culture, and General Knowledge.
• Detailed Explanations (व्याख्या): Every MCQ includes clear Hindi & English explanations so you understand the concept, not just the answer key.
• Real CBT Mock Tests: Timed practice sets (10 / 20 / 30 / 50 Qs) with RPSC/RSSB negative marking, question palette, mark-for-review, and instant performance analytics.
• Offline-First Study Notes & SM-2 Flashcards: Revise chapters cleanly offline with adjustable font sizes, bookmarks, personal notes, and spaced-repetition flashcards.
• Hindi Default + Instant Language Toggle: Defaults to crisp Devanagari Hindi (हिन्दी) with 1-tap switching to Bilingual or English anytime.
• Complete RPSC & RSSB Exam Coverage: RAS, Sub-Inspector (SI), CET (12th & Graduation), Patwar, REET, Junior Accountant, LDC, VDO, EO/RO, School Lecturer, Forest Guard, Police Constable, and Informatics Assistant.

100% AD-FREE & PRIVACY-FIRST
• Zero banner ads, zero interstitials, zero ad trackers.
• Automatic offline caching with lightweight cloud progress sync.

Feedback & Suggestions: https://t.me/its4samyak
Founder: Samyak Panchori
```

### Full Description — Hindi (`hi-IN`)
```text
दिशा (Disha - Rajasthan GK) राजस्थान की सभी प्रतियोगी परीक्षाओं (RPSC व RSSB) के लिए बनाया गया एक 100% विज्ञापन-मुक्त (Ad-Free) और ऑफ़लाइन-फ़र्स्ट स्टडी ऐप है।

मुख्य विशेषताएँ:
• सटीक विषय-वार व टॉपिक-वार सिलेबस: राजस्थान का भूगोल (नये 7 संभाग व 41 जिले), अर्थव्यवस्था (आर्थिक समीक्षा 2025-26 व बजट 2026-27), राजव्यवस्था, इतिहास, कला-संस्कृति और सामान्य ज्ञान।
• हर प्रश्न के साथ स्पष्ट व्याख्या (Hindi + English): हर MCQ के साथ सटीक व परीक्षोपयोगी व्याख्या।
• CBT मॉक टेस्ट व प्रैक्टिस सेट: 10 / 20 / 30 / 50 प्रश्नों के टाइमर-आधारित टेस्ट, नेगेटिव मार्किंग और तुरंत विश्लेषण।
• ऑफ़लाइन नोट्स व स्मार्ट फ्लैशकार्ड्स: बिना इंटरनेट रिवीज़न, बुकमार्क, पर्सनल नोट्स और SM-2 स्पेस्ड-रिपीटिशन फ्लैशकार्ड्स।
• हिन्दी डिफ़ॉल्ट + भाषा टॉगल: डिफ़ॉल्ट रूप से स्पष्ट हिन्दी (हिन्दी | English | Bilingual) में पढ़ाई।
• प्रमुख परीक्षाएँ कवर: RPSC RAS, SI, RSSB CET (12वीं व स्नातक), पटवार, REET, जूनियर अकाउंटेंट, LDC, VDO, EO/RO, स्कूल व्याख्याता, वनरक्षक व पुलिस कांस्टेबल।

सुझाव व फीडबैक: https://t.me/its4samyak
संस्थापक: Samyak Panchori
```

---

## 3. Google Play App Content & Data Safety Form Answers

| Play Console Declaration | Answer |
|---|---|
| **Contains ads?** | **No** (`play-services-ads` and `AD_ID` permission are completely removed) |
| **Advertising ID declaration** | **No** — App does not use Advertising ID |
| **Data collected or shared?** | **Yes (Collected, NOT shared with third parties)** |
| **Encrypted in transit?** | **Yes** (HTTPS/TLS to Supabase & Cloudflare) |
| **Account deletion available?** | **Yes** — In-app (`Profile → Privacy & Data Control → Delete Account`) + web/support request (`t.me/its4samyak`) |
| **Privacy Policy URL** | Host [`docs/PRIVACY_POLICY.md`](./PRIVACY_POLICY.md) on GitHub Pages or public URL and paste into Play Console |

### Data Safety — Collected Data Types (Supabase Auth & Sync Only)
1. **Personal info → Name**
   - Collected: Yes (optional display name) · Shared: No · Purpose: App functionality, Account management
2. **Personal info → Email address**
   - Collected: Yes · Shared: No · Purpose: Account management (Email/Google sign-in via Supabase Auth)
3. **Personal info → User IDs**
   - Collected: Yes (Supabase UUID) · Shared: No · Purpose: App functionality, Account management
4. **App activity → Other user-generated content / In-app progress**
   - Collected: Yes (test attempts, bookmarks, flashcard review states synced to your own Supabase account) · Shared: No · Purpose: App functionality (cross-device sync)

> **Not collected:** Location, Photos/Videos, Contacts, Financial info, Health/Fitness, Messages, Device/Ad IDs, Crash/Ad tracking profiles.

### Permissions Audited (`AndroidManifest.xml`)
- `android.permission.INTERNET` — Auth, progress sync, and study pack downloads.
- `android.permission.ACCESS_NETWORK_STATE` — Offline/online sync checks.
- No sensitive permissions (`CAMERA`, `LOCATION`, `STORAGE`, `AD_ID`, etc.).

---

## 4. Graphic & Screenshot Asset Requirements

| Asset | Required Size / Format | Notes |
|---|---|---|
| **App Icon (Play Store)** | `512 × 512 px` PNG (32-bit, no alpha) | Export from `ic_launcher_foreground` + royal-navy background |
| **Feature Graphic** | `1024 × 500 px` PNG/JPG | Highlight "Disha - Rajasthan GK · 100% Ad-Free · RPSC & RSSB" |
| **Phone Screenshots** | Min 2, recommended 6–8 (`1080 × 1920 px` or `9:16`) | Capture: (1) Home & Streak, (2) Subject → Topic Tree, (3) Hindi MCQ with व्याख्या, (4) CBT Mock Exam Palette, (5) Offline Notes Reader, (6) SM-2 Flashcards |
| **7" & 10" Tablet (Optional)** | `16:9` or `16:10` | Recommended for higher Play Store quality score |

---

## 5. Pre-Launch Backend Verification (Supabase Dashboard)

1. Open Supabase Dashboard → **Authentication → URL Configuration**:
   - Confirm `com.disha.app://auth-callback` is listed in **Redirect URLs**.
2. Open **Authentication → Providers**:
   - **Email:** Enabled (decide whether "Confirm email" stays ON or OFF; in-app error handling & Resend Verification button support both).
   - **Google:** Ensure Web Client ID & Secret are saved if you want Google Sign-In active (app also gracefully checks provider state before launching Chrome).
3. Open **Authentication → Settings → Password Security**:
   - Recommended: Enable **Leaked Password Protection** (flagged as an optional hardening notice by Supabase Security Advisors).
4. **Account Deletion RPC:** Already deployed (`public.delete_my_account()`) and restricted to `authenticated` users deleting only `auth.uid()`.
