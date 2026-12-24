# Testbook Product Audit & Reverse-Engineering Dossier

> **Audit Scope & Provenance Disclosure**
>
> - **Reference Target:** Testbook (`com.testbook.tbapp`, `https://play.google.com/store/apps/details?id=com.testbook.tbapp`) and official public web surfaces (`testbook.com`, `testbook.com/rpsc-ras`, `testbook.com/pass`, `testbook.com/online-test-series`, `testbook.com/free-live-tests-and-quizzes`).
> - **Inspection Method:** Direct APK execution on an Android emulator was **not available** in this headless Linux build environment (`emulator` and Play Store binaries are absent). Accordingly, this audit strictly separates **Observed Functionality** (verified from official Google Play Store listing metadata, verified user reviews, and Testbook's public web platform & RPSC RAS hub pages) from **Inferred / Documented Functionality** (derived from official Testbook help/blog onboarding walkthroughs, public test analysis PDFs, and standard Indian CBT examination interface specifications).
> - **Originality Guarantee:** No proprietary Testbook source code, APKs, visual assets, copy, or branding are copied. Every feature adopted into **Disha** is independently architected for Rajasthan competitive examinations with a distinct notebook-inspired design system.

---

## 1. Feature Inventory

| Domain | Feature | Evidence Status | Notes |
|---|---|---|---|
| **Account & Access** | Mobile OTP registration / login ("Continue with your mobile number") | Observed (`testbook.com/login`) | Low-friction phone-first auth; also offers email/social on mobile apps (Inferred). |
| **Exam Catalog** | 250+ State Exams, SSC, Railways, Banking, Teaching, Defence, UPSC, State PSCs | Observed (Play Store & `testbook.com/rpsc-ras`) | Rajasthan exams include RPSC RAS, Rajasthan Patwari, REET, RPSC School Lecturer, RPSC EO/RO, Rajasthan Police. |
| **Exam Hubs** | Dedicated exam landing page with Overview, Exam Info, Test Series, Quizzes, Prev. Papers, Syllabus, Cut Off, Answer Key, Vacancy, Eligibility | Observed (`testbook.com/rpsc-ras`) | High SEO density; combines static informational articles with interactive test launches. |
| **Test Series** | Tiered mock collections: Full Tests, Subject Tests, Chapter Tests, Current Affairs Boosters, Regional GK packs (e.g., *पधारो म्हारे देस* Rajasthan GK), Previous Year Papers | Observed (`testbook.com/rpsc-ras`) | E.g., RPSC RAS Prelims 2026 Test Series lists 272 total tests (1 free, remaining gated by Pass). |
| **Daily & Live Quizzes** | Short timed free quizzes (e.g., 6 Qs / 5 mins, 15 Qs / 18 mins) with expiration windows & live leaderboards | Observed (`testbook.com/rpsc-ras`, `free-live-tests-and-quizzes`) | Drives daily habit formation and funnel conversion to Pass. |
| **CBT Test Engine** | Real-exam interface with countdown timer, section tabs, 5-state question palette, Save & Next, Mark for Review, bilingual Hindi/English switching, auto-submit | Observed + Inferred (Play Store claim + CBT standard & Testbook docs) | Mirrors NTA/TCS iON/RPSC CBT patterns; supports re-attempt mode on Pass Pro. |
| **Performance Analytics** | Score, Accuracy %, Percentile, All India Rank (AIR), Sectional summary, Time spent, Strong/Weak topics, Estimated cut-off comparison | Observed (`testbook.com` & Testbook Rank Predictor report) | Immediate post-submission summary followed by question-by-question solutions. |
| **Study Notes & PDFs** | Bilingual Hindi & English chapter-wise notes, Daily Current Affairs PDFs, GK Capsules | Observed (Play Store & Pass Pro Max) | Added to Pass Pro Max tier in 2025. |
| **Video Courses** | SuperCoaching / Super Pass Live (750+ courses, live classes, 1:1 mentorship) | Observed (Play Store & `super-pass-live-coaching`) | Heavy monetization layer; visually dominates home and exam pages. |
| **Practice & PYQs** | Unlimited topic/chapter MCQ practice, 30,000+ Previous Year Papers, Re-Attempt Mode | Observed (`testbook.com/pass`) | PYQs are split into a separate top-level nav tab AND inside test series. |
| **Doubt Resolution** | Realtime Doubt Support & AI Doubt Solving | Observed (Play Store Pass description) | Exposes AI doubt solving directly to students (explicitly **excluded** from Disha student app). |
| **Bookmarks / Saved** | Save important Tests & Questions to revise or reattempt later | Observed (`testbook.com/online-test-series`) | Critical for post-mock error-log revision. |
| **Subscriptions** | Multi-tier Pass, Pass Pro, Pass Pro Max, SuperCoaching, Super Pass Live (`₹1` 2-day trial auto-renewing to `₹699/90d`) | Observed (Play Store reviews & `testbook.com/rpsc-ras`) | Major source of negative 1-star user reviews due to unexpected UPI AutoPay deductions. |

---

## 2. Screen-by-Screen Breakdown

### 2.1 Onboarding, Registration & Exam Selection
- **Observed:** Mobile-number-first sign-in (`Continue with your mobile number`), followed by selecting one or more target exam goals (e.g., RPSC RAS, SSC CGL, REET).
- **Inferred (Android app):** Language preference selector (English / Hindi / 12+ regional languages) appears early so exam feeds and questions default to the aspirant's study medium.
- **UX Observation:** Fast initial entry, though upsell modals ("₹1 trial for Super Pass Live") frequently interrupt before the user experiences core value.

### 2.2 Home Dashboard & Bottom Navigation
- **Observed (Web mobile bar & Play Store):** Core primary navigation hubs center on **Home / Exams**, **Tests** (Test Series & Live Quizzes), **SuperCoaching** (Courses), **Practice / Pass**.
- **Inferred (Android bottom bar):** 4–5 tabs (Home, SuperCoaching, Tests, Skill/Practice or Pass, Profile/Drawer), paired with a top exam-goal switcher pill, global search bar, and notification bell.
- **Home Content Modules (Observed/Inferred):**
  1. Target exam switcher & quick search.
  2. Promotional subscription / ₹1 trial carousel (high visual noise).
  3. Free Live Tests & Daily Quizzes strip.
  4. Enrolled Test Series ("Continue Attempting").
  5. Daily Current Affairs & GK Capsules.
  6. Exam alerts / official notification updates.

### 2.3 Exam-Specific Dashboard (e.g., RPSC RAS)
- **Observed (`testbook.com/rpsc-ras`):** Organized via horizontal sub-tabs: `Overview`, `Exam Info`, `Super Coaching`, `Test Series`, `Quizzes`, `Prev. Papers`.
- **Strength:** Keeps syllabus, vacancy breakdown, exam dates, and mock tests anchored under a single exam hub.
- **Weakness:** Overloaded with SEO text blocks, repeated "Download PDF" CTAs, and coaching cards that bury actual practice actions.

### 2.4 Test Series & Practice Organization
- **Observed:** Hierarchical drill-down: `Exam -> Test Series -> Category Tabs (Full Tests / Chapter Tests / Subject Tests / Regional GK / PYPs) -> Individual Test Card`.
- Each Test Card displays: Title, Free/Lock badge, Question count, Total marks, Duration in minutes, Languages (`English, Hindi`), User attempt count, and primary CTA (`Start Now` / `Resume` / `View Analysis`).

### 2.5 Complete Test-Taking Workflow (CBT Interface)
- **Step 1 — Pre-Test Instructions (Inferred/Standard CBT):** Marking scheme (+marks, negative marks, 5th-option / unanswered rules), duration, section overview, default language picker, and declaration checkbox before starting.
- **Step 2 — Full-Screen Active Test Runner (Observed/Inferred):**
  - **Top Bar:** Countdown timer (HH:MM:SS), Section selector dropdown/tabs, Language toggle (`EN / हिं`), Pause/Menu, Question Palette drawer trigger.
  - **Question Canvas:** Question number, per-question timer or marks badge (`+2.0 / -0.67`), scrollable stem, 4 (or 5 for RPSC OMR awareness) selectable option cards, bookmark/report icon.
  - **Bottom Action Dock:** `Clear Response`, `Mark for Review & Next`, `Previous`, `Save & Next`.
  - **Question Palette Drawer (Standard CBT 5-State Matrix):**
    1. **Not Visited** (Neutral / Grey)
    2. **Not Answered** (Visited & skipped — Soft Red)
    3. **Answered** (Saved response — Green)
    4. **Marked for Review** (Unanswered — Indigo/Violet)
    5. **Answered & Marked for Review** (Evaluated + flagged — Violet with green indicator)
- **Step 3 — Submission & Auto-Submit:**
  - Manual submit opens a **Submission Summary Dialog** showing counts per status (Answered, Not Answered, Marked, Not Visited) to prevent accidental blank submissions.
  - Timer reaching `00:00:00` triggers automatic submission and persists the attempt immediately.

### 2.6 Result Screen, Performance Analytics & Detailed Solutions
- **Observed (`Testbook Rank Predictor Analysis` & Play Store):**
  - **Headline Scoreboard:** Raw Score / Max Marks (floating-point precision for negative marking), Accuracy %, Attempted / Total, Time Taken / Allotted, Percentile & Rank (when peer benchmarks exist), Cut-off comparison.
  - **Sectional & Subject Breakdown:** Table/bars showing Attempted, Correct, Incorrect, Marks, Accuracy %, and Time per section/subject.
  - **Weak & Strong Topics:** Ranked list of chapters by lowest accuracy / highest negative marks.
  - **Detailed Solutions Mode:** Filterable question viewer (`All`, `Incorrect`, `Unattempted`, `Marked`, `Bookmarked`) displaying user's choice vs. correct option, step-by-step bilingual explanation, and one-tap bookmark/flashcard conversion.

### 2.7 Notes, Current Affairs, Bookmarks, Search & Profile
- **Notes & PDFs (Observed):** Chapter-wise notes in Hindi & English + Daily Current Affairs capsules.
- **Bookmarks (Observed):** Saved questions & saved tests accessible for focused revision.
- **Search (Inferred):** Unified search across exams, test series, questions, and notes.
- **Profile & Settings (Inferred):** Exam goals, language preference, saved items, attempt history, subscription management, notification toggles.

---

## 3. Navigation Hierarchy

```text
Root App
├── Onboarding & Auth (Phone / Email / Guest Study Mode -> Target Exam & Language Setup)
├── Main Shell (Bottom Navigation)
│   ├── 1. Home (Target Exam Switcher, Daily Target, Streak, Daily Quiz, Continue Learning, Updates)
│   ├── 2. Practice (Subjects -> Chapters -> Topics, PYQs Integrated, Custom Sets, Flashcards)
│   ├── 3. Mock Tests (Test Series -> Full / Sectional / Chapter / PYQ Tests -> Instructions -> Runner)
│   ├── 4. Notes (Subject -> Chapter Reader, Adjustable Typography, Highlights, Bookmarks, Offline)
│   └── 5. Progress (Analytics Dashboard, Score Trends, Subject/Chapter Accuracy, Weak Areas, History)
└── Contextual / Global Flows
    ├── Global Search (Exams, Subjects, Chapters, Questions, Notes, Tests)
    ├── Exam Selection & Syllabus Hub (RPSC RAS, RSSB CET, Patwar, REET, 3rd Grade, Rajasthan Police)
    ├── Full-Screen CBT Test Runner (Zero chrome, zero ads) -> Result Summary -> Detailed Solutions
    ├── Profile & Settings (Account, Exam Goal, Language, Light/Dark Notebook Theme, Offline Packs)
    └── Admin Content Studio (Strictly role-gated; isolated from student navigation)
```

---

## 4. Core User Journeys

1. **First-Time Aspirant Setup:** Launch -> Sign in (or continue offline) -> Pick Rajasthan exam (e.g., *RPSC RAS*) & study language (*Hindi / English / Bilingual*) -> Set daily study target (e.g., 30 questions/day) -> Land on personalized notebook Home.
2. **Daily 10-Minute Habit Loop:** Open Home -> Tap Today's Daily Quiz -> Answer 10 curated questions -> Review instant explanations -> Streak increments & daily goal ring updates.
3. **Full-Length Exam Simulation:** Open Tests -> Select *RPSC RAS Prelims Full Mock* -> Read marking scheme (`+2 / -2/3 / 0`) -> Attempt with live timer, language switch, palette jumps, and Mark for Review -> Confirm submit -> Inspect exact floating-point score, subject breakdown, and filter Incorrect solutions -> Bookmark weak questions.
4. **Targeted Weak-Area Remediation:** Open Progress -> Spot weak chapter (e.g., *Rajasthan Polity* at 45% accuracy) -> Tap chapter -> Launch focused Practice set (including integrated PYQs) + open corresponding Notebook Notes & Spaced-Repetition Flashcards.
5. **Offline Commute Study:** Open Profile/Offline Packs -> Download compressed Rajasthan GK pack -> Verify SHA-256 checksum -> Practice MCQs, read Notes, and review Flashcards completely offline -> Auto-sync attempts via WorkManager when back online.

---

## 5. Component Inventory (Observed & Adapted)

- **Navigation & Framing:** Exam Selector Pill, Bottom Navigation Bar, Section Tabs, Top Search Bar.
- **Discovery & Cards:** Exam Goal Card, Test Series Summary Card, Individual Test Row Card, Subject/Chapter Progress Card, Daily Quiz Card, Note Chapter Card.
- **Assessment & Interactive Controls:** Bilingual Toggle Pill, Countdown Timer Badge, 5-State Question Palette Grid, Option Selector Card (Radio), Multi-select Filter Chips, Mark-for-Review Toggle, Submission Confirmation Modal.
- **Analytics & Learning:** Score Gauge / Progress Bar, Accuracy & Score Trend Chart, Subject Comparison Bars, Weak-Topic Callout Card, Flip Flashcard with SM-2 Difficulty Controls (Again / Hard / Good / Easy).

---

## 6. Functional Interactions & Edge Cases

- **Auto-Save on Every Tap:** In a mock test, selecting an option or marking for review persists immediately to Room so process death or battery drain never loses exam progress.
- **Mid-Test Bilingual Switching:** Toggling Hindi/English swaps the active question stem, options, and explanation instantaneously without resetting the timer or selected answer.
- **Floating-Point Scoring Accuracy:** RPSC exams use fractional negative marking (`-2/3 ≈ -0.6667` when `+2` per correct answer). Integer truncation causes cumulative rank and cutoff errors; all scoring must use `Double` arithmetic with consistent 2-decimal display formatting.
- **Timer Auto-Submit:** When remaining seconds reach `0`, inputs lock and the attempt submits automatically with zero data loss.

---

## 7. Data Requirements

- **Exams & Syllabus:** Exam metadata, conducting body (RPSC / RSSB / Police / BSER), vacancies/pattern, marking scheme (`correctMarks`, `negativeMarks`, `unansweredMarks`), duration, language support.
- **Hierarchical Taxonomy:** `Exam -> Subject -> Chapter -> Topic` with bilingual titles (`titleEn`, `titleHi`).
- **Question Bank:** Bilingual stems, 4 options (`optionsEn`, `optionsHi`), `correctIndex`, bilingual detailed explanations, `difficulty`, `isPyq`, `pyqYear`, `pyqExamLabel`, `approvalStatus` (`DRAFT`, `PENDING_REVIEW`, `APPROVED`, `REJECTED`), content pack ID.
- **Mock Tests & Attempts:** Test definitions, ordered question mappings, in-progress draft snapshots (per-question selected option, status, time spent), completed attempt records with floating-point scores and per-subject aggregates.
- **Study Notes & Flashcards:** Structured bilingual Markdown/section notes with highlights, reading progress, bookmarks, and SM-2 spaced-repetition state (`intervalDays`, `easeFactor`, `repetitions`, `nextReviewAt`).
- **User Preferences & Sync:** Target exam, preferred language, theme mode, daily question target, streak dates, downloaded content pack manifests & SHA-256 verification state.

---

## 8. Strengths & Weaknesses of Testbook

### Strengths
1. **Unmatched Exam Structure:** Granular breakdown into Full Tests, Subject Tests, Chapter Tests, Regional GK (*पधारो म्हारे देस*), and Previous Year Papers.
2. **Real CBT Exam Fidelity:** Accurate timer, 5-state palette, bilingual switch, and marking scheme fidelity build genuine exam-day muscle memory.
3. **Actionable Post-Test Analysis:** Accuracy, time spent, sectional summaries, and weak-chapter identification turn mock tests into diagnostic tools.
4. **High Bilingual Coverage:** Seamless Hindi and English support makes it accessible to Tier-2/Tier-3 and state-PSC aspirants.

### Weaknesses (Verified via Play Store Reviews & Web Inspection)
1. **Aggressive Monetization & AutoPay Friction:** Verified Dec 2026 Play Store reviews highlight widespread frustration with `₹1` trials auto-renewing to `₹699–₹799` via UPI AutoPay and poor refund support.
2. **Severe Visual & Information Clutter:** Home and exam pages mix coaching ads, trial banners, SEO blocks, WhatsApp chat popups, and overlapping subscription tiers (Pass vs Pass Pro vs Pass Pro Max vs Super Pass Live).
3. **Fragmented Navigation:** PYQs are duplicated across separate tabs and test series, forcing users to hunt for chapter-level past questions.
4. **Generic Corporate EdTech UI:** Bright blue/cyan cards and dense promotional banners create cognitive fatigue during 4–6 hour study sessions.
5. **Weak Retention Tools:** No built-in spaced-repetition flashcards tied directly to notes and wrong mock-test answers.

---

## 9. Features Worth Adopting in Disha

- Real-exam CBT test interface (5-state question palette, Save & Next, Mark for Review, Clear Response, auto-submit, submission summary dialog).
- Instant bilingual Hindi/English switching at both app level and question level.
- Granular exam hierarchy (Full Mocks, Sectional, Chapter, Daily Quiz, Rajasthan GK).
- Deep post-test diagnostics (floating-point score, accuracy, time per question, subject/chapter accuracy, weak-area detection, filterable detailed solutions).
- Bookmarking questions and notes for focused revision.
- Lightweight offline-first access to downloaded study packs.

---

## 10. Strategic Opportunities to Improve Upon Testbook

1. **Calm, Academic Notebook Identity (Looseleaf System):** Replace promotional clutter with a warm paper-and-ink study environment that reduces eye strain and feels like a serious scholar's desk.
2. **Unified PYQ Integration:** Eliminate the redundant separate PYQ tab; weave tagged Previous-Year Questions (`PYQ · RAS 2023`, `PYQ · Patwar 2021`) directly into Exam Hubs, Chapter Practice, and Mock Tests with an instant "PYQ Only" filter.
3. **Built-In Spaced-Repetition Flashcards (SM-2):** Let aspirants drill high-yield Rajasthan facts and turn missed questions into scheduled revision cards.
4. **Honest, Real-Data Analytics Only:** Never fabricate fake All-India Ranks or dummy stats; compute every metric strictly from the user's actual Room-persisted attempts and show clear empty states before the first test.
5. **Distraction-Free Examination & Ethical Monetization:** Zero AutoPay traps, zero ads during mock tests/notes/flashcards/admin flows, and restrained banner placements only on Home/Practice.
6. **Human-Verified Content Pipeline (Admin-Only AI):** Keep students focused on curated, admin-approved questions and notes—never expose hallucination-prone AI chat directly to exam candidates.
