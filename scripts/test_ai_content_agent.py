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
            signals, discovered = agent.fetch_exam_signals(sources, inbox)
            self.assertIn("41 districts", signals)
            self.assertIn("RAS Prelims 2026 statement focus", signals)
            self.assertIn("inbox:rpsc_2026_note.md", discovered)

    def test_discover_recent_pdf_links_filters_2026_papers(self) -> None:
        sample_html = """
        <html><body>
          <a href="/Content/QuestionPaper/RAS_Pre_06_Dec_2026.pdf">RAS Prelims Exam 2026 Paper</a>
          <a href="https://rssb.rajasthan.gov.in/storage/CET_2026_Shift1.pdf">RSSB CET 2026 Question Paper</a>
          <a href="/old/archive_2014_notice.pdf">General Office Circular 2014</a>
          <a href="/Content/QuestionPaper/RAS_Pre_06_Dec_2026.pdf">Duplicate Link</a>
        </body></html>
        """
        links = agent.discover_recent_pdf_links(
            "https://rpsc.rajasthan.gov.in/questionpapers",
            sample_html,
            lookback_months=6,
        )
        urls = [u for u, _ in links]
        self.assertEqual(len(urls), 2)
        self.assertIn("https://rpsc.rajasthan.gov.in/Content/QuestionPaper/RAS_Pre_06_Dec_2026.pdf", urls)
        self.assertIn("https://rssb.rajasthan.gov.in/storage/CET_2026_Shift1.pdf", urls)

    def test_backfill_checkpoint_store_atomic_resume_and_invalidation(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            cp_path = Path(tmp) / "work" / "backfill_checkpoint.json"
            store = agent.BackfillCheckpointStore(cp_path)
            st = store.get_pack_state("raj-bhugol-v1", "sha-v1")
            st["audited_ids"] = ["q-1", "q-2"]
            st["fixed_count"] = 1
            store.save()
            self.assertTrue(cp_path.exists())

            # Reload from disk and resume cleanly
            reloaded = agent.BackfillCheckpointStore(cp_path)
            st2 = reloaded.get_pack_state("raj-bhugol-v1", "sha-v1")
            self.assertEqual(st2["audited_ids"], ["q-1", "q-2"])
            self.assertEqual(st2["fixed_count"], 1)

            # New pack SHA-256 invalidates stale checkpoint state
            st_reset = reloaded.get_pack_state("raj-bhugol-v1", "sha-v2")
            self.assertEqual(st_reset["audited_ids"], [])
            self.assertEqual(st_reset["fixed_count"], 0)

            # Clearing pack removes it from persisted store
            reloaded.save()
            reloaded.clear_pack("raj-bhugol-v1")
            reloaded2 = agent.BackfillCheckpointStore(cp_path)
            self.assertNotIn("raj-bhugol-v1", reloaded2.data["packs"])

    def test_apply_audit_reviews_strictly_preserves_room_identity(self) -> None:
        orig_q = {
            "id": "q-raj-orig-42",
            "examId": "rpsc-ras",
            "subjectId": "raj-geography",
            "chapterId": "ch-rivers-lakes",
            "topic": "Lakes of Rajasthan",
            "stemEn": "Which is the largest saline lake in Rajasthan?",
            "stemHi": "राजस्थान की सबसे बड़ी खारे पानी की झील कौनसी है?",
            "optionsEn": ["Pichola", "Sambhar", "Nakki", "Pushkar"],
            "optionsHi": ["पिछोला", "सांभर", "नक्की", "पुष्कर"],
            "correctIndex": 1,
            "explanationEn": "Sambhar Lake.",
            "explanationHi": "सांभर झील।",
            "difficulty": "EASY",
            "isPyq": True,
            "pyqLabel": "RAS 2021",
            "approvalStatus": "APPROVED",
            "packId": "raj-bhugol-v1",
            "contentHash": agent.compute_content_hash("rpsc-ras", "Which is the largest saline lake in Rajasthan?"),
        }
        questions = [dict(orig_q)]
        global_hashes = {orig_q["contentHash"]}
        stats = agent.PackRunStats(
            pack_id="raj-bhugol-v1",
            old_version=1,
            new_version=1,
            questions_before=1,
            questions_after=1,
            notes_before=0,
            notes_after=0,
            flashcards_before=0,
            flashcards_after=0,
        )
        # Mock Gemini trying to alter id/subjectId/chapterId/examId while upgrading pattern
        reviews = [
            {
                "id": "q-raj-orig-42",
                "action": "upgrade_pattern",
                "reason": "Upgraded to RPSC multi-statement format with rich bilingual व्याख्या",
                "examId": "rssb-cet",
                "subjectId": "polity",
                "chapterId": "ch-state-polity",
                "stemEn": "Consider the following statements regarding Sambhar Lake:\n1. It is India's largest inland saltwater lake.\n2. It was designated a Ramsar site in 1990.\nWhich of the above statements is/are correct?",
                "stemHi": "सांभर झील के संबंध में निम्नलिखित कथनों पर विचार कीजिए:\n1. यह भारत की सबसे बड़ी अंतर्देशीय खारे पानी की झील है।\n2. इसे 1990 में रामसर स्थल घोषित किया गया था।\nउपर्युक्त में से कौनसा/से कथन सही है/हैं?",
                "optionsEn": ["Only 1", "Only 2", "Both 1 and 2", "Neither 1 nor 2"],
                "optionsHi": ["केवल 1", "केवल 2", "1 और 2 दोनों", "न तो 1 और न ही 2"],
                "correctIndex": 2,
                "explanationEn": "Sambhar Lake is India's largest inland saline wetland and has been a Ramsar site since March 1990.",
                "explanationHi": "सांभर झील भारत की सबसे बड़ी अंतर्देशीय खारे पानी की झील है तथा इसे मार्च 1990 में रामसर आर्द्रभूमि घोषित किया गया था।",
                "difficulty": "MEDIUM",
            }
        ]
        updated = agent.apply_audit_reviews("raj-bhugol-v1", questions, reviews, global_hashes, stats)
        self.assertIn("q-raj-orig-42", updated)
        q_after = questions[0]
        # Identity fields strictly preserved for Room DB bookmarks & attempts
        self.assertEqual(q_after["id"], "q-raj-orig-42")
        self.assertEqual(q_after["examId"], "rpsc-ras")
        self.assertEqual(q_after["subjectId"], "raj-geography")
        self.assertEqual(q_after["chapterId"], "ch-rivers-lakes")
        self.assertEqual(q_after["packId"], "raj-bhugol-v1")
        # Content upgraded and re-hashed cleanly
        self.assertEqual(q_after["correctIndex"], 2)
        self.assertEqual(q_after["difficulty"], "MEDIUM")
        self.assertNotEqual(q_after["contentHash"], orig_q["contentHash"])
        self.assertEqual(stats.upgraded_pattern, 1)
        self.assertEqual(stats.audited, 1)

    def test_select_target_pack_ids_backfill_all_orders_all_9_packs(self) -> None:
        all_packs = [
            {"pack_id": "rssb-cet-patwar-pack-v1"},
            {"pack_id": "raj-samanya-gyan-v1"},
            {"pack_id": "raj-bhugol-v1"},
            {"pack_id": "core-rajasthan-v1"},
            {"pack_id": "raj-itihas-v1"},
            {"pack_id": "raj-kala-sanskriti-v1"},
            {"pack_id": "raj-rajvyavastha-v1"},
            {"pack_id": "raj-arthvyavastha-v1"},
            {"pack_id": "rpsc-ras-history-pack-v1"},
        ]
        selected = agent.select_target_pack_ids(
            all_packs,
            sources_path=Path("/nonexistent/sources.json"),
            target_packs_arg="",
            packs_per_run=2,
            backfill_all=True,
        )
        self.assertEqual(len(selected), 9)
        self.assertEqual(
            selected[:6],
            [
                "raj-bhugol-v1",
                "raj-arthvyavastha-v1",
                "raj-rajvyavastha-v1",
                "raj-itihas-v1",
                "raj-kala-sanskriti-v1",
                "raj-samanya-gyan-v1",
            ],
        )
        self.assertEqual(
            selected[6:],
            ["core-rajasthan-v1", "rpsc-ras-history-pack-v1", "rssb-cet-patwar-pack-v1"],
        )

    def test_audit_question_batch_bisects_on_large_batch_error(self) -> None:
        engine = agent.GeminiContentEngine(api_key="dummy-key", model="gemini-helium")
        call_sizes: list[int] = []

        def fake_once(pack_id, questions, pattern_profile, exam_signals, upgrade_quota, is_backfill):
            call_sizes.append(len(questions))
            if len(questions) > 15:
                raise RuntimeError("Simulated JSON output truncation on large batch")
            return {
                "pattern_summary": "Bisected cleanly",
                "reviews": [{"id": q["id"], "action": "keep", "reason": "ok"} for q in questions],
            }

        engine._audit_question_batch_once = fake_once  # type: ignore[method-assign]
        qs = [{"id": f"q-{i}"} for i in range(30)]
        res = engine.audit_question_batch("raj-bhugol-v1", qs, {}, "signals", upgrade_quota=10, is_backfill=True)
        self.assertEqual(call_sizes, [30, 15, 15])
        self.assertEqual(len(res["reviews"]), 30)

    def test_extract_interaction_text_supports_outputs_and_steps(self) -> None:
        outputs_resp = {
            "status": "completed",
            "outputs": [
                {"type": "thought", "summary": "thinking"},
                {"type": "text", "text": '{"ok": true}'},
            ],
        }
        self.assertEqual(agent._extract_interaction_text(outputs_resp), '{"ok": true}')

        steps_resp = {
            "status": "completed",
            "steps": [
                {"type": "tool_call", "name": "google_search"},
                {"type": "model_output", "content": [{"type": "text", "text": "Hello "}, {"type": "text", "text": "Disha"}]},
            ],
        }
        self.assertEqual(agent._extract_interaction_text(steps_resp), "Hello Disha")

    def test_study_recent_papers_writes_pattern_profile(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            sources = root / "sources.json"
            sources.write_text(
                json.dumps(
                    {
                        "lookback_months": 6,
                        "baseline_2026_signals": ["41 districts & 7 divisions"],
                        "anchor_papers": [
                            {"board": "RPSC", "name": "RAS Prelims 2026", "search_query": "RPSC RAS Prelims 2026 pattern"}
                        ],
                        "exam_boards": [],
                    }
                ),
                encoding="utf-8",
            )
            inbox = root / "inbox"
            inbox.mkdir()
            (inbox / "ras_2026.txt").write_text("Statement questions 32%, Match 20%", encoding="utf-8")
            profile_out = root / "pattern_profile.json"

            engine = agent.GeminiContentEngine(api_key="dummy-key")
            engine.research_recent_exam_patterns_with_search = lambda queries, lookback_months=6: "Grounded 2026 summary"  # type: ignore[method-assign]
            engine.extract_pattern_profile = lambda signals_text, discovered_sources, lookback_months=6: {  # type: ignore[method-assign]
                "analyzed_sources": discovered_sources,
                "format_ratios": {
                    "one_liner_factual_pct": 33,
                    "multi_statement_pct": 32,
                    "match_the_following_pct": 20,
                    "assertion_reason_pct": 10,
                    "chronological_or_odd_one_out_pct": 5,
                },
                "difficulty_distribution": {"easy_pct": 25, "medium_pct": 50, "hard_pct": 25},
                "trap_styles": ["41 districts boundaries"],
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
                    "notes": "4 substantive options",
                },
                "restructure_rules": ["Keep crisp PYQs concise"],
            }

            profile, signals = agent.study_recent_papers(
                engine=engine,
                sources_path=sources,
                inbox_dir=inbox,
                papers_work_dir=root / "work" / "papers",
                profile_output_path=profile_out,
            )
            self.assertTrue(profile_out.exists())
            saved = json.loads(profile_out.read_text(encoding="utf-8"))
            self.assertEqual(saved["format_ratios"]["multi_statement_pct"], 32)
            self.assertEqual(saved["lookback_months"], 6)
            self.assertIn("Grounded 2026 summary", signals)
            self.assertIn("inbox:ras_2026.txt", profile["analyzed_sources"])

    def test_structured_json_fallback_model_order(self) -> None:
        engine = agent.GeminiContentEngine(api_key="dummy-key", model="gemini-helium")
        tried_models: list[str] = []

        def fake_raw(model, prompt, system_instruction=None, response_format=None, tools=None):
            tried_models.append(model)
            if len(tried_models) < 3:
                raise RuntimeError("HTTP 503 temporary spike")
            return '{"ok": true}'

        engine._raw_interaction = fake_raw  # type: ignore[method-assign]
        orig_sleep = agent.time.sleep
        agent.time.sleep = lambda _s: None
        try:
            res = engine._call_structured_json("sys", "prompt", {"type": "object"})
        finally:
            agent.time.sleep = orig_sleep

        self.assertEqual(res, {"ok": True})
        self.assertEqual(tried_models, ["gemini-helium", "gemini-helium", "gemini-3.5-flash-lite"])

    def test_weak_and_placeholder_explanations_are_rejected_and_flagged(self) -> None:
        self.assertTrue(agent.is_weak_explanation(""))
        self.assertTrue(agent.is_weak_explanation("See above"))
        self.assertTrue(agent.is_weak_explanation("उपर्युक्त"))
        self.assertTrue(agent.is_weak_explanation("Correct"))
        self.assertFalse(agent.is_weak_explanation("महाराणा कुंभा ने विजय स्तंभ का निर्माण सारंगपुर विजय के बाद करवाया।"))

        placeholder_q = {
            "id": "q-weak-exp",
            "examId": "rpsc-ras",
            "subjectId": "raj-history",
            "chapterId": "ch-mewar-marwar",
            "topic": "Mewar",
            "stemEn": "Who built Vijay Stambh?",
            "stemHi": "विजय स्तंभ किसने बनवाया?",
            "optionsEn": ["A", "B", "C", "D"],
            "optionsHi": ["अ", "ब", "स", "द"],
            "correctIndex": 1,
            "explanationEn": "See above",
            "explanationHi": "उपर्युक्त",
            "difficulty": "EASY",
        }
        valid, err = agent.validate_and_normalize_question(
            placeholder_q, "raj-itihas-v1", "rpsc-ras", "raj-history", "ch-mewar-marwar", "Mewar"
        )
        self.assertIsNone(valid)
        self.assertIn("explanation", err or "")

        # Keeping a question with missing व्याख्या must be flagged by apply_audit_reviews
        stats = agent.PackRunStats("raj-itihas-v1", 1, 1, 1, 1, 0, 0, 0, 0)
        agent.apply_audit_reviews(
            "raj-itihas-v1",
            [placeholder_q],
            [{"id": "q-weak-exp", "action": "keep", "reason": "ok"}],
            set(),
            stats,
        )
        self.assertEqual(stats.flagged_anomalies, 1)

    def test_zero_reaudit_baseline_and_mark_pack_published(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            cp_path = root / "backfill_checkpoint.json"
            baseline = Path(__file__).resolve().parent.parent / "agent" / "backfill_baseline.json"
            self.assertTrue(baseline.exists(), "agent/backfill_baseline.json must exist")
            bl_data = json.loads(baseline.read_text(encoding="utf-8"))
            completed = bl_data["completed_packs"]

            # Cold cache must immediately skip all 7 completed packs
            store = agent.BackfillCheckpointStore(cp_path, baseline_path=baseline)
            for pid, info in completed.items():
                self.assertTrue(
                    store.is_pack_completed(pid, info["sha256_checksum"]),
                    f"Completed pack {pid} must be skipped on cold cache",
                )
            # Pending packs (raj-bhugol-v1, raj-kala-sanskriti-v1) are NOT skipped
            self.assertFalse(store.is_pack_completed("raj-bhugol-v1", "some-live-sha"))
            self.assertFalse(store.is_pack_completed("raj-kala-sanskriti-v1", "some-live-sha"))

            # Publishing a pack marks its new SHA-256 as completed permanently across reloads
            store.mark_pack_published("raj-bhugol-v1", "new-published-sha-999", 4)
            reloaded = agent.BackfillCheckpointStore(cp_path, baseline_path=baseline)
            self.assertTrue(reloaded.is_pack_completed("raj-bhugol-v1", "new-published-sha-999"))
            self.assertFalse(reloaded.is_pack_completed("raj-bhugol-v1", "older-sha"))

    def test_is_question_already_audited_and_canonical_chapter_preserved(self) -> None:
        clean_q = {
            "id": "q-bhugol-0001",
            "examId": "rpsc-ras",
            "subjectId": "raj-geography",
            "chapterId": "ch-bhugol-01",
            "topic": "1. राजस्थान : नये संभाग-जिले · New Divisions & Districts",
            "stemEn": "How many administrative divisions and districts exist in Rajasthan after the Dec 2024 notification?",
            "stemHi": "दिसंबर 2024 की अधिसूचना के बाद राजस्थान में कितने संभाग और जिले हैं?",
            "optionsEn": ["7 divisions, 41 districts", "10 divisions, 50 districts", "7 divisions, 33 districts", "8 divisions, 41 districts"],
            "optionsHi": ["7 संभाग, 41 जिले", "10 संभाग, 50 जिले", "7 संभाग, 33 जिले", "8 संभाग, 41 जिले"],
            "correctIndex": 0,
            "explanationEn": "Following the December 29, 2024 notification, Rajasthan has 7 administrative divisions and 41 districts.",
            "explanationHi": "29 दिसंबर 2024 की अधिसूचना के अनुसार राजस्थान में 7 संभाग और 41 जिले हैं।",
            "difficulty": "EASY",
        }
        self.assertTrue(agent.is_question_already_audited(clean_q))

        norm, err = agent.validate_and_normalize_question(
            clean_q, "raj-bhugol-v1", "rpsc-ras", "raj-geography", "ch-bhugol-01", clean_q["topic"]
        )
        self.assertIsNone(err)
        self.assertEqual(norm["chapterId"], "ch-bhugol-01")

        # Raw untranslated Hindi-in-stemEn question must NOT be skipped
        raw_q = dict(clean_q, stemEn=clean_q["stemHi"], explanationEn="उपर्युक्त प्रश्न की व्याख्या देखें।")
        self.assertFalse(agent.is_question_already_audited(raw_q))

        # Question containing banned option must NOT be skipped
        banned_q = dict(clean_q, optionsHi=["7 संभाग, 41 जिले", "10 संभाग, 50 जिले", "7 संभाग, 33 जिले", "उपर्युक्त सभी"])
        self.assertFalse(agent.is_question_already_audited(banned_q))


if __name__ == "__main__":
    unittest.main()
