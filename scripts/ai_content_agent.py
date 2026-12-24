#!/usr/bin/env python3
"""
Disha Autonomous AI Rajasthan GK Content Agent.

Runs on a weekly GitHub Actions schedule (or manually via workflow_dispatch):
  1. Gathers official RPSC/RSSB exam signals from agent/sources.json and agent/inbox/.
  2. Downloads live content packs from Cloudflare Edge (disha-content-packs) and verifies SHA-256.
  3. Uses the Gemini Interactions API (google-genai >= 3.8.0, default model: gemini-helium) to:
     - Audit existing questions (fact-check against latest Rajasthan GK/districts/budget,
       improve bilingual Hindi/English explanations, and upgrade one-liners to modern
       RPSC/RSSB statement-based / matching / assertion-reason formats).
     - Generate new bilingual (Hindi + English) MCQs, Study Notes, and SM-2 Flashcards.
  4. Strictly validates every item against Disha's DecodedContentPackPayload schema and
     deduplicates globally by normalized stem + SHA-256 contentHash.
  5. Evaluates the Safety Gate (AUTO_PUBLISH + anomaly rate threshold + non-regression check).
  6. GZIP-compresses updated packs, uploads to Cloudflare Workers Static Assets
     (no-transform, no Content-Encoding: gzip), updates /manifest.json, and upserts rows
     into Supabase public.content_pack_manifests.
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
    "rssb-cet",
    "raj-patwar",
    "reet",
    "raj-3rd-grade",
    "raj-police",
    "rpsc-lecturer",
}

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
}

DEFAULT_WORKER_BASE_URL = "https://disha-content-packs.disha-exam.workers.dev"
DEFAULT_WORKER_SCRIPT_NAME = "disha-content-packs"
DEFAULT_GEMINI_MODEL = "gemini-helium"
USER_AGENT = "Disha-AI-Content-Agent/1.0"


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
) -> tuple[dict[str, Any] | None, str | None]:
    """Strictly validate a question against Disha's QuestionModel schema."""
    if not isinstance(raw, dict):
        return None, "question is not a JSON object"

    qid = str(raw.get("id") or "").strip()
    if not qid:
        return None, "missing question id"

    exam_id = str(raw.get("examId") or fallback_exam_id).strip()
    if exam_id not in VALID_EXAM_IDS:
        exam_id = fallback_exam_id if fallback_exam_id in VALID_EXAM_IDS else "rpsc-ras"

    subject_id = str(raw.get("subjectId") or fallback_subject_id).strip()
    if subject_id not in SUBJECT_CHAPTERS:
        return None, f"invalid subjectId '{subject_id}'"

    valid_chapters = SUBJECT_CHAPTERS[subject_id]
    chapter_id = str(raw.get("chapterId") or fallback_chapter_id).strip()
    if chapter_id not in valid_chapters:
        chapter_id = fallback_chapter_id if fallback_chapter_id in valid_chapters else valid_chapters[0]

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

    correct_index = raw.get("correctIndex")
    if isinstance(correct_index, bool) or not isinstance(correct_index, int) or not (0 <= correct_index <= 3):
        return None, f"invalid correctIndex '{correct_index}'"

    exp_en = str(raw.get("explanationEn") or "").strip()
    exp_hi = str(raw.get("explanationHi") or "").strip()
    if not exp_en or not exp_hi:
        return None, "empty explanationEn or explanationHi"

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
        "packId": pack_id,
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
    fixed: int = 0
    upgraded_pattern: int = 0
    flagged_anomalies: int = 0
    new_questions_added: int = 0
    new_notes_added: int = 0
    new_flashcards_added: int = 0
    rejected_invalid: int = 0
    deduped_skipped: int = 0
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
# Exam Signal Ingestion (RPSC/RSSB URLs + agent/inbox/ PDFs/TXT/MD/JSON)
# ---------------------------------------------------------------------------


def _strip_html(raw_html: str) -> str:
    no_script = re.sub(r"(?is)<(script|style|noscript).*?>.*?</\1>", " ", raw_html)
    text = re.sub(r"(?s)<[^>]+>", " ", no_script)
    text = html.unescape(text)
    return re.sub(r"\s+", " ", text).strip()


def fetch_exam_signals(sources_path: Path, inbox_dir: Path, max_chars_per_source: int = 2500) -> str:
    """Gather baseline signals, live RPSC/RSSB portal excerpts, and any inbox files."""
    chunks: list[str] = []

    if sources_path.exists():
        cfg = json.loads(sources_path.read_text(encoding="utf-8"))
        for note in cfg.get("baseline_2026_signals", []):
            chunks.append(f"[Baseline Signal] {note}")

        for board in cfg.get("exam_boards", []):
            url = board.get("url", "").strip()
            name = board.get("name", url)
            focus = board.get("focus", "")
            if not url:
                continue
            try:
                req = urllib.request.Request(url, headers={"User-Agent": USER_AGENT})
                with urllib.request.urlopen(req, timeout=12) as resp:
                    body = resp.read(200_000).decode("utf-8", errors="ignore")
                excerpt = _strip_html(body)[:max_chars_per_source]
                if excerpt:
                    chunks.append(f"[Portal: {name} ({focus})]\n{excerpt}")
            except Exception as exc:
                chunks.append(f"[Portal Unavailable: {name}] {type(exc).__name__}: {exc}")

    if inbox_dir.exists():
        for entry in sorted(inbox_dir.iterdir()):
            if not entry.is_file() or entry.name.lower() == "readme.md":
                continue
            suffix = entry.suffix.lower()
            try:
                if suffix in {".txt", ".md", ".json"}:
                    text = entry.read_text(encoding="utf-8", errors="ignore")[:max_chars_per_source]
                    chunks.append(f"[Inbox File: {entry.name}]\n{text}")
                elif suffix == ".pdf":
                    try:
                        from pypdf import PdfReader  # type: ignore

                        reader = PdfReader(str(entry))
                        pdf_text = "\n".join((p.extract_text() or "") for p in reader.pages[:8])
                        chunks.append(f"[Inbox PDF: {entry.name}]\n{pdf_text[:max_chars_per_source]}")
                    except ImportError:
                        chunks.append(f"[Inbox PDF Skipped: {entry.name}] pypdf not installed")
            except Exception as exc:
                chunks.append(f"[Inbox Read Error: {entry.name}] {exc}")

    return "\n\n".join(chunks)[:18_000]


# ---------------------------------------------------------------------------
# Gemini Interactions API Client (google-genai >= 3.8.0)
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


class GeminiContentEngine:
    """Thin wrapper over the current google-genai Interactions API with structured JSON output."""

    def __init__(self, api_key: str, model: str = DEFAULT_GEMINI_MODEL) -> None:
        from google import genai  # type: ignore

        self.client = genai.Client(api_key=api_key)
        self.model = model

    def _call_structured_json(
        self,
        system_instruction: str,
        prompt: str,
        json_schema: dict[str, Any],
        max_retries: int = 3,
    ) -> dict[str, Any]:
        last_err: Exception | None = None
        for attempt in range(1, max_retries + 1):
            try:
                interaction = self.client.interactions.create(
                    model=self.model,
                    system_instruction=system_instruction,
                    input=prompt,
                    response_format={
                        "type": "text",
                        "mime_type": "application/json",
                        "schema": json_schema,
                    },
                    store=False,
                )
                raw_text = (interaction.output_text or "").strip()
                if not raw_text:
                    raise ValueError("Empty output_text from Gemini Interactions API")
                return json.loads(raw_text)
            except Exception as exc:
                last_err = exc
                if attempt < max_retries:
                    time.sleep(2.5 * attempt)
        raise RuntimeError(f"Gemini structured call failed after {max_retries} attempts: {last_err}")

    def audit_question_batch(
        self,
        pack_id: str,
        questions: list[dict[str, Any]],
        exam_signals: str,
        upgrade_quota: int = 3,
    ) -> dict[str, Any]:
        system_instruction = (
            "You are the Chief Rajasthan Competitive Exam Academic Editor for Disha (RPSC RAS, RSSB CET, "
            "Patwar, REET, 3rd Grade Teacher, Rajasthan Police). Audit Rajasthan GK MCQs with strict factual "
            "accuracy based on latest official Rajasthan notifications (7 divisions, 41 districts as of Dec 2024; "
            "Economic Review 2025-26; Budget 2026-27; RPSC/RSSB official keys). Return ONLY valid JSON matching the schema."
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
                "explanationHi": q["explanationHi"][:500],
                "explanationEn": q["explanationEn"][:500],
                "difficulty": q["difficulty"],
            }
            for q in questions
        ]
        prompt = (
            f"Target pack: {pack_id}\n\n"
            f"Latest Rajasthan Exam Signals:\n{exam_signals[:6000]}\n\n"
            f"Instructions:\n"
            f"1. Review EVERY question in the batch below ({len(compact_qs)} questions).\n"
            f"2. Use action='keep' when the question, answer, and bilingual Hindi+English text are already accurate and strong.\n"
            f"3. Use action='fix' if there is a factual error, outdated district/division reference, typo, weak explanation (व्याख्या), "
            f"or if stemEn/optionsEn/explanationEn are still in Hindi and should be translated into clean natural English while preserving Hindi Devanagari.\n"
            f"4. Upgrade up to {upgrade_quota} simple one-liner questions using action='upgrade_pattern' into modern RPSC/RSSB "
            f"multi-statement ('निम्नलिखित कथनों पर विचार कीजिए') or match-the-following ('सुमेलित कीजिए') MCQs while preserving exact factual accuracy.\n"
            f"5. Use action='flag_anomaly' ONLY if the question is fundamentally contradictory, unverifiable, or corrupted.\n"
            f"6. For any 'fix' or 'upgrade_pattern', you MUST return complete 4-item optionsEn & optionsHi, valid correctIndex (0-3), "
            f"and clear bilingual stemEn/stemHi + explanationEn/explanationHi.\n\n"
            f"Questions JSON:\n{json.dumps(compact_qs, ensure_ascii=False)}"
        )
        return self._call_structured_json(system_instruction, prompt, AUDIT_RESPONSE_SCHEMA)

    def generate_new_pack_items(
        self,
        pack_id: str,
        meta: dict[str, str],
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
            "(Hindi Devanagari + English) Rajasthan GK study material for Disha. Never fabricate dates, "
            "articles, or statistics. Follow modern RPSC/RSSB statement-based, match-the-following, and "
            "conceptual framing. Return ONLY valid JSON matching the schema."
        )
        prompt = (
            f"Create new high-yield content for pack '{pack_id}' ({meta['topic']}).\n"
            f"- examId MUST be: {meta['exam_id']}\n"
            f"- subjectId MUST be: {subject_id}\n"
            f"- chapterId MUST be one of: {', '.join(valid_chapters)}\n"
            f"- Generate EXACTLY {num_questions} new bilingual MCQs (mix of multi-statement, match-the-following, and conceptual PYQ-style questions; 4 distinct options in both Hindi and English; detailed व्याख्या in Hindi + English).\n"
            f"- Generate EXACTLY {num_notes} concise high-yield bilingual Study Note(s) with 3 crisp keyHighlights.\n"
            f"- Generate EXACTLY {num_flashcards} high-recall bilingual SM-2 Flashcards.\n"
            f"- Do NOT repeat any of these existing topics/stems:\n"
            f"{json.dumps(existing_sample_stems[:25], ensure_ascii=False)}\n\n"
            f"Exam Pattern & Current 2026 Signals:\n{exam_signals[:6000]}"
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

    # 1. Start assets upload session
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

    # 2. Upload only missing/changed asset buckets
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

    # 3. Deploy updated Worker with ASSETS binding + observability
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
) -> list[str]:
    available = [c["pack_id"] for c in catalog]
    arg = target_packs_arg.strip()
    if arg.lower() == "all":
        return [pid for pid in available if pid in DEFAULT_PACK_SUBJECT_META]
    if arg:
        requested = [p.strip() for p in arg.split(",") if p.strip()]
        return [p for p in requested if p in available]

    rotation = list(DEFAULT_PACK_SUBJECT_META.keys())
    if sources_path.exists():
        cfg = json.loads(sources_path.read_text(encoding="utf-8"))
        if cfg.get("pack_rotation_order"):
            rotation = [p for p in cfg["pack_rotation_order"] if p in available]

    # Deterministic weekly rotation so every subject pack is audited & enriched regularly
    iso_week = dt.datetime.now(dt.timezone.utc).isocalendar().week
    start = (iso_week * packs_per_run) % len(rotation)
    return [rotation[(start + i) % len(rotation)] for i in range(min(packs_per_run, len(rotation)))]


def pick_audit_batch(questions: list[dict[str, Any]], batch_size: int) -> list[dict[str, Any]]:
    """Prioritize questions needing bilingual enrichment or shorter one-liners for upgrade."""
    if batch_size <= 0 or not questions:
        return []
    iso_week = dt.datetime.now(dt.timezone.utc).isocalendar().week

    def priority_key(idx_q: tuple[int, dict[str, Any]]) -> tuple[int, int, int]:
        idx, q = idx_q
        needs_en = 0 if q.get("stemEn") == q.get("stemHi") else 1
        short_exp = 0 if len(q.get("explanationHi", "")) < 180 else 1
        rotated_pos = (idx + iso_week * 37) % len(questions)
        return (needs_en, short_exp, rotated_pos)

    ranked = sorted(enumerate(questions), key=priority_key)
    return [q for _, q in ranked[:batch_size]]


# ---------------------------------------------------------------------------
# Main Autonomous Pipeline
# ---------------------------------------------------------------------------


def build_run_summary_markdown(
    pack_stats: list[PackRunStats],
    verdict: SafetyGateVerdict,
    dry_run: bool,
    model_name: str,
    pattern_notes: list[str],
    issue_url: str | None,
) -> str:
    mode = "DRY RUN (no remote writes)" if dry_run else (
        "AUTO-PUBLISHED LIVE" if verdict.allow_auto_publish else "STAGED FOR REVIEW (approved=false)"
    )
    lines = [
        f"## Disha AI Rajasthan GK Content Agent Summary",
        f"- **Run UTC:** `{dt.datetime.now(dt.timezone.utc).strftime('%Y-%m-%d %H:%M UTC')}`",
        f"- **Gemini Model:** `{model_name}`",
        f"- **Outcome:** **{mode}**",
        f"- **Anomaly Rate:** `{verdict.anomaly_rate:.1%}`",
    ]
    if verdict.reasons:
        lines.append("- **Safety Gate Notes:** " + " | ".join(verdict.reasons))
    if issue_url:
        lines.append(f"- **Review Issue Opened:** {issue_url}")

    if pattern_notes:
        lines.append("\n### Detected Exam Pattern Signals")
        for pn in pattern_notes[:4]:
            lines.append(f"- {pn}")

    lines.append("\n### Pack Updates")
    lines.append("| Pack ID | Version | Audited | Fixed / Upgraded | New Qs | New Notes | New FCs | Rejected | Totals (Q / N / FC) | SHA-256 |")
    lines.append("| :--- | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :--- |")
    for s in pack_stats:
        ver_str = f"v{s.old_version}→v{s.new_version}" if s.changed else f"v{s.old_version}"
        lines.append(
            f"| `{s.pack_id}` | {ver_str} | {s.audited} | {s.fixed} / {s.upgraded_pattern} | "
            f"+{s.new_questions_added} | +{s.new_notes_added} | +{s.new_flashcards_added} | "
            f"{s.rejected_invalid} | {s.questions_after} / {s.notes_after} / {s.flashcards_after} | "
            f"`{s.sha256_checksum[:14]}…` |"
        )
    return "\n".join(lines) + "\n"


def run_agent(args: argparse.Namespace) -> int:
    repo_root = Path(__file__).resolve().parent.parent
    sources_path = repo_root / "agent" / "sources.json"
    inbox_dir = repo_root / "agent" / "inbox"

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

    print("[1/6] Fetching RPSC/RSSB exam signals & inbox documents...")
    exam_signals = fetch_exam_signals(sources_path, inbox_dir)

    print(f"[2/6] Pulling live manifest & packs from {worker_base_url}...")
    catalog, gz_by_id, decoded_by_id = fetch_live_catalog_and_packs(worker_base_url)

    # Build global dedup indexes across ALL packs so new/upgraded questions never duplicate any pack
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

    target_ids = select_target_pack_ids(catalog, sources_path, args.target_packs, args.packs_per_run)
    print(f"[3/6] Selected target packs for this run: {target_ids}")

    engine = GeminiContentEngine(api_key=gemini_key, model=gemini_model)
    catalog_by_id = {c["pack_id"]: c for c in catalog}
    pack_stats: list[PackRunStats] = []
    pattern_notes: list[str] = []
    now_ms = int(time.time() * 1000)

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

        # ---- Audit & upgrade existing batch ----
        batch = pick_audit_batch(questions, args.audit_batch_size)
        if batch:
            print(f"  -> Auditing {len(batch)} questions in {pid} via {gemini_model}...")
            audit_res = engine.audit_question_batch(
                pack_id=pid,
                questions=batch,
                exam_signals=exam_signals,
                upgrade_quota=max(1, min(4, len(batch) // 5)),
            )
            if audit_res.get("pattern_summary"):
                pattern_notes.append(f"`{pid}`: {audit_res['pattern_summary']}")

            q_idx_by_id = {q["id"]: i for i, q in enumerate(questions)}
            for rev in audit_res.get("reviews", []):
                qid = rev.get("id")
                action = rev.get("action", "keep")
                if qid not in q_idx_by_id:
                    continue
                st.audited += 1
                if action == "keep":
                    continue
                if action == "flag_anomaly":
                    st.flagged_anomalies += 1
                    st.anomaly_notes.append(f"[{pid}/{qid}] {rev.get('reason', 'flagged')}")
                    continue
                if action in {"fix", "upgrade_pattern"}:
                    orig = questions[q_idx_by_id[qid]]
                    merged = {**orig, **{k: v for k, v in rev.items() if k in orig and v is not None}}
                    valid_q, err = validate_and_normalize_question(
                        merged,
                        pack_id=pid,
                        fallback_exam_id=orig["examId"],
                        fallback_subject_id=orig["subjectId"],
                        fallback_chapter_id=orig["chapterId"],
                        fallback_topic=orig["topic"],
                    )
                    if valid_q is None:
                        st.rejected_invalid += 1
                        st.anomaly_notes.append(f"[{pid}/{qid}] rejected {action}: {err}")
                        continue
                    # Ensure updated contentHash doesn't collide with a DIFFERENT question
                    if valid_q["contentHash"] != orig.get("contentHash") and valid_q["contentHash"] in global_q_hashes:
                        st.deduped_skipped += 1
                        continue
                    global_q_hashes.add(valid_q["contentHash"])
                    questions[q_idx_by_id[qid]] = valid_q
                    if action == "fix":
                        st.fixed += 1
                    else:
                        st.upgraded_pattern += 1

        # ---- Generate new bilingual MCQs, Notes & Flashcards ----
        if args.new_questions_per_pack > 0 or args.new_notes_per_pack > 0 or args.new_flashcards_per_pack > 0:
            print(
                f"  -> Generating +{args.new_questions_per_pack} Qs, +{args.new_notes_per_pack} notes, "
                f"+{args.new_flashcards_per_pack} flashcards for {pid}..."
            )
            sample_stems = [q.get("stemHi", "")[:120] for q in questions[-25:]]
            gen_res = engine.generate_new_pack_items(
                pack_id=pid,
                meta=meta,
                exam_signals=exam_signals,
                existing_sample_stems=sample_stems,
                num_questions=args.new_questions_per_pack,
                num_notes=args.new_notes_per_pack,
                num_flashcards=args.new_flashcards_per_pack,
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
        if mutated:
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

    print("[4/6] Evaluating Safety Gate...")
    verdict = evaluate_safety_gate(pack_stats, auto_publish=auto_publish, max_anomaly_rate=max_anomaly_rate)
    changed_entries = [catalog_by_id[s.pack_id] for s in pack_stats if s.changed]
    issue_url: str | None = None

    if args.dry_run:
        print("[5/6] --dry-run active: skipping Cloudflare Worker deployment and Supabase upserts.")
    elif not changed_entries:
        print("[5/6] No packs changed; nothing to deploy.")
    elif verdict.allow_auto_publish:
        if not cf_account_id or not cf_api_token:
            print("ERROR: CLOUDFLARE_ACCOUNT_ID and CLOUDFLARE_API_TOKEN are required to publish.", file=sys.stderr)
            return 1
        if not supabase_url or not supabase_service_key:
            print("ERROR: SUPABASE_URL and SUPABASE_SERVICE_ROLE_KEY are required to publish.", file=sys.stderr)
            return 1
        print(f"[5/6] Deploying {len(changed_entries)} updated pack(s) to Cloudflare Worker '{worker_script_name}'...")
        deploy_to_cloudflare_worker(cf_account_id, cf_api_token, worker_script_name, catalog, gz_by_id)
        print("[6/6] Upserting approved=true manifests in Supabase...")
        upsert_supabase_manifests(supabase_url, supabase_service_key, changed_entries, approved=True)
    else:
        print("[5/6] Safety Gate blocked auto-publish. Staging in Supabase with approved=false...")
        if supabase_url and supabase_service_key:
            upsert_supabase_manifests(supabase_url, supabase_service_key, changed_entries, approved=False)
        issue_body = build_run_summary_markdown(pack_stats, verdict, args.dry_run, gemini_model, pattern_notes, None)
        anomaly_lines = [note for s in pack_stats for note in s.anomaly_notes[:10]]
        if anomaly_lines:
            issue_body += "\n### Flagged Anomalies / Rejections\n" + "\n".join(f"- {a}" for a in anomaly_lines[:30])
        issue_url = open_github_report_issue(
            title=f"[AI Content Agent] Review required ({dt.datetime.now(dt.timezone.utc).strftime('%Y-%m-%d')})",
            body=issue_body,
        )

    summary_md = build_run_summary_markdown(pack_stats, verdict, args.dry_run, gemini_model, pattern_notes, issue_url)
    print("\n" + summary_md)

    gh_summary = os.getenv("GITHUB_STEP_SUMMARY", "").strip()
    if gh_summary:
        with open(gh_summary, "a", encoding="utf-8") as f:
            f.write(summary_md)

    return 0


def parse_args(argv: list[str] | None = None) -> argparse.Namespace:
    parser = argparse.ArgumentParser(description="Disha autonomous AI Rajasthan GK Content Agent")
    parser.add_argument("--dry-run", action="store_true", help="Run audit & generation without writing to Cloudflare or Supabase")
    parser.add_argument("--target-packs", default=os.getenv("TARGET_PACK_IDS", ""), help="Comma-separated pack IDs, 'all', or empty for weekly rotation")
    parser.add_argument("--packs-per-run", type=int, default=int(os.getenv("PACKS_PER_RUN", "2")), help="Packs to process per weekly rotation run")
    parser.add_argument("--audit-batch-size", type=int, default=int(os.getenv("AUDIT_BATCH_SIZE", "20")), help="Questions to audit per target pack")
    parser.add_argument("--new-questions-per-pack", type=int, default=int(os.getenv("NEW_QUESTIONS_PER_PACK", "5")), help="New bilingual MCQs to generate per pack")
    parser.add_argument("--new-notes-per-pack", type=int, default=int(os.getenv("NEW_NOTES_PER_PACK", "1")), help="New bilingual Study Notes to generate per pack")
    parser.add_argument("--new-flashcards-per-pack", type=int, default=int(os.getenv("NEW_FLASHCARDS_PER_PACK", "3")), help="New bilingual SM-2 Flashcards to generate per pack")
    parser.add_argument("--auto-publish", dest="auto_publish", action="store_true", default=None)
    parser.add_argument("--stage-only", dest="auto_publish", action="store_false")
    return parser.parse_args(argv)


if __name__ == "__main__":
    raise SystemExit(run_agent(parse_args()))
