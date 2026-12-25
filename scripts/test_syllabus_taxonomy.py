import unittest

from scripts.syllabus_taxonomy import CANONICAL_TOPICS, TOPICS_BY_PILLAR, classify_pack_items


class TestSyllabusTaxonomy(unittest.TestCase):
    def test_exact_six_subjects_and_84_topics(self) -> None:
        self.assertEqual(len(CANONICAL_TOPICS), 84)
        expected = {
            "bhugol": 13,
            "arthvyavastha": 15,
            "rajvyavastha": 12,
            "itihas": 13,
            "kala-sanskriti": 25,
            "samanya-gyan": 6,
        }
        self.assertEqual({k: len(v) for k, v in TOPICS_BY_PILLAR.items()}, expected)
        for pillar, rules in TOPICS_BY_PILLAR.items():
            self.assertEqual([r.order_number for r in rules], list(range(1, len(rules) + 1)), pillar)

    def test_cross_pack_classification_routes_agriculture_and_minerals_cleanly(self) -> None:
        items = [
            {"stemHi": "राजस्थान के 7 संभाग और 41 जिलों का पुनर्गठन कब हुआ?"},
            {"stemHi": "सोनालिका और माही कंचन किस फसल की उन्नत किस्में हैं?"},
            {"stemHi": "खेतड़ी और खो-दरीबा किस खनिज के उत्पादन हेतु प्रसिद्ध हैं?"},
        ]
        assigned = classify_pack_items("raj-bhugol-v1", items, lambda q: q["stemHi"])
        self.assertEqual(
            [r.chapter_id for r in assigned],
            ["ch-bhugol-01", "ch-arthvyavastha-01", "ch-arthvyavastha-03"],
        )


if __name__ == "__main__":
    unittest.main()
