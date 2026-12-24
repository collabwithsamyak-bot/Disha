#!/usr/bin/env python3
"""Unit tests for Disha's autonomous AI Rajasthan GK Content Agent."""

import gzip
import hashlib
import json
import sys
import tempfile
import unittest
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))

import ai_content_agent as agent


class TestAiContentAgent(unittest.TestCase):
    def test_valid_question_normalizes_and_sets_approved_and_hash(self) -> None:
        raw = {
            "id": "q-test-01",
            "examId": "rpsc-ras",
            "subjectId": "raj-history",
            "chapterId": "ch-mewar-marwar",
            "topic": "Mewar Dynasty",
            "stemEn": "Who built the Vijay Stambh at Chittorgarh?",
            "stemHi": "चित्तौड़गढ़ में विजय स्तंभ का निर्माण किसने करवाया?",
            "optionsEn": ["Maharana Pratap", "Maharana Kumbha", "Maharana Sanga", "Rao Jodha"],
            "optionsHi": ["महाराणा प्रताप", "महाराणा कुंभा", "महाराणा सांगा", "राव जोधा"],
            "correctIndex": 1,
            "explanationEn": "Maharana Kumbha built Vijay Stambh (1440-1448) after the Battle of Sarangpur.",
            "explanationHi": "महाराणा कुंभा ने सारंगपुर युद्ध की विजय के उपलक्ष्य में विजय स्तंभ बनवाया।",
            "difficulty": "easy",
            "approvalStatus": "DRAFT",  # must be forced to APPROVED after validation
        }
        q, err = agent.validate_and_normalize_question(
            raw,
            pack_id="raj-itihas-v1",
            fallback_exam_id="rpsc-ras",
            fallback_subject_id="raj-history",
            fallback_chapter_id="ch-mewar-marwar",
            fallback_topic="History",
        )
        self.assertIsNone(err)
        assert q is not None
        self.assertEqual(q["approvalStatus"], "APPROVED")
        self.assertEqual(q["difficulty"], "EASY")
        self.assertEqual(q["packId"], "raj-itihas-v1")
        self.assertEqual(
            q["contentHash"],
            hashlib.sha256("rpsc-ras|who built the vijay stambh at chittorgarh?".encode("utf-8")).hexdigest(),
        )

    def test_invalid_questions_are_rejected(self) -> None:
        base = {
            "id": "q-bad",
            "examId": "rpsc-ras",
            "subjectId": "polity",
            "chapterId": "ch-state-polity",
            "topic": "Governor",
            "stemEn": "Valid EN stem?",
            "stemHi": "सही हिंदी प्रश्न?",
            "optionsEn": ["A", "B", "C", "D"],
            "optionsHi": ["अ", "ब", "स", "द"],
            "correctIndex": 0,
            "explanationEn": "Valid explanation.",
            "explanationHi": "सही व्याख्या।",
            "difficulty": "MEDIUM",
        }

        # Out-of-range correctIndex
        bad_idx = {**base, "correctIndex": 4}
        q, err = agent.validate_and_normalize_question(bad_idx, "p1", "rpsc-ras", "polity", "ch-state-polity", "Polity")
        self.assertIsNone(q)
        self.assertIn("correctIndex", err or "")

        # Duplicate Hindi options
        dup_opts = {**base, "optionsHi": ["अ", "अ", "स", "द"]}
        q, err = agent.validate_and_normalize_question(dup_opts, "p1", "rpsc-ras", "polity", "ch-state-polity", "Polity")
        self.assertIsNone(q)
        self.assertIn("duplicate", err or "")

        # Invalid subjectId
        bad_subj = {**base, "subjectId": "nonexistent-subject"}
        q, err = agent.validate_and_normalize_question(bad_subj, "p1", "rpsc-ras", "polity", "ch-state-polity", "Polity")
        self.assertIsNone(q)
        self.assertIn("subjectId", err or "")

    def test_note_and_flashcard_validation(self) -> None:
        note, err = agent.validate_and_normalize_note(
            {
                "id": "note-ai-1",
                "examId": "rpsc-ras",
                "subjectId": "raj-geography",
                "chapterId": "ch-rivers-lakes",
                "topic": "Lakes",
                "titleEn": "Sambhar Lake",
                "titleHi": "सांभर झील",
                "contentEn": "Largest inland saltwater lake in India.",
                "contentHi": "भारत की सबसे बड़ी अंतर्देशीय खारे पानी की झील।",
                "keyHighlights": ["Ramsar site since 1990"],
            },
            "rpsc-ras",
            "raj-geography",
            "ch-rivers-lakes",
            "Lakes",
            now_ms=1766550000000,
        )
        self.assertIsNone(err)
        assert note is not None
        self.assertTrue(note["isOfflineAvailable"])
        self.assertFalse(note["isPersonalNote"])

        fc, err = agent.validate_and_normalize_flashcard(
            {
                "id": "fc-ai-1",
                "examId": "rpsc-ras",
                "subjectId": "polity",
                "chapterId": "ch-panchayati-raj",
                "frontEn": "First Panchayati Raj village in India?",
                "frontHi": "भारत में पंचायती राज का प्रथम गाँव?",
                "backEn": "Bagdari, Nagaur (2 Oct 1959)",
                "backHi": "बगदरी, नागौर (2 अक्टूबर 1959)",
            },
            "rpsc-ras",
            "polity",
            "ch-panchayati-raj",
        )
        self.assertIsNone(err)
        assert fc is not None
        self.assertEqual(fc["easeFactor"], 2.5)

    def test_safety_gate_rules(self) -> None:
        healthy = agent.PackRunStats(
            pack_id="raj-bhugol-v1",
            old_version=1,
            new_version=2,
            questions_before=100,
            questions_after=105,
            notes_before=10,
            notes_after=11,
            flashcards_before=20,
            flashcards_after=23,
            audited=20,
            fixed=3,
            upgraded_pattern=2,
            flagged_anomalies=1,
            new_questions_added=5,
            new_notes_added=1,
            new_flashcards_added=3,
            rejected_invalid=0,
            changed=True,
        )
        v_ok = agent.evaluate_safety_gate([healthy], auto_publish=True, max_anomaly_rate=0.25)
        self.assertTrue(v_ok.allow_auto_publish)
        self.assertTrue(v_ok.approved_flag)

        # AUTO_PUBLISH=false stages for review
        v_stage = agent.evaluate_safety_gate([healthy], auto_publish=False, max_anomaly_rate=0.25)
        self.assertFalse(v_stage.allow_auto_publish)
        self.assertFalse(v_stage.approved_flag)

        # High anomaly rate blocks auto-publish
        anomalous = agent.PackRunStats(
            pack_id="raj-itihas-v1",
            old_version=1,
            new_version=2,
            questions_before=100,
            questions_after=101,
            notes_before=10,
            notes_after=10,
            flashcards_before=20,
            flashcards_after=20,
            audited=10,
            flagged_anomalies=4,
            rejected_invalid=2,
            new_questions_added=1,
            changed=True,
        )
        v_blocked = agent.evaluate_safety_gate([anomalous], auto_publish=True, max_anomaly_rate=0.25)
        self.assertFalse(v_blocked.allow_auto_publish)
        self.assertTrue(any("Anomaly rate" in r for r in v_blocked.reasons))

        # Regression in question count blocks auto-publish
        regressed = agent.PackRunStats(
            pack_id="raj-polity-v1",
            old_version=1,
            new_version=2,
            questions_before=100,
            questions_after=95,
            notes_before=10,
            notes_after=10,
            flashcards_before=20,
            flashcards_after=20,
            audited=5,
            changed=True,
        )
        v_reg = agent.evaluate_safety_gate([regressed], auto_publish=True, max_anomaly_rate=0.25)
        self.assertFalse(v_reg.allow_auto_publish)
        self.assertTrue(any("regressed" in r for r in v_reg.reasons))

    def test_deterministic_gzip_and_worker_js_headers(self) -> None:
        payload = {"packId": "test-v1", "version": 2, "questions": [], "notes": [], "flashcards": []}
        gz1, sha1, kb1 = agent.compress_pack_payload(payload)
        gz2, sha2, kb2 = agent.compress_pack_payload(payload)
        self.assertEqual(gz1, gz2)
        self.assertEqual(sha1, sha2)
        self.assertEqual(kb1, kb2)
        self.assertEqual(json.loads(gzip.decompress(gz1).decode("utf-8")), payload)

        worker_js = agent.build_worker_js(
            [
                {
                    "pack_id": "test-v1",
                    "question_count": 0,
                    "note_count": 0,
                    "flashcard_count": 0,
                    "sha256_checksum": sha1,
                }
            ]
        )
        self.assertIn("application/octet-stream", worker_js)
        self.assertIn("no-transform", worker_js)
        self.assertNotIn("Content-Encoding", worker_js)
        self.assertIn("/manifest.json", worker_js)

    def test_inbox_signal_reading(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            sources = root / "sources.json"
            sources.write_text(
                json.dumps({"baseline_2026_signals": ["41 districts & 7 divisions"], "exam_boards": []}),
                encoding="utf-8",
            )
            inbox = root / "inbox"
            inbox.mkdir()
            (inbox / "rpsc_2026_note.md").write_text("RAS Prelims 2026 statement focus", encoding="utf-8")
            signals = agent.fetch_exam_signals(sources, inbox)
            self.assertIn("41 districts", signals)
            self.assertIn("RAS Prelims 2026 statement focus", signals)


if __name__ == "__main__":
    unittest.main()
