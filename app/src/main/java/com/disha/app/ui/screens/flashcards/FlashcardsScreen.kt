package com.disha.app.ui.screens.flashcards

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Flip
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.disha.app.domain.model.FlashcardModel
import com.disha.app.domain.model.StudyCurriculumCatalog
import com.disha.app.domain.model.StudyLanguage
import com.disha.app.domain.scoring.FlashcardRating
import com.disha.app.ui.designsystem.DishaTheme
import com.disha.app.ui.designsystem.DoodleKind
import com.disha.app.ui.designsystem.HandDrawnDivider
import com.disha.app.ui.designsystem.IllustratedEmptyState
import com.disha.app.ui.designsystem.InkBadge
import com.disha.app.ui.designsystem.InkBadgeTone
import com.disha.app.ui.designsystem.LanguageSegmentedToggle
import com.disha.app.ui.designsystem.NotebookSectionHeader
import com.disha.app.ui.designsystem.PaperBackground
import com.disha.app.ui.designsystem.PaperPattern
import com.disha.app.ui.designsystem.SketchButton
import com.disha.app.ui.designsystem.SketchButtonVariant
import com.disha.app.ui.designsystem.SketchCard
import com.disha.app.ui.designsystem.SketchIconButton
import com.disha.app.ui.designsystem.SketchProgressBar
import com.disha.app.ui.state.DishaAppUiState

private const val SESSION_DECK_LIMIT = 20

/**
 * Spaced-repetition flashcards hub grouped by Subject -> Topic decks with SM-2 status
 * (Due Today · New · Mastered) and focused 20-card active recall sessions.
 * Strictly ad-free.
 */
@Composable
fun FlashcardsScreen(
    state: DishaAppUiState,
    onBack: () -> Unit,
    onReviewCard: (FlashcardModel, FlashcardRating) -> Unit,
    onSetLanguage: (StudyLanguage) -> Unit = {},
    onEnableNotifications: () -> Unit = {},
) {
    val colors = DishaTheme.colors
    val lang = state.preferences.language
    val nowMillis = remember(state.flashcards) { System.currentTimeMillis() }

    var expandedPillarId by remember { mutableStateOf<String?>(null) }
    var activeDeckTitle by remember { mutableStateOf<String?>(null) }
    var activeDeckCards by remember { mutableStateOf<List<FlashcardModel>>(emptyList()) }

    if (activeDeckTitle != null) {
        FlashcardStudySessionView(
            title = activeDeckTitle!!,
            deck = activeDeckCards,
            lang = lang,
            streakDays = state.preferences.currentStreakDays,
            notificationsEnabled = state.preferences.notificationsEnabled,
            onEnableNotifications = onEnableNotifications,
            onExit = {
                activeDeckTitle = null
                activeDeckCards = emptyList()
            },
            onReviewCard = onReviewCard,
        )
        return
    }

    val cardsByPillar = remember(state.flashcards) {
        state.flashcards.groupBy { StudyCurriculumCatalog.pillarIdForFlashcard(it) }
    }
    val dueTodayCount = state.flashcards.count { it.repetitions > 0 && it.nextReviewAtMillis <= nowMillis }
    val newCardsCount = state.flashcards.count { it.repetitions == 0 }
    val masteredCount = state.flashcards.count { it.repetitions >= 3 && it.intervalDays >= 6 }

    val dailyProgress = if (state.preferences.dailyFlashcardTarget <= 0) 0f else {
        (state.preferences.flashcardsReviewedToday.toFloat() / state.preferences.dailyFlashcardTarget.toFloat()).coerceIn(0f, 1f)
    }

    PaperBackground(pattern = PaperPattern.DOT_GRID) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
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
                            text = "Flashcard Decks",
                            style = DishaTheme.typography.sectionHeader,
                            color = colors.inkPrimary,
                        )
                        Text(
                            text = "SM-2 spaced repetition · Daily goal ${state.preferences.flashcardsReviewedToday}/${state.preferences.dailyFlashcardTarget}",
                            style = DishaTheme.typography.bodySmall,
                            color = colors.inkSecondary,
                        )
                    }
                }
            }

            item {
                LanguageSegmentedToggle(
                    selected = lang,
                    onSelect = onSetLanguage,
                )
            }

            // SM-2 Overview Card (Due Today · New · Mastered)
            item {
                SketchCard(
                    seed = 710,
                    backgroundColor = colors.tintLavender,
                    borderColor = colors.reviewIndigo.copy(alpha = 0.4f),
                    accentStripColor = colors.reviewIndigo,
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        InkBadge(text = "Due Today: $dueTodayCount", tone = InkBadgeTone.REVIEW)
                        InkBadge(text = "New: $newCardsCount", tone = InkBadgeTone.BLUE_INK)
                        InkBadge(text = "Mastered: $masteredCount", tone = InkBadgeTone.SUCCESS)
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    SketchProgressBar(progress = dailyProgress, fillColor = colors.reviewIndigo)
                    Spacer(modifier = Modifier.height(12.dp))
                    SketchButton(
                        text = "Start Daily Recall Session ($SESSION_DECK_LIMIT cards)",
                        leadingIcon = Icons.Rounded.PlayArrow,
                        variant = SketchButtonVariant.CORAL,
                        enabled = state.flashcards.isNotEmpty(),
                        onClick = {
                            val prioritized = state.flashcards
                                .sortedWith(
                                    compareBy<FlashcardModel> {
                                        when {
                                            it.repetitions > 0 && it.nextReviewAtMillis <= nowMillis -> 0
                                            it.repetitions == 0 -> 1
                                            else -> 2
                                        }
                                    }.thenBy { it.nextReviewAtMillis }
                                )
                                .take(SESSION_DECK_LIMIT)
                            activeDeckTitle = "Daily SM-2 Recall"
                            activeDeckCards = prioritized
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            item {
                NotebookSectionHeader(
                    title = "Subject & Topic Decks",
                    annotation = "Expand a subject to revise a focused topic deck",
                    underlineColor = colors.reviewIndigo,
                )
            }

            items(StudyCurriculumCatalog.pillars, key = { it.id }) { pillar ->
                val pillarCards = cardsByPillar[pillar.id].orEmpty()
                val dueInPillar = pillarCards.count { it.repetitions > 0 && it.nextReviewAtMillis <= nowMillis }
                val newInPillar = pillarCards.count { it.repetitions == 0 }
                val masteredInPillar = pillarCards.count { it.repetitions >= 3 && it.intervalDays >= 6 }
                val masteryProgress = if (pillarCards.isEmpty()) 0f else {
                    (masteredInPillar.toFloat() / pillarCards.size.toFloat()).coerceIn(0f, 1f)
                }
                val topicBuckets = StudyCurriculumCatalog.groupIntoTopics(pillar, pillarCards) { it.chapterId }
                val isExpanded = expandedPillarId == pillar.id

                SketchCard(
                    seed = pillar.id.hashCode(),
                    backgroundColor = if (isExpanded) colors.paperHighlight else colors.paperSurface,
                    onClick = { expandedPillarId = if (isExpanded) null else pillar.id },
                    contentPadding = PaddingValues(14.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Icon(
                            imageVector = pillar.icon,
                            contentDescription = pillar.titleEn,
                            tint = colors.reviewIndigo,
                            modifier = Modifier.size(26.dp),
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = pillar.localizedTitle(lang),
                                style = DishaTheme.typography.cardTitle,
                                color = colors.inkPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                if (dueInPillar > 0) {
                                    InkBadge(text = "$dueInPillar Due", tone = InkBadgeTone.REVIEW)
                                }
                                InkBadge(text = "$newInPillar New", tone = InkBadgeTone.NEUTRAL)
                                if (masteredInPillar > 0) {
                                    InkBadge(text = "$masteredInPillar Mastered", tone = InkBadgeTone.SUCCESS)
                                }
                            }
                        }
                        Icon(
                            imageVector = if (isExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = if (isExpanded) "Collapse" else "Expand",
                            tint = colors.inkSecondary,
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    SketchProgressBar(
                        progress = masteryProgress,
                        fillColor = colors.successGreen,
                        height = 7.dp,
                        seed = pillar.id.hashCode(),
                    )

                    if (isExpanded) {
                        Spacer(modifier = Modifier.height(12.dp))
                        HandDrawnDivider(seed = pillar.id.hashCode() + 3)
                        Spacer(modifier = Modifier.height(10.dp))
                        if (topicBuckets.isEmpty()) {
                            Text(
                                text = "Flashcards for this subject are syncing in the background.",
                                style = DishaTheme.typography.bodySmall,
                                color = colors.inkSecondary,
                            )
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                var lastSection: String? = null
                                topicBuckets.forEach { bucket ->
                                    val sectionLabel = bucket.localizedSection(lang)
                                    if (sectionLabel != null && sectionLabel != lastSection) {
                                        lastSection = sectionLabel
                                        Text(
                                            text = sectionLabel,
                                            style = DishaTheme.typography.badge,
                                            color = colors.reviewIndigo,
                                        )
                                    }
                                    val due = bucket.items.count { it.repetitions > 0 && it.nextReviewAtMillis <= nowMillis }
                                    val fresh = bucket.items.count { it.repetitions == 0 }
                                    SketchCard(
                                        seed = bucket.topicId.hashCode(),
                                        backgroundColor = colors.paperSurface,
                                        elevated = false,
                                        contentPadding = PaddingValues(12.dp),
                                        onClick = {
                                            val sessionCards = bucket.items
                                                .sortedBy {
                                                    when {
                                                        it.repetitions > 0 && it.nextReviewAtMillis <= nowMillis -> 0
                                                        it.repetitions == 0 -> 1
                                                        else -> 2
                                                    }
                                                }
                                                .take(SESSION_DECK_LIMIT)
                                            activeDeckTitle = bucket.numberedLabel(lang)
                                            activeDeckCards = sessionCards
                                        },
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = bucket.numberedLabel(lang),
                                                    style = DishaTheme.typography.label,
                                                    color = colors.inkPrimary,
                                                )
                                                Text(
                                                    text = "$due due · $fresh new · ${bucket.items.size} cards",
                                                    style = DishaTheme.typography.bodySmall,
                                                    color = colors.inkSecondary,
                                                )
                                            }
                                            SketchButton(
                                                text = "Study",
                                                variant = SketchButtonVariant.ACCENT,
                                                onClick = {
                                                    val sessionCards = bucket.items
                                                        .sortedBy {
                                                            when {
                                                                it.repetitions > 0 && it.nextReviewAtMillis <= nowMillis -> 0
                                                                it.repetitions == 0 -> 1
                                                                else -> 2
                                                            }
                                                        }
                                                        .take(SESSION_DECK_LIMIT)
                                                    activeDeckTitle = bucket.localizedTitle(lang)
                                                    activeDeckCards = sessionCards
                                                },
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun FlashcardStudySessionView(
    title: String,
    deck: List<FlashcardModel>,
    lang: StudyLanguage,
    streakDays: Int,
    notificationsEnabled: Boolean,
    onEnableNotifications: () -> Unit,
    onExit: () -> Unit,
    onReviewCard: (FlashcardModel, FlashcardRating) -> Unit,
) {
    val colors = DishaTheme.colors
    var currentIndex by remember(deck) { mutableIntStateOf(0) }
    var isFlipped by remember(currentIndex) { mutableStateOf(false) }
    var completedSession by remember { mutableStateOf(false) }

    val flipRotation by animateFloatAsState(
        targetValue = if (isFlipped) 180f else 0f,
        animationSpec = tween(durationMillis = 320),
        label = "flashcard_flip",
    )

    PaperBackground(pattern = PaperPattern.DOT_GRID) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    SketchIconButton(
                        icon = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back to decks",
                        onClick = onExit,
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = title,
                            style = DishaTheme.typography.cardTitle,
                            color = colors.inkPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = if (deck.isEmpty()) "0 cards" else "Card ${(currentIndex + 1).coerceAtMost(deck.size)} of ${deck.size}",
                            style = DishaTheme.typography.bodySmall,
                            color = colors.inkSecondary,
                        )
                    }
                }
            }

            if (deck.isEmpty() || completedSession) {
                item {
                    com.disha.app.ui.designsystem.GotDoneCelebrationCard(
                        headline = "Deck Mastered!",
                        subtitle = "All ${deck.size} cards scheduled with SM-2 spaced repetition so facts lock into long-term memory.",
                        scoreValue = "${deck.size}/${deck.size}",
                        scoreLabel = "cards done",
                        completionFraction = 1f,
                        identityBadge = "Active Recall Master",
                        streakDays = streakDays + 1,
                        primaryActionLabel = "Back to Decks",
                        onPrimaryAction = onExit,
                        showPostWinReminderAsk = !notificationsEnabled,
                        onEnableReminder = onEnableNotifications,
                    )
                }
            } else {
                val safeIdx = currentIndex.coerceIn(0, deck.lastIndex)
                val card = deck[safeIdx]

                item {
                    SketchProgressBar(
                        progress = (safeIdx + 1).toFloat() / deck.size.toFloat(),
                        fillColor = colors.reviewIndigo,
                    )
                }

                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .graphicsLayer {
                                rotationY = flipRotation
                                cameraDistance = 14f * density
                            }
                    ) {
                        val showingBack = flipRotation > 90f
                        SketchCard(
                            seed = card.id.hashCode(),
                            backgroundColor = if (showingBack) colors.tintButter else colors.paperSurface,
                            borderColor = if (showingBack) colors.coralPrimary.copy(alpha = 0.55f) else colors.inkStrokeSubtle,
                            accentStripColor = if (showingBack) colors.successGreen else colors.reviewIndigo,
                            contentPadding = PaddingValues(24.dp),
                            onClick = { isFlipped = !isFlipped },
                            modifier = Modifier
                                .fillMaxWidth()
                                .graphicsLayer {
                                    rotationY = if (showingBack) 180f else 0f
                                }
                        ) {
                            InkBadge(
                                text = if (showingBack) "ANSWER & RECALL KEY" else "QUESTION PROMPT · TAP TO FLIP",
                                tone = if (showingBack) InkBadgeTone.SUCCESS else InkBadgeTone.REVIEW,
                            )
                            Spacer(modifier = Modifier.height(18.dp))
                            Text(
                                text = if (showingBack) card.back(lang) else card.front(lang),
                                style = if (showingBack) DishaTheme.typography.body else DishaTheme.typography.questionStem,
                                color = colors.inkPrimary,
                                textAlign = TextAlign.Start,
                            )
                            Spacer(modifier = Modifier.height(22.dp))
                            Text(
                                text = if (showingBack) "Rate your recall to schedule next SM-2 review." else "Tap anywhere on the card to reveal the answer.",
                                style = DishaTheme.typography.marginNote,
                                color = colors.inkTertiary,
                            )
                        }
                    }
                }

                item {
                    if (!isFlipped) {
                        SketchButton(
                            text = "Flip Card",
                            leadingIcon = Icons.Rounded.Flip,
                            variant = SketchButtonVariant.CORAL,
                            onClick = { isFlipped = true },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    } else {
                        fun advance(rating: FlashcardRating) {
                            onReviewCard(card, rating)
                            isFlipped = false
                            if (currentIndex < deck.lastIndex) {
                                currentIndex++
                            } else {
                                completedSession = true
                            }
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                SketchButton(
                                    text = "Again",
                                    variant = SketchButtonVariant.DANGER,
                                    onClick = { advance(FlashcardRating.AGAIN) },
                                    modifier = Modifier.weight(1f),
                                )
                                SketchButton(
                                    text = "Hard",
                                    variant = SketchButtonVariant.SECONDARY,
                                    onClick = { advance(FlashcardRating.HARD) },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                SketchButton(
                                    text = "Good",
                                    variant = SketchButtonVariant.ACCENT,
                                    onClick = { advance(FlashcardRating.GOOD) },
                                    modifier = Modifier.weight(1f),
                                )
                                SketchButton(
                                    text = "Easy",
                                    variant = SketchButtonVariant.PRIMARY,
                                    onClick = { advance(FlashcardRating.EASY) },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
