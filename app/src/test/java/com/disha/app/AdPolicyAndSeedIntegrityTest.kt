package com.disha.app

import com.disha.app.data.ads.AdPolicyManager
import com.disha.app.data.ads.AppSurface
import com.disha.app.data.local.SeedDataProvider
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AdPolicyAndSeedIntegrityTest {

    @Test
    fun `ad policy strictly allows banners only on home and practice and blocks tests notes flashcards admin`() {
        val policy = AdPolicyManager(interstitialCooldownMillis = 1000L, minCompletedTestsBetweenInterstitials = 2)
        assertTrue(policy.isBannerAllowed(AppSurface.HOME))
        assertTrue(policy.isBannerAllowed(AppSurface.PRACTICE))
        assertFalse(policy.isBannerAllowed(AppSurface.TEST_RUNNER))
        assertFalse(policy.isBannerAllowed(AppSurface.NOTES))
        assertFalse(policy.isBannerAllowed(AppSurface.FLASHCARDS))
        assertFalse(policy.isBannerAllowed(AppSurface.ADMIN))

        assertFalse(policy.isAnyAdAllowed(AppSurface.TEST_INSTRUCTIONS))
        assertFalse(policy.isAnyAdAllowed(AppSurface.TEST_RUNNER))
        assertFalse(policy.isAnyAdAllowed(AppSurface.NOTES))
        assertFalse(policy.isAnyAdAllowed(AppSurface.FLASHCARDS))
        assertFalse(policy.isAnyAdAllowed(AppSurface.ADMIN))

        // Interstitial throttling check
        assertFalse(policy.shouldShowPostTestInterstitial(nowMillis = 5000L))
        policy.recordMockTestCompleted()
        assertFalse(policy.shouldShowPostTestInterstitial(nowMillis = 5000L))
        policy.recordMockTestCompleted()
        assertTrue(policy.shouldShowPostTestInterstitial(nowMillis = 5000L))
        policy.markInterstitialShown(nowMillis = 5000L)
        policy.recordMockTestCompleted()
        policy.recordMockTestCompleted()
        assertFalse(policy.shouldShowPostTestInterstitial(nowMillis = 5500L)) // cooldown active
        assertTrue(policy.shouldShowPostTestInterstitial(nowMillis = 6500L))  // cooldown elapsed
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
        // All mock test question references must resolve
        SeedDataProvider.mockTests.forEach { test ->
            assertTrue("Mock test ${test.id} must have valid questions", test.questionIds.isNotEmpty())
            test.questionIds.forEach { qId ->
                assertTrue("Missing question $qId in ${test.id}", qById.containsKey(qId))
            }
        }
    }
}
