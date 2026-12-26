# Privacy Policy — Disha - Rajasthan GK

**Effective Date:** December 26, 2026  
**Developer / Founder:** Samyak Panchori  
**App Package:** `com.disha.app`  
**Support & Feedback:** [t.me/its4samyak](https://t.me/its4samyak)

---

## 1. Overview
**Disha - Rajasthan GK** is a 100% ad-free, offline-first study application for Rajasthan competitive examinations (RPSC RAS, SI, RSSB CET, Patwar, REET, Junior Accountant, LDC, VDO, and related state exams). We collect only the minimum information required to authenticate your account and sync your study progress across devices.

## 2. Information We Collect
When you create an account or sign in (via Email/Password or Google Sign-In powered by **Supabase Auth**):
- **Account Identifiers:** Email address, display name, and internal user ID.
- **Study Progress Data:** Selected target exam, preferred study language (Hindi/English/Bilingual), daily question target, study streak, mock test attempts & scores, bookmarked questions/notes, and SM-2 flashcard review intervals.

## 3. Data Stored Locally on Your Device
- Downloaded Rajasthan GK study packs, personal study notes, and cached progress are stored locally on your device using Android Room (SQLite) so you can study offline without internet access.

## 4. Zero Ads & Zero Third-Party Ad Trackers
- **Disha - Rajasthan GK contains NO advertisements.**
- We do **not** integrate Google AdMob or any third-party advertising SDKs.
- We do **not** access your Android Advertising ID (`AD_ID`), location, contacts, camera, microphone, or SMS.
- We **never** sell, rent, or trade your personal information.

## 5. Third-Party Infrastructure Providers
To operate the app reliably, we use:
- **Supabase** (Authentication & PostgreSQL cloud sync, protected by Row-Level Security so only you can read or write your own study records).
- **Cloudflare Workers** (Read-only CDN delivery of compressed public Rajasthan GK study packs — no personal data is sent to Cloudflare).

## 6. Data Security
- All communication between the app, Supabase, and Cloudflare uses **HTTPS / TLS encryption in transit**.
- Cloud database records are isolated per user via PostgreSQL Row-Level Security (`auth.uid() = user_id`).

## 7. Account & Data Deletion
You can permanently delete your Disha account and all associated cloud and local study data at any time:
1. Open **Disha - Rajasthan GK** → **Profile & Study Settings** → **Privacy & Data Control** → tap **Delete Account**.
2. Confirm deletion. This immediately and permanently removes:
   - Your Supabase authentication account (`auth.users`)
   - Your synced profile, test attempts, bookmarks, and flashcard states
   - Your local study progress, bookmarks, and personal notes on the device.

If you cannot access the app and need manual account deletion, message **[t.me/its4samyak](https://t.me/its4samyak)** with your registered email address and your account will be deleted within 7 business days.

## 8. Children's Privacy
Disha - Rajasthan GK is designed for competitive exam aspirants (typically 18+ years old) and is not directed to children under 13. We do not knowingly collect personal information from children under 13.

## 9. Changes to This Policy
If we update this Privacy Policy, we will update the Effective Date above and reflect the revised policy both in this repository and inside the app.

## 10. Contact
For privacy questions, corrections, or data deletion requests, contact Founder **Samyak Panchori** at **[https://t.me/its4samyak](https://t.me/its4samyak)**.
