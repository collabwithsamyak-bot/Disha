package com.disha.app.ui.screens.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Assignment
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.disha.app.data.ads.AdPolicyManager
import com.disha.app.data.ads.AppSurface
import com.disha.app.domain.model.StudyCurriculumCatalog
import com.disha.app.domain.model.StudyLanguage
import com.disha.app.ui.components.AdMobBannerBar
import com.disha.app.ui.components.AdMobNativeFeedCard
import com.disha.app.ui.components.RewardedFocusPassCard
import com.disha.app.ui.designsystem.DishaBrandMark
import com.disha.app.ui.designsystem.DishaTheme
import com.disha.app.ui.designsystem.EditorialDarkCard
import com.disha.app.ui.designsystem.HandDrawnDivider
import com.disha.app.ui.designsystem.InkBadge
import com.disha.app.ui.designsystem.InkBadgeTone
import com.disha.app.ui.designsystem.LanguageSegmentedToggle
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
 * Looseleaf Academic Notebook Home Dashboard with quick-access cards:
 * Continue Learning, Daily Quiz, Full Mock Tests, Subject-wise Practice (6 Rajasthan pillars),
 * Saved/Bookmarks, Optional 2-Hour Ad-Free Rewarded Focus Pass, Native feed card, and Adaptive Banner.
 */
@Composable
fun HomeScreen(
    state: DishaAppUiState,
    adPolicyManager: AdPolicyManager,
    onOpenExams: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenProfile: () -> Unit,
    onStartTest: (String, Int?) -> Unit,
    onOpenTests: () -> Unit,
    onOpenPracticePillar: (String) -> Unit,
    onOpenPracticeChapter: (String) -> Unit,
    onOpenBookmarkedPractice: () -> Unit,
    onOpenFlashcards: () -> Unit,
    onOpenNote: (String) -> Unit,
    onOpenAnalytics: () -> Unit,
    onSetLanguage: (StudyLanguage) -> Unit = {},
    onUnlockAdFreePass: () -> Unit = {},
) {
    val colors = DishaTheme.colors
    val lang = state.preferences.language
    val exam = state.selectedExam
    val adFreeUntil by adPolicyManager.adFreeUntilMillis.collectAsStateWithLifecycle()
    val nowMs = System.currentTimeMillis()
    val isAdFree = adFreeUntil > nowMs
    val greeting = when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
        in 4..11 -> "Good morning"
        in 12..16 -> "Good afternoon"
        else -> "Good evening"
    }

    val dailyTarget = state.preferences.dailyQuestionTarget.coerceIn(10, 50)
    val dailyProgress = if (dailyTarget <= 0) {
        0f
    } else {
        (state.preferences.questionsPracticedToday.toFloat() / dailyTarget.toFloat()).coerceIn(0f, 1f)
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
            verticalArrangement = Arrangement.spacedBy(16.dp),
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
                                text = "DISHA · RAJASTHAN GK",
                                style = DishaTheme.typography.badge,
                                color = colors.coralPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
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

            // 1b. Persistent Study Language Switcher (Default: हिन्दी)
            item {
                LanguageSegmentedToggle(
                    selected = lang,
                    onSelect = onSetLanguage,
                )
            }

            // 2. "Today's One Thing" Hero Card + Identity Habit Framing + Goal-Gradient Ring
            item {
                val cal = Calendar.getInstance()
                val isMonday = cal.get(Calendar.DAY_OF_WEEK) == Calendar.MONDAY
                val identityLabel = when (exam?.id) {
                    "rpsc-ras" -> "Consistent RAS Aspirant"
                    "rpsc-si" -> "Focused SI Aspirant"
                    "rssb-cet", "rssb-cet-12th" -> "Focused CET Scholar"
                    "raj-patwar" -> "Disciplined Patwar Aspirant"
                    "rssb-vdo" -> "Committed VDO Aspirant"
                    "reet", "raj-3rd-grade", "rpsc-2nd-grade", "rpsc-lecturer" -> "Dedicated Teaching Aspirant"
                    "rpsc-eo-ro" -> "Focused EO/RO Aspirant"
                    "rssb-jr-accountant" -> "Focused Accounts Aspirant"
                    "rssb-ldc" -> "Consistent LDC Aspirant"
                    "rssb-forest-guard" -> "Dedicated Forest Aspirant"
                    "raj-police" -> "Disciplined Police Aspirant"
                    "rssb-ia" -> "Focused IT Aspirant"
                    else -> "Consistent Rajasthan Aspirant"
                }
                val dueCount = state.dueFlashcards.size
                val remainingToday = (dailyTarget - state.preferences.questionsPracticedToday).coerceAtLeast(0)
                val urgencyCopy = when {
                    isMonday && state.preferences.questionsPracticedToday == 0 ->
                        "Fresh week start — lock in Day 1 of your weekly Rajasthan GK streak"
                    remainingToday > 0 && dueCount > 0 ->
                        "$remainingToday Qs left today · $dueCount cards due — keep your streak alive"
                    remainingToday > 0 ->
                        "Just $remainingToday questions away from closing today's ring"
                    else ->
                        "Daily ring closed! Keep sharpening your edge with a quick mock"
                }

                EditorialDarkCard(seed = 11) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                InkBadge(
                                    text = identityLabel,
                                    tone = InkBadgeTone.DARK_ON_CHARCOAL,
                                )
                                InkBadge(
                                    text = "${state.preferences.currentStreakDays}d streak",
                                    tone = InkBadgeTone.SUCCESS,
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "TODAY'S ONE THING",
                                style = DishaTheme.typography.badge,
                                color = colors.coralPrimary,
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = if (draftTest != null) {
                                    "Resume ${draftTest.localizedTitle(lang)}"
                                } else {
                                    "$dailyTarget-Question Daily Quiz • ~$dailyTarget min"
                                },
                                style = DishaTheme.typography.sectionHeader,
                                color = colors.onDarkAnchor,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = urgencyCopy,
                                style = DishaTheme.typography.bodySmall,
                                color = colors.onDarkAnchorMuted,
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        SketchGoalRing(
                            progress = dailyProgress,
                            centerValue = "${state.preferences.questionsPracticedToday}/$dailyTarget",
                            centerSubtitle = "daily Qs",
                            ringColor = if (dailyProgress >= 1f) colors.successGreen else colors.coralPrimary,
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
                            text = if (draftTest != null) "Resume now →" else "Start now →",
                            leadingIcon = Icons.Rounded.PlayArrow,
                            variant = SketchButtonVariant.CORAL,
                            onClick = {
                                if (primaryTestId != null) {
                                    onStartTest(primaryTestId, if (draftTest != null) null else dailyTarget)
                                } else {
                                    onOpenPracticePillar("samanya-gyan")
                                }
                            },
                            modifier = Modifier.weight(1.4f),
                        )
                        SketchButton(
                            text = exam?.nameEn?.substringBefore(" ") ?: "Exam",
                            variant = SketchButtonVariant.SECONDARY,
                            onClick = onOpenExams,
                            modifier = Modifier.weight(0.9f),
                        )
                    }
                }
            }

            // 2b. Curiosity Gap Teaser Card (RPSC RAS Prelims Dec 2026)
            item {
                SketchCard(
                    seed = 2026,
                    backgroundColor = colors.paperHighlight,
                    borderColor = colors.coralPrimary.copy(alpha = 0.45f),
                    accentStripColor = colors.coralPrimary,
                    onClick = { onOpenPracticePillar("kala-sanskriti") },
                    contentPadding = PaddingValues(14.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        InkBadge(text = "RPSC RAS Prelims · 6 Dec 2026", tone = InkBadgeTone.AMBER)
                        Text(
                            text = "Solve →",
                            style = DishaTheme.typography.label,
                            color = colors.coralPrimary,
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Can you solve this recent RPSC RAS Prelims question?",
                        style = DishaTheme.typography.cardTitle,
                        color = colors.inkPrimary,
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = "“दशहरे पर पहनी जाने वाली ‘मदील’ व दादू-पंथ के ‘नागा’ उप-संप्रदाय पर पूछा गया प्रश्न — व्याख्या सहित हल करें।”",
                        style = DishaTheme.typography.bodySmall,
                        color = colors.inkSecondary,
                    )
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
                            subtitle = "$dailyTarget Qs · GK & Polity",
                            badge = "Today",
                            icon = Icons.Rounded.Quiz,
                            tintBackground = colors.tintMint,
                            accentColor = colors.successGreen,
                            onClick = {
                                if (dailyQuiz != null) onStartTest(dailyQuiz.id, dailyTarget)
                                else onOpenPracticePillar("samanya-gyan")
                            },
                            modifier = Modifier.weight(1f),
                        )
                        TintedActionTile(
                            title = "Full Mock Tests",
                            subtitle = "RPSC & RSSB exam pattern",
                            badge = "Ad-Free",
                            icon = Icons.AutoMirrored.Rounded.Assignment,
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

            // 4. Subject-wise Practice Shortcuts (6 Clean Rajasthan Pillars with Looseleaf pastel icon wells)
            item {
                NotebookSectionHeader(
                    title = "Subject-wise Practice",
                    annotation = "Structured topics with mandatory Hindi + English व्याख्या",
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
                        val (wellTint, iconTint) = when (pillar.id) {
                            "bhugol" -> colors.tintMint to colors.successGreen
                            "itihas" -> colors.tintPeach to colors.coralPrimary
                            "kala-sanskriti" -> colors.tintLavender to colors.reviewIndigo
                            "rajvyavastha" -> colors.tintSky to colors.blueInk
                            "arthvyavastha" -> colors.tintButter to colors.amberHighlight
                            else -> colors.paperParchment to colors.inkPrimary
                        }
                        SketchCard(
                            seed = pillar.id.hashCode(),
                            backgroundColor = colors.paperSurface,
                            borderColor = colors.inkStrokeSubtle,
                            onClick = { onOpenPracticePillar(pillar.id) },
                            contentPadding = PaddingValues(14.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(wellTint),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = pillar.icon,
                                    contentDescription = pillar.titleEn,
                                    tint = iconTint,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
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

            // Subtle blended Native Advanced Ad Card inside Home browse feed (hidden during 2h Ad-Free Pass)
            if (!isAdFree && adPolicyManager.isNativeAdAllowed(AppSurface.HOME, AdPolicyManager.NATIVE_AD_INTERVAL, nowMs)) {
                item {
                    AdMobNativeFeedCard()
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

            // 6. Optional Rewarded 2-Hour Ad-Free Focus Pass
            if (adPolicyManager.isRewardedAdAllowed(AppSurface.HOME)) {
                item {
                    RewardedFocusPassCard(
                        isAdFreeActive = isAdFree,
                        remainingMinutes = adPolicyManager.remainingAdFreeMinutes(nowMs),
                        onRewardEarned = onUnlockAdFreePass,
                    )
                }
            }

            // 7. Official Exam Brief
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

            // Policy-Safe Anchored Adaptive Banner Slot (hidden automatically during 2h Ad-Free Pass)
            if (!isAdFree && adPolicyManager.isBannerAllowed(AppSurface.HOME, nowMs)) {
                item {
                    AdMobBannerBar()
                }
            }

            item {
                Text(
                    text = "Disha - Rajasthan GK · Founded by Samyak Panchori",
                    style = DishaTheme.typography.marginNote,
                    color = colors.inkTertiary,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            item { Spacer(modifier = Modifier.height(10.dp)) }
        }
    }
}
