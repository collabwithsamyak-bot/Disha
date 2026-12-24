package com.disha.app

import com.disha.app.data.ads.AdPolicyManager
import com.disha.app.data.ads.AppSurface
import com.disha.app.data.local.SeedDataProvider
import com.disha.app.domain.model.StudyCurriculumCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AdPolicyAndSeedIntegrityTest {

    @Test
    fun `ad policy strictly allows banners only on browse lists and disables all post-quiz interstitials`() {
        val policy = AdPolicyManager()
        assertTrue(policy.isBannerAllowed(AppSurface.HOME))
        assertTrue(policy.isBannerAllowed(AppSurface.PRACTICE))
        assertTrue(policy.isBannerAllowed(AppSurface.TEST_LIST))

        // Strictly ad-free active study & post-quiz surfaces
        assertFalse(policy.isBannerAllowed(AppSurface.PRACTICE_PLAYER))
        assertFalse(policy.isBannerAllowed(AppSurface.TEST_INSTRUCTIONS))
        assertFalse(policy.isBannerAllowed(AppSurface.TEST_RUNNER))
        assertFalse(policy.isBannerAllowed(AppSurface.TEST_RESULT))
        assertFalse(policy.isBannerAllowed(AppSurface.NOTES))
        assertFalse(policy.isBannerAllowed(AppSurface.FLASHCARDS))
        assertFalse(policy.isBannerAllowed(AppSurface.PROFILE))
        assertFalse(policy.isBannerAllowed(AppSurface.ADMIN))

        assertFalse(policy.isAnyAdAllowed(AppSurface.PRACTICE_PLAYER))
        assertFalse(policy.isAnyAdAllowed(AppSurface.TEST_RUNNER))
        assertFalse(policy.isAnyAdAllowed(AppSurface.TEST_RESULT))
        assertFalse(policy.isAnyAdAllowed(AppSurface.NOTES))
        assertFalse(policy.isAnyAdAllowed(AppSurface.FLASHCARDS))

        // Post-quiz interstitials are permanently disabled
        repeat(5) { policy.recordMockTestCompleted() }
        assertFalse(policy.shouldShowPostTestInterstitial(nowMillis = 999_999L))
    }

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
}
