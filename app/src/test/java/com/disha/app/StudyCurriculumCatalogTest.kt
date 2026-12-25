package com.disha.app

import com.disha.app.domain.model.QuestionDifficulty
import com.disha.app.domain.model.QuestionModel
import com.disha.app.domain.model.StudyCurriculumCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StudyCurriculumCatalogTest {

    @Test
    fun canonicalBookSyllabusMatchesExactSixSubjectsAndEightyFourTopics() {
        val pillars = StudyCurriculumCatalog.pillars
        assertEquals(
            listOf("bhugol", "arthvyavastha", "rajvyavastha", "itihas", "kala-sanskriti", "samanya-gyan"),
            pillars.map { it.id },
        )
        assertEquals(
            listOf(13, 15, 12, 13, 25, 6),
            pillars.map { it.defaultTopics.size },
        )
        assertEquals(84, pillars.sumOf { it.defaultTopics.size })

        // Verify exact sequential numbering 1..N inside every subject
        pillars.forEach { pillar ->
            assertEquals(
                (1..pillar.defaultTopics.size).toList(),
                pillar.defaultTopics.map { it.orderNumber },
            )
        }

        // Verify Kala-Sanskriti has the 3 exact book subsections
        val kala = pillars.first { it.id == "kala-sanskriti" }
        assertEquals(
            listOf("कला", "संस्कृति", "भाषा, बोलियाँ एवं साहित्य"),
            kala.defaultTopics.mapNotNull { it.sectionHi }.distinct(),
        )
    }

    @Test
    fun groupIntoTopicsPreservesEveryQuestionWithoutDroppingAndRoutesCrossPackChapters() {
        val bhugol = StudyCurriculumCatalog.pillars.first { it.id == "bhugol" }
        val sampleQs = listOf(
            sampleQuestion("q-1", "raj-bhugol-v1", "raj-geography", "ch-bhugol-01"),
            sampleQuestion("q-2", "raj-bhugol-v1", "raj-geography", "ch-bhugol-07"),
            sampleQuestion("q-3", "raj-bhugol-v1", "raj-geography", "ch-legacy-unknown"),
        )
        val buckets = StudyCurriculumCatalog.groupIntoTopics(bhugol, sampleQs) { it.chapterId }
        assertEquals(3, buckets.sumOf { it.items.size })
        assertEquals(listOf(1, 7, 13), buckets.map { it.orderNumber })
        assertTrue(buckets.first().titleHi.contains("नये संभाग-जिले"))

        // Cross-pack routing: Agriculture/Minerals inside raj-bhugol-v1 route cleanly to arthvyavastha
        val agriInBhugol = sampleQuestion("q-agri", "raj-bhugol-v1", "raj-geography", "ch-arthvyavastha-01")
        assertEquals("arthvyavastha", StudyCurriculumCatalog.pillarIdForQuestion(agriInBhugol))
    }

    private fun sampleQuestion(id: String, packId: String, subjectId: String, chapterId: String): QuestionModel =
        QuestionModel(
            id = id,
            examId = "rpsc-ras",
            subjectId = subjectId,
            chapterId = chapterId,
            topic = "Test",
            stemEn = "Question?",
            stemHi = "प्रश्न?",
            optionsEn = listOf("A", "B", "C", "D"),
            optionsHi = listOf("अ", "ब", "स", "द"),
            correctIndex = 0,
            explanationEn = "Detailed explanation in English.",
            explanationHi = "विस्तृत हिंदी व्याख्या।",
            difficulty = QuestionDifficulty.MEDIUM,
            isPyq = true,
            pyqLabel = "RPSC",
            isBookmarked = false,
            packId = packId,
        )
}
