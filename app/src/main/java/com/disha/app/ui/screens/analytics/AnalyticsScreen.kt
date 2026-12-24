package com.disha.app.ui.screens.analytics

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.disha.app.domain.scoring.RpscScoringEngine
import com.disha.app.ui.designsystem.ChartBarEntry
import com.disha.app.ui.designsystem.DishaTheme
import com.disha.app.ui.designsystem.DoodleKind
import com.disha.app.ui.designsystem.HandDrawnDivider
import com.disha.app.ui.designsystem.IllustratedEmptyState
import com.disha.app.ui.designsystem.InkBadge
import com.disha.app.ui.designsystem.InkBadgeTone
import com.disha.app.ui.designsystem.NotebookSectionHeader
import com.disha.app.ui.designsystem.PaperBackground
import com.disha.app.ui.designsystem.PaperPattern
import com.disha.app.ui.designsystem.SketchAccuracyBarChart
import com.disha.app.ui.designsystem.SketchButton
import com.disha.app.ui.designsystem.SketchButtonVariant
import com.disha.app.ui.designsystem.SketchCard
import com.disha.app.ui.designsystem.SketchScoreTrendChart
import com.disha.app.ui.designsystem.TrendPoint
import com.disha.app.ui.state.DishaAppUiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Preparation Progress & Analytics Dashboard.
 * Strictly grounded in real persisted attempts — NEVER displays fabricated ranks or fake statistics.
 */
@Composable
fun AnalyticsScreen(
    state: DishaAppUiState,
    onOpenAttemptResult: (String) -> Unit,
    onPracticeWeakChapter: (String) -> Unit,
    onStartFirstTest: () -> Unit,
) {
    val colors = DishaTheme.colors
    val dateFormat = SimpleDateFormat("dd MMM", Locale.US)

    PaperBackground(pattern = PaperPattern.RULED) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item {
                NotebookSectionHeader(
                    title = "Progress & Analytics",
                    annotation = "100% real data from your completed attempts",
                    underlineColor = colors.successGreen,
                )
            }

            if (state.attempts.isEmpty()) {
                item {
                    IllustratedEmptyState(
                        title = "Your preparation notebook is fresh",
                        description = "Complete your first Daily Quiz, Chapter Practice, or Mock Test to unlock honest score trends, subject accuracy, time analysis, and weak-topic diagnostics.",
                        doodle = DoodleKind.COMPASS_PEN,
                        actionLabel = "Take Your First Mock Test",
                        onActionClick = onStartFirstTest,
                    )
                }
                item { Spacer(modifier = Modifier.height(12.dp)) }
                return@LazyColumn
            }

            val totalAttempted = state.attempts.sumOf { it.attempted }
            val totalIncorrect = state.attempts.sumOf { it.incorrect }
            val totalTimeSec = state.attempts.sumOf { it.timeSpentSeconds }
            val avgSecPerQ = if (totalAttempted == 0) 0 else totalTimeSec / totalAttempted
            val bestAttempt = state.attempts.maxByOrNull { it.score }

            // Summary KPI Editorial Hero + Pastel Telemetry Strip
            item {
                com.disha.app.ui.designsystem.EditorialDarkCard(seed = 401) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "OVERALL PREPARATION READINESS",
                                style = DishaTheme.typography.badge,
                                color = colors.coralPrimary,
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "${state.attempts.size} Completed Sessions",
                                style = DishaTheme.typography.sectionHeader,
                                color = colors.onDarkAnchor,
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "$totalAttempted total Qs attempted · ${avgSecPerQ}s avg pace",
                                style = DishaTheme.typography.bodySmall,
                                color = colors.onDarkAnchorMuted,
                            )
                        }
                        com.disha.app.ui.designsystem.SketchGoalRing(
                            progress = (state.overallAccuracyPercent / 100.0).toFloat(),
                            centerValue = "${state.overallAccuracyPercent.toInt()}%",
                            centerSubtitle = "accuracy",
                            ringColor = colors.coralPrimary,
                            trackColor = colors.darkAnchorStroke,
                            textColor = colors.onDarkAnchor,
                            subTextColor = colors.onDarkAnchorMuted,
                            sizeDp = 82.dp,
                        )
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    SketchCard(
                        modifier = Modifier.weight(1f),
                        seed = 402,
                        backgroundColor = colors.tintMint,
                        borderColor = colors.successGreen.copy(alpha = 0.4f),
                        contentPadding = PaddingValues(14.dp),
                    ) {
                        Text("Best Net Score", style = DishaTheme.typography.badge, color = colors.successGreen)
                        Text(
                            text = bestAttempt?.let { RpscScoringEngine.formatScore(it.score) } ?: "0.00",
                            style = DishaTheme.typography.displayTitle,
                            color = colors.inkPrimary,
                        )
                        Text(
                            text = "of ${bestAttempt?.let { RpscScoringEngine.formatScore(it.maxScore) } ?: "0"} marks",
                            style = DishaTheme.typography.badge,
                            color = colors.inkSecondary,
                        )
                    }
                    SketchCard(
                        modifier = Modifier.weight(1f),
                        seed = 403,
                        backgroundColor = colors.tintSky,
                        borderColor = colors.blueInk.copy(alpha = 0.4f),
                        contentPadding = PaddingValues(14.dp),
                    ) {
                        Text("Average Pace", style = DishaTheme.typography.badge, color = colors.blueInk)
                        Text(
                            text = "${avgSecPerQ}s",
                            style = DishaTheme.typography.displayTitle,
                            color = colors.inkPrimary,
                        )
                        Text("per attempted Q", style = DishaTheme.typography.badge, color = colors.inkSecondary)
                    }
                }
            }

            // Score Trend Chart
            item {
                NotebookSectionHeader(
                    title = "Score Trend",
                    annotation = "Chronological RPSC net marks",
                    underlineColor = colors.blueInk,
                )
            }
            item {
                val chronological = state.attempts.take(7).reversed()
                SketchCard(seed = 410) {
                    SketchScoreTrendChart(
                        points = chronological.mapIndexed { idx, att ->
                            TrendPoint(
                                label = "#${idx + 1} (${dateFormat.format(Date(att.completedAtMillis))})",
                                value = att.score.coerceAtLeast(0.0),
                                maxValue = att.maxScore.coerceAtLeast(1.0),
                            )
                        }
                    )
                }
            }

            // Subject-wise Accuracy Chart
            if (state.subjectPerformances.isNotEmpty()) {
                item {
                    NotebookSectionHeader(
                        title = "Subject-Wise Accuracy",
                        annotation = "Green ≥75% · Amber 50–74% · Red <50%",
                        underlineColor = colors.amberHighlight,
                    )
                }
                item {
                    SketchCard(seed = 420) {
                        SketchAccuracyBarChart(
                            entries = state.subjectPerformances.map { sp ->
                                ChartBarEntry(
                                    label = sp.subjectName,
                                    valuePercent = sp.accuracyPercent,
                                    detail = "${sp.correct}/${sp.attempted}",
                                )
                            }
                        )
                    }
                }
            }

            // Weak & Strong Chapters + Actionable Suggestions
            val weakChapters = state.chapterPerformances.filter { it.accuracyPercent < 70.0 }.take(3)
            val strongChapters = state.chapterPerformances.filter { it.accuracyPercent >= 75.0 }.sortedByDescending { it.accuracyPercent }.take(3)

            item {
                NotebookSectionHeader(
                    title = "Actionable Insights",
                    annotation = "Deterministic study diagnostics",
                    underlineColor = colors.correctionRed,
                )
            }
            item {
                SketchCard(seed = 430, backgroundColor = colors.paperHighlight) {
                    val negativeLost = RpscScoringEngine.roundToTwoDecimals(totalIncorrect * (2.0 / 3.0))
                    Text(
                        text = "• Negative Marking Impact: You lost ${RpscScoringEngine.formatScore(negativeLost)} marks across $totalIncorrect wrong responses. Skipping uncertain questions preserves +0.67 per avoided guess.",
                        style = DishaTheme.typography.bodySmall,
                        color = colors.inkPrimary,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    if (weakChapters.isNotEmpty()) {
                        Text(
                            text = "• Priority Revision: Focus on ${weakChapters.joinToString(", ") { it.chapterName }} where accuracy is below 70%.",
                            style = DishaTheme.typography.bodySmall,
                            color = colors.inkPrimary,
                        )
                    } else if (strongChapters.isNotEmpty()) {
                        Text(
                            text = "• Strong Hold: Consistently strong performance in ${strongChapters.joinToString(", ") { it.chapterName }}.",
                            style = DishaTheme.typography.bodySmall,
                            color = colors.successGreen,
                        )
                    }
                }
            }

            if (weakChapters.isNotEmpty()) {
                items(weakChapters, key = { "weak_${it.chapterId}" }) { wc ->
                    SketchCard(
                        seed = wc.chapterId.hashCode(),
                        borderColor = colors.correctionRed,
                        contentPadding = PaddingValues(14.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                InkBadge(text = "Weak Topic · ${wc.accuracyPercent.toInt()}%", tone = InkBadgeTone.DANGER)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = wc.chapterName,
                                    style = DishaTheme.typography.cardTitle,
                                    color = colors.inkPrimary,
                                )
                                Text(
                                    text = "${wc.correct} correct out of ${wc.attempted} attempted",
                                    style = DishaTheme.typography.bodySmall,
                                    color = colors.inkSecondary,
                                )
                            }
                            SketchButton(
                                text = "Drill",
                                variant = SketchButtonVariant.ACCENT,
                                onClick = { onPracticeWeakChapter(wc.chapterId) },
                            )
                        }
                    }
                }
            }

            // Historical Test Attempts
            item {
                NotebookSectionHeader(
                    title = "Test & Practice History",
                    annotation = "Tap any entry to inspect detailed solutions",
                    underlineColor = colors.blueInk,
                )
            }

            items(state.attempts, key = { it.attemptId }) { attempt ->
                SketchCard(
                    seed = attempt.attemptId.hashCode(),
                    onClick = { onOpenAttemptResult(attempt.attemptId) },
                    contentPadding = PaddingValues(14.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = attempt.testTitle,
                                style = DishaTheme.typography.cardTitle,
                                color = colors.inkPrimary,
                            )
                            Text(
                                text = "${dateFormat.format(Date(attempt.completedAtMillis))} · ${attempt.correct}✓ ${attempt.incorrect}✗ ${attempt.unanswered}–",
                                style = DishaTheme.typography.bodySmall,
                                color = colors.inkSecondary,
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "${RpscScoringEngine.formatScore(attempt.score)}/${RpscScoringEngine.formatScore(attempt.maxScore)}",
                                style = DishaTheme.typography.tabularNumber,
                                color = colors.blueInk,
                            )
                            Text(
                                text = "${String.format(Locale.US, "%.1f", attempt.accuracyPercent)}% acc",
                                style = DishaTheme.typography.badge,
                                color = colors.inkSecondary,
                            )
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }
}
