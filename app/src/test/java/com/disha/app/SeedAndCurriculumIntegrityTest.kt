package com.disha.app

import com.disha.app.data.local.SeedDataProvider
import com.disha.app.domain.model.StudyCurriculumCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SeedAndCurriculumIntegrityTest {

    @Test
    fun `curriculum catalog maps all seed questions notes and flashcards into 6 rajasthan pillars`() {
        assertEquals(6, StudyCurriculumCatalog.pillars.size)
        val pillarIds = StudyCurriculumCatalog.pillars.map { it.id }.toSet()
        assertTrue(SeedDataProvider.questions.all { StudyCurriculumCatalog.pillarIdForQuestion(it) in pillarIds })
        assertTrue(SeedDataProvider.notes.all { StudyCurriculumCatalog.pillarIdForNote(it) in pillarIds })
        assertTrue(SeedDataProvider.flashcards.all { StudyCurriculumCatalog.pillarIdForFlashcard(it) in pillarIds })
    }

    @Test
    fun `seed corpus covers all required rajasthan exams and valid bilingual questions`() {
        val examIds = SeedDataProvider.exams.map { it.id }.toSet()
        assertTrue(examIds.contains("rpsc-ras"))
        assertTrue(examIds.contains("rssb-cet"))
        assertTrue(examIds.contains("raj-patwar"))
        assertTrue(examIds.contains("reet"))
        assertTrue(examIds.contains("raj-3rd-grade"))
        assertTrue(examIds.contains("raj-police"))

        val qById = SeedDataProvider.questions.associateBy { it.id }
        assertTrue(SeedDataProvider.questions.all { q ->
            q.stemEn.isNotBlank() &&
                q.stemHi.isNotBlank() &&
                q.optionsEn.size == 4 &&
                q.optionsHi.size == 4 &&
                q.correctIndex in 0..3 &&
                q.contentHash.length == 64
        })
        SeedDataProvider.mockTests.forEach { test ->
            assertTrue("Mock test ${test.id} must have valid questions", test.questionIds.isNotEmpty())
            test.questionIds.forEach { qId ->
                assertTrue("Missing question $qId in ${test.id}", qById.containsKey(qId))
            }
        }
    }

    @Test
    fun `every seed question has substantive bilingual explanation and weak placeholders are safely guarded`() {
        assertTrue(SeedDataProvider.questions.all { it.hasSubstantiveExplanation() })

        assertTrue(com.disha.app.domain.model.QuestionModel.isWeakExplanation(""))
        assertTrue(com.disha.app.domain.model.QuestionModel.isWeakExplanation("See above"))
        assertTrue(com.disha.app.domain.model.QuestionModel.isWeakExplanation("N/A"))
        assertTrue(com.disha.app.domain.model.QuestionModel.isWeakExplanation("Correct"))
        assertFalse(
            com.disha.app.domain.model.QuestionModel.isWeakExplanation(
                "महाराणा कुंभा ने सारंगपुर विजय के उपलक्ष्य में विजय स्तंभ का निर्माण करवाया।"
            )
        )

        val broken = SeedDataProvider.questions.first().copy(explanationHi = "See above", explanationEn = "")
        assertFalse(broken.hasSubstantiveExplanation())
        assertFalse(com.disha.app.domain.model.QuestionModel.isWeakExplanation(broken.resolvedExplanationHi()))
        assertFalse(com.disha.app.domain.model.QuestionModel.isWeakExplanation(broken.resolvedExplanationEn()))
    }
}
