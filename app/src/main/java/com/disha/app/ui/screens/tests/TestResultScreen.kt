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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.disha.app.domain.model.QuestionModel
import com.disha.app.domain.model.TestAttemptResult
import com.disha.app.domain.scoring.RpscScoringEngine
import com.disha.app.ui.designsystem.ChartBarEntry
import com.disha.app.ui.designsystem.DishaTheme
import com.disha.app.ui.designsystem.DoodleKind
import com.disha.app.ui.designsystem.HandDrawnDivider
import com.disha.app.ui.designsystem.IllustratedEmptyState
import com.disha.app.ui.designsystem.InkBadge
import com.disha.app.ui.designsystem.InkBadgeTone
import com.disha.app.ui.designsystem.NotebookSectionHeader
import com.disha.app.ui.designsystem.NotebookTab
import com.disha.app.ui.designsystem.PaperBackground
import com.disha.app.ui.designsystem.PaperPattern
import com.disha.app.ui.designsystem.SketchAccuracyBarChart
import com.disha.app.ui.designsystem.SketchButton
import com.disha.app.ui.designsystem.SketchButtonVariant
import com.disha.app.ui.designsystem.SketchCard
import com.disha.app.ui.designsystem.SketchIconButton
import com.disha.app.ui.state.DishaAppUiState
import java.util.Locale

private enum class SolutionFilter(val label: String) {
    ALL("All"),
    INCORRECT("Incorrect"),
    CORRECT("Correct"),
    UNATTEMPTED("Unattempted"),
    BOOKMARKED("Bookmarked"),
}

@Composable
fun TestResultScreen(
    attempt: TestAttemptResult?,
    state: DishaAppUiState,
    onBack: () -> Unit,
    onToggleBookmark: (String, Boolean) -> Unit,
    onAddToFlashcards: (QuestionModel) -> Unit,
) {
    val colors = DishaTheme.colors
    val lang = state.preferences.language
    var filter by remember { mutableStateOf(SolutionFilter.ALL) }

    PaperBackground(pattern = PaperPattern.RULED) {
        if (attempt == null) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.Center,
            ) {
                IllustratedEmptyState(
                    title = "Result not found",
                    description = "Return to Mock Tests or Progress to open a completed attempt.",
                    doodle = DoodleKind.OPEN_NOTEBOOK,
                    actionLabel = "Go Back",
                    onActionClick = onBack,
                )
            }
            return@PaperBackground
        }

        val questionsById = remember(state.questions) { state.questions.associateBy { it.id } }
        val subjectsById = remember(state.subjects) { state.subjects.associateBy { it.id } }
        val subjectBreakdown = remember(attempt, questionsById, subjectsById) {
            RpscScoringEngine.computeSubjectPerformance(
                attempts = listOf(attempt),
                questionsById = questionsById,
                subjectsById = subjectsById,
            )
        }

        val solutionItems = remember(attempt, questionsById, filter) {
            attempt.responses.mapNotNull { rec ->
                val q = questionsById[rec.questionId] ?: return@mapNotNull null
                val matches = when (filter) {
                    SolutionFilter.ALL -> true
                    SolutionFilter.INCORRECT -> rec.selectedOptionIndex != null && rec.selectedOptionIndex != q.correctIndex
                    SolutionFilter.CORRECT -> rec.selectedOptionIndex == q.correctIndex
                    SolutionFilter.UNATTEMPTED -> rec.selectedOptionIndex == null
                    SolutionFilter.BOOKMARKED -> q.isBookmarked
                }
                if (matches) q to rec else null
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    SketchIconButton(
                        icon = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        onClick = onBack,
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Test Performance & Solutions",
                            style = DishaTheme.typography.sectionHeader,
                            color = colors.inkPrimary,
                        )
                        Text(
                            text = attempt.testTitle,
                            style = DishaTheme.typography.bodySmall,
                            color = colors.inkSecondary,
                        )
                    }
                }
            }

            // Headline RPSC Score Card — Claude Dark Anchor + Todoist Circular Accuracy Gauge
            item {
                com.disha.app.ui.designsystem.EditorialDarkCard(seed = 811) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "NET RPSC SCORE",
                                style = DishaTheme.typography.badge,
                                color = colors.coralPrimary,
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "${RpscScoringEngine.formatScore(attempt.score)} / ${RpscScoringEngine.formatScore(attempt.maxScore)}",
                                style = DishaTheme.typography.displayTitle,
                                color = colors.onDarkAnchor,
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Attempted ${attempt.attempted}/${attempt.totalQuestions} · ${attempt.timeSpentSeconds / 60}m ${attempt.timeSpentSeconds % 60}s" +
                                    if (attempt.autoSubmitted) " · Auto-submitted" else "",
                                style = DishaTheme.typography.bodySmall,
                                color = colors.onDarkAnchorMuted,
                            )
                        }
                        com.disha.app.ui.designsystem.SketchGoalRing(
                            progress = (attempt.accuracyPercent / 100.0).toFloat(),
                            centerValue = "${attempt.accuracyPercent.toInt()}%",
                            centerSubtitle = "accuracy",
                            ringColor = if (attempt.accuracyPercent >= 70.0) colors.successGreen else colors.coralPrimary,
                            trackColor = colors.darkAnchorStroke,
                            textColor = colors.onDarkAnchor,
                            subTextColor = colors.onDarkAnchorMuted,
                            sizeDp = 82.dp,
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    HandDrawnDivider(color = colors.darkAnchorStroke, seed = 812)
                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        InkBadge(text = "Correct: ${attempt.correct}", tone = InkBadgeTone.SUCCESS)
                        InkBadge(text = "Wrong: ${attempt.incorrect}", tone = InkBadgeTone.DANGER)
                        InkBadge(text = "Skipped: ${attempt.unanswered}", tone = InkBadgeTone.DARK_ON_CHARCOAL)
                    }
                }
            }

            // Subject-wise Breakdown Chart
            if (subjectBreakdown.isNotEmpty()) {
                item {
                    NotebookSectionHeader(
                        title = "Subject Breakdown",
                        annotation = "Computed directly from your responses",
                        underlineColor = colors.successGreen,
                    )
                }
                item {
                    SketchCard(seed = 815) {
                        SketchAccuracyBarChart(
                            entries = subjectBreakdown.map { sp ->
                                ChartBarEntry(
                                    label = sp.subjectName,
                                    valuePercent = sp.accuracyPercent,
                                    detail = "${sp.correct}/${sp.attempted} · ${RpscScoringEngine.formatScore(sp.score)}m",
                                )
                            }
                        )
                    }
                }
            }

            // Detailed Solutions Filter Header
            item {
                NotebookSectionHeader(
                    title = "Detailed Solutions",
                    annotation = "Review mistakes & convert weak items to flashcards",
                    underlineColor = colors.amberHighlight,
                )
            }

            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    SolutionFilter.entries.forEach { sf ->
                        NotebookTab(
                            label = sf.label,
                            selected = filter == sf,
                            onClick = { filter = sf },
                        )
                    }
                }
            }

            if (solutionItems.isEmpty()) {
                item {
                    IllustratedEmptyState(
                        title = "No questions in '${filter.label}'",
                        description = "Switch solution filter tabs above to inspect other responses.",
                        doodle = DoodleKind.OPEN_NOTEBOOK,
                    )
                }
            } else {
                itemsIndexed(solutionItems, key = { _, pair -> pair.first.id }) { index, (question, rec) ->
                    val options = question.options(lang)
                    val userIdx = rec.selectedOptionIndex
                    val statusBadge = when {
                        userIdx == null -> "Unattempted (0.00)" to InkBadgeTone.NEUTRAL
                        userIdx == question.correctIndex -> "Correct (+2.00)" to InkBadgeTone.SUCCESS
                        else -> "Incorrect (-0.67)" to InkBadgeTone.DANGER
                    }

                    SketchCard(seed = question.id.hashCode()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                InkBadge(text = "Q${index + 1}", tone = InkBadgeTone.BLUE_INK)
                                InkBadge(text = statusBadge.first, tone = statusBadge.second)
                            }
                            SketchIconButton(
                                icon = if (question.isBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                                contentDescription = "Bookmark question",
                                selected = question.isBookmarked,
                                onClick = { onToggleBookmark(question.id, question.isBookmarked) },
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = question.stem(lang),
                            style = DishaTheme.typography.questionStem,
                            color = colors.inkPrimary,
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Correct Answer: (${'A' + question.correctIndex}) ${options.getOrElse(question.correctIndex) { "" }}",
                            style = DishaTheme.typography.label,
                            color = colors.successGreen,
                        )
                        if (userIdx != null && userIdx != question.correctIndex) {
                            Text(
                                text = "Your Choice: (${'A' + userIdx}) ${options.getOrElse(userIdx) { "" }}",
                                style = DishaTheme.typography.label,
                                color = colors.correctionRed,
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        HandDrawnDivider(seed = index + 40)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = question.explanation(lang),
                            style = DishaTheme.typography.bodySmall,
                            color = colors.inkSecondary,
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        SketchButton(
                            text = "+ Save as Revision Flashcard",
                            variant = SketchButtonVariant.GHOST,
                            onClick = { onAddToFlashcards(question) },
                        )
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}
