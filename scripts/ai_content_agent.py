#!/usr/bin/env python3
"""
Disha Autonomous AI Rajasthan GK Content Agent (v2 — Pattern-Driven + Resumable Backfill).

Two-phase autonomous pipeline for GitHub Actions (weekly schedule + manual dispatch):

Phase 1 — Last-6-Months Paper Discovery & Pattern Extraction (`study_recent_papers()`):
  1. Parses any PDF/TXT/MD/JSON papers dropped into `agent/inbox/` first.
  2. Discovers and downloads recent question paper PDFs (last 6 months) from official
     RPSC (`rpsc.rajasthan.gov.in`) and RSSB (`rssb.rajasthan.gov.in`) portals, including
     the 6 December 2026 RPSC RAS Prelims paper, with automatic Gemini `google_search`
     grounding fallback when portals block automated requests or serve scanned PDFs.
  3. Synthesizes `agent/pattern_profile.json` capturing exact format ratios (1-liner vs
     multi-statement vs match-the-following vs assertion-reason), difficulty distribution,
     trap styles, subject weightage, and bilingual + 5th-option E OMR rules.

Phase 2 — Pattern-Driven Audit, Generation & Resumable Full Backfill (`--backfill-all`):
  - Injects `agent/pattern_profile.json` directly into Gemini's system prompt.
  - Supports weekly incremental mode (rotating packs + auditing + generating new items)
    AND `--backfill-all` mode to audit & restructure 100% of existing MCQs across all 9
    live Cloudflare Edge packs in safe, rate-limit-friendly batches of 50–100 questions
    with exponential backoff, automatic batch bisection, and atomic checkpointing so
    interrupted runs resume cleanly without re-calling Gemini on completed questions.
  - Strictly preserves original `id`, `examId`, `subjectId`, `chapterId`, and `packId`
    so Room DB user progress, bookmarks, and topic mappings never break.

Phase 3 — Validation, Safety Gate, Cloudflare Edge & Supabase Publishing:
  - Validates every question, note, and flashcard against Disha's exact
    `DecodedContentPackPayload` schema + SHA-256 `contentHash` dedupe.
  - Enforces non-regression count checks and anomaly-rate Safety Gate (`AUTO_PUBLISH`).
  - GZIP-compresses updated packs (`no-transform`, no `Content-Encoding: gzip`), deploys
    to Cloudflare Workers Static Assets (`disha-content-packs`), updates `/manifest.json`,
    and upserts `public.content_pack_manifests` in Supabase.
"""

from __future__ import annotations

import argparse
import base64
import datetime as dt
import gzip
import hashlib
import html
import json
import math
import os
import re
import sys
import time
import urllib.error
import urllib.parse
import urllib.request
import uuid
from dataclasses import dataclass, field
from pathlib import Path
from typing import Any

# ---------------------------------------------------------------------------
# Canonical Disha Schema Constants (mirrors SeedDataProvider.kt & DishaModels.kt)
# ---------------------------------------------------------------------------

VALID_EXAM_IDS = {
    "rpsc-ras",
    "rpsc-si",
    "rssb-cet",
    "rssb-cet-12th",
    "raj-patwar",
    "rssb-vdo",
    "reet",
    "raj-3rd-grade",
    "rpsc-2nd-grade",
    "rpsc-lecturer",
    "rssb-jr-accountant",
    "rssb-ldc",
    "rpsc-eo-ro",
    "rssb-forest-guard",
    "raj-police",
    "rssb-ia",
    "rssb-pashu-parichar",
}

CANONICAL_CHAPTER_IDS: set[str] = (
    {f"ch-bhugol-{i:02d}" for i in range(1, 14)}
    | {f"ch-arthvyavastha-{i:02d}" for i in range(1, 16)}
    | {f"ch-rajvyavastha-{i:02d}" for i in range(1, 13)}
    | {f"ch-itihas-{i:02d}" for i in range(1, 14)}
    | {f"ch-kala-{i:02d}" for i in range(1, 26)}
    | {f"ch-gk-{i:02d}" for i in range(1, 7)}
)

SUBJECT_CHAPTERS: dict[str, list[str]] = {
    "raj-history": ["ch-mewar-marwar", "ch-forts-culture", "ch-1857-prajamandal"],
    "raj-geography": ["ch-physiography", "ch-rivers-lakes"],
    "polity": ["ch-state-polity", "ch-panchayati-raj"],
    "science": ["ch-everyday-science"],
    "reasoning": ["ch-mental-ability"],
    "current-affairs": ["ch-raj-schemes"],
}

VALID_DIFFICULTIES = {"EASY", "MEDIUM", "HARD"}

DEFAULT_PACK_SUBJECT_META: dict[str, dict[str, str]] = {
    "raj-bhugol-v1": {
        "exam_id": "rpsc-ras",
        "subject_id": "raj-geography",
        "default_chapter": "ch-physiography",
        "topic": "राजस्थान का भूगोल · Rajasthan Geography",
    },
    "raj-arthvyavastha-v1": {
        "exam_id": "rpsc-ras",
        "subject_id": "raj-geography",
        "default_chapter": "ch-physiography",
        "topic": "राजस्थान की अर्थव्यवस्था · Rajasthan Economy",
    },
    "raj-rajvyavastha-v1": {
        "exam_id": "rpsc-ras",
        "subject_id": "polity",
        "default_chapter": "ch-state-polity",
        "topic": "राजस्थान की राजव्यवस्था · Rajasthan Polity",
    },
    "raj-itihas-v1": {
        "exam_id": "rpsc-ras",
        "subject_id": "raj-history",
        "default_chapter": "ch-mewar-marwar",
        "topic": "राजस्थान का इतिहास · Rajasthan History",
    },
    "raj-kala-sanskriti-v1": {
        "exam_id": "rpsc-ras",
        "subject_id": "raj-history",
        "default_chapter": "ch-forts-culture",
        "topic": "कला, संस्कृति एवं साहित्य · Art & Culture",
    },
    "raj-samanya-gyan-v1": {
        "exam_id": "rssb-cet",
        "subject_id": "current-affairs",
        "default_chapter": "ch-raj-schemes",
        "topic": "राजस्थान सामान्य ज्ञान · Rajasthan GK",
    },
    "core-rajasthan-v1": {
        "exam_id": "rpsc-ras",
        "subject_id": "raj-history",
        "default_chapter": "ch-mewar-marwar",
        "topic": "राजस्थान कोर · Rajasthan Core Starter",
    },
    "rpsc-ras-history-pack-v1": {
        "exam_id": "rpsc-ras",
        "subject_id": "raj-history",
        "default_chapter": "ch-mewar-marwar",
        "topic": "RPSC RAS History & Culture",
    },
    "rssb-cet-patwar-pack-v1": {
        "exam_id": "rssb-cet",
        "subject_id": "raj-geography",
        "default_chapter": "ch-rivers-lakes",
        "topic": "RSSB CET & Patwar Practice",
    },
}

DEFAULT_WORKER_BASE_URL = "https://disha-content-packs.disha-exam.workers.dev"
DEFAULT_WORKER_SCRIPT_NAME = "disha-content-packs"
DEFAULT_GEMINI_MODEL = "gemini-helium"
FALLBACK_GEMINI_MODELS = ("gemini-3.5-flash-lite", "gemini-4-hydrogen")
GEMINI_INTERACTIONS_ENDPOINT = "https://generativelanguage.googleapis.com/v1beta/interactions"
USER_AGENT = "Disha-AI-Content-Agent/2.0"


# ---------------------------------------------------------------------------
# Helpers: Normalization, Hashing, Validation & GZIP Compression
# ---------------------------------------------------------------------------


def norm_text(text: str) -> str:
    return re.sub(r"[\s\u200b\u00a0.,?।!\"'()\-–—:;/]+", " ", (text or "").strip().lower()).strip()


def compute_content_hash(exam_id: str, stem_en: str) -> str:
    raw = f"{exam_id}|{stem_en}".strip().lower().encode("utf-8")
    return hashlib.sha256(raw).hexdigest()


def compute_sha256_bytes(data: bytes) -> str:
    return hashlib.sha256(data).hexdigest()


_PLACEHOLDER_EXPLANATIONS = {
    "n/a",
    "na",
    "none",
    "null",
    "tbd",
    "todo",
    "-",
    "--",
    "...",
    "see above",
    "same as above",
    "correct",
    "answer",
    "व्याख्या",
    "उपर्युक्त",
}


def is_weak_explanation(text: Any) -> bool:
    """Return True if an explanation is blank, placeholder, or single-word/too short."""
    cleaned = str(text or "").strip()
    if len(cleaned) < 12:
        return True
    normalized = cleaned.lower().rstrip(".।!:;")
    if normalized in _PLACEHOLDER_EXPLANATIONS:
        return True
    if normalized.startswith("see above") or normalized.startswith("same as above"):
        return True
    return len([w for w in cleaned.split() if w.strip()]) < 3


def compress_pack_payload(payload: dict[str, Any]) -> tuple[bytes, str, int]:
    """Deterministically GZIP-compress a DecodedContentPackPayload dict."""
    raw_json = json.dumps(payload, ensure_ascii=False, separators=(",", ":")).encode("utf-8")
    gz_bytes = gzip.compress(raw_json, compresslevel=9, mtime=0)
    sha_hex = compute_sha256_bytes(gz_bytes)
    size_kb = max(1, math.ceil(len(gz_bytes) / 1024))
    return gz_bytes, sha_hex, size_kb


def validate_and_normalize_question(
    raw: dict[str, Any],
    pack_id: str,
    fallback_exam_id: str,
    fallback_subject_id: str,
    fallback_chapter_id: str,
    fallback_topic: str,
    preserve_identity_from: dict[str, Any] | None = None,
) -> tuple[dict[str, Any] | None, str | None]:
    """Strictly validate a question against Disha's QuestionModel schema.

    When `preserve_identity_from` is supplied (during existing-question audit/backfill),
    original `id`, `examId`, `subjectId`, `chapterId`, and `packId` are locked to the
    original question so Room DB bookmarks, attempt records, and topic mappings never break.
    """
    if not isinstance(raw, dict):
        return None, "question is not a JSON object"

    if preserve_identity_from is not None:
        qid = str(preserve_identity_from.get("id") or "").strip()
        exam_id = str(preserve_identity_from.get("examId") or fallback_exam_id).strip()
        subject_id = str(preserve_identity_from.get("subjectId") or fallback_subject_id).strip()
        chapter_id = str(preserve_identity_from.get("chapterId") or fallback_chapter_id).strip()
        locked_pack_id = str(preserve_identity_from.get("packId") or pack_id).strip() or pack_id
    else:
        qid = str(raw.get("id") or "").strip()
        exam_id = str(raw.get("examId") or fallback_exam_id).strip()
        subject_id = str(raw.get("subjectId") or fallback_subject_id).strip()
        chapter_id = str(raw.get("chapterId") or fallback_chapter_id).strip()
        locked_pack_id = pack_id

    if not qid:
        return None, "missing question id"

    if exam_id not in VALID_EXAM_IDS:
        exam_id = fallback_exam_id if fallback_exam_id in VALID_EXAM_IDS else "rpsc-ras"

    if subject_id not in SUBJECT_CHAPTERS:
        return None, f"invalid subjectId '{subject_id}'"

    valid_chapters = SUBJECT_CHAPTERS[subject_id]
    if chapter_id not in valid_chapters and chapter_id not in CANONICAL_CHAPTER_IDS:
        chapter_id = (
            fallback_chapter_id
            if (fallback_chapter_id in valid_chapters or fallback_chapter_id in CANONICAL_CHAPTER_IDS)
            else valid_chapters[0]
        )

    stem_en = str(raw.get("stemEn") or "").strip()
    stem_hi = str(raw.get("stemHi") or "").strip()
    if not stem_en or not stem_hi:
        return None, "empty stemEn or stemHi"

    opts_en = raw.get("optionsEn")
    opts_hi = raw.get("optionsHi")
    if not isinstance(opts_en, list) or not isinstance(opts_hi, list):
        return None, "optionsEn/optionsHi must be lists"
    opts_en = [str(o).strip() for o in opts_en]
    opts_hi = [str(o).strip() for o in opts_hi]
    if len(opts_en) != 4 or len(opts_hi) != 4:
        return None, f"must have exactly 4 options (got {len(opts_en)}/{len(opts_hi)})"
    if any(not o for o in opts_en) or any(not o for o in opts_hi):
        return None, "one or more options are blank"
    if len(set(norm_text(o) for o in opts_hi)) < 4:
        return None, "duplicate Hindi options detected"
    if len(set(norm_text(o) for o in opts_en)) < 4:
        return None, "duplicate English options detected"

    correct_index = raw.get("correctIndex")
    if isinstance(correct_index, bool) or not isinstance(correct_index, int) or not (0 <= correct_index <= 3):
        return None, f"invalid correctIndex '{correct_index}'"

    exp_en = str(raw.get("explanationEn") or "").strip()
    exp_hi = str(raw.get("explanationHi") or "").strip()
    if is_weak_explanation(exp_en) or is_weak_explanation(exp_hi):
        return None, "missing, placeholder, or single-word explanationEn/explanationHi"

    difficulty = str(raw.get("difficulty") or "MEDIUM").strip().upper()
    if difficulty not in VALID_DIFFICULTIES:
        difficulty = "MEDIUM"

    topic = str(raw.get("topic") or fallback_topic).strip() or fallback_topic
    is_pyq = bool(raw.get("isPyq", False))
    pyq_label_raw = raw.get("pyqLabel")
    pyq_label = str(pyq_label_raw).strip() if pyq_label_raw is not None and str(pyq_label_raw).strip() else None

    normalized = {
        "id": qid,
        "examId": exam_id,
        "subjectId": subject_id,
        "chapterId": chapter_id,
        "topic": topic,
        "stemEn": stem_en,
        "stemHi": stem_hi,
        "optionsEn": opts_en,
        "optionsHi": opts_hi,
        "correctIndex": correct_index,
        "explanationEn": exp_en,
        "explanationHi": exp_hi,
        "difficulty": difficulty,
        "isPyq": is_pyq,
        "pyqLabel": pyq_label,
        "isBookmarked": False,
        "approvalStatus": "APPROVED",
        "contentHash": compute_content_hash(exam_id, stem_en),
        "packId": locked_pack_id,
    }
    return normalized, None


def validate_and_normalize_note(
    raw: dict[str, Any],
    fallback_exam_id: str,
    fallback_subject_id: str,
    fallback_chapter_id: str,
    fallback_topic: str,
    now_ms: int,
) -> tuple[dict[str, Any] | None, str | None]:
    """Strictly validate a study note against Disha's StudyNoteModel schema."""
    if not isinstance(raw, dict):
        return None, "note is not a JSON object"

    nid = str(raw.get("id") or "").strip()
    if not nid:
        return None, "missing note id"

    exam_id = str(raw.get("examId") or fallback_exam_id).strip()
    if exam_id not in VALID_EXAM_IDS:
        exam_id = fallback_exam_id if fallback_exam_id in VALID_EXAM_IDS else "rpsc-ras"

    subject_id = str(raw.get("subjectId") or fallback_subject_id).strip()
    if subject_id not in SUBJECT_CHAPTERS:
        return None, f"invalid note subjectId '{subject_id}'"

    valid_chapters = SUBJECT_CHAPTERS[subject_id]
    chapter_id = str(raw.get("chapterId") or fallback_chapter_id).strip()
    if chapter_id not in valid_chapters:
        chapter_id = fallback_chapter_id if fallback_chapter_id in valid_chapters else valid_chapters[0]

    title_en = str(raw.get("titleEn") or "").strip()
    title_hi = str(raw.get("titleHi") or "").strip()
    content_en = str(raw.get("contentEn") or "").strip()
    content_hi = str(raw.get("contentHi") or "").strip()
    if not title_en or not title_hi or not content_en or not content_hi:
        return None, "empty bilingual title or content on study note"

    highlights_raw = raw.get("keyHighlights")
    highlights = [str(h).strip() for h in highlights_raw if str(h).strip()] if isinstance(highlights_raw, list) else []
    if not highlights:
        highlights = [title_en[:140]]

    updated_at = raw.get("updatedAtMillis")
    if not isinstance(updated_at, int) or updated_at <= 0:
        updated_at = now_ms

    return {
        "id": nid,
        "examId": exam_id,
        "subjectId": subject_id,
        "chapterId": chapter_id,
        "topic": str(raw.get("topic") or fallback_topic).strip() or fallback_topic,
        "titleEn": title_en,
        "titleHi": title_hi,
        "contentEn": content_en,
        "contentHi": content_hi,
        "keyHighlights": highlights[:5],
        "isBookmarked": False,
        "isOfflineAvailable": True,
        "readingProgress": 0.0,
        "updatedAtMillis": updated_at,
        "isPersonalNote": False,
    }, None


def validate_and_normalize_flashcard(
    raw: dict[str, Any],
    fallback_exam_id: str,
    fallback_subject_id: str,
    fallback_chapter_id: str,
) -> tuple[dict[str, Any] | None, str | None]:
    """Strictly validate a flashcard against Disha's FlashcardModel schema."""
    if not isinstance(raw, dict):
        return None, "flashcard is not a JSON object"

    fid = str(raw.get("id") or "").strip()
    if not fid:
        return None, "missing flashcard id"

    exam_id = str(raw.get("examId") or fallback_exam_id).strip()
    if exam_id not in VALID_EXAM_IDS:
        exam_id = fallback_exam_id if fallback_exam_id in VALID_EXAM_IDS else "rpsc-ras"

    subject_id = str(raw.get("subjectId") or fallback_subject_id).strip()
    if subject_id not in SUBJECT_CHAPTERS:
        return None, f"invalid flashcard subjectId '{subject_id}'"

    valid_chapters = SUBJECT_CHAPTERS[subject_id]
    chapter_id = str(raw.get("chapterId") or fallback_chapter_id).strip()
    if chapter_id not in valid_chapters:
        chapter_id = fallback_chapter_id if fallback_chapter_id in valid_chapters else valid_chapters[0]

    front_en = str(raw.get("frontEn") or "").strip()
    front_hi = str(raw.get("frontHi") or "").strip()
    back_en = str(raw.get("backEn") or "").strip()
    back_hi = str(raw.get("backHi") or "").strip()
    if not front_en or not front_hi or not back_en or not back_hi:
        return None, "empty bilingual front or back on flashcard"

    return {
        "id": fid,
        "examId": exam_id,
        "subjectId": subject_id,
        "chapterId": chapter_id,
        "frontEn": front_en,
        "frontHi": front_hi,
        "backEn": back_en,
        "backHi": back_hi,
        "easeFactor": 2.5,
        "intervalDays": 0,
        "repetitions": 0,
        "nextReviewAtMillis": 0,
        "lastRating": 0,
    }, None


# ---------------------------------------------------------------------------
# Checkpoint Store (Atomic, Resumable Backfill Progress)
# ---------------------------------------------------------------------------


BANNED_OPTION_SUBSTRINGS = (
    "उपर्युक्त सभी",
    "उपरोक्त सभी",
    "ये सभी",
    "इनमें से कोई नहीं",
    "उपर्युक्त में से कोई नहीं",
    "अनुत्तरित प्रश्न",
    "all of the above",
    "none of the above",
)


def is_question_already_audited(q: dict[str, Any]) -> bool:
    """Return True when a live question already satisfies full audited bilingual Disha quality.

    Prevents nightly backfill runs from wasting Gemini quota re-auditing questions that were
    already audited in-session (e.g., Slices 01-04 of raj-bhugol-v1) or verbatim 2026 PYQs.
    """
    if not isinstance(q, dict):
        return False
    stem_hi = str(q.get("stemHi") or "").strip()
    stem_en = str(q.get("stemEn") or "").strip()
    exp_hi = str(q.get("explanationHi") or "").strip()
    exp_en = str(q.get("explanationEn") or "").strip()
    opts_hi = q.get("optionsHi")
    opts_en = q.get("optionsEn")

    if not stem_hi or not stem_en or stem_hi == stem_en:
        return False
    if not re.search(r"[\u0900-\u097F]", stem_hi):
        return False
    if not re.search(r"[A-Za-z]{4,}", stem_en):
        return False
    if re.search(r"[\u0900-\u097F]", stem_en):
        return False
    if is_weak_explanation(exp_hi) or is_weak_explanation(exp_en):
        return False
    if not re.search(r"[\u0900-\u097F]", exp_hi) or not re.search(r"[A-Za-z]{4,}", exp_en):
        return False
    if "उपर्युक्त प्रश्न की व्याख्या देखें" in exp_hi:
        return False
    if not isinstance(opts_hi, list) or not isinstance(opts_en, list) or len(opts_hi) != 4 or len(opts_en) != 4:
        return False
    for opt in opts_hi + opts_en:
        low = str(opt).strip().lower()
        if not low:
            return False
        if any(banned in low for banned in BANNED_OPTION_SUBSTRINGS):
            return False
    # Ensure optionsEn are not raw Devanagari copies of optionsHi
    if any(re.search(r"[\u0900-\u097F]", str(o)) for o in opts_en):
        return False
    return True


class BackfillCheckpointStore:
    """Persists per-pack audited question IDs and validated upgrades atomically across runs."""

    def __init__(self, path: Path, baseline_path: Path | None = None) -> None:
        self.path = path
        self.baseline_completed: dict[str, dict[str, Any]] = {}
        if baseline_path is not None and baseline_path.exists():
            try:
                bl = json.loads(baseline_path.read_text(encoding="utf-8"))
                if isinstance(bl, dict) and isinstance(bl.get("completed_packs"), dict):
                    self.baseline_completed = bl["completed_packs"]
            except Exception:
                self.baseline_completed = {}

        self.data: dict[str, Any] = {"version": 1, "packs": {}}
        if path.exists():
            try:
                loaded = json.loads(path.read_text(encoding="utf-8"))
                if isinstance(loaded, dict) and isinstance(loaded.get("packs"), dict):
                    self.data = loaded
            except Exception:
                self.data = {"version": 1, "packs": {}}

    def is_pack_completed(self, pack_id: str, live_sha256: str) -> bool:
        bl = self.baseline_completed.get(pack_id)
        if isinstance(bl, dict) and bl.get("sha256_checksum") == live_sha256:
            return True
        entry = self.data.get("packs", {}).get(pack_id)
        if isinstance(entry, dict) and entry.get("completed") is True:
            if entry.get("published_sha256") == live_sha256 or entry.get("source_sha256") == live_sha256:
                return True
        return False

    def get_pack_state(self, pack_id: str, source_sha256: str) -> dict[str, Any]:
        packs = self.data.setdefault("packs", {})
        entry = packs.get(pack_id)
        if not isinstance(entry, dict) or entry.get("source_sha256") != source_sha256:
            entry = {
                "source_sha256": source_sha256,
                "audited_ids": [],
                "updated_questions": {},
                "fixed_count": 0,
                "upgraded_count": 0,
                "flagged_count": 0,
                "rejected_count": 0,
                "deduped_count": 0,
                "anomaly_notes": [],
                "completed": False,
                "updated_at_utc": dt.datetime.now(dt.timezone.utc).isoformat(),
            }
            packs[pack_id] = entry
        return entry

    def mark_pack_completed(self, pack_id: str) -> None:
        if pack_id in self.data.get("packs", {}):
            self.data["packs"][pack_id]["completed"] = True
            self.data["packs"][pack_id]["updated_at_utc"] = dt.datetime.now(dt.timezone.utc).isoformat()
            self.save()

    def mark_pack_published(self, pack_id: str, new_sha256: str, new_version: int) -> None:
        """Record the newly published SHA-256 and mark completed so future runs never re-audit it."""
        packs = self.data.setdefault("packs", {})
        packs[pack_id] = {
            "source_sha256": new_sha256,
            "published_sha256": new_sha256,
            "published_version": new_version,
            "audited_ids": [],
            "updated_questions": {},
            "completed": True,
            "updated_at_utc": dt.datetime.now(dt.timezone.utc).isoformat(),
        }
        self.save()

    def clear_pack(self, pack_id: str) -> None:
        if pack_id in self.data.get("packs", {}):
            del self.data["packs"][pack_id]
            self.save()

    def save(self) -> None:
        self.path.parent.mkdir(parents=True, exist_ok=True)
        tmp = self.path.with_suffix(".tmp")
        tmp.write_text(json.dumps(self.data, ensure_ascii=False, separators=(",", ":")), encoding="utf-8")
        os.replace(tmp, self.path)


# ---------------------------------------------------------------------------
# Safety Gate & Run Metrics
# ---------------------------------------------------------------------------


@dataclass
class PackRunStats:
    pack_id: str
    old_version: int
    new_version: int
    questions_before: int
    questions_after: int
    notes_before: int
    notes_after: int
    flashcards_before: int
    flashcards_after: int
    audited: int = 0
    resumed_from_checkpoint: int = 0
    fixed: int = 0
    upgraded_pattern: int = 0
    flagged_anomalies: int = 0
    new_questions_added: int = 0
    new_notes_added: int = 0
    new_flashcards_added: int = 0
    rejected_invalid: int = 0
    deduped_skipped: int = 0
    backfill_complete: bool = True
    anomaly_notes: list[str] = field(default_factory=list)
    sha256_checksum: str = ""
    compressed_size_kb: int = 0
    download_url: str = ""
    changed: bool = False


@dataclass
class SafetyGateVerdict:
    allow_auto_publish: bool
    approved_flag: bool
    anomaly_rate: float
    reasons: list[str]


def evaluate_safety_gate(
    pack_stats: list[PackRunStats],
    auto_publish: bool,
    max_anomaly_rate: float = 0.25,
) -> SafetyGateVerdict:
    reasons: list[str] = []
    total_checked = sum(
        s.audited + s.new_questions_added + s.new_notes_added + s.new_flashcards_added + s.rejected_invalid
        for s in pack_stats
    )
    total_anomalies = sum(s.flagged_anomalies + s.rejected_invalid for s in pack_stats)
    anomaly_rate = (total_anomalies / total_checked) if total_checked > 0 else 0.0

    for s in pack_stats:
        if s.questions_after < s.questions_before:
            reasons.append(
                f"Pack '{s.pack_id}' question count regressed ({s.questions_before} -> {s.questions_after})."
            )
        if s.notes_after < s.notes_before:
            reasons.append(
                f"Pack '{s.pack_id}' note count regressed ({s.notes_before} -> {s.notes_after})."
            )

    if anomaly_rate > max_anomaly_rate:
        reasons.append(
            f"Anomaly rate {anomaly_rate:.1%} exceeded threshold {max_anomaly_rate:.1%} "
            f"({total_anomalies}/{total_checked} items)."
        )

    if not auto_publish:
        reasons.append("AUTO_PUBLISH=false — staging updated manifests with approved=false for editorial review.")

    allow_publish = auto_publish and len(reasons) == 0
    return SafetyGateVerdict(
        allow_auto_publish=allow_publish,
        approved_flag=allow_publish,
        anomaly_rate=anomaly_rate,
        reasons=reasons,
    )


# ---------------------------------------------------------------------------
# Phase 1 — Automated Last-6-Months Paper Discovery & Pattern Profile Extraction
# ---------------------------------------------------------------------------

PATTERN_PROFILE_SCHEMA: dict[str, Any] = {
    "type": "object",
    "properties": {
        "analyzed_sources": {"type": "array", "items": {"type": "string"}},
        "format_ratios": {
            "type": "object",
            "properties": {
                "one_liner_factual_pct": {"type": "integer"},
                "multi_statement_pct": {"type": "integer"},
                "match_the_following_pct": {"type": "integer"},
                "assertion_reason_pct": {"type": "integer"},
                "chronological_or_odd_one_out_pct": {"type": "integer"},
            },
            "required": [
                "one_liner_factual_pct",
                "multi_statement_pct",
                "match_the_following_pct",
                "assertion_reason_pct",
                "chronological_or_odd_one_out_pct",
            ],
        },
        "difficulty_distribution": {
            "type": "object",
            "properties": {
                "easy_pct": {"type": "integer"},
                "medium_pct": {"type": "integer"},
                "hard_pct": {"type": "integer"},
            },
            "required": ["easy_pct", "medium_pct", "hard_pct"],
        },
        "trap_styles": {"type": "array", "items": {"type": "string"}},
        "subject_weightage_pct": {
            "type": "object",
            "properties": {
                "bhugol": {"type": "integer"},
                "itihas": {"type": "integer"},
                "kala_sanskriti": {"type": "integer"},
                "rajvyavastha": {"type": "integer"},
                "arthvyavastha": {"type": "integer"},
                "samanya_gyan": {"type": "integer"},
            },
            "required": ["bhugol", "itihas", "kala_sanskriti", "rajvyavastha", "arthvyavastha", "samanya_gyan"],
        },
        "bilingual_and_omr_guidelines": {
            "type": "object",
            "properties": {
                "bilingual_required": {"type": "boolean"},
                "fifth_option_e_compatible": {"type": "boolean"},
                "notes": {"type": "string"},
            },
            "required": ["bilingual_required", "fifth_option_e_compatible", "notes"],
        },
        "restructure_rules": {"type": "array", "items": {"type": "string"}},
    },
    "required": [
        "analyzed_sources",
        "format_ratios",
        "difficulty_distribution",
        "trap_styles",
        "subject_weightage_pct",
        "bilingual_and_omr_guidelines",
        "restructure_rules",
    ],
}


def _strip_html(raw_html: str) -> str:
    no_script = re.sub(r"(?is)<(script|style|noscript).*?>.*?</\1>", " ", raw_html)
    text = re.sub(r"(?s)<[^>]+>", " ", no_script)
    text = html.unescape(text)
    return re.sub(r"\s+", " ", text).strip()


def _extract_pdf_text(pdf_path: Path, max_pages: int = 12, max_chars: int = 8000) -> str:
    try:
        from pypdf import PdfReader  # type: ignore

        reader = PdfReader(str(pdf_path))
        parts = [(p.extract_text() or "").strip() for p in reader.pages[:max_pages]]
        return "\n".join(p for p in parts if p)[:max_chars]
    except Exception:
        return ""


def discover_recent_pdf_links(page_url: str, raw_html: str, lookback_months: int = 6) -> list[tuple[str, str]]:
    """Extract candidate PDF links from RPSC/RSSB question paper portal HTML favoring last 6 months."""
    now = dt.datetime.now(dt.timezone.utc)
    recent_years = {str(now.year), str((now - dt.timedelta(days=30 * lookback_months)).year)}
    anchor_pattern = re.compile(
        r'<a\b[^>]*href\s*=\s*["\']([^"\']+\.pdf(?:\?[^"\']*)?)["\'][^>]*>(.*?)</a>',
        re.IGNORECASE | re.DOTALL,
    )
    found: list[tuple[str, str]] = []
    seen_urls: set[str] = set()

    for m in anchor_pattern.finditer(raw_html):
        href = html.unescape(m.group(1)).strip()
        abs_url = urllib.parse.urljoin(page_url, href)
        if abs_url in seen_urls:
            continue
        seen_urls.add(abs_url)
        label = _strip_html(m.group(2))
        score_hint = f"{abs_url} {label}"
        mentioned_years = set(re.findall(r"\b20\d{2}\b", score_hint))
        if mentioned_years and not (mentioned_years & recent_years):
            continue
        if (mentioned_years & recent_years) or any(
            k in score_hint.lower() for k in ("ras", "cet", "patwar", "reet", "vdo", "gk", "paper")
        ):
            found.append((abs_url, label[:160]))
    return found


def fetch_exam_signals(
    sources_path: Path,
    inbox_dir: Path,
    papers_work_dir: Path | None = None,
    max_chars_per_source: int = 3000,
) -> tuple[str, list[str]]:
    """Gather inbox papers FIRST, then RPSC/RSSB portal listings & recent PDFs, plus 2026 baselines."""
    chunks: list[str] = []
    discovered_sources: list[str] = []

    # 1. Always parse manually dropped papers in agent/inbox/ FIRST
    if inbox_dir.exists():
        for entry in sorted(inbox_dir.iterdir()):
            if not entry.is_file() or entry.name.lower() == "readme.md":
                continue
            suffix = entry.suffix.lower()
            try:
                if suffix in {".txt", ".md", ".json"}:
                    text = entry.read_text(encoding="utf-8", errors="ignore")[:max_chars_per_source]
                    if text.strip():
                        chunks.append(f"[Inbox Paper/Brief: {entry.name}]\n{text}")
                        discovered_sources.append(f"inbox:{entry.name}")
                elif suffix == ".pdf":
                    pdf_text = _extract_pdf_text(entry, max_pages=15, max_chars=max_chars_per_source * 2)
                    if len(pdf_text.strip()) >= 150:
                        chunks.append(f"[Inbox PDF: {entry.name}]\n{pdf_text}")
                        discovered_sources.append(f"inbox-pdf:{entry.name}")
                    else:
                        chunks.append(
                            f"[Inbox Scanned PDF Notice: {entry.name}] Scanned/image PDF detected with sparse OCR text."
                        )
                        discovered_sources.append(f"inbox-pdf-scanned:{entry.name}")
            except Exception as exc:
                chunks.append(f"[Inbox Read Error: {entry.name}] {exc}")

    # 2. Fetch RPSC / RSSB portals and try downloading accessible last-6-months PDFs
    if sources_path.exists():
        cfg = json.loads(sources_path.read_text(encoding="utf-8"))
        lookback_months = int(cfg.get("lookback_months", 6))
        max_pdfs = int(cfg.get("max_downloaded_pdfs", 4))
        downloaded_pdfs = 0

        for note in cfg.get("baseline_2026_signals", []):
            chunks.append(f"[Baseline Signal] {note}")

        for anchor in cfg.get("anchor_papers", []):
            discovered_sources.append(f"{anchor.get('board', 'Board')}: {anchor.get('name', 'Paper')}")

        for board in cfg.get("exam_boards", []):
            url = str(board.get("url") or "").strip()
            name = str(board.get("name") or url)
            focus = str(board.get("focus") or "")
            if not url:
                continue
            try:
                req = urllib.request.Request(url, headers={"User-Agent": USER_AGENT})
                with urllib.request.urlopen(req, timeout=14) as resp:
                    raw_html = resp.read(300_000).decode("utf-8", errors="ignore")
                excerpt = _strip_html(raw_html)[:max_chars_per_source]
                if excerpt:
                    chunks.append(f"[Portal: {name} ({focus})]\n{excerpt}")
                    discovered_sources.append(f"portal:{url}")

                # Attempt to download recent PDF papers into gitignored work dir
                if papers_work_dir is not None and downloaded_pdfs < max_pdfs:
                    pdf_links = discover_recent_pdf_links(url, raw_html, lookback_months=lookback_months)
                    papers_work_dir.mkdir(parents=True, exist_ok=True)
                    for pdf_url, label in pdf_links[: max_pdfs - downloaded_pdfs]:
                        try:
                            pdf_req = urllib.request.Request(pdf_url, headers={"User-Agent": USER_AGENT})
                            with urllib.request.urlopen(pdf_req, timeout=20) as p_resp:
                                pdf_bytes = p_resp.read(8_000_000)
                            if not pdf_bytes.startswith(b"%PDF"):
                                continue
                            fname = f"paper_{hashlib.sha256(pdf_url.encode()).hexdigest()[:10]}.pdf"
                            pdf_file = papers_work_dir / fname
                            pdf_file.write_bytes(pdf_bytes)
                            downloaded_pdfs += 1
                            text = _extract_pdf_text(pdf_file, max_pages=10, max_chars=max_chars_per_source)
                            if len(text.strip()) >= 150:
                                chunks.append(f"[Downloaded Paper PDF: {label or pdf_url}]\n{text}")
                                discovered_sources.append(f"pdf:{pdf_url}")
                            else:
                                chunks.append(
                                    f"[Downloaded Scanned PDF: {label or pdf_url}] Scanned PDF (non-selectable text)."
                                )
                        except Exception:
                            continue
            except Exception as exc:
                chunks.append(f"[Portal Unavailable/Blocked: {name}] {type(exc).__name__}: {exc}")

    return "\n\n".join(chunks)[:26_000], discovered_sources


def load_pattern_profile(profile_path: Path) -> dict[str, Any]:
    if profile_path.exists():
        try:
            return json.loads(profile_path.read_text(encoding="utf-8"))
        except Exception:
            pass
    return {
        "generated_at_utc": dt.datetime.now(dt.timezone.utc).isoformat(),
        "lookback_months": 6,
        "analyzed_sources": ["RPSC RAS Prelims (6 Dec 2026) & RSSB 2026 baseline"],
        "format_ratios": {
            "one_liner_factual_pct": 35,
            "multi_statement_pct": 30,
            "match_the_following_pct": 20,
            "assertion_reason_pct": 10,
            "chronological_or_odd_one_out_pct": 5,
        },
        "difficulty_distribution": {"easy_pct": 25, "medium_pct": 50, "hard_pct": 25},
        "trap_styles": [
            "Deep factual clauses swapping dates, committees, articles, and 7 divisions / 41 districts boundaries",
            "Rajasthan Budget 2026-27 and Viksit Rajasthan@2047 policy targets",
        ],
        "subject_weightage_pct": {
            "bhugol": 22,
            "itihas": 18,
            "kala_sanskriti": 20,
            "rajvyavastha": 15,
            "arthvyavastha": 15,
            "samanya_gyan": 10,
        },
        "bilingual_and_omr_guidelines": {
            "bilingual_required": True,
            "fifth_option_e_compatible": True,
            "notes": "4 substantive bilingual options (0..3) compatible with Disha's 5th-option E unanswered handling.",
        },
        "restructure_rules": [
            "Keep sharp high-yield factual PYQs concise.",
            "Upgrade weak/repetitive one-liners into multi-statement, match-the-following, or assertion-reason formats.",
            "Ensure every question has a clear bilingual Hindi + English व्याख्या.",
        ],
    }


def study_recent_papers(
    engine: GeminiContentEngine,
    sources_path: Path,
    inbox_dir: Path,
    papers_work_dir: Path,
    profile_output_path: Path,
) -> tuple[dict[str, Any], str]:
    """Phase 1: Discover last-6-months RPSC/RSSB papers, run web-grounded analysis fallback, and write pattern_profile.json."""
    cfg = json.loads(sources_path.read_text(encoding="utf-8")) if sources_path.exists() else {}
    lookback_months = int(cfg.get("lookback_months", 6))

    signals_text, discovered_sources = fetch_exam_signals(sources_path, inbox_dir, papers_work_dir=papers_work_dir)

    # Graceful web-grounded research fallback (especially valuable when RPSC/RSSB portals block bots or serve scanned PDFs)
    anchor_queries = [a.get("search_query", "") for a in cfg.get("anchor_papers", []) if a.get("search_query")]
    grounded_brief = engine.research_recent_exam_patterns_with_search(anchor_queries, lookback_months=lookback_months)
    if grounded_brief:
        signals_text = f"[Gemini Grounded Last-{lookback_months}-Months Paper Research]\n{grounded_brief}\n\n{signals_text}"

    profile = engine.extract_pattern_profile(
        signals_text=signals_text,
        discovered_sources=discovered_sources,
        lookback_months=lookback_months,
    )
    profile["generated_at_utc"] = dt.datetime.now(dt.timezone.utc).strftime("%Y-%m-%dT%H:%M:%SZ")
    profile["lookback_months"] = lookback_months

    profile_output_path.parent.mkdir(parents=True, exist_ok=True)
    profile_output_path.write_text(json.dumps(profile, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")
    return profile, signals_text


# ---------------------------------------------------------------------------
# Gemini Interactions API Client (google-genai SDK + Direct v1beta REST Fallback)
# ---------------------------------------------------------------------------

AUDIT_RESPONSE_SCHEMA: dict[str, Any] = {
    "type": "object",
    "properties": {
        "pattern_summary": {"type": "string"},
        "reviews": {
            "type": "array",
            "items": {
                "type": "object",
                "properties": {
                    "id": {"type": "string"},
                    "action": {
                        "type": "string",
                        "enum": ["keep", "fix", "upgrade_pattern", "flag_anomaly"],
                    },
                    "reason": {"type": "string"},
                    "stemEn": {"type": "string"},
                    "stemHi": {"type": "string"},
                    "optionsEn": {"type": "array", "items": {"type": "string"}},
                    "optionsHi": {"type": "array", "items": {"type": "string"}},
                    "correctIndex": {"type": "integer"},
                    "explanationEn": {"type": "string"},
                    "explanationHi": {"type": "string"},
                    "difficulty": {"type": "string", "enum": ["EASY", "MEDIUM", "HARD"]},
                },
                "required": ["id", "action", "reason"],
            },
        },
    },
    "required": ["pattern_summary", "reviews"],
}

GENERATION_RESPONSE_SCHEMA: dict[str, Any] = {
    "type": "object",
    "properties": {
        "questions": {
            "type": "array",
            "items": {
                "type": "object",
                "properties": {
                    "examId": {"type": "string"},
                    "subjectId": {"type": "string"},
                    "chapterId": {"type": "string"},
                    "topic": {"type": "string"},
                    "stemEn": {"type": "string"},
                    "stemHi": {"type": "string"},
                    "optionsEn": {"type": "array", "items": {"type": "string"}},
                    "optionsHi": {"type": "array", "items": {"type": "string"}},
                    "correctIndex": {"type": "integer"},
                    "explanationEn": {"type": "string"},
                    "explanationHi": {"type": "string"},
                    "difficulty": {"type": "string", "enum": ["EASY", "MEDIUM", "HARD"]},
                    "isPyq": {"type": "boolean"},
                    "pyqLabel": {"type": "string"},
                },
                "required": [
                    "examId",
                    "subjectId",
                    "chapterId",
                    "topic",
                    "stemEn",
                    "stemHi",
                    "optionsEn",
                    "optionsHi",
                    "correctIndex",
                    "explanationEn",
                    "explanationHi",
                    "difficulty",
                ],
            },
        },
        "notes": {
            "type": "array",
            "items": {
                "type": "object",
                "properties": {
                    "examId": {"type": "string"},
                    "subjectId": {"type": "string"},
                    "chapterId": {"type": "string"},
                    "topic": {"type": "string"},
                    "titleEn": {"type": "string"},
                    "titleHi": {"type": "string"},
                    "contentEn": {"type": "string"},
                    "contentHi": {"type": "string"},
                    "keyHighlights": {"type": "array", "items": {"type": "string"}},
                },
                "required": [
                    "examId",
                    "subjectId",
                    "chapterId",
                    "topic",
                    "titleEn",
                    "titleHi",
                    "contentEn",
                    "contentHi",
                    "keyHighlights",
                ],
            },
        },
        "flashcards": {
            "type": "array",
            "items": {
                "type": "object",
                "properties": {
                    "examId": {"type": "string"},
                    "subjectId": {"type": "string"},
                    "chapterId": {"type": "string"},
                    "frontEn": {"type": "string"},
                    "frontHi": {"type": "string"},
                    "backEn": {"type": "string"},
                    "backHi": {"type": "string"},
                },
                "required": [
                    "examId",
                    "subjectId",
                    "chapterId",
                    "frontEn",
                    "frontHi",
                    "backEn",
                    "backHi",
                ],
            },
        },
    },
    "required": ["questions", "notes", "flashcards"],
}


def _extract_interaction_text(resp_obj: dict[str, Any]) -> str:
    """Extract final model text from a v1beta/interactions REST JSON response."""
    text_parts: list[str] = []
    # Newer Interactions API returns top-level `outputs` list
    for item in resp_obj.get("outputs") or []:
        if isinstance(item, dict) and item.get("type") == "text" and item.get("text"):
            text_parts.append(str(item["text"]))
    if text_parts:
        return "".join(text_parts).strip()

    # Fallback: step-based `steps` envelope
    for step in resp_obj.get("steps") or []:
        if step.get("type") == "model_output":
            for item in step.get("content") or []:
                if item.get("type") == "text" and item.get("text"):
                    text_parts.append(str(item["text"]))
    return "".join(text_parts).strip()


class GeminiContentEngine:
    """Calls Gemini Interactions API (prefers google-genai SDK, with built-in v1beta REST fallback)."""

    def __init__(self, api_key: str, model: str = DEFAULT_GEMINI_MODEL) -> None:
        self.api_key = api_key
        self.model = model
        self._sdk_client = None
        try:
            from google import genai  # type: ignore

            self._sdk_client = genai.Client(api_key=api_key, http_options={"api_version": "v1beta"})
        except Exception:
            self._sdk_client = None

    def _raw_interaction(
        self,
        model: str,
        prompt: str,
        system_instruction: str | None = None,
        response_format: dict[str, Any] | None = None,
        tools: list[dict[str, Any]] | None = None,
    ) -> str:
        if self._sdk_client is not None:
            kwargs: dict[str, Any] = {"model": model, "input": prompt, "store": False}
            if system_instruction:
                kwargs["system_instruction"] = system_instruction
            if response_format:
                kwargs["response_format"] = response_format
            if tools:
                kwargs["tools"] = tools
            interaction = self._sdk_client.interactions.create(**kwargs)
            out_text = getattr(interaction, "output_text", None)
            if out_text:
                return str(out_text).strip()
            outputs = getattr(interaction, "outputs", None) or []
            parts = [str(getattr(o, "text", "")) for o in outputs if getattr(o, "type", "") == "text" and getattr(o, "text", None)]
            return "".join(parts).strip()

        # Built-in REST fallback to v1beta/interactions (works with zero external packages too)
        payload: dict[str, Any] = {"model": model, "input": prompt, "store": False}
        if system_instruction:
            payload["system_instruction"] = system_instruction
        if response_format:
            payload["response_format"] = response_format
        if tools:
            payload["tools"] = tools

        res = _http_json(
            "POST",
            GEMINI_INTERACTIONS_ENDPOINT,
            headers={
                "Content-Type": "application/json",
                "x-goog-api-key": self.api_key,
                "User-Agent": USER_AGENT,
            },
            body=json.dumps(payload, ensure_ascii=False).encode("utf-8"),
            timeout=180,
        )
        assert isinstance(res, dict), f"Unexpected Gemini response type: {type(res)}"
        return _extract_interaction_text(res)

    def _call_structured_json(
        self,
        system_instruction: str,
        prompt: str,
        json_schema: dict[str, Any],
        max_retries: int = 5,
    ) -> dict[str, Any]:
        models_to_try = [self.model] + [m for m in FALLBACK_GEMINI_MODELS if m != self.model]
        attempt_models = [self.model, self.model] + models_to_try[1:] + [self.model]
        last_err: Exception | None = None
        for attempt in range(1, max_retries + 1):
            model = attempt_models[min(attempt - 1, len(attempt_models) - 1)]
            try:
                raw_text = self._raw_interaction(
                    model=model,
                    system_instruction=system_instruction,
                    prompt=prompt,
                    response_format={
                        "type": "text",
                        "mime_type": "application/json",
                        "schema": json_schema,
                    },
                )
                if not raw_text:
                    raise ValueError("Empty output_text from Gemini Interactions API")
                return json.loads(raw_text)
            except Exception as exc:
                last_err = exc
                if attempt < max_retries:
                    backoff = min(20.0, 2.5 * (2 ** (attempt - 1)))
                    print(f"    [retry {attempt}/{max_retries} model={model}] {type(exc).__name__}: {str(exc)[:180]} (sleep {backoff:.1f}s)")
                    time.sleep(backoff)
        raise RuntimeError(f"Gemini structured call failed after {max_retries} attempts: {last_err}")

    def research_recent_exam_patterns_with_search(self, queries: list[str], lookback_months: int = 6) -> str:
        """Use Gemini google_search tool as grounded research for last-6-months RPSC/RSSB papers."""
        if not queries:
            return ""
        prompt = (
            f"Analyze official Rajasthan competitive exam question papers from the LAST {lookback_months} MONTHS "
            f"(specifically including the 6 December 2026 RPSC RAS Prelims paper and recent 2026 RSSB CET, Patwar, "
            f"3rd Grade, and VDO/LDC papers).\n"
            f"Focus queries: {'; '.join(queries)}\n\n"
            f"Summarize concisely:\n"
            f"1. Approximate % split of 1-liner factual vs multi-statement ('निम्नलिखित कथनों पर विचार कीजिए') vs "
            f"match-the-following ('सुमेलित कीजिए') vs assertion-reason ('कथन A / कारण R') vs chronological/odd-one-out.\n"
            f"2. Observed difficulty distribution (Easy / Medium / Hard) and exact trap styles.\n"
            f"3. Subject-wise Rajasthan GK weightage trends (Geography, History, Art & Culture, Polity, Economy, General GK).\n"
            f"4. Key 2025-2026 Rajasthan GK updates tested (7 divisions / 41 districts, Budget 2026-27, Economic Review 2025-26, "
            f"Viksit Rajasthan@2047, RPSC/RSSB 5th option E 'Question not attempted')."
        )
        try:
            return self._raw_interaction(
                model=self.model,
                prompt=prompt,
                tools=[{"type": "google_search"}],
            )[:8000]
        except Exception as exc:
            print(f"    [info] Web-grounded search fallback skipped ({type(exc).__name__}: {str(exc)[:140]})")
            return ""

    def extract_pattern_profile(
        self,
        signals_text: str,
        discovered_sources: list[str],
        lookback_months: int = 6,
    ) -> dict[str, Any]:
        """Synthesize structured agent/pattern_profile.json from last-6-months RPSC/RSSB signals."""
        system_instruction = (
            "You are a senior psychometrician and RPSC/RSSB exam analyst for Rajasthan competitive exams. "
            "Produce a precise, realistic JSON blueprint of the last-6-months RPSC & RSSB question paper pattern "
            "(including the 6 December 2026 RPSC RAS Prelims paper). Percentages in format_ratios, difficulty_distribution, "
            "and subject_weightage_pct must each sum to 100."
        )
        prompt = (
            f"Lookback window: Last {lookback_months} months.\n"
            f"Discovered sources: {json.dumps(discovered_sources, ensure_ascii=False)}\n\n"
            f"Collected Paper Excerpts & Exam Research:\n{signals_text[:18000]}\n\n"
            f"Return the structured JSON pattern profile matching the schema."
        )
        return self._call_structured_json(system_instruction, prompt, PATTERN_PROFILE_SCHEMA)

    def audit_question_batch(
        self,
        pack_id: str,
        questions: list[dict[str, Any]],
        pattern_profile: dict[str, Any],
        exam_signals: str,
        upgrade_quota: int = 12,
        is_backfill: bool = False,
    ) -> dict[str, Any]:
        """Audit a batch of MCQs; automatically bisects if a large batch fails due to output truncation."""
        try:
            return self._audit_question_batch_once(
                pack_id=pack_id,
                questions=questions,
                pattern_profile=pattern_profile,
                exam_signals=exam_signals,
                upgrade_quota=upgrade_quota,
                is_backfill=is_backfill,
            )
        except RuntimeError as exc:
            if len(questions) > 15:
                mid = len(questions) // 2
                print(f"    [bisect] Splitting {len(questions)}-question batch into {mid} + {len(questions) - mid} after error: {str(exc)[:120]}")
                left = self.audit_question_batch(
                    pack_id, questions[:mid], pattern_profile, exam_signals, max(1, upgrade_quota // 2), is_backfill
                )
                right = self.audit_question_batch(
                    pack_id, questions[mid:], pattern_profile, exam_signals, max(1, upgrade_quota - upgrade_quota // 2), is_backfill
                )
                return {
                    "pattern_summary": left.get("pattern_summary") or right.get("pattern_summary") or "",
                    "reviews": (left.get("reviews") or []) + (right.get("reviews") or []),
                }
            raise

    def _audit_question_batch_once(
        self,
        pack_id: str,
        questions: list[dict[str, Any]],
        pattern_profile: dict[str, Any],
        exam_signals: str,
        upgrade_quota: int,
        is_backfill: bool,
    ) -> dict[str, Any]:
        ratios = pattern_profile.get("format_ratios", {})
        system_instruction = (
            "You are the Chief Rajasthan Competitive Exam Academic Editor for Disha (RPSC RAS, RSSB CET, "
            "Patwar, REET, 3rd Grade Teacher, Rajasthan Police). Audit Rajasthan GK MCQs with 100% factual accuracy "
            "grounded in official Rajasthan notifications (7 divisions & 41 districts as of Dec 29, 2024; "
            "Economic Review 2025-26; Budget 2026-27; official RPSC/RSSB keys) and the extracted Last-6-Months "
            "Exam Pattern Profile below.\n\n"
            f"EXTRACTED EXAM PATTERN PROFILE (agent/pattern_profile.json):\n"
            f"{json.dumps(pattern_profile, ensure_ascii=False)}\n\n"
            "CRITICAL OUTPUT RULES:\n"
            "- Return ONLY valid JSON matching the schema.\n"
            "- Never invent question IDs; return the exact `id` for every reviewed question.\n"
            "- For action='keep', return ONLY {id, action:'keep', reason} (keep response compact).\n"
            "- For action='fix' or action='upgrade_pattern', ALWAYS return complete bilingual stemEn, stemHi, "
            "4 distinct optionsEn, 4 distinct optionsHi, accurate correctIndex (0..3), clear exam-useful bilingual "
            "explanationEn + explanationHi (व्याख्या explaining WHY the answer is right + key fact), and difficulty.\n"
            "- Maintain 4 substantive options compatible with RPSC/RSSB 5th option E ('Question not attempted')."
        )
        compact_qs = [
            {
                "id": q["id"],
                "topic": q["topic"],
                "stemHi": q["stemHi"],
                "stemEn": q["stemEn"],
                "optionsHi": q["optionsHi"],
                "optionsEn": q["optionsEn"],
                "correctIndex": q["correctIndex"],
                "explanationHi": q["explanationHi"][:420],
                "explanationEn": q["explanationEn"][:420],
                "difficulty": q["difficulty"],
            }
            for q in questions
        ]
        mode_note = (
            f"BACKFILL MODE: Align this batch with the extracted pattern ratios "
            f"(1-liner {ratios.get('one_liner_factual_pct', 35)}%, multi-statement {ratios.get('multi_statement_pct', 30)}%, "
            f"match-the-following {ratios.get('match_the_following_pct', 20)}%, assertion-reason {ratios.get('assertion_reason_pct', 10)}%). "
            f"Upgrade up to {upgrade_quota} weak/repetitive one-liners into statement-based, match-the-following, or "
            f"assertion-reason formats while keeping naturally sharp, crisp high-yield PYQs concise."
            if is_backfill
            else f"WEEKLY AUDIT MODE: Upgrade up to {upgrade_quota} simple one-liners into modern statement-based or matching formats."
        )
        prompt = (
            f"Target pack: {pack_id} ({len(compact_qs)} questions in this batch)\n"
            f"{mode_note}\n\n"
            f"Additional Exam Signals:\n{exam_signals[:3000]}\n\n"
            f"Audit Rules:\n"
            f"1. Fact-check EVERY answer & correctIndex (especially 7 divisions / 41 districts, dates, articles, rivers, dynasties, schemes).\n"
            f"2. Use action='fix' for ANY factual error, wrong correctIndex, ambiguous option, typo, weak explanation (व्याख्या), "
            f"or when stemEn/optionsEn/explanationEn still contain raw Hindi fallback text that should be translated into clean natural English.\n"
            f"3. Use action='upgrade_pattern' (up to {upgrade_quota} items) to restructure weak/repetitive one-liners into "
            f"'निम्नलिखित कथनों पर विचार कीजिए', 'सुमेलित कीजिए', or 'कथन (A) और कारण (R)' formats.\n"
            f"4. Use action='keep' ONLY when factually accurate, crisp, truly bilingual (Hindi + English), and has a clear व्याख्या.\n"
            f"5. Use action='flag_anomaly' ONLY if fundamentally contradictory or corrupted.\n\n"
            f"Batch Questions JSON:\n{json.dumps(compact_qs, ensure_ascii=False)}"
        )
        return self._call_structured_json(system_instruction, prompt, AUDIT_RESPONSE_SCHEMA)

    def generate_new_pack_items(
        self,
        pack_id: str,
        meta: dict[str, str],
        pattern_profile: dict[str, Any],
        exam_signals: str,
        existing_sample_stems: list[str],
        num_questions: int,
        num_notes: int,
        num_flashcards: int,
    ) -> dict[str, Any]:
        subject_id = meta["subject_id"]
        valid_chapters = SUBJECT_CHAPTERS[subject_id]
        system_instruction = (
            "You are a senior RPSC/RSSB question-setter creating original, 100% factually verified bilingual "
            "(Hindi Devanagari + English) Rajasthan GK study material for Disha. Follow the extracted last-6-months "
            "exam pattern profile strictly. Never fabricate dates, articles, or statistics. Return ONLY valid JSON.\n\n"
            f"EXTRACTED EXAM PATTERN PROFILE:\n{json.dumps(pattern_profile, ensure_ascii=False)}"
        )
        prompt = (
            f"Create new high-yield content for pack '{pack_id}' ({meta['topic']}).\n"
            f"- examId MUST be: {meta['exam_id']}\n"
            f"- subjectId MUST be: {subject_id}\n"
            f"- chapterId MUST be one of: {', '.join(valid_chapters)}\n"
            f"- Generate EXACTLY {num_questions} new bilingual MCQs matching the pattern profile's format ratios "
            f"(multi-statement, match-the-following, assertion-reason, crisp factual; 4 distinct options in Hindi & English; detailed व्याख्या).\n"
            f"- Generate EXACTLY {num_notes} concise high-yield bilingual Study Note(s) with 3 crisp keyHighlights.\n"
            f"- Generate EXACTLY {num_flashcards} high-recall bilingual SM-2 Flashcards.\n"
            f"- Do NOT repeat any of these existing topics/stems:\n"
            f"{json.dumps(existing_sample_stems[:25], ensure_ascii=False)}\n\n"
            f"Exam Pattern & Current 2026 Signals:\n{exam_signals[:4000]}"
        )
        return self._call_structured_json(system_instruction, prompt, GENERATION_RESPONSE_SCHEMA)


# ---------------------------------------------------------------------------
# Cloudflare Worker Static Assets & Supabase Upsert Clients
# ---------------------------------------------------------------------------


def build_worker_js(catalog: list[dict[str, Any]]) -> str:
    """Generate the Cloudflare Worker ESM module serving /packs/*.json.gz with no-transform."""
    catalog_json = json.dumps(catalog, indent=2, ensure_ascii=False)
    return f"""const CATALOG = {catalog_json};
const PACK_BY_ID = Object.fromEntries(CATALOG.map(p => [p.pack_id, p]));

export default {{
  async fetch(request, env) {{
    const url = new URL(request.url);
    if (request.method === "OPTIONS") {{
      return new Response(null, {{
        status: 204,
        headers: {{
          "Access-Control-Allow-Origin": "*",
          "Access-Control-Allow-Methods": "GET, HEAD, OPTIONS",
          "Access-Control-Max-Age": "86400"
        }}
      }});
    }}
    if (url.pathname === "/health") {{
      return Response.json({{
        status: "ok",
        service: "disha-content-packs",
        packs: CATALOG.length,
        total_questions: CATALOG.reduce((a, p) => a + p.question_count, 0),
        total_notes: CATALOG.reduce((a, p) => a + p.note_count, 0),
        total_flashcards: CATALOG.reduce((a, p) => a + (p.flashcard_count || 0), 0)
      }}, {{
        headers: {{ "Access-Control-Allow-Origin": "*", "Cache-Control": "no-store" }}
      }});
    }}
    if (url.pathname === "/" || url.pathname === "/manifest.json" || url.pathname === "/packs/manifest.json") {{
      return Response.json(CATALOG, {{
        headers: {{
          "Access-Control-Allow-Origin": "*",
          "Cache-Control": "public, max-age=300"
        }}
      }});
    }}
    const match = url.pathname.match(/^\\/packs\\/([a-z0-9-]+)\\.json\\.gz$/);
    if (match) {{
      const packId = match[1];
      const meta = PACK_BY_ID[packId];
      if (!meta) {{
        return new Response("Pack not found", {{ status: 404 }});
      }}
      const assetUrl = new URL(`/assets/${{packId}}.bin`, url.origin);
      const assetRes = await env.ASSETS.fetch(new Request(assetUrl, {{ method: request.method }}));
      if (!assetRes.ok) {{
        return new Response("Asset unavailable", {{ status: 502 }});
      }}
      const headers = new Headers();
      headers.set("Content-Type", "application/octet-stream");
      headers.set("Cache-Control", "public, max-age=3600, no-transform");
      headers.set("Access-Control-Allow-Origin", "*");
      headers.set("X-Content-Type-Options", "nosniff");
      headers.set("ETag", `"${{meta.sha256_checksum}}"`);
      headers.set("X-Disha-Pack-Sha256", meta.sha256_checksum);
      console.log(JSON.stringify({{ event: "pack_served", pack_id: packId, sha256: meta.sha256_checksum }}));
      return new Response(request.method === "HEAD" ? null : assetRes.body, {{
        status: 200,
        headers
      }});
    }}
    return new Response("Not Found", {{ status: 404 }});
  }}
}};
"""


def _http_json(
    method: str,
    url: str,
    headers: dict[str, str],
    body: bytes | None = None,
    timeout: int = 60,
) -> dict[str, Any] | list[Any]:
    req = urllib.request.Request(url, data=body, method=method, headers=headers)
    try:
        with urllib.request.urlopen(req, timeout=timeout) as resp:
            raw = resp.read().decode("utf-8")
            return json.loads(raw) if raw else {}
    except urllib.error.HTTPError as exc:
        detail = exc.read().decode("utf-8", errors="ignore")[:800]
        raise RuntimeError(f"HTTP {exc.code} on {method} {url}: {detail}") from exc


def _build_multipart(parts: list[tuple[str, str | None, str, bytes]]) -> tuple[bytes, str]:
    boundary = "----DishaAgentForm" + uuid.uuid4().hex
    chunks: list[bytes] = []
    for field_name, filename, content_type, data in parts:
        disp = f'form-data; name="{field_name}"'
        if filename is not None:
            disp += f'; filename="{filename}"'
        chunks.append(
            f"--{boundary}\r\nContent-Disposition: {disp}\r\nContent-Type: {content_type}\r\n\r\n".encode("utf-8")
            + data
            + b"\r\n"
        )
    chunks.append(f"--{boundary}--\r\n".encode("utf-8"))
    return b"".join(chunks), f"multipart/form-data; boundary={boundary}"


def deploy_to_cloudflare_worker(
    account_id: str,
    api_token: str,
    script_name: str,
    catalog: list[dict[str, Any]],
    gz_by_pack_id: dict[str, bytes],
) -> None:
    """Upload changed .json.gz packs via Cloudflare Workers Static Assets API and deploy worker.js."""
    cf_base = f"https://api.cloudflare.com/client/v4/accounts/{account_id}"
    auth_headers = {
        "Authorization": f"Bearer {api_token}",
        "User-Agent": USER_AGENT,
    }

    manifest: dict[str, dict[str, Any]] = {}
    by_hash: dict[str, bytes] = {}
    for entry in catalog:
        pid = entry["pack_id"]
        gz = gz_by_pack_id[pid]
        h = entry["sha256_checksum"][:32]
        manifest[f"/assets/{pid}.bin"] = {"hash": h, "size": len(gz)}
        by_hash[h] = gz

    session = _http_json(
        "POST",
        f"{cf_base}/workers/scripts/{script_name}/assets-upload-session",
        headers={**auth_headers, "Content-Type": "application/json"},
        body=json.dumps({"manifest": manifest}).encode("utf-8"),
    )
    assert isinstance(session, dict) and session.get("success"), f"Asset session failed: {session}"
    result = session["result"]
    upload_jwt = result["jwt"]
    completion_jwt = upload_jwt
    buckets: list[list[str]] = result.get("buckets") or []

    for bucket in buckets:
        parts = [
            (h, h, "application/octet-stream", base64.b64encode(by_hash[h]))
            for h in bucket
        ]
        mp_body, mp_ct = _build_multipart(parts)
        up = _http_json(
            "POST",
            f"{cf_base}/workers/assets/upload?base64=true",
            headers={
                "Authorization": f"Bearer {upload_jwt}",
                "Content-Type": mp_ct,
                "User-Agent": USER_AGENT,
            },
            body=mp_body,
            timeout=120,
        )
        assert isinstance(up, dict) and up.get("success"), f"Asset bucket upload failed: {up}"
        if (up.get("result") or {}).get("jwt"):
            completion_jwt = up["result"]["jwt"]

    worker_js = build_worker_js(catalog).encode("utf-8")
    compat_date = dt.datetime.now(dt.timezone.utc).strftime("%Y-%m-%d")
    metadata = {
        "main_module": "worker.js",
        "compatibility_date": compat_date,
        "bindings": [{"type": "assets", "name": "ASSETS"}],
        "assets": {
            "jwt": completion_jwt,
            "config": {"run_worker_first": True},
        },
        "observability": {
            "enabled": True,
            "traces": {"enabled": True},
        },
    }
    deploy_body, deploy_ct = _build_multipart(
        [
            ("metadata", None, "application/json", json.dumps(metadata).encode("utf-8")),
            ("worker.js", "worker.js", "application/javascript+module", worker_js),
        ]
    )
    deployed = _http_json(
        "PUT",
        f"{cf_base}/workers/scripts/{script_name}",
        headers={**auth_headers, "Content-Type": deploy_ct},
        body=deploy_body,
        timeout=120,
    )
    assert isinstance(deployed, dict) and deployed.get("success"), f"Worker deploy failed: {deployed}"


def upsert_supabase_manifests(
    supabase_url: str,
    service_role_key: str,
    catalog_rows: list[dict[str, Any]],
    approved: bool,
) -> None:
    """Upsert pack manifest metadata into public.content_pack_manifests."""
    now_iso = dt.datetime.now(dt.timezone.utc).isoformat()
    payload = [
        {
            "pack_id": row["pack_id"],
            "exam_id": row["exam_id"],
            "title": row["title"],
            "description": row["description"],
            "version": row["version"],
            "question_count": row["question_count"],
            "note_count": row["note_count"],
            "compressed_size_kb": row["compressed_size_kb"],
            "sha256_checksum": row["sha256_checksum"],
            "download_url": row["download_url"],
            "approved": approved,
            "updated_at": now_iso,
        }
        for row in catalog_rows
    ]
    endpoint = f"{supabase_url.rstrip('/')}/rest/v1/content_pack_manifests"
    _http_json(
        "POST",
        endpoint,
        headers={
            "apikey": service_role_key,
            "Authorization": f"Bearer {service_role_key}",
            "Content-Type": "application/json",
            "Prefer": "resolution=merge-duplicates,return=representation",
            "User-Agent": USER_AGENT,
        },
        body=json.dumps(payload, ensure_ascii=False).encode("utf-8"),
    )


def open_github_report_issue(title: str, body: str) -> str | None:
    """Open a GitHub issue when Safety Gate blocks auto-publish (requires GITHUB_TOKEN)."""
    token = os.getenv("GITHUB_TOKEN", "").strip()
    repo = os.getenv("GITHUB_REPOSITORY", "").strip()
    if not token or not repo:
        return None
    res = _http_json(
        "POST",
        f"https://api.github.com/repos/{repo}/issues",
        headers={
            "Authorization": f"Bearer {token}",
            "Accept": "application/vnd.github+json",
            "Content-Type": "application/json",
            "User-Agent": USER_AGENT,
        },
        body=json.dumps({"title": title, "body": body}).encode("utf-8"),
    )
    return res.get("html_url") if isinstance(res, dict) else None


# ---------------------------------------------------------------------------
# Live Pack Fetching & Selection
# ---------------------------------------------------------------------------


def fetch_live_catalog_and_packs(worker_base_url: str) -> tuple[list[dict[str, Any]], dict[str, bytes], dict[str, dict[str, Any]]]:
    base = worker_base_url.rstrip("/")
    catalog = _http_json("GET", f"{base}/manifest.json", headers={"User-Agent": USER_AGENT})
    assert isinstance(catalog, list) and catalog, "Live /manifest.json returned empty catalog"

    gz_by_id: dict[str, bytes] = {}
    decoded_by_id: dict[str, dict[str, Any]] = {}
    for entry in catalog:
        pid = entry["pack_id"]
        req = urllib.request.Request(
            entry["download_url"],
            headers={"User-Agent": USER_AGENT, "Accept-Encoding": "identity"},
        )
        with urllib.request.urlopen(req, timeout=45) as resp:
            raw_gz = resp.read()
        actual_sha = compute_sha256_bytes(raw_gz)
        if actual_sha != entry["sha256_checksum"]:
            raise RuntimeError(f"Live pack '{pid}' SHA-256 mismatch ({actual_sha} != {entry['sha256_checksum']})")
        gz_by_id[pid] = raw_gz
        decoded_by_id[pid] = json.loads(gzip.decompress(raw_gz).decode("utf-8"))
    return catalog, gz_by_id, decoded_by_id


def select_target_pack_ids(
    catalog: list[dict[str, Any]],
    sources_path: Path,
    target_packs_arg: str,
    packs_per_run: int,
    backfill_all: bool = False,
) -> list[str]:
    available = [c["pack_id"] for c in catalog]
    arg = target_packs_arg.strip()
    if arg.lower() == "all":
        return list(available) if backfill_all else [pid for pid in available if pid in DEFAULT_PACK_SUBJECT_META]
    if arg:
        requested = [p.strip() for p in arg.split(",") if p.strip()]
        return [p for p in requested if p in available]
    if backfill_all:
        # Process all 9 live packs (6 major subject packs first, then 3 starter packs)
        preferred = [
            "raj-bhugol-v1",
            "raj-arthvyavastha-v1",
            "raj-rajvyavastha-v1",
            "raj-itihas-v1",
            "raj-kala-sanskriti-v1",
            "raj-samanya-gyan-v1",
            "core-rajasthan-v1",
            "rpsc-ras-history-pack-v1",
            "rssb-cet-patwar-pack-v1",
        ]
        ordered = [p for p in preferred if p in available]
        for p in available:
            if p not in ordered:
                ordered.append(p)
        return ordered

    rotation = [
        "raj-bhugol-v1",
        "raj-itihas-v1",
        "raj-kala-sanskriti-v1",
        "raj-arthvyavastha-v1",
        "raj-rajvyavastha-v1",
        "raj-samanya-gyan-v1",
    ]
    if sources_path.exists():
        cfg = json.loads(sources_path.read_text(encoding="utf-8"))
        if cfg.get("pack_rotation_order"):
            rotation = [p for p in cfg["pack_rotation_order"] if p in available]

    iso_week = dt.datetime.now(dt.timezone.utc).isocalendar().week
    start = (iso_week * packs_per_run) % len(rotation)
    return [rotation[(start + i) % len(rotation)] for i in range(min(packs_per_run, len(rotation)))]


def pick_audit_batch(questions: list[dict[str, Any]], batch_size: int) -> list[dict[str, Any]]:
    """Prioritize questions missing व्याख्या, needing bilingual enrichment, or short one-liners."""
    if batch_size <= 0 or not questions:
        return []
    iso_week = dt.datetime.now(dt.timezone.utc).isocalendar().week

    def priority_key(idx_q: tuple[int, dict[str, Any]]) -> tuple[int, int, int, int]:
        idx, q = idx_q
        weak_exp = 0 if (is_weak_explanation(q.get("explanationHi")) or is_weak_explanation(q.get("explanationEn"))) else 1
        needs_en = 0 if q.get("stemEn") == q.get("stemHi") else 1
        short_exp = 0 if len(str(q.get("explanationHi") or "")) < 180 else 1
        rotated_pos = (idx + iso_week * 37) % len(questions)
        return (weak_exp, needs_en, short_exp, rotated_pos)

    ranked = sorted(enumerate(questions), key=priority_key)
    return [q for _, q in ranked[:batch_size]]


def apply_audit_reviews(
    pack_id: str,
    questions: list[dict[str, Any]],
    reviews: list[dict[str, Any]],
    global_q_hashes: set[str],
    stats: PackRunStats,
) -> dict[str, dict[str, Any]]:
    """Apply Gemini audit decisions strictly preserving original id/subjectId/chapterId/examId/packId."""
    q_idx_by_id = {q["id"]: i for i, q in enumerate(questions)}
    updated_by_id: dict[str, dict[str, Any]] = {}

    for rev in reviews:
        qid = rev.get("id")
        action = rev.get("action", "keep")
        if qid not in q_idx_by_id:
            continue
        stats.audited += 1
        if action == "keep":
            orig = questions[q_idx_by_id[qid]]
            if is_weak_explanation(orig.get("explanationHi")) or is_weak_explanation(orig.get("explanationEn")):
                stats.flagged_anomalies += 1
                stats.anomaly_notes.append(f"[{pack_id}/{qid}] kept with missing/weak व्याख्या — requires backfill")
            continue
        if action == "flag_anomaly":
            stats.flagged_anomalies += 1
            stats.anomaly_notes.append(f"[{pack_id}/{qid}] {rev.get('reason', 'flagged')}")
            continue
        if action in {"fix", "upgrade_pattern"}:
            orig = questions[q_idx_by_id[qid]]
            merged = {**orig, **{k: v for k, v in rev.items() if k in orig and v is not None}}
            valid_q, err = validate_and_normalize_question(
                merged,
                pack_id=pack_id,
                fallback_exam_id=orig["examId"],
                fallback_subject_id=orig["subjectId"],
                fallback_chapter_id=orig["chapterId"],
                fallback_topic=orig["topic"],
                preserve_identity_from=orig,
            )
            if valid_q is None:
                stats.rejected_invalid += 1
                stats.anomaly_notes.append(f"[{pack_id}/{qid}] rejected {action}: {err}")
                continue
            if valid_q["contentHash"] != orig.get("contentHash") and valid_q["contentHash"] in global_q_hashes:
                stats.deduped_skipped += 1
                continue
            global_q_hashes.add(valid_q["contentHash"])
            questions[q_idx_by_id[qid]] = valid_q
            updated_by_id[qid] = valid_q
            if action == "fix":
                stats.fixed += 1
            else:
                stats.upgraded_pattern += 1

    return updated_by_id


# ---------------------------------------------------------------------------
# Main Autonomous Pipeline
# ---------------------------------------------------------------------------


def build_run_summary_markdown(
    pack_stats: list[PackRunStats],
    verdict: SafetyGateVerdict,
    dry_run: bool,
    backfill_all: bool,
    model_name: str,
    pattern_profile: dict[str, Any],
    pattern_notes: list[str],
    issue_url: str | None,
) -> str:
    mode_tag = "BACKFILL ALL" if backfill_all else "WEEKLY INCREMENTAL"
    outcome = "DRY RUN (no remote writes)" if dry_run else (
        "AUTO-PUBLISHED LIVE" if verdict.allow_auto_publish else "STAGED FOR REVIEW (approved=false)"
    )
    ratios = pattern_profile.get("format_ratios", {})
    lines = [
        "## Disha AI Rajasthan GK Content Agent Summary",
        f"- **Mode:** `{mode_tag}` · **Gemini Model:** `{model_name}`",
        f"- **Run UTC:** `{dt.datetime.now(dt.timezone.utc).strftime('%Y-%m-%d %H:%M UTC')}`",
        f"- **Outcome:** **{outcome}** · **Anomaly Rate:** `{verdict.anomaly_rate:.1%}`",
        (
            f"- **Active Pattern Blueprint (`agent/pattern_profile.json`):** "
            f"1-Liner `{ratios.get('one_liner_factual_pct', '?')}%` · "
            f"Multi-Statement `{ratios.get('multi_statement_pct', '?')}%` · "
            f"Match `{ratios.get('match_the_following_pct', '?')}%` · "
            f"Assertion-Reason `{ratios.get('assertion_reason_pct', '?')}%` · "
            f"Chronological/Odd `{ratios.get('chronological_or_odd_one_out_pct', '?')}%`"
        ),
    ]
    if verdict.reasons:
        lines.append("- **Safety Gate Notes:** " + " | ".join(verdict.reasons))
    if issue_url:
        lines.append(f"- **Review Issue Opened:** {issue_url}")

    if pattern_notes:
        lines.append("\n### Audit Pattern Observations")
        for pn in pattern_notes[:6]:
            lines.append(f"- {pn}")

    lines.append("\n### Pack Updates")
    lines.append(
        "| Pack ID | Version | Audited (Resumed) | Fixed / Upgraded | New (Q/N/FC) | Rejected | Status | Totals (Q/N/FC) | SHA-256 |"
    )
    lines.append("| :--- | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :--- |")
    for s in pack_stats:
        ver_str = f"v{s.old_version}→v{s.new_version}" if s.changed else f"v{s.old_version}"
        status_str = "Complete" if s.backfill_complete else "Checkpointed (Partial)"
        lines.append(
            f"| `{s.pack_id}` | {ver_str} | {s.audited} ({s.resumed_from_checkpoint}) | "
            f"{s.fixed} / {s.upgraded_pattern} | "
            f"+{s.new_questions_added}/+{s.new_notes_added}/+{s.new_flashcards_added} | "
            f"{s.rejected_invalid} | {status_str} | "
            f"{s.questions_after}/{s.notes_after}/{s.flashcards_after} | "
            f"`{s.sha256_checksum[:14]}…` |"
        )
    return "\n".join(lines) + "\n"


def run_agent(args: argparse.Namespace) -> int:
    repo_root = Path(__file__).resolve().parent.parent
    sources_path = repo_root / "agent" / "sources.json"
    inbox_dir = repo_root / "agent" / "inbox"
    work_dir = repo_root / "agent" / "work"
    papers_work_dir = work_dir / "papers"
    profile_path = Path(args.pattern_profile) if args.pattern_profile else (repo_root / "agent" / "pattern_profile.json")
    checkpoint_path = Path(args.checkpoint_file) if args.checkpoint_file else (work_dir / "backfill_checkpoint.json")

    gemini_key = os.getenv("GEMINI_API_KEY", "").strip()
    gemini_model = os.getenv("GEMINI_MODEL", DEFAULT_GEMINI_MODEL).strip() or DEFAULT_GEMINI_MODEL
    worker_base_url = os.getenv("R2_MANIFEST_BASE_URL", DEFAULT_WORKER_BASE_URL).strip() or DEFAULT_WORKER_BASE_URL
    worker_script_name = os.getenv("CLOUDFLARE_WORKER_NAME", DEFAULT_WORKER_SCRIPT_NAME).strip() or DEFAULT_WORKER_SCRIPT_NAME
    cf_account_id = os.getenv("CLOUDFLARE_ACCOUNT_ID", "").strip()
    cf_api_token = os.getenv("CLOUDFLARE_API_TOKEN", "").strip()
    supabase_url = os.getenv("SUPABASE_URL", "").strip()
    supabase_service_key = os.getenv("SUPABASE_SERVICE_ROLE_KEY", "").strip()

    auto_publish_env = os.getenv("AUTO_PUBLISH", "true").strip().lower()
    auto_publish = args.auto_publish if args.auto_publish is not None else (auto_publish_env not in {"0", "false", "no"})
    max_anomaly_rate = float(os.getenv("MAX_ANOMALY_RATE", "0.25"))

    if not gemini_key:
        print("ERROR: GEMINI_API_KEY environment variable is required.", file=sys.stderr)
        return 1

    engine = GeminiContentEngine(api_key=gemini_key, model=gemini_model)

    # ---- PHASE 1: Study Recent Official RPSC/RSSB Papers & Extract Pattern Profile ----
    if args.study_papers:
        print("[Phase 1] Studying last-6-months RPSC/RSSB papers & generating agent/pattern_profile.json...")
        pattern_profile, exam_signals = study_recent_papers(
            engine=engine,
            sources_path=sources_path,
            inbox_dir=inbox_dir,
            papers_work_dir=papers_work_dir,
            profile_output_path=profile_path,
        )
        print(f"  -> Saved pattern blueprint to {profile_path} (ratios={pattern_profile.get('format_ratios')})")
    else:
        print(f"[Phase 1] Loading existing pattern profile from {profile_path}...")
        pattern_profile = load_pattern_profile(profile_path)
        exam_signals, _ = fetch_exam_signals(sources_path, inbox_dir, papers_work_dir=None)

    if args.study_papers_only:
        print("[Done] --study-papers-only complete.")
        return 0

    # ---- PHASE 2: Fetch Live Packs & Run Weekly or Resumable Full Backfill Audit ----
    print(f"[Phase 2] Pulling live manifest & packs from {worker_base_url}...")
    catalog, gz_by_id, decoded_by_id = fetch_live_catalog_and_packs(worker_base_url)

    global_q_hashes: set[str] = set()
    global_q_norms: set[str] = set()
    global_note_norms: set[str] = set()
    global_fc_norms: set[str] = set()
    for payload in decoded_by_id.values():
        for q in payload.get("questions", []):
            if q.get("contentHash"):
                global_q_hashes.add(q["contentHash"])
            global_q_norms.add(norm_text(q.get("stemHi", "")))
            global_q_norms.add(norm_text(q.get("stemEn", "")))
        for n in payload.get("notes", []):
            global_note_norms.add(norm_text(n.get("titleHi", "")))
            global_note_norms.add(norm_text(n.get("titleEn", "")))
        for fc in payload.get("flashcards", []):
            global_fc_norms.add(norm_text(fc.get("frontHi", "")))
            global_fc_norms.add(norm_text(fc.get("frontEn", "")))

    target_ids = select_target_pack_ids(
        catalog, sources_path, args.target_packs, args.packs_per_run, backfill_all=args.backfill_all
    )
    print(f"  -> Selected target packs ({len(target_ids)}): {target_ids}")

    baseline_path = agent_dir / "backfill_baseline.json"
    checkpoint = BackfillCheckpointStore(checkpoint_path, baseline_path=baseline_path) if args.backfill_all else None
    catalog_by_id = {c["pack_id"]: c for c in catalog}
    pack_stats: list[PackRunStats] = []
    pattern_notes: list[str] = []
    now_ms = int(time.time() * 1000)
    batches_executed_this_run = 0
    max_batches = max(0, args.max_batches_per_run)
    backfill_batch_size = max(25, min(100, args.backfill_batch_size))

    for pid in target_ids:
        entry = catalog_by_id[pid]
        payload = decoded_by_id[pid]
        meta = DEFAULT_PACK_SUBJECT_META.get(
            pid,
            {
                "exam_id": entry["exam_id"],
                "subject_id": "raj-history",
                "default_chapter": "ch-mewar-marwar",
                "topic": entry["title"],
            },
        )
        questions = list(payload.get("questions", []))
        notes = list(payload.get("notes", []))
        flashcards = list(payload.get("flashcards", []))

        st = PackRunStats(
            pack_id=pid,
            old_version=int(entry["version"]),
            new_version=int(entry["version"]),
            questions_before=len(questions),
            questions_after=len(questions),
            notes_before=len(notes),
            notes_after=len(notes),
            flashcards_before=len(flashcards),
            flashcards_after=len(flashcards),
            sha256_checksum=entry["sha256_checksum"],
            compressed_size_kb=int(entry["compressed_size_kb"]),
            download_url=entry["download_url"],
        )

        if args.backfill_all and checkpoint is not None:
            if checkpoint.is_pack_completed(pid, entry["sha256_checksum"]):
                st.backfill_complete = True
                st.resumed_from_checkpoint = len(questions)
                print(f"  -> [skip] '{pid}' v{st.old_version} ({len(questions)} Qs) already 100% audited & published; 0 Gemini calls.")
                pack_stats.append(st)
                continue

            # Resumable 100% MCQ backfill in 50-100 question batches
            cp_state = checkpoint.get_pack_state(pid, entry["sha256_checksum"])
            audited_ids: set[str] = set(cp_state.get("audited_ids") or [])
            cached_updates: dict[str, dict[str, Any]] = dict(cp_state.get("updated_questions") or {})

            # Re-apply any previously checkpointed upgrades onto the in-memory pack
            if cached_updates:
                q_idx_by_id = {q["id"]: i for i, q in enumerate(questions)}
                for qid, upd in cached_updates.items():
                    if qid in q_idx_by_id:
                        questions[q_idx_by_id[qid]] = upd

            # Auto-skip questions already verified bilingual & clean in live pack (e.g., partial live deploys / verbatim 2026 PYQs)
            pre_clean_ids = {q["id"] for q in questions if q["id"] not in audited_ids and is_question_already_audited(q)}
            if pre_clean_ids:
                audited_ids.update(pre_clean_ids)
                cp_state["audited_ids"] = sorted(audited_ids)
                checkpoint.save()

            st.resumed_from_checkpoint = len(audited_ids)
            st.fixed = int(cp_state.get("fixed_count", 0))
            st.upgraded_pattern = int(cp_state.get("upgraded_count", 0))
            st.flagged_anomalies = int(cp_state.get("flagged_count", 0))
            st.rejected_invalid = int(cp_state.get("rejected_count", 0))
            st.deduped_skipped = int(cp_state.get("deduped_count", 0))
            st.anomaly_notes.extend(cp_state.get("anomaly_notes") or [])

            remaining_qs = [q for q in questions if q["id"] not in audited_ids]
            total_batches_for_pack = math.ceil(len(remaining_qs) / backfill_batch_size) if remaining_qs else 0
            print(
                f"  -> Backfilling '{pid}': {len(questions)} total Qs, "
                f"{len(audited_ids)} already audited/checkpointed ({len(pre_clean_ids)} pre-verified live), "
                f"{len(remaining_qs)} remaining ({total_batches_for_pack} batch(es) of {backfill_batch_size})"
            )

            hit_batch_cap = False
            for b_idx in range(0, len(remaining_qs), backfill_batch_size):
                if max_batches > 0 and batches_executed_this_run >= max_batches:
                    hit_batch_cap = True
                    st.backfill_complete = False
                    print(f"    [cap] Reached --max-batches-per-run={max_batches}; checkpoint saved cleanly for next run.")
                    break

                batch = remaining_qs[b_idx : b_idx + backfill_batch_size]
                batch_num = (b_idx // backfill_batch_size) + 1
                print(f"    -> [{pid}] Batch {batch_num}/{total_batches_for_pack} ({len(batch)} Qs)...")
                upgrade_quota = max(4, round(len(batch) * 0.35))
                audit_res = engine.audit_question_batch(
                    pack_id=pid,
                    questions=batch,
                    pattern_profile=pattern_profile,
                    exam_signals=exam_signals,
                    upgrade_quota=upgrade_quota,
                    is_backfill=True,
                )
                batches_executed_this_run += 1

                if audit_res.get("pattern_summary") and batch_num == 1:
                    pattern_notes.append(f"`{pid}`: {audit_res['pattern_summary']}")

                updated_now = apply_audit_reviews(
                    pack_id=pid,
                    questions=questions,
                    reviews=audit_res.get("reviews", []),
                    global_q_hashes=global_q_hashes,
                    stats=st,
                )
                for q in batch:
                    audited_ids.add(q["id"])
                cached_updates.update(updated_now)

                # Save checkpoint atomically after every single batch!
                cp_state["audited_ids"] = sorted(audited_ids)
                cp_state["updated_questions"] = cached_updates
                cp_state["fixed_count"] = st.fixed
                cp_state["upgraded_count"] = st.upgraded_pattern
                cp_state["flagged_count"] = st.flagged_anomalies
                cp_state["rejected_count"] = st.rejected_invalid
                cp_state["deduped_count"] = st.deduped_skipped
                cp_state["anomaly_notes"] = st.anomaly_notes[-50:]
                cp_state["updated_at_utc"] = dt.datetime.now(dt.timezone.utc).isoformat()
                checkpoint.save()

            if not hit_batch_cap:
                st.backfill_complete = True
                if not cached_updates:
                    checkpoint.mark_pack_published(pid, entry["sha256_checksum"], st.old_version)
                else:
                    checkpoint.mark_pack_completed(pid)
        else:
            # Weekly incremental audit batch
            batch = pick_audit_batch(questions, args.audit_batch_size)
            if batch:
                print(f"  -> Auditing {len(batch)} questions in {pid} via {gemini_model}...")
                audit_res = engine.audit_question_batch(
                    pack_id=pid,
                    questions=batch,
                    pattern_profile=pattern_profile,
                    exam_signals=exam_signals,
                    upgrade_quota=max(1, min(6, len(batch) // 4)),
                    is_backfill=False,
                )
                if audit_res.get("pattern_summary"):
                    pattern_notes.append(f"`{pid}`: {audit_res['pattern_summary']}")
                apply_audit_reviews(
                    pack_id=pid,
                    questions=questions,
                    reviews=audit_res.get("reviews", []),
                    global_q_hashes=global_q_hashes,
                    stats=st,
                )

        # ---- Optional New Content Generation (enabled in weekly mode; off by default in --backfill-all unless requested) ----
        gen_q = args.new_questions_per_pack if not args.backfill_all else args.backfill_new_questions
        gen_n = args.new_notes_per_pack if not args.backfill_all else 0
        gen_fc = args.new_flashcards_per_pack if not args.backfill_all else 0

        if gen_q > 0 or gen_n > 0 or gen_fc > 0:
            print(f"  -> Generating +{gen_q} Qs, +{gen_n} notes, +{gen_fc} flashcards for {pid}...")
            sample_stems = [q.get("stemHi", "")[:120] for q in questions[-25:]]
            gen_res = engine.generate_new_pack_items(
                pack_id=pid,
                meta=meta,
                pattern_profile=pattern_profile,
                exam_signals=exam_signals,
                existing_sample_stems=sample_stems,
                num_questions=gen_q,
                num_notes=gen_n,
                num_flashcards=gen_fc,
            )
            stamp = dt.datetime.now(dt.timezone.utc).strftime("%Y%m%d")

            for i, raw_q in enumerate(gen_res.get("questions", []), start=1):
                raw_q = dict(raw_q)
                raw_q["id"] = f"q-ai-{pid}-{stamp}-{uuid.uuid4().hex[:6]}-{i}"
                valid_q, err = validate_and_normalize_question(
                    raw_q,
                    pack_id=pid,
                    fallback_exam_id=meta["exam_id"],
                    fallback_subject_id=meta["subject_id"],
                    fallback_chapter_id=meta["default_chapter"],
                    fallback_topic=meta["topic"],
                )
                if valid_q is None:
                    st.rejected_invalid += 1
                    st.anomaly_notes.append(f"[{pid}/new-q-{i}] rejected: {err}")
                    continue
                if (
                    valid_q["contentHash"] in global_q_hashes
                    or norm_text(valid_q["stemHi"]) in global_q_norms
                    or norm_text(valid_q["stemEn"]) in global_q_norms
                ):
                    st.deduped_skipped += 1
                    continue
                global_q_hashes.add(valid_q["contentHash"])
                global_q_norms.add(norm_text(valid_q["stemHi"]))
                global_q_norms.add(norm_text(valid_q["stemEn"]))
                questions.append(valid_q)
                st.new_questions_added += 1

            for i, raw_n in enumerate(gen_res.get("notes", []), start=1):
                raw_n = dict(raw_n)
                raw_n["id"] = f"note-ai-{pid}-{stamp}-{uuid.uuid4().hex[:6]}-{i}"
                valid_n, err = validate_and_normalize_note(
                    raw_n,
                    fallback_exam_id=meta["exam_id"],
                    fallback_subject_id=meta["subject_id"],
                    fallback_chapter_id=meta["default_chapter"],
                    fallback_topic=meta["topic"],
                    now_ms=now_ms + i,
                )
                if valid_n is None:
                    st.rejected_invalid += 1
                    st.anomaly_notes.append(f"[{pid}/new-note-{i}] rejected: {err}")
                    continue
                if norm_text(valid_n["titleHi"]) in global_note_norms or norm_text(valid_n["titleEn"]) in global_note_norms:
                    st.deduped_skipped += 1
                    continue
                global_note_norms.add(norm_text(valid_n["titleHi"]))
                global_note_norms.add(norm_text(valid_n["titleEn"]))
                notes.append(valid_n)
                st.new_notes_added += 1

            for i, raw_fc in enumerate(gen_res.get("flashcards", []), start=1):
                raw_fc = dict(raw_fc)
                raw_fc["id"] = f"fc-ai-{pid}-{stamp}-{uuid.uuid4().hex[:6]}-{i}"
                valid_fc, err = validate_and_normalize_flashcard(
                    raw_fc,
                    fallback_exam_id=meta["exam_id"],
                    fallback_subject_id=meta["subject_id"],
                    fallback_chapter_id=meta["default_chapter"],
                )
                if valid_fc is None:
                    st.rejected_invalid += 1
                    st.anomaly_notes.append(f"[{pid}/new-fc-{i}] rejected: {err}")
                    continue
                if norm_text(valid_fc["frontHi"]) in global_fc_norms or norm_text(valid_fc["frontEn"]) in global_fc_norms:
                    st.deduped_skipped += 1
                    continue
                global_fc_norms.add(norm_text(valid_fc["frontHi"]))
                global_fc_norms.add(norm_text(valid_fc["frontEn"]))
                flashcards.append(valid_fc)
                st.new_flashcards_added += 1

        mutated = (
            st.fixed > 0
            or st.upgraded_pattern > 0
            or st.new_questions_added > 0
            or st.new_notes_added > 0
            or st.new_flashcards_added > 0
        )
        # In backfill mode, publish each pack once all its batches are complete (or always if --publish-partial)
        ready_to_package = mutated and (st.backfill_complete or args.publish_partial)
        if ready_to_package:
            new_version = st.old_version + 1
            updated_payload = {
                "packId": pid,
                "version": new_version,
                "questions": questions,
                "notes": notes,
                "flashcards": flashcards,
            }
            gz_bytes, sha_hex, size_kb = compress_pack_payload(updated_payload)
            gz_by_id[pid] = gz_bytes
            decoded_by_id[pid] = updated_payload

            entry["version"] = new_version
            entry["question_count"] = len(questions)
            entry["note_count"] = len(notes)
            entry["flashcard_count"] = len(flashcards)
            entry["compressed_size_kb"] = size_kb
            entry["sha256_checksum"] = sha_hex

            st.new_version = new_version
            st.questions_after = len(questions)
            st.notes_after = len(notes)
            st.flashcards_after = len(flashcards)
            st.sha256_checksum = sha_hex
            st.compressed_size_kb = size_kb
            st.changed = True

        pack_stats.append(st)
        if max_batches > 0 and batches_executed_this_run >= max_batches:
            break

    # ---- PHASE 3: Safety Gate, Cloudflare Deploy & Supabase Manifest Upsert ----
    print("[Phase 3] Evaluating Safety Gate...")
    verdict = evaluate_safety_gate(pack_stats, auto_publish=auto_publish, max_anomaly_rate=max_anomaly_rate)
    changed_entries = [catalog_by_id[s.pack_id] for s in pack_stats if s.changed]
    issue_url: str | None = None

    if args.dry_run:
        print("  -> --dry-run active: skipping Cloudflare Worker deployment and Supabase upserts.")
    elif not changed_entries:
        print("  -> No completed pack updates ready to publish yet (checkpoint preserved if partial backfill).")
    elif verdict.allow_auto_publish:
        if not cf_account_id or not cf_api_token:
            print("ERROR: CLOUDFLARE_ACCOUNT_ID and CLOUDFLARE_API_TOKEN are required to publish.", file=sys.stderr)
            return 1
        if not supabase_url or not supabase_service_key:
            print("ERROR: SUPABASE_URL and SUPABASE_SERVICE_ROLE_KEY are required to publish.", file=sys.stderr)
            return 1
        print(f"  -> Deploying {len(changed_entries)} updated pack(s) to Cloudflare Worker '{worker_script_name}'...")
        deploy_to_cloudflare_worker(cf_account_id, cf_api_token, worker_script_name, catalog, gz_by_id)
        print("  -> Upserting approved=true manifests in Supabase...")
        upsert_supabase_manifests(supabase_url, supabase_service_key, changed_entries, approved=True)
        # Record newly published SHA-256 and mark completed so future nightly runs never re-audit this pack
        if checkpoint is not None:
            for ce in changed_entries:
                checkpoint.mark_pack_published(ce["pack_id"], ce["sha256_checksum"], int(ce["version"]))
    else:
        print("  -> Safety Gate blocked auto-publish. Staging in Supabase with approved=false...")
        if supabase_url and supabase_service_key:
            upsert_supabase_manifests(supabase_url, supabase_service_key, changed_entries, approved=False)
        issue_body = build_run_summary_markdown(
            pack_stats, verdict, args.dry_run, args.backfill_all, gemini_model, pattern_profile, pattern_notes, None
        )
        anomaly_lines = [note for s in pack_stats for note in s.anomaly_notes[:10]]
        if anomaly_lines:
            issue_body += "\n### Flagged Anomalies / Rejections\n" + "\n".join(f"- {a}" for a in anomaly_lines[:30])
        issue_url = open_github_report_issue(
            title=f"[AI Content Agent] Review required ({dt.datetime.now(dt.timezone.utc).strftime('%Y-%m-%d')})",
            body=issue_body,
        )

    summary_md = build_run_summary_markdown(
        pack_stats, verdict, args.dry_run, args.backfill_all, gemini_model, pattern_profile, pattern_notes, issue_url
    )
    print("\n" + summary_md)

    gh_summary = os.getenv("GITHUB_STEP_SUMMARY", "").strip()
    if gh_summary:
        with open(gh_summary, "a", encoding="utf-8") as f:
            f.write(summary_md)

    return 0


def parse_args(argv: list[str] | None = None) -> argparse.Namespace:
    parser = argparse.ArgumentParser(description="Disha autonomous AI Rajasthan GK Content Agent")
    parser.add_argument("--dry-run", action="store_true", help="Run without writing to Cloudflare or Supabase")
    parser.add_argument("--study-papers", dest="study_papers", action="store_true", default=True, help="Run Phase 1 last-6-months RPSC/RSSB paper discovery & pattern extraction")
    parser.add_argument("--no-study-papers", dest="study_papers", action="store_false", help="Skip Phase 1 and reuse existing agent/pattern_profile.json")
    parser.add_argument("--study-papers-only", action="store_true", help="Run ONLY Phase 1 to refresh agent/pattern_profile.json")
    parser.add_argument("--backfill-all", action="store_true", help="Run Phase 2 resumable full backfill across 100% of MCQs in selected/all packs")
    parser.add_argument("--backfill-batch-size", type=int, default=int(os.getenv("BACKFILL_BATCH_SIZE", "50")), help="Questions per Gemini batch in --backfill-all mode (50-100 recommended)")
    parser.add_argument("--max-batches-per-run", type=int, default=int(os.getenv("MAX_BATCHES_PER_RUN", "0")), help="Optional max Gemini batches per run (0 = unlimited; resumes via checkpoint)")
    parser.add_argument("--publish-partial", action="store_true", help="Allow publishing a partially backfilled pack when --max-batches-per-run stops mid-pack")
    parser.add_argument("--backfill-new-questions", type=int, default=0, help="Optional new questions per pack even during --backfill-all")
    parser.add_argument("--pattern-profile", default="", help="Custom path to pattern_profile.json")
    parser.add_argument("--checkpoint-file", default="", help="Custom path to backfill_checkpoint.json")
    parser.add_argument("--target-packs", default=os.getenv("TARGET_PACK_IDS", ""), help="Comma-separated pack IDs, 'all', or blank")
    parser.add_argument("--packs-per-run", type=int, default=int(os.getenv("PACKS_PER_RUN", "2")), help="Packs per weekly rotation run")
    parser.add_argument("--audit-batch-size", type=int, default=int(os.getenv("AUDIT_BATCH_SIZE", "20")), help="Questions to audit per pack in weekly mode")
    parser.add_argument("--new-questions-per-pack", type=int, default=int(os.getenv("NEW_QUESTIONS_PER_PACK", "5")), help="New MCQs per pack in weekly mode")
    parser.add_argument("--new-notes-per-pack", type=int, default=int(os.getenv("NEW_NOTES_PER_PACK", "1")), help="New Notes per pack in weekly mode")
    parser.add_argument("--new-flashcards-per-pack", type=int, default=int(os.getenv("NEW_FLASHCARDS_PER_PACK", "3")), help="New Flashcards per pack in weekly mode")
    parser.add_argument("--auto-publish", dest="auto_publish", action="store_true", default=None)
    parser.add_argument("--stage-only", dest="auto_publish", action="store_false")
    return parser.parse_args(argv)


if __name__ == "__main__":
    raise SystemExit(run_agent(parse_args()))
