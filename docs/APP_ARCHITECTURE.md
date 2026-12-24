# Disha Product & Technical Architecture

## 1. Repository Audit & Incremental Evolution Plan

### Legacy Repository Inspection (`collabwithsamyak-bot/Disha`)
Prior to this engineering pass, the repository contained a minimal Expo / React Native UI prototype:
- 6 static screens (`app/(tabs)/index.tsx`, `tests.tsx`, `test/[id].tsx`, `results.tsx`, `library.tsx`, `notes.tsx`) with hardcoded JEE/NEET/UPSC placeholder strings, a fixed non-collapsible `Sidebar.tsx`, and minimal `PaperCard.tsx` styling.
- No database, no offline storage, no Rajasthan exam content, no RPSC marking logic, no analytics computation, no tests, and no native Android Gradle project (`android/` was generated transiently in CI).
- Existing brand icons (`assets/icon.png`, `assets/adaptive-icon.png`, `assets/splash.png`) were preserved.

### Target Native Android Architecture
To satisfy all native Android requirements (`Kotlin`, `Jetpack Compose`, `MVVM`, `Room`, `Supabase Auth + PostgreSQL`, `Cloudflare R2`, `WorkManager`, `AdMob`, and `./gradlew testDebugUnitTest assembleDebug`), the legacy Expo prototype is archived cleanly under `legacy-expo/` (preserving history without conflict) and the root repository is structured as a clean, production-ready **Android Gradle (Kotlin + Jetpack Compose)** project with package `com.disha.app`.

---

## 2. Layered MVVM Architecture

```text
com.disha.app
├── DishaApplication.kt                 # App container, Room DB, WorkManager sync scheduling
├── MainActivity.kt                     # Edge-to-edge Compose host, theme & language root
├── domain
│   ├── model/                          # Pure Kotlin models (Exam, Subject, Chapter, Question, MockTest, Note, Flashcard, Attempt, Analytics, AdminDraft, ContentPack)
│   └── scoring/
│       ├── RpscScoringEngine.kt        # Exact floating-point +2 / -2/3 / 0 engine + analytics math
│       └── SpacedRepetitionEngine.kt   # SM-2 algorithm for flashcards (Again/Hard/Good/Easy)
├── data
│   ├── local/
│   │   ├── DishaDatabase.kt            # Room offline-first SQLite database (v1)
│   │   ├── dao/                        # ExamDao, QuestionDao, AttemptDao, NoteDao, FlashcardDao, UserPrefsDao, PackDao, AdminDraftDao
│   │   ├── entity/                     # Normalized Room entities with indices & foreign keys
│   │   └── SeedDataProvider.kt         # Authentic bilingual Rajasthan exam starter corpus (RPSC RAS, RSSB CET, Patwar, REET, 3rd Grade, Rajasthan Police)
│   ├── remote/
│   │   ├── SupabaseGateway.kt          # Ktor-based Supabase Auth (Email/Anonymous/Google) + PostgREST sync + approved R2 manifests
│   │   ├── CloudflareR2PackClient.kt   # Compressed content pack download, SHA-256 integrity verification, local caching
│   │   └── AdminContentPipeline.kt     # Secure admin-only editorial pipeline (authorized doc upload, pattern analysis, MCQ/note generation)
│   ├── sync/
│   │   └── ContentSyncWorker.kt        # WorkManager periodic & one-off background synchronization
│   ├── ads/
│   │   └── AdPolicyManager.kt          # Controlled AdMob policy (Home/Practice banners only, throttled post-test interstitial, optional rewarded; ZERO ads in Tests/Notes/Flashcards/Admin)
│   └── repository/
│       └── DishaRepository.kt          # Single source of truth coordinating Room, scoring, sync, packs, and admin approval gate
├── ui
│   ├── designsystem/                   # Looseleaf tokens, Light/Dark themes, Devanagari typography, SketchInkEngine, 17 reusable notebook components, SketchCharts, Doodle vectors
│   ├── navigation/                     # Type-safe Compose Navigation graph & bottom navigation shell
│   ├── state/                          # DishaViewModel (MVVM StateFlows for all student & admin workflows)
│   └── screens/
│       ├── home/                       # Compact personalized study dashboard
│       ├── exams/                      # Rajasthan exam selection, search, filters, syllabus & exam info
│       ├── practice/                   # Subject/Chapter/Topic/Custom/Daily/Timed/Mixed practice with integrated PYQs
│       ├── tests/                      # Mock test catalog, Instructions, full-screen CBT Test Runner, Result Summary & Detailed Solutions
│       ├── notes/                      # Subject/Chapter notebook reader, adjustable font size, highlights, bookmarks, personal notes
│       ├── flashcards/                 # Flip animation, SM-2 spaced repetition, daily revision targets
│       ├── analytics/                  # Real-data preparation analytics, score trends, subject/chapter accuracy, weak topics, test history
│       ├── search/                     # Global search across exams, subjects, chapters, questions, notes, tests
│       ├── profile/                    # Profile, target exam, language, light/dark theme, daily target, offline packs, notifications, auth
│       └── admin/                      # Strictly role-gated Admin Content Studio (Upload -> Analyze -> Generate -> Review -> Approve/Reject -> Publish)
```

---

## 3. RPSC Scoring Engine Specification

The RPSC marking scheme is preserved with full IEEE-754 `Double` floating-point precision:

$$\text{Correct} = +2.0, \qquad \text{Incorrect} = -\frac{2}{3} \approx -0.6666667, \qquad \text{Unanswered} = 0.0$$

$$\text{Net Score} = (C \times 2.0) - \left(W \times \frac{2.0}{3.0}\right)$$

- **Custom Exam Schemes:** `MarkingScheme(correctMarks = 2.0, negativeMarks = 2.0 / 3.0, unansweredMarks = 0.0)` is the default RPSC/RSSB scheme and is configurable per exam (e.g., REET qualifying has `negativeMarks = 0.0`, while RPSC RAS / Patwar / 3rd Grade / CET use `1/3` negative deduction).
- **Accuracy Calculation:** `accuracyPercent = if (attempted == 0) 0.0 else (correct.toDouble() / attempted) * 100.0`
- **No Fake Statistics:** Rank/percentile benchmarks are never fabricated; when offline or before cohort sync, Disha displays transparent local percentile readiness based on actual historical cut-off targets and real personal score trends.

---

## 4. Content Delivery & Offline Pack Architecture (Cloudflare R2 + Room)

To keep the APK lightweight while supporting tens of thousands of bilingual MCQs and notes:
1. **Minimal Core Seed:** APK ships with a compact, curated bilingual Rajasthan starter dataset so the app is immediately functional offline on first launch.
2. **Remote Compressed Packs (Cloudflare R2):** Large subject/exam packs (`.json.gz`) live in Cloudflare R2 with a signed manifest (`packId`, `examId`, `version`, `sizeBytes`, `sha256`, `downloadUrl`).
3. **Download & Integrity Verification:** `CloudflareR2PackClient` downloads selected packs to app-private storage, computes the SHA-256 digest (`MessageDigest.getInstance("SHA-256")`), rejects tampered or corrupted packs, decompresses (`GZIPInputStream`), and upserts into Room transactionally.
4. **Background Sync (`WorkManager`):** `ContentSyncWorker` runs on network-connected constraints to sync approved question updates, user bookmarks, and attempt summaries.

---

## 5. Admin Content Management Ecosystem (Zero Student AI Exposure)

**Strict Security & Product Boundary:**
- **Students NEVER see AI chat, AI tutors, or AI generators.** Zero student routes, buttons, or ViewModels invoke AI APIs.
- **Role-Gated Admin Studio:** Accessible only when an authenticated account holds the `ADMIN` role (verified via Firebase Auth custom claims in production, with a clearly labeled local Admin Reviewer sign-in gate for offline QA verification).
- **6-Stage Editorial Pipeline:**
  1. **Upload Material:** Register authorized syllabus PDFs, standard textbooks, or official PYQ papers with metadata and source attribution.
  2. **Pattern Analysis:** Inspect topic distribution, difficulty balance, and RPSC exam format rules.
  3. **Generate Drafts:** Admin-only backend API generates candidate bilingual MCQs, study notes, or mind-map outlines strictly grounded in the uploaded authorized source.
  4. **Human Editorial Review:** Admin inspects bilingual Hindi/English text, options, answer key, explanation, and duplicate-similarity warnings.
  5. **Approve or Reject:** Every draft starts as `PENDING_REVIEW`. Only explicit `APPROVED` items can advance; rejected items record a rejection reason and never reach students.
  6. **Publish to Question Bank:** Publishing writes approved items into the live Room/Firestore question & notes catalog (and marks them for next R2 content pack build) with automatic deduplication hashing (`contentHash`) to prevent repetition at scale.

---

## 6. Ethical AdMob Monetization Policy

Implemented centrally via `AdPolicyManager`:
- **Allowed Banner Surfaces:** Compact, clearly labeled native/banner slot only on **Home** (bottom) and **Practice** hub.
- **Strictly Ad-Free Zones:** Mock Test Instructions, Active CBT Test Runner, Test Result Analysis, Study Notes Reader, Flashcards, and Admin Studio.
- **Controlled Post-Test Interstitial:** Eligible *only* after completing a full mock test and respecting a minimum cooldown (e.g., 15 minutes and max 1 per 2 completed mocks), never interrupting exam submission or solution review.
- **Optional Rewarded Ad:** Strictly opt-in (e.g., unlock bonus custom practice pack download boost) — never gating essential mock tests or core learning.
