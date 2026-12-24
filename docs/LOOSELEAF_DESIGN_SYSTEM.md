# Disha × Looseleaf Design System Specification

> **Design Reference:** Looseleaf — *shadcn/ui, drawn by hand* (`https://kevintngo.github.io/looseleaf/` by Kevin Ngo).
> **Product Goal:** Translate Looseleaf's deterministic paper-and-ink engineering philosophy into a native **Jetpack Compose** design system crafted for serious Rajasthan competitive examination aspirants studying in **Devanagari (Hindi)** and **English**.

---

## 1. Core Philosophy: Drawn System, Not a Costume

From studying Looseleaf's architecture, five engineering principles distinguish a mature hand-drawn interface from a cartoonish theme:

1. **Deterministic Seeded Ink Engine:** Every organic border, divider, checkbox tick, or underline is drawn by a pure deterministic geometry recipe (`SketchInkEngine`) seeded by a stable `seed: Int`. The same card renders the exact same subtle pen contour across recompositions—zero jitter, zero random flicker, zero bitmap stretching.
2. **Semantics Stay Native, Ink Sits Behind:** Accessibility semantics, touch targets (`>= 48dp` on Android), focus rings, and text layout live in standard Compose layouts; the hand-drawn `Canvas` / `drawBehind` stroke layer sits cleanly underneath.
3. **Tokenized Pen & Paper:** Ink color, stroke width, organic wobble amplitude, paper surface tint, and subtle ruled-margin cues are centralized in `DishaColorPalette` and `DishaSketchTokens`, allowing seamless Light Notebook and Dark Charcoal Notebook theming.
4. **Restraint Where Reading Speed Matters:** Looseleaf explicitly warns that loud sketch outlines hurt dense tables and timed analytical workflows. In **Disha**, Home, Practice, Notes, Flashcards, and Progress embrace full editorial notebook craft, whereas the **Active Mock Test Runner** dials down decorative noise to crisp ink strokes so speed and exam accuracy come first.
5. **Mature Academic Tone:** Warm archival cotton paper, fountain-pen charcoal ink, cobalt study-ink accents, amber highlighter swipes, muted terracotta/crimson teacher correction marks, and sage/forest green verification ticks.

---

## 2. Colour System (Light Paper & Dark Charcoal Notebook)

### Light Theme — Archival Study Notebook
| Token | Hex | Role |
|---|---|---|
| `paperCanvas` | `#F6F2E9` | Primary desk / notebook page background |
| `paperSurface` | `#FBF9F4` | Elevated card / sheet surface |
| `paperSurfaceAlt` | `#EFE9DC` | Subtle inset panels, search wells, inactive chips |
| `paperHighlight` | `#FFF6DC` | Warm amber sticky-note / callout background |
| `inkPrimary` | `#1F1D1A` | Primary fountain-pen ink text (WCAG AAA on `#F6F2E9`) |
| `inkSecondary` | `#575148` | Muted graphite labels, metadata, subtitles (WCAG AA) |
| `inkTertiary` | `#8A8276` | Captions, placeholders, ruled-paper grid lines |
| `inkStroke` | `#3A352E` | Primary hand-drawn border ink |
| `inkStrokeSubtle` | `#C7BEB0` | Secondary dividers, notebook rules |
| `blueInk` | `#2B547E` | Primary interactive accent (classic fountain-pen blue) |
| `blueInkContainer` | `#DCE7F2` | Selected state tint, active nav highlight |
| `amberHighlight` | `#C88A2E` | Highlighter accent, streak flame, mark-for-review warm cue |
| `amberContainer` | `#F8E8C8` | Amber badge / highlight surface |
| `correctionRed` | `#B4433B` | Teacher red-pen correction marks, wrong answers, timer alert |
| `correctionRedContainer` | `#F7DFDD` | Wrong option / error banner background |
| `successGreen` | `#2E6F4E` | Restrained green checkmarks, correct answers, mastered topics |
| `successGreenContainer` | `#DCEEE3` | Correct option / mastery badge background |
| `reviewIndigo` | `#5B4B8A` | CBT "Marked for Review" palette status |
| `reviewIndigoContainer` | `#E8E3F5` | Review status tint |

### Dark Theme — Charcoal & Chalkboard Notebook (Not Inverted Light!)
| Token | Hex | Role |
|---|---|---|
| `paperCanvas` | `#181715` | Deep warm charcoal desk background |
| `paperSurface` | `#22201D` | Matte dark-paper card surface |
| `paperSurfaceAlt` | `#2B2824` | Inset wells, input fields |
| `paperHighlight` | `#332B1E` | Warm dark amber note callout |
| `inkPrimary` | `#EFEAE0` | Warm ivory chalk/cream primary text |
| `inkSecondary` | `#B5AEA1` | Soft graphite secondary text |
| `inkTertiary` | `#7F786D` | Muted rules and captions |
| `inkStroke` | `#A69D8F` | Drawn chalk-ink card borders |
| `inkStrokeSubtle` | `#3D3933` | Subtle dark ruled lines |
| `blueInk` | `#7AAAD6` | Luminous muted steel-blue ink accent |
| `blueInkContainer` | `#243445` | Active tab / selected dark tint |
| `amberHighlight` | `#E2AD57` | Warm ochre highlight |
| `amberContainer` | `#3D311E` | Dark amber badge surface |
| `correctionRed` | `#E07A72` | Legible soft-red correction mark on charcoal |
| `correctionRedContainer` | `#3D2422` | Wrong answer dark tint |
| `successGreen` | `#69B38B` | Calm sage-emerald success indicator |
| `successGreenContainer` | `#1F352A` | Correct answer dark tint |
| `reviewIndigo` | `#A799D6` | Legible violet-indigo review indicator |
| `reviewIndigoContainer` | `#2D273D` | Review badge dark tint |

---

## 3. Typography & Devanagari Integrity

Hindi competitive exam questions and notes contain dense conjuncts (संयुक्ताक्षर), top matras (`ि`, `ी`, `ै`, `ौ`), and bottom matras (`ु`, `ू`, `ृ`). Broken line-heights cause severe vertical clipping.

### Font Pairing Strategy
- **Primary Reading & Devanagari Body (`BodyFontFamily`):** Android system Noto Sans / Noto Sans Devanagari (`FontFamily.SansSerif`) configured with **generous line-height multipliers (1.45×–1.55×)** and `PlatformTextStyle(includeFontPadding = true)` so top/bottom Devanagari matras are **never clipped**.
- **Editorial / Academic Headings (`EditorialSerifFamily`):** Classic book/serif (`FontFamily.Serif`) for screen titles, notebook headers, and note headings—evoking printed university textbooks and civil services study journals.
- **Handwritten Margin Annotations (`AnnotationFontFamily`):** Reserved *strictly* for small decorative accents (date stamps, "PYQ", "Note", margin tags, motivational captions) using italicized serif/cursive styling—never for MCQ stems, options, or body paragraphs.
- **Tabular Numerals:** `fontFeatureSettings = "tnum"` on countdown timers, RPSC floating-point scores (`+124.67`), and accuracy percentages so digits never shift horizontally during countdowns.

### Type Scale
| Role | Size | Line Height | Weight | Usage |
|---|---|---|---|---|
| `displayTitle` | 26sp | 36sp | Bold (Serif) | Dashboard greeting, Result score hero |
| `sectionHeader` | 20sp | 28sp | SemiBold (Serif) | `NotebookSectionHeader` titles |
| `cardTitle` | 16sp | 24sp | SemiBold (Sans) | Exam, Subject, Test, Question titles |
| `questionStem` | 16sp | 26sp | Medium (Sans) | MCQ stems (comfortable Hindi & English reading) |
| `body` | 15sp | 23sp | Normal (Sans) | Notes body (scalable 13sp–22sp), explanations |
| `label` | 13sp | 18sp | SemiBold (Sans) | Buttons, tabs, chip labels |
| `badge` | 11sp | 16sp | Medium (Sans) | `InkBadge`, PYQ tags, metadata |
| `marginNote` | 12sp | 16sp | Italic (Serif) | Handwritten-style margin annotations |

---

## 4. Reusable Component Architecture (`com.disha.app.ui.designsystem`)

Every component is built on top of `SketchInkEngine.kt` (seeded organic rounded rectangles, wavy hand-drawn underlines, double-stroke focus outlines, sketchy divider rules, and notebook paper backgrounds):

1. **`PaperBackground`**: Full-screen warm paper surface with subtle optional notebook dot-grid or faint horizontal ruled lines + vertical margin line (muted automatically in Dark Mode and Test Mode).
2. **`SketchCard`**: Organic hand-drawn card with seeded irregular pen border, optional offset ink shadow (`2dp`), optional top washi-tape / highlighter strip, and click ripple.
3. **`SketchButton`**: Primary (filled ink/blue ink), Secondary (outlined pen stroke), and Ghost variants with `>= 48dp` minimum height, tactile pressed offset, and disabled ink opacity.
4. **`SketchIconButton`**: `48dp × 48dp` hand-drawn circular/squircle ink button for back, search, bookmark, language toggle, and palette triggers.
5. **`NotebookSectionHeader`**: Editorial heading with a seeded hand-drawn underline accent, optional margin annotation, and optional action link (`View all →`).
6. **`HandDrawnDivider`**: Organic pen-drawn horizontal separator with subtle wobble and optional centered diamond/star glyph.
7. **`SketchProgressBar`**: Hand-drawn capsule track filled with diagonal ink-hatch or solid marker stroke.
8. **`SketchCheckbox` & `SketchRadioButton`**: Tactile `48dp` touch-target controls with hand-drawn box/circle and organic pen checkmark / ink-dot fill.
9. **`InkBadge`**: Compact hand-outlined pill/stamp badge (e.g., `PYQ 2023`, `RPSC`, `+2 / -0.67`, `Weak`, `Offline Ready`).
10. **`NotebookTab`**: Index-card / notebook tab strip with hand-drawn active bottom ink underline.
11. **`HandDrawnBottomNavigation`**: 5-item notebook tab bar (`Home`, `Practice`, `Tests`, `Notes`, `Progress`) with custom ink-drawn top border and highlighted active marker pill.
12. **`ExamCard`, `SubjectCard`, `ChapterCard`, `QuestionCard`**: Domain-specific notebook cards built exclusively from `SketchCard`, `SketchProgressBar`, and `InkBadge`.
13. **`IllustratedEmptyState`**: Custom vector-drawn notebook doodle illustrations (open notebook, pencil & compass, hourglass, trophy wreath) with calm copy and recovery CTA.
14. **`SketchCharts`**: Custom Canvas hand-drawn Bar Chart (Subject Accuracy) and Score Trend Line Chart (Historical Mock Scores) styled with ruled axes and ink markers.

---

## 5. Accessibility & Quality Guardrails

- **Touch Targets:** Minimum `48dp × 48dp` on all interactive buttons, palette cells, checkboxes, radio controls, and bottom nav items.
- **Contrast:** All text tokens satisfy WCAG AA (`>= 4.5:1` body, `>= 3:1` large text & UI strokes) in both Light Paper and Dark Charcoal modes.
- **Devanagari Safety:** No `maxLines = 1` without `TextOverflow.Ellipsis` + safe `lineHeight`, and `includeFontPadding = true` on all Hindi-capable text styles.
- **Motion Restraint:** Subtle `180–260ms` transitions (flashcard flip, tab highlight, progress sweep); zero gratuitous bounce or distracting particle animations.
