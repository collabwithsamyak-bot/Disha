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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Flip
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
import androidx.compose.ui.unit.dp
import com.disha.app.domain.model.FlashcardModel
import com.disha.app.domain.scoring.FlashcardRating
import com.disha.app.ui.designsystem.DishaTheme
import com.disha.app.ui.designsystem.DoodleKind
import com.disha.app.ui.designsystem.IllustratedEmptyState
import com.disha.app.ui.designsystem.InkBadge
import com.disha.app.ui.designsystem.InkBadgeTone
import com.disha.app.ui.designsystem.PaperBackground
import com.disha.app.ui.designsystem.PaperPattern
import com.disha.app.ui.designsystem.SketchButton
import com.disha.app.ui.designsystem.SketchButtonVariant
import com.disha.app.ui.designsystem.SketchCard
import com.disha.app.ui.designsystem.SketchIconButton
import com.disha.app.ui.designsystem.SketchProgressBar
import com.disha.app.ui.state.DishaAppUiState

/**
 * Spaced-repetition flashcards screen with smooth flip animation and SM-2 scheduling.
 * Strictly ad-free.
 */
@Composable
fun FlashcardsScreen(
    state: DishaAppUiState,
    onBack: () -> Unit,
    onReviewCard: (FlashcardModel, FlashcardRating) -> Unit,
) {
    val colors = DishaTheme.colors
    val lang = state.preferences.language
    var showAllCards by remember { mutableStateOf(false) }

    val deck = remember(state.flashcards, showAllCards) {
        if (showAllCards) state.flashcards else state.dueFlashcards
    }

    var currentIndex by remember(deck.size, showAllCards) { mutableIntStateOf(0) }
    var isFlipped by remember(currentIndex, showAllCards) { mutableStateOf(false) }

    val flipRotation by animateFloatAsState(
        targetValue = if (isFlipped) 180f else 0f,
        animationSpec = tween(durationMillis = 320),
        label = "flashcard_flip",
    )

    val dailyProgress = if (state.preferences.dailyFlashcardTarget <= 0) 0f else {
        (state.preferences.flashcardsReviewedToday.toFloat() / state.preferences.dailyFlashcardTarget.toFloat()).coerceIn(0f, 1f)
    }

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
                        contentDescription = "Back",
                        onClick = onBack,
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Spaced-Repetition Flashcards",
                            style = DishaTheme.typography.sectionHeader,
                            color = colors.inkPrimary,
                        )
                        Text(
                            text = "Daily target: ${state.preferences.flashcardsReviewedToday}/${state.preferences.dailyFlashcardTarget} cards",
                            style = DishaTheme.typography.bodySmall,
                            color = colors.inkSecondary,
                        )
                    }
                    InkBadge(
                        text = "${state.dueFlashcards.size} Due",
                        tone = InkBadgeTone.REVIEW,
                    )
                }
            }

            item {
                SketchProgressBar(
                    progress = dailyProgress,
                    fillColor = colors.reviewIndigo,
                )
            }

            if (deck.isEmpty()) {
                item {
                    IllustratedEmptyState(
                        title = "All caught up for today!",
                        description = "Every due flashcard has been scheduled with SM-2 intervals. Review all cards anytime or add missed mock questions.",
                        doodle = DoodleKind.COMPASS_PEN,
                        actionLabel = "Practice Full Deck (${state.flashcards.size})",
                        onActionClick = { showAllCards = true },
                    )
                }
            } else {
                val safeIdx = currentIndex.coerceIn(0, deck.lastIndex)
                val card = deck[safeIdx]

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Card ${safeIdx + 1} of ${deck.size}",
                            style = DishaTheme.typography.label,
                            color = colors.inkSecondary,
                        )
                        InkBadge(
                            text = "Ease ${card.easeFactor} · Interval ${card.intervalDays}d",
                            tone = InkBadgeTone.NEUTRAL,
                        )
                    }
                }

                // Flipping Index Card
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
                                text = if (showingBack) "Rate how well you recalled this card below." else "Tap anywhere on the index card to reveal the answer.",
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
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "How difficult was this recall?",
                                style = DishaTheme.typography.label,
                                color = colors.inkSecondary,
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                SketchButton(
                                    text = "Again",
                                    variant = SketchButtonVariant.DANGER,
                                    onClick = {
                                        onReviewCard(card, FlashcardRating.AGAIN)
                                        isFlipped = false
                                        if (currentIndex < deck.lastIndex) currentIndex++ else currentIndex = 0
                                    },
                                    modifier = Modifier.weight(1f),
                                )
                                SketchButton(
                                    text = "Hard",
                                    variant = SketchButtonVariant.SECONDARY,
                                    onClick = {
                                        onReviewCard(card, FlashcardRating.HARD)
                                        isFlipped = false
                                        if (currentIndex < deck.lastIndex) currentIndex++ else currentIndex = 0
                                    },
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
                                    onClick = {
                                        onReviewCard(card, FlashcardRating.GOOD)
                                        isFlipped = false
                                        if (currentIndex < deck.lastIndex) currentIndex++ else currentIndex = 0
                                    },
                                    modifier = Modifier.weight(1f),
                                )
                                SketchButton(
                                    text = "Easy",
                                    variant = SketchButtonVariant.PRIMARY,
                                    onClick = {
                                        onReviewCard(card, FlashcardRating.EASY)
                                        isFlipped = false
                                        if (currentIndex < deck.lastIndex) currentIndex++ else currentIndex = 0
                                    },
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
