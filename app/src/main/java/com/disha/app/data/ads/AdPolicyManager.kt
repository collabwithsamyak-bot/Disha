package com.disha.app.data.ads

/**
 * Enforces Disha's strict, policy-safe AdMob monetization rules:
 * - Banner ads ONLY at the bottom of browse/list screens (Home, Practice subject list, Tests catalog).
 * - ZERO ads inside active Mock Test runner, Quiz player, Notes reader, Flashcards, or post-quiz transitions.
 * - ZERO post-quiz interstitial popups.
 */
enum class AppSurface {
    HOME,
    PRACTICE,
    PRACTICE_PLAYER,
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

class AdPolicyManager {

    fun isBannerAllowed(surface: AppSurface): Boolean = when (surface) {
        AppSurface.HOME,
        AppSurface.PRACTICE,
        AppSurface.TEST_LIST -> true
        else -> false
    }

    fun isAnyAdAllowed(surface: AppSurface): Boolean = isBannerAllowed(surface)

    fun recordMockTestCompleted() {
        // Post-quiz interstitials are intentionally disabled to preserve distraction-free study.
    }

    fun shouldShowPostTestInterstitial(nowMillis: Long = System.currentTimeMillis()): Boolean = false

    fun markInterstitialShown(nowMillis: Long = System.currentTimeMillis()) = Unit
}
