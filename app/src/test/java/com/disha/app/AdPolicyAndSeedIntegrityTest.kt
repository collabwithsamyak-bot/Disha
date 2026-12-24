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

    @Test
    fun `native ads are well spaced on browse lists only and rewarded 2-hour pass pauses all browse ads`() {
        val policy = AdPolicyManager()
        val t0 = 1_700_000_000_000L

        // Native ads never show at index 0 or back-to-back; only every 4 items on browse lists
        assertFalse(policy.isNativeAdAllowed(AppSurface.PRACTICE, itemIndex = 0, nowMillis = t0))
        assertFalse(policy.isNativeAdAllowed(AppSurface.PRACTICE, itemIndex = 1, nowMillis = t0))
        assertTrue(policy.isNativeAdAllowed(AppSurface.PRACTICE, itemIndex = 4, nowMillis = t0))
        assertFalse(policy.isNativeAdAllowed(AppSurface.PRACTICE, itemIndex = 5, nowMillis = t0))
        assertTrue(policy.isNativeAdAllowed(AppSurface.TEST_LIST, itemIndex = 8, nowMillis = t0))

        // Strictly zero native or rewarded ads inside active exams, quizzes, or notes
        assertFalse(policy.isNativeAdAllowed(AppSurface.TEST_RUNNER, itemIndex = 4, nowMillis = t0))
        assertFalse(policy.isNativeAdAllowed(AppSurface.PRACTICE_PLAYER, itemIndex = 4, nowMillis = t0))
        assertFalse(policy.isNativeAdAllowed(AppSurface.NOTES, itemIndex = 4, nowMillis = t0))
        assertFalse(policy.isRewardedAdAllowed(AppSurface.TEST_RUNNER))
        assertFalse(policy.isRewardedAdAllowed(AppSurface.PRACTICE_PLAYER))
        assertFalse(policy.isRewardedAdAllowed(AppSurface.NOTES))
        assertTrue(policy.isRewardedAdAllowed(AppSurface.HOME))
        assertTrue(policy.isRewardedAdAllowed(AppSurface.TEST_LIST))

        // Unlocking 2-Hour Ad-Free Pass pauses banners and native ads immediately
        policy.grantAdFreeStudySession(nowMillis = t0)
        assertTrue(policy.isAdFreeActive(nowMillis = t0 + 60_000L))
        assertFalse(policy.isBannerAllowed(AppSurface.HOME, nowMillis = t0 + 60_000L))
        assertFalse(policy.isNativeAdAllowed(AppSurface.PRACTICE, itemIndex = 4, nowMillis = t0 + 60_000L))
        assertEquals(119, policy.remainingAdFreeMinutes(nowMillis = t0 + 60_000L))

        // Expires cleanly after 2 hours
        val afterTwoHours = t0 + AdPolicyManager.AD_FREE_REWARD_DURATION_MILLIS + 1_000L
        assertFalse(policy.isAdFreeActive(nowMillis = afterTwoHours))
        assertTrue(policy.isBannerAllowed(AppSurface.HOME, nowMillis = afterTwoHours))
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
