package com.disha.app.data.ads

/**
 * Enforces Disha's non-intrusive AdMob monetization rules:
 * - Banner ads ONLY on Home and Practice hub surfaces.
 * - ZERO ads during Tests, Notes, Flashcards, Analytics, Search, Profile, or Admin workflows.
 * - Controlled post-test interstitial with strict cooldown and test-count throttling.
 * - Optional rewarded ad only when explicitly initiated by user.
 */
enum class AppSurface {
    HOME,
    PRACTICE,
    EXAMS,
    TEST_LIST,
    TEST_INSTRUCTIONS,
    TEST_RUNNER,
    TEST_RESULT,
    NOTES,
    FLASHCARDS,
    ANALYTICS,
    SEARCH,
    PROFILE,
    ADMIN,
}

class AdPolicyManager(
    private val interstitialCooldownMillis: Long = 15L * 60L * 1000L,
    private val minCompletedTestsBetweenInterstitials: Int = 2,
) {
    private var lastInterstitialShownAtMillis: Long = 0L
    private var completedTestsSinceLastInterstitial: Int = 0

    fun isBannerAllowed(surface: AppSurface): Boolean = when (surface) {
        AppSurface.HOME, AppSurface.PRACTICE -> true
        else -> false
    }

    fun isAnyAdAllowed(surface: AppSurface): Boolean = when (surface) {
        AppSurface.TEST_INSTRUCTIONS,
        AppSurface.TEST_RUNNER,
        AppSurface.NOTES,
        AppSurface.FLASHCARDS,
        AppSurface.ADMIN -> false
        else -> true
    }

    fun recordMockTestCompleted() {
        completedTestsSinceLastInterstitial++
    }

    fun shouldShowPostTestInterstitial(nowMillis: Long = System.currentTimeMillis()): Boolean {
        if (completedTestsSinceLastInterstitial < minCompletedTestsBetweenInterstitials) return false
        if (lastInterstitialShownAtMillis != 0L && (nowMillis - lastInterstitialShownAtMillis) < interstitialCooldownMillis) {
            return false
        }
        return true
    }

    fun markInterstitialShown(nowMillis: Long = System.currentTimeMillis()) {
        lastInterstitialShownAtMillis = nowMillis
        completedTestsSinceLastInterstitial = 0
    }
}
