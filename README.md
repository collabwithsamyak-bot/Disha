# Disha — Rajasthan Competitive Exam Preparation App (Native Android)

Disha combines the examination preparation depth of a structured CBT test platform with a distinctive **Looseleaf-inspired hand-drawn academic notebook** visual language, engineered natively for Android in **Kotlin & Jetpack Compose**.

## Core Capabilities
- **Rajasthan Exam Ecosystem:** RPSC RAS Prelims, RSSB CET (Graduation & 12th), Rajasthan Patwar, REET (Level 1 & 2), 3rd Grade Teacher (REET Mains), Rajasthan Police (Constable & SI), and RPSC 1st Grade School Lecturer.
- **Looseleaf Hand-Drawn Notebook Design System:** Deterministic seeded pen-stroke `SketchInkEngine`, warm archival Light Paper & Charcoal Dark Notebook themes, Devanagari-safe Hindi + English typography, custom doodle illustrations, and hand-drawn analytics charts.
- **Real-Exam CBT Mock Test Simulator:** Pre-test instructions, ticking countdown timer, auto-save, auto-submit, mid-test bilingual switching (`EN` / `हिं` / `Bilingual`), section jumps, 5-state Question Palette, Mark for Review, exact floating-point RPSC scoring (`+2.0` / `-2/3` / `0.0`), and filterable detailed solutions.
- **Integrated Practice & PYQs:** Subject, chapter, topic, custom, timed, mixed, and bookmarked practice with Previous-Year Questions woven directly into chapters (no separate fragmented PYQ tab).
- **Study Notebook & SM-2 Flashcards:** Bilingual offline notes with adjustable font size, reading progress, margin highlights, personal notes, and 3D-flipping SM-2 spaced-repetition flashcards.
- **Honest Real-Data Analytics:** Score trends, subject/chapter accuracy, negative-marking impact, weak-topic drills, and clickable test history computed strictly from persisted Room attempts.
- **Offline-First & Zero-Cost Scalable Delivery:** Room SQLite database, **Supabase** (Ktor Auth + PostgreSQL sync for profiles, attempts, bookmarks, SM-2 flashcards, and approved manifests), **Cloudflare R2** compressed `.json.gz` packs with SHA-256 verification, WorkManager background sync, and policy-gated AdMob placements (zero ads in Tests, Notes, Flashcards, or Admin).
- **Isolated Admin Content Studio:** Role-gated (`ADMIN`) editorial workflow (Upload → Analyze → Generate Drafts → Review → Approve/Reject → Publish). Zero AI exposure to students.

## Architecture Documentation
- [DESIGN.md](DESIGN.md) (synthesized from Looseleaf & `docs/design-systems/awesome-design-md`)
- [docs/TESTBOOK_PRODUCT_AUDIT.md](docs/TESTBOOK_PRODUCT_AUDIT.md)
- [docs/LOOSELEAF_DESIGN_SYSTEM.md](docs/LOOSELEAF_DESIGN_SYSTEM.md)
- [docs/APP_ARCHITECTURE.md](docs/APP_ARCHITECTURE.md)
- [docs/IMPLEMENTATION_STATUS.md](docs/IMPLEMENTATION_STATUS.md)

## Build & Verify
```bash
./gradlew testDebugUnitTest assembleDebug
```
Debug APK output: `app/build/outputs/apk/debug/app-debug.apk`

> Note: The initial Expo/React Native UI scaffold has been preserved under `legacy-expo/` for reference.