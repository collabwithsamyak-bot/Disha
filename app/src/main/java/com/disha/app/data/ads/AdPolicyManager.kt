package com.disha.app.data.ads

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Enforces Disha's high-eCPM, policy-safe AdMob monetization rules:
 * - Anchored Adaptive Banner ads ONLY at the bottom of browse/list screens (Home, Practice list, Tests catalog).
 * - Native Advanced ad cards blended cleanly into long scrollable browse lists every N items (never back-to-back).
 * - Optional Rewarded Ads ONLY on opt-in browse/profile cards (e.g., 2-hour Ad-Free Focus Pass or bonus mock test).
 * - ZERO ads inside active Timed Mock Test runner, Quiz player, Notes reader, Flashcards, or post-quiz transitions.
 * - ZERO forced post-quiz interstitial popups.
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

class AdPolicyManager(
    initialAdFreeUntilMillis: Long = 0L,
    private val onPersistAdFreeUntil: (Long) -> Unit = {},
) {
    private val _adFreeUntilMillis = MutableStateFlow(initialAdFreeUntilMillis)
    val adFreeUntilMillis: StateFlow<Long> = _adFreeUntilMillis.asStateFlow()

    private val _unlockedBonusTestIds = MutableStateFlow<Set<String>>(emptySet())
    val unlockedBonusTestIds: StateFlow<Set<String>> = _unlockedBonusTestIds.asStateFlow()

    fun isAdFreeActive(nowMillis: Long = System.currentTimeMillis()): Boolean =
        _adFreeUntilMillis.value > nowMillis

    fun remainingAdFreeMinutes(nowMillis: Long = System.currentTimeMillis()): Int {
        val remMs = (_adFreeUntilMillis.value - nowMillis).coerceAtLeast(0L)
        return ((remMs + 59_999L) / 60_000L).toInt()
    }

    fun grantAdFreeStudySession(
        nowMillis: Long = System.currentTimeMillis(),
        durationMillis: Long = AD_FREE_REWARD_DURATION_MILLIS,
    ) {
        val base = maxOf(nowMillis, _adFreeUntilMillis.value)
        val nextUntil = base + durationMillis
        _adFreeUntilMillis.value = nextUntil
        onPersistAdFreeUntil(nextUntil)
    }

    fun unlockBonusMockTest(testId: String) {
        if (testId.isNotBlank()) {
            _unlockedBonusTestIds.value = _unlockedBonusTestIds.value + testId
        }
    }

    fun isBannerAllowed(surface: AppSurface, nowMillis: Long = System.currentTimeMillis()): Boolean {
        if (isAdFreeActive(nowMillis)) return false
        return when (surface) {
            AppSurface.HOME,
            AppSurface.PRACTICE,
            AppSurface.TEST_LIST -> true
            else -> false
        }
    }

    /**
     * Native Advanced cards are blended subtly inside long browse feeds at well-spaced intervals
     * (never index 0, never back-to-back, and suppressed during active 2-hour Ad-Free Focus Pass).
     */
    fun isNativeAdAllowed(
        surface: AppSurface,
        itemIndex: Int = NATIVE_AD_INTERVAL,
        nowMillis: Long = System.currentTimeMillis(),
    ): Boolean {
        if (isAdFreeActive(nowMillis)) return false
        if (itemIndex <= 0 || itemIndex % NATIVE_AD_INTERVAL != 0) return false
        return when (surface) {
            AppSurface.HOME,
            AppSurface.PRACTICE,
            AppSurface.TEST_LIST -> true
            else -> false
        }
    }

    /**
     * Opt-in Rewarded Ad prompts are allowed only on non-exam browse/profile surfaces,
     * never inside active mock tests, practice players, notes readers, or post-quiz transitions.
     */
    fun isRewardedAdAllowed(surface: AppSurface): Boolean = when (surface) {
        AppSurface.HOME,
        AppSurface.TEST_LIST,
        AppSurface.PROFILE -> true
        else -> false
    }

    fun isAnyAdAllowed(surface: AppSurface, nowMillis: Long = System.currentTimeMillis()): Boolean =
        isBannerAllowed(surface, nowMillis)

    fun recordMockTestCompleted() {
        // Post-quiz interstitials are permanently disabled to prevent user irritation and accidental clicks.
    }

    fun shouldShowPostTestInterstitial(nowMillis: Long = System.currentTimeMillis()): Boolean = false

    fun markInterstitialShown(nowMillis: Long = System.currentTimeMillis()) = Unit

    companion object {
        const val NATIVE_AD_INTERVAL: Int = 4
        const val AD_FREE_REWARD_DURATION_MILLIS: Long = 2L * 60L * 60L * 1000L // 2 hours
    }
}
