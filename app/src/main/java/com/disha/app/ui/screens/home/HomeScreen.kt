package com.disha.app.ui.screens.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.HistoryEdu
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.disha.app.BuildConfig
import com.disha.app.data.ads.AdPolicyManager
import com.disha.app.data.ads.AppSurface
import com.disha.app.ui.designsystem.ChapterCard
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

@Composable
fun HomeScreen(
    state: DishaAppUiState,
    adPolicyManager: AdPolicyManager,
    onOpenExams: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenProfile: () -> Unit,
    onStartTest: (String) -> Unit,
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
    val pyqPaper = state.mockTests.firstOrNull { it.isPyqPaper }
    val bookmarkedCount = state.questions.count { it.isBookmarked }
    val recentNotes = state.notes.take(2)
    val recommendedChapters = state.chapters.take(3)
    val chapterAccMap = state.chapterPerformances.associateBy { it.chapterId }

    PaperBackground(pattern = PaperPattern.RULED, showMarginLine = true) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            // 1. Anthropic-style Editorial Masthead with Disha Radial Brand Mark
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
                                text = "DISHA · ACADEMIC NOTEBOOK",
                                style = DishaTheme.typography.badge,
                                color = colors.coralPrimary,
                            )
                            Text(
                                text = "$greeting, ${state.preferences.displayName}",
                                style = DishaTheme.typography.displayTitle,
                                color = colors.inkPrimary,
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

            // 2. Claude-inspired Dark Charcoal Anchor Hero with Todoist/Looseleaf Circular Goal Ring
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
                                    "Ready for your first quiz today"
                                } else {
                                    "${state.attempts.size} completed · ${String.format(Locale.US, "%.1f", state.overallAccuracyPercent)}% accuracy"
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
                        if (primaryTestId != null) {
                            SketchButton(
                                text = if (draftTest != null) "Resume Test" else "Start Daily Quiz",
                                leadingIcon = Icons.Rounded.PlayArrow,
                                variant = SketchButtonVariant.CORAL,
                                onClick = { onStartTest(primaryTestId) },
                                modifier = Modifier.weight(1.3f),
                            )
                        }
                        SketchButton(
                            text = "Switch Exam",
                            variant = SketchButtonVariant.SECONDARY,
                            onClick = onOpenExams,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            // 3. Notion / Todoist 2x2 Pastel Tinted Study Desk Grid
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        if (draftTest != null) {
                            val snap = activeDraft!!
                            TintedActionTile(
                                title = "Continue Mock",
                                subtitle = "Q${snap.currentQuestionIndex + 1} · ${snap.remainingSeconds / 60}m left",
                                badge = "Resume",
                                icon = Icons.Rounded.PlayArrow,
                                tintBackground = colors.tintPeach,
                                accentColor = colors.coralPrimary,
                                onClick = { onStartTest(draftTest.id) },
                                modifier = Modifier.weight(1f),
                            )
                        } else if (dailyQuiz != null) {
                            TintedActionTile(
                                title = "Daily GK Quiz",
                                subtitle = "${dailyQuiz.questionIds.size} Qs · ${dailyQuiz.durationMinutes} min",
                                badge = "Today",
                                icon = Icons.Rounded.Quiz,
                                tintBackground = colors.tintMint,
                                accentColor = colors.successGreen,
                                onClick = { onStartTest(dailyQuiz.id) },
                                modifier = Modifier.weight(1f),
                            )
                        }

                        TintedActionTile(
                            title = "Flashcards",
                            subtitle = "SM-2 active recall",
                            badge = "${state.dueFlashcards.size} Due",
                            icon = Icons.Rounded.Style,
                            tintBackground = colors.tintLavender,
                            accentColor = colors.reviewIndigo,
                            onClick = onOpenFlashcards,
                            modifier = Modifier.weight(1f),
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        TintedActionTile(
                            title = "Rajasthan PYQs",
                            subtitle = "${state.questions.count { it.isPyq }} exam-tagged Qs",
                            badge = "2018–2023",
                            icon = Icons.Rounded.HistoryEdu,
                            tintBackground = colors.tintSky,
                            accentColor = colors.blueInk,
                            onClick = {
                                if (pyqPaper != null) onStartTest(pyqPaper.id)
                                else state.chapters.firstOrNull()?.let { onOpenPracticeChapter(it.id) }
                            },
                            modifier = Modifier.weight(1f),
                        )
                        TintedActionTile(
                            title = "Saved Bank",
                            subtitle = "Revise tough Qs",
                            badge = "$bookmarkedCount Saved",
                            icon = Icons.Rounded.Bookmark,
                            tintBackground = colors.tintButter,
                            accentColor = colors.coralPrimary,
                            onClick = onOpenBookmarkedPractice,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            // 4. Recommended Practice Chapters
            item {
                NotebookSectionHeader(
                    title = "Recommended Practice",
                    annotation = "PYQs woven into every chapter",
                    actionLabel = "Analytics →",
                    onActionClick = onOpenAnalytics,
                    underlineColor = colors.coralPrimary,
                )
            }

            items(recommendedChapters, key = { it.id }) { chapter ->
                val chQuestions = state.questions.filter { it.chapterId == chapter.id }
                val chPyqs = chQuestions.count { it.isPyq }
                val acc = chapterAccMap[chapter.id]?.accuracyPercent
                val matchingNote = state.notes.firstOrNull { it.chapterId == chapter.id }
                ChapterCard(
                    title = chapter.localizedName(lang),
                    topicSummary = chapter.topics.joinToString(" · "),
                    questionCount = chQuestions.size,
                    pyqCount = chPyqs,
                    accuracyPercent = acc,
                    onPracticeClick = { onOpenPracticeChapter(chapter.id) },
                    onNotesClick = matchingNote?.let { note -> { onOpenNote(note.id) } },
                )
            }

            // 5. Continue Reading Notes
            if (recentNotes.isNotEmpty()) {
                item {
                    NotebookSectionHeader(
                        title = "Continue Reading Notes",
                        annotation = "Offline bilingual study pages",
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
                                )
                                Text(
                                    text = "${note.topic} · ${(note.readingProgress * 100).toInt()}% read",
                                    style = DishaTheme.typography.bodySmall,
                                    color = colors.inkSecondary,
                                )
                            }
                            InkBadge(text = "Offline", tone = InkBadgeTone.SUCCESS)
                        }
                    }
                }
            }

            // 6. Official Exam Update Banner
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

            // Non-intrusive AdMob Banner Slot (strictly gated by AdPolicyManager)
            if (adPolicyManager.isBannerAllowed(AppSurface.HOME)) {
                item {
                    NotebookAdBannerPlaceholder(
                        surfaceLabel = "Home Study Desk",
                        adUnitId = BuildConfig.ADMOB_BANNER_UNIT_ID,
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }
}

@Composable
fun NotebookAdBannerPlaceholder(
    surfaceLabel: String,
    adUnitId: String,
    modifier: Modifier = Modifier,
) {
    val colors = DishaTheme.colors
    SketchCard(
        modifier = modifier.fillMaxWidth(),
        seed = surfaceLabel.hashCode(),
        backgroundColor = colors.paperParchment,
        borderColor = colors.inkStrokeSubtle,
        elevated = false,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Sponsored · Minimal Study Support",
                    style = DishaTheme.typography.badge,
                    color = colors.inkSecondary,
                )
                Text(
                    text = "AdMob Banner ($surfaceLabel) — Never shown during Tests, Notes, or Flashcards",
                    style = DishaTheme.typography.bodySmall,
                    color = colors.inkTertiary,
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            InkBadge(text = if (adUnitId.contains("3940256099942544")) "Test Ad" else "Ad", tone = InkBadgeTone.NEUTRAL)
        }
    }
}
