---
version: "1.0"
name: Disha Academic Notebook Design System
derivedFrom:
  - "Looseleaf (hand-drawn shadcn/ui ink engine — kevintngo.github.io/looseleaf)"
  - "docs/design-systems/awesome-design-md/design-md/anthropic/DESIGN.md (warm ivory paper, deep espresso ink, oat pills)"
  - "docs/design-systems/awesome-design-md/design-md/claude/DESIGN.md (warm parchment canvas, terracotta-amber editorial accents, charcoal dark surfaces)"
  - "docs/design-systems/awesome-design-md/design-md/notion/DESIGN.md (calm academic workspace hierarchy & soft pastel knowledge-card tints)"
description: "Disha's signature visual language for Rajasthan competitive exam preparation (RPSC RAS, RSSB CET, Patwar, REET, 3rd Grade Teacher, Rajasthan Police). Combines Looseleaf's deterministic hand-drawn pen-and-ink craft with Anthropic/Claude warm archival ivory paper and Notion's calm academic scannability across Devanagari (Hindi) and English."

colors:
  # Light Archival Paper (Anthropic/Claude warm ivory + Looseleaf ink)
  canvas-light: "#faf9f5"
  surface-paper-light: "#ffffff"
  surface-oat-light: "#f0ede4"
  surface-highlight-light: "#f8f5e8"
  ink-primary-light: "#141413"
  ink-secondary-light: "#5e5d59"
  ink-tertiary-light: "#87867f"
  ink-stroke-light: "#3a3630"
  hairline-light: "#dedcd1"
  blue-ink-light: "#2b547e"
  blue-ink-container-light: "#dcecfa"
  terracotta-amber-light: "#cc785c"
  amber-container-light: "#ffe8d4"
  correction-red-light: "#b4433b"
  correction-red-container-light: "#f7dfdd"
  success-green-light: "#2e6f4e"
  success-green-container-light: "#d9f3e1"
  review-indigo-light: "#5b4b8a"
  review-indigo-container-light: "#e6e0f5"

  # Dark Charcoal Notebook (Claude surface-dark + warm chalk ivory)
  canvas-dark: "#181715"
  surface-paper-dark: "#252320"
  surface-oat-dark: "#2e2b27"
  surface-highlight-dark: "#332b20"
  ink-primary-dark: "#faf9f5"
  ink-secondary-dark: "#b5aea1"
  ink-tertiary-dark: "#8a857b"
  ink-stroke-dark: "#a69d8f"
  hairline-dark: "#3d3d3a"
  blue-ink-dark: "#7aaad6"
  blue-ink-container-dark: "#243445"
  terracotta-amber-dark: "#e29a7c"
  amber-container-dark: "#3d2f24"
  correction-red-dark: "#e07a72"
  correction-red-container-dark: "#3d2422"
  success-green-dark: "#69b38b"
  success-green-container-dark: "#1f352a"
  review-indigo-dark: "#a799d6"
  review-indigo-container-dark: "#2d273d"

typography:
  display-title:
    fontFamily: "Serif (Editorial Academic)"
    fontSize: 25sp
    fontWeight: 700
    lineHeight: 35sp
    letterSpacing: -0.3sp
  section-header:
    fontFamily: "Serif (Editorial Academic)"
    fontSize: 19sp
    fontWeight: 600
    lineHeight: 28sp
  card-title:
    fontFamily: "Sans-Serif (Devanagari Safe)"
    fontSize: 16sp
    fontWeight: 600
    lineHeight: 24sp
  question-stem:
    fontFamily: "Sans-Serif (Devanagari Safe)"
    fontSize: 16sp
    fontWeight: 500
    lineHeight: 26sp
  body:
    fontFamily: "Sans-Serif (Devanagari Safe)"
    fontSize: 15sp
    fontWeight: 400
    lineHeight: 24sp
  margin-note:
    fontFamily: "Serif Italic (Handwritten Margin Cue)"
    fontSize: 12sp
    fontWeight: 500
    lineHeight: 18sp
  tabular-number:
    fontFamily: "Sans-Serif Tabular (`tnum`)"
    fontSize: 18sp
    fontWeight: 700
    lineHeight: 24sp

spacing:
  xxs: 4dp
  xs: 8dp
  sm: 12dp
  md: 16dp
  lg: 20dp
  xl: 28dp
  xxl: 36dp

rounded:
  badge: 8dp
  button: 12dp
  card: 14dp
  pill: 9999dp
---

# Disha `DESIGN.md` — Editorial Study Notebook System

## 1. Visual Thesis & Brand Atmosphere
Disha feels like an **uncluttered scholar's archival notebook**—combining:
- **Anthropic / Claude warm ivory paper (`#FAF9F5`) and deep espresso ink (`#141413`)** instead of glaring pure-white corporate EdTech chrome.
- **Looseleaf's deterministic hand-drawn ink engine (`SketchInkEngine`)** so cards, dividers, underlines, checkboxes, and charts feel drawn by one steady academic fountain pen without visual jitter.
- **Notion's pastel semantic card tints** (`#DCECFA` sky blue ink, `#D9F3E1` sage mint, `#FFE8D4` warm terracotta-peach, `#E6E0F5` review lavender, `#F8F5E8` study cream) to convey exam state and hierarchy at a glance.

## 2. Tonal Surface Hierarchy & Restraint Rules
1. **Canvas (`paperCanvas`):** Warm ivory (`#FAF9F5`) in Light Mode; deep matte charcoal (`#181715`) in Dark Mode.
2. **Primary Cards (`paperSurface`):** Crisp warm white (`#FFFFFF`) on ivory canvas (or `#252320` on charcoal) with quiet hairline or seeded ink borders.
3. **Oat Secondary Wells (`paperSurfaceAlt`):** Soft oatmeal (`#F0EDE4` / `#2E2B27`) for search bars, inactive palette cells, and compact metadata badges.
4. **Warm Highlight Callouts (`paperHighlight`):** Cream highlight (`#F8F5E8` / `#332B20`) reserved for Daily Target hero cards, Note Key Highlights, and Active Exam Goals.
5. **Exam Speed Rule:** Inside the active **CBT Mock Test Runner**, paper grid lines turn off (`PaperPattern.CLEAN`) and organic wobble drops to `0.4dp` so timed reading speed and accuracy always win over decoration.

## 3. Devanagari & Bilingual Typography Rules
- Every Hindi-capable text style enforces `includeFontPadding = true` and `1.45×–1.60×` line height so Devanagari matras (`ि`, `ी`, `ै`, `ु`, `ू`, `ृ`) and conjuncts never clip.
- Handwritten italic serif (`marginNote`) is strictly restricted to small annotations, conducting-body eyebrows, and margin tags—never MCQ stems or body paragraphs.
- Timers and RPSC floating-point scores (`+14.67 / 22.00`) strictly use tabular numerals (`tnum`).

## 4. Accessibility & Non-Negotiables
- Minimum `48dp × 48dp` interactive targets on all buttons, checkboxes, radio options, palette tiles, and bottom nav tabs.
- WCAG AA contrast maintained in both Light Ivory Paper and Dark Charcoal Notebook themes.
- Installed reference catalog: `docs/design-systems/awesome-design-md/` (from `VoltAgent/awesome-design-md`).
