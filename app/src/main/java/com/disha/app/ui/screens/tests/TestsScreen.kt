package com.disha.app.ui.screens.tests

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.disha.app.data.ads.AdPolicyManager
import com.disha.app.data.ads.AppSurface
import com.disha.app.domain.model.MockTestCategory
import com.disha.app.domain.model.MockTestModel
import com.disha.app.domain.model.MockTestQuestionResolver
import com.disha.app.domain.model.StudyLanguage
import com.disha.app.domain.scoring.RpscScoringEngine
import com.disha.app.ui.components.AdMobBannerBar
import com.disha.app.ui.components.AdMobNativeFeedCard
import com.disha.app.ui.components.RewardedFocusPassCard
import com.disha.app.ui.designsystem.DishaTheme
import com.disha.app.ui.designsystem.DoodleKind
import com.disha.app.ui.designsystem.IllustratedEmptyState
import com.disha.app.ui.designsystem.InkBadge
import com.disha.app.ui.designsystem.InkBadgeTone
import com.disha.app.ui.designsystem.LanguageSegmentedToggle
import com.disha.app.ui.designsystem.NotebookSectionHeader
import com.disha.app.ui.designsystem.NotebookTab
import com.disha.app.ui.designsystem.PaperBackground
import com.disha.app.ui.designsystem.PaperPattern
import com.disha.app.ui.designsystem.SketchButton
import com.disha.app.ui.designsystem.SketchButtonVariant
import com.disha.app.ui.designsystem.SketchCard
import com.disha.app.ui.state.DishaAppUiState

@Composable
fun TestsScreen(
    state: DishaAppUiState,
    adPolicyManager: AdPolicyManager,
    onOpenTestInstructions: (String, Int?) -> Unit,
    onOpenAttemptResult: (String) -> Unit,
    onSetLanguage: (StudyLanguage) -> Unit = {},
    onUnlockAdFreePass: () -> Unit = {},
) {
    val colors = DishaTheme.colors
    val lang = state.preferences.language
    var selectedCategory by remember { mutableStateOf<MockTestCategory?>(null) }
    var selectedQuestionCount by remember(state.preferences.dailyQuestionTarget) {
        mutableStateOf(
            when (state.preferences.dailyQuestionTarget) {
                10, 20, 30, 50 -> state.preferences.dailyQuestionTarget
                else -> 20
            }
        )
    }
    val adFreeUntil by adPolicyManager.adFreeUntilMillis.collectAsStateWithLifecycle()
    val nowMs = System.currentTimeMillis()
    val isAdFree = adFreeUntil > nowMs

    val inProgressByTestId = state.inProgressTests.associateBy { it.testId }
    val latestAttemptByTestId = state.attempts.groupBy { it.testId }.mapValues { it.value.first() }

    val filteredTests = remember(state.mockTests, selectedCategory) {
        if (selectedCategory == null) state.mockTests
        else state.mockTests.filter { it.category == selectedCategory }
    }

    PaperBackground(pattern = PaperPattern.RULED) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                NotebookSectionHeader(
                    title = "Mock Tests & Exam Simulator",
                    annotation = "100% ad-free inside exams · Detailed व्याख्या in solutions",
                    underlineColor = colors.amberHighlight,
                )
            }

            item {
                LanguageSegmentedToggle(
                    selected = lang,
                    onSelect = onSetLanguage,
                )
            }

            item {
                SketchCard(
                    seed = 412,
                    backgroundColor = colors.paperHighlight,
                    borderColor = colors.inkStrokeSubtle,
                    contentPadding = PaddingValues(12.dp),
                ) {
                    Text(
                        text = "Questions per Mock Test",
                        style = DishaTheme.typography.label,
                        color = colors.inkPrimary,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        listOf(10, 20, 30, 50).forEach { count ->
                            NotebookTab(
                                label = "$count Qs",
                                selected = selectedQuestionCount == count,
                                onClick = { selectedQuestionCount = count },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    NotebookTab(
                        label = "All",
                        selected = selectedCategory == null,
                        onClick = { selectedCategory = null },
                    )
                    MockTestCategory.entries.forEach { cat ->
                        NotebookTab(
                            label = cat.label,
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                        )
                    }
                }
            }

            if (filteredTests.isEmpty()) {
                item {
                    IllustratedEmptyState(
                        title = "No tests in this category",
                        description = "Switch to All Tests to browse available Rajasthan mock exams.",
                        doodle = DoodleKind.HOURGLASS,
                        actionLabel = "Show All Tests",
                        onActionClick = { selectedCategory = null },
                    )
                }
            } else {
                itemsIndexed(filteredTests, key = { _, t -> t.id }) { idx, test ->
                    val effectiveCount = selectedQuestionCount.coerceAtMost(state.questions.size.coerceAtLeast(1))
                    val effectiveMinutes = MockTestQuestionResolver.resolveDurationMinutes(test, effectiveCount)
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        MockTestCatalogCard(
                            test = test,
                            title = test.localizedTitle(lang),
                            questionCount = effectiveCount,
                            durationMinutes = effectiveMinutes,
                            hasResume = inProgressByTestId.containsKey(test.id),
                            latestScoreLabel = latestAttemptByTestId[test.id]?.let { att ->
                                "Last: ${RpscScoringEngine.formatScore(att.score)}/${RpscScoringEngine.formatScore(att.maxScore)}"
                            },
                            latestAttemptId = latestAttemptByTestId[test.id]?.attemptId,
                            onStartOrResume = { onOpenTestInstructions(test.id, selectedQuestionCount) },
                            onOpenResult = onOpenAttemptResult,
                        )
                        if (!isAdFree && adPolicyManager.isNativeAdAllowed(AppSurface.TEST_LIST, idx + 1, nowMs)) {
                            AdMobNativeFeedCard()
                        }
                    }
                }
            }

            if (adPolicyManager.isRewardedAdAllowed(AppSurface.TEST_LIST)) {
                item {
                    RewardedFocusPassCard(
                        isAdFreeActive = isAdFree,
                        remainingMinutes = adPolicyManager.remainingAdFreeMinutes(nowMs),
                        onRewardEarned = onUnlockAdFreePass,
                    )
                }
            }

            if (!isAdFree && adPolicyManager.isBannerAllowed(AppSurface.TEST_LIST, nowMs)) {
                item {
                    AdMobBannerBar()
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun MockTestCatalogCard(
    test: MockTestModel,
    title: String,
    questionCount: Int,
    durationMinutes: Int,
    hasResume: Boolean,
    latestScoreLabel: String?,
    latestAttemptId: String?,
    onStartOrResume: () -> Unit,
    onOpenResult: (String) -> Unit,
) {
    val colors = DishaTheme.colors
    SketchCard(
        seed = test.id.hashCode(),
        backgroundColor = if (hasResume) colors.tintPeach else colors.paperSurface,
        borderColor = if (hasResume) colors.coralPrimary.copy(alpha = 0.5f) else colors.inkStrokeSubtle,
        accentStripColor = if (hasResume) colors.coralPrimary else colors.blueInk,
        onClick = onStartOrResume,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            InkBadge(
                text = test.category.label,
                tone = if (test.isPyqPaper) InkBadgeTone.AMBER else InkBadgeTone.BLUE_INK,
            )
            if (hasResume) {
                InkBadge(text = "In Progress", tone = InkBadgeTone.AMBER)
            }
            if (latestScoreLabel != null) {
                InkBadge(text = latestScoreLabel, tone = InkBadgeTone.SUCCESS)
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = title,
            style = DishaTheme.typography.cardTitle,
            color = colors.inkPrimary,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "$questionCount Questions · $durationMinutes min · Marking: ${test.markingScheme.formattedSummary()}",
            style = DishaTheme.typography.bodySmall,
            color = colors.inkSecondary,
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Sections: ${test.sectionLabels.joinToString(" · ")}",
            style = DishaTheme.typography.badge,
            color = colors.inkTertiary,
        )
        Spacer(modifier = Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            SketchButton(
                text = if (hasResume) "Resume Test" else if (latestAttemptId != null) "Re-attempt" else "Start Test",
                leadingIcon = Icons.Rounded.PlayArrow,
                variant = if (hasResume) SketchButtonVariant.CORAL else SketchButtonVariant.PRIMARY,
                onClick = onStartOrResume,
                modifier = Modifier.weight(1f),
            )
            if (latestAttemptId != null) {
                SketchButton(
                    text = "Analysis",
                    variant = SketchButtonVariant.SECONDARY,
                    onClick = { onOpenResult(latestAttemptId) },
                )
            }
        }
    }
}
