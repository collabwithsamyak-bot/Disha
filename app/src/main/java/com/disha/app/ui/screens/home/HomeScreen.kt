package com.disha.app.ui.screens.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Assignment
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.disha.app.data.ads.AdPolicyManager
import com.disha.app.data.ads.AppSurface
import com.disha.app.domain.model.StudyCurriculumCatalog
import com.disha.app.ui.components.AdMobBannerBar
import com.disha.app.ui.designsystem.DishaBrandMark
import com.disha.app.ui.designsystem.DishaTheme
import com.disha.app.ui.designsystem.EditorialDarkCard
import com.disha.app.ui.designsystem.HandDrawnDivider
import com.disha.app.ui.designsystem.InkBadge
import com.disha.app.ui.designsystem.InkBadgeTone
import com.disha.app.ui.designsystem.NotebookSectionHeader
import com.disha.app.ui.designsystem.PaperBackground
import com.disha.app.ui.designsystem.PaperPattern
import com.disha.app.ui.designsystem.SketchButton
import com.disha.app.ui.designsystem.SketchButtonVariant
import com.disha.app.ui.designsystem.SketchCard
import com.disha.app.ui.designsystem.SketchGoalRing
import com.disha.app.ui.designsystem.SketchIconButton
import com.disha.app.ui.designsystem.TintedActionTile
import com.disha.app.ui.state.DishaAppUiState
import java.util.Calendar
import java.util.Locale

/**
 * Clean Testbook-style Home Dashboard with quick-access cards:
 * Continue Learning, Daily Quiz, Full Mock Tests, Subject-wise Practice (6 Rajasthan pillars),
 * Saved/Bookmarks, and Flashcards — plus a policy-safe bottom AdMob Banner.
 */
@Composable
fun HomeScreen(
    state: DishaAppUiState,
    adPolicyManager: AdPolicyManager,
    onOpenExams: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenProfile: () -> Unit,
    onStartTest: (String) -> Unit,
    onOpenTests: () -> Unit,
    onOpenPracticePillar: (String) -> Unit,
    onOpenPracticeChapter: (String) -> Unit,
    onOpenBookmarkedPractice: () -> Unit,
    onOpenFlashcards: () -> Unit,
    onOpenNote: (String) -> Unit,
    onOpenAnalytics: () -> Unit,
) {
    val colors = DishaTheme.colors
    val lang = state.preferences.language
    val exam = state.selectedExam
    val greeting = when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
        in 4..11 -> "Good morning"
        in 12..16 -> "Good afternoon"
        else -> "Good evening"
    }

    val dailyProgress = if (state.preferences.dailyQuestionTarget <= 0) {
        0f
    } else {
        (state.preferences.questionsPracticedToday.toFloat() / state.preferences.dailyQuestionTarget.toFloat()).coerceIn(0f, 1f)
    }

    val activeDraft = state.inProgressTests.maxByOrNull { it.updatedAtMillis }
    val draftTest = activeDraft?.let { snap -> state.mockTests.firstOrNull { it.id == snap.testId } }
    val dailyQuiz = state.mockTests.firstOrNull { it.id == "test-daily-quiz" } ?: state.mockTests.firstOrNull()
    val bookmarkedCount = state.questions.count { it.isBookmarked }
    val recentNotes = state.notes.filter { !it.isPersonalNote }.take(2)
    val subjectRows = StudyCurriculumCatalog.pillars.chunked(2)

    PaperBackground(pattern = PaperPattern.RULED, showMarginLine = true) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            // 1. Editorial Masthead
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        DishaBrandMark()
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "DISHA · RAJASTHAN EXAM PREP",
                                style = DishaTheme.typography.badge,
                                color = colors.coralPrimary,
                            )
                            Text(
                                text = "$greeting, ${state.preferences.displayName}",
                                style = DishaTheme.typography.displayTitle,
                                color = colors.inkPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SketchIconButton(
                            icon = Icons.Rounded.Search,
                            contentDescription = "Global search",
                            onClick = onOpenSearch,
                        )
                        SketchIconButton(
                            icon = Icons.Rounded.Person,
                            contentDescription = "Profile and settings",
                            onClick = onOpenProfile,
                        )
                    }
                }
            }

            // 2. Continue Learning Hero Card + Daily Goal Ring
            item {
                EditorialDarkCard(seed = 11) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                InkBadge(
                                    text = "${state.preferences.currentStreakDays}d streak",
                                    tone = InkBadgeTone.DARK_ON_CHARCOAL,
                                )
                                InkBadge(
                                    text = exam?.markingScheme?.formattedSummary() ?: "+2.0 / -2/3",
                                    tone = InkBadgeTone.DARK_ON_CHARCOAL,
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = exam?.nameEn ?: "RPSC RAS Prelims",
                                style = DishaTheme.typography.sectionHeader,
                                color = colors.onDarkAnchor,
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = if (state.attempts.isEmpty()) {
                                    "Pick up right where you left off"
                                } else {
                                    "${state.attempts.size} sessions · ${String.format(Locale.US, "%.1f", state.overallAccuracyPercent)}% accuracy"
                                },
                                style = DishaTheme.typography.bodySmall,
                                color = colors.onDarkAnchorMuted,
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        SketchGoalRing(
                            progress = dailyProgress,
                            centerValue = "${state.preferences.questionsPracticedToday}/${state.preferences.dailyQuestionTarget}",
                            centerSubtitle = "daily Qs",
                            ringColor = colors.coralPrimary,
                            trackColor = colors.darkAnchorStroke,
                            textColor = colors.onDarkAnchor,
                            subTextColor = colors.onDarkAnchorMuted,
                            sizeDp = 86.dp,
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    HandDrawnDivider(color = colors.darkAnchorStroke, seed = 23)
                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        val primaryTestId = draftTest?.id ?: dailyQuiz?.id
                        SketchButton(
                            text = if (draftTest != null) "Continue Learning" else "Start Daily Quiz",
                            leadingIcon = Icons.Rounded.PlayArrow,
                            variant = SketchButtonVariant.CORAL,
                            onClick = {
                                if (primaryTestId != null) onStartTest(primaryTestId)
                                else onOpenPracticePillar("bhugol")
                            },
                            modifier = Modifier.weight(1.3f),
                        )
                        SketchButton(
                            text = "Switch Exam",
                            variant = SketchButtonVariant.SECONDARY,
                            onClick = onOpenExams,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            // 3. Quick-Access 2x2 Study Dashboard (Daily Quiz · Full Mock Tests · Flashcards · Saved)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        TintedActionTile(
                            title = "Daily Quiz",
                            subtitle = "Quick GK & Polity sprint",
                            badge = "Today",
                            icon = Icons.Rounded.Quiz,
                            tintBackground = colors.tintMint,
                            accentColor = colors.successGreen,
                            onClick = {
                                if (dailyQuiz != null) onStartTest(dailyQuiz.id)
                                else onOpenPracticePillar("samanya-gyan")
                            },
                            modifier = Modifier.weight(1f),
                        )
                        TintedActionTile(
                            title = "Full Mock Tests",
                            subtitle = "RPSC & RSSB exam pattern",
                            badge = "Ad-Free",
                            icon = Icons.Rounded.Assignment,
                            tintBackground = colors.tintSky,
                            accentColor = colors.blueInk,
                            onClick = onOpenTests,
                            modifier = Modifier.weight(1f),
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        TintedActionTile(
                            title = "Flashcards",
                            subtitle = "SM-2 topic decks",
                            badge = "Active Recall",
                            icon = Icons.Rounded.Style,
                            tintBackground = colors.tintLavender,
                            accentColor = colors.reviewIndigo,
                            onClick = onOpenFlashcards,
                            modifier = Modifier.weight(1f),
                        )
                        TintedActionTile(
                            title = "Saved Bank",
                            subtitle = if (bookmarkedCount > 0) "$bookmarkedCount saved questions" else "Bookmark tough Qs",
                            badge = "Revise",
                            icon = Icons.Rounded.Bookmark,
                            tintBackground = colors.tintButter,
                            accentColor = colors.coralPrimary,
                            onClick = onOpenBookmarkedPractice,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            // 4. Subject-wise Practice Shortcuts (6 Clean Rajasthan Pillars)
            item {
                NotebookSectionHeader(
                    title = "Subject-wise Practice",
                    annotation = "Structured topics with Hindi + English व्याख्या",
                    actionLabel = "Analytics →",
                    onActionClick = onOpenAnalytics,
                    underlineColor = colors.coralPrimary,
                )
            }

            items(subjectRows, key = { row -> row.joinToString("_") { it.id } }) { rowPillars ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    rowPillars.forEach { pillar ->
                        SketchCard(
                            seed = pillar.id.hashCode(),
                            backgroundColor = colors.paperSurface,
                            onClick = { onOpenPracticePillar(pillar.id) },
                            contentPadding = PaddingValues(14.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(
                                imageVector = pillar.icon,
                                contentDescription = pillar.titleEn,
                                tint = colors.coralPrimary,
                                modifier = Modifier.size(24.dp),
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = pillar.titleHi,
                                style = DishaTheme.typography.cardTitle,
                                color = colors.inkPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = pillar.titleEn,
                                style = DishaTheme.typography.bodySmall,
                                color = colors.inkSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    if (rowPillars.size == 1) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }

            // 5. Continue Reading Notes
            if (recentNotes.isNotEmpty()) {
                item {
                    NotebookSectionHeader(
                        title = "Continue Reading Notes",
                        annotation = "Ad-free offline study pages",
                        underlineColor = colors.blueInk,
                    )
                }
                items(recentNotes, key = { it.id }) { note ->
                    SketchCard(
                        seed = note.id.hashCode(),
                        backgroundColor = colors.paperSurface,
                        onClick = { onOpenNote(note.id) },
                        contentPadding = PaddingValues(14.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = note.localizedTitle(lang),
                                    style = DishaTheme.typography.cardTitle,
                                    color = colors.inkPrimary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "${(note.readingProgress * 100).toInt()}% read · Offline ready",
                                    style = DishaTheme.typography.bodySmall,
                                    color = colors.inkSecondary,
                                )
                            }
                            InkBadge(text = "Read", tone = InkBadgeTone.BLUE_INK)
                        }
                    }
                }
            }

            // 6. Official Exam Brief
            if (exam != null) {
                item {
                    NotebookSectionHeader(
                        title = "Official Exam Brief",
                        annotation = exam.conductingBody,
                        underlineColor = colors.correctionRed,
                    )
                }
                item {
                    SketchCard(
                        seed = 81,
                        backgroundColor = colors.paperParchment,
                        borderColor = colors.inkStrokeSubtle,
                        accentStripColor = colors.coralPrimary,
                    ) {
                        Text(
                            text = exam.latestUpdate,
                            style = DishaTheme.typography.body,
                            color = colors.inkPrimary,
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Blueprint: ${exam.totalQuestions} Qs · ${exam.totalMarks.toInt()} Marks · ${exam.durationMinutes} min",
                            style = DishaTheme.typography.bodySmall,
                            color = colors.inkSecondary,
                        )
                    }
                }
            }

            // Policy-Safe Real AdMob Banner Slot (strictly gated by AdPolicyManager)
            if (adPolicyManager.isBannerAllowed(AppSurface.HOME)) {
                item {
                    AdMobBannerBar()
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }
}
