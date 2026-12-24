package com.disha.app.ui.designsystem

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

@Composable
fun ExamCard(
    title: String,
    conductingBody: String,
    patternSummary: String,
    markingSummary: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    badgeText: String? = null,
) {
    val colors = DishaTheme.colors
    SketchCard(
        modifier = modifier.fillMaxWidth(),
        seed = title.hashCode(),
        backgroundColor = if (isSelected) colors.paperHighlight else colors.paperSurface,
        borderColor = if (isSelected) colors.blueInk else colors.inkStroke,
        accentStripColor = if (isSelected) colors.blueInk else colors.amberHighlight,
        onClick = onClick,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = conductingBody,
                    style = DishaTheme.typography.marginNote,
                    color = colors.blueInk,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = title,
                    style = DishaTheme.typography.cardTitle,
                    color = colors.inkPrimary,
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            InkBadge(
                text = if (isSelected) "Active Goal" else (badgeText ?: "Select"),
                tone = if (isSelected) InkBadgeTone.BLUE_INK else InkBadgeTone.NEUTRAL,
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = patternSummary,
            style = DishaTheme.typography.bodySmall,
            color = colors.inkSecondary,
        )
        Spacer(modifier = Modifier.height(6.dp))
        InkBadge(
            text = markingSummary,
            tone = InkBadgeTone.AMBER,
        )
    }
}

@Composable
fun SubjectCard(
    title: String,
    subtitle: String,
    questionCount: Int,
    pyqCount: Int,
    progress: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = DishaTheme.colors
    SketchCard(
        modifier = modifier.fillMaxWidth(),
        seed = title.hashCode(),
        onClick = onClick,
        contentPadding = PaddingValues(14.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = DishaTheme.typography.cardTitle,
                    color = colors.inkPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = DishaTheme.typography.bodySmall,
                    color = colors.inkSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                contentDescription = "Open $title",
                tint = colors.blueInk,
                modifier = Modifier.size(20.dp),
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            InkBadge(text = "$questionCount Qs", tone = InkBadgeTone.NEUTRAL)
            if (pyqCount > 0) {
                InkBadge(text = "$pyqCount PYQs", tone = InkBadgeTone.AMBER)
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        SketchProgressBar(progress = progress, seed = title.hashCode())
    }
}

@Composable
fun ChapterCard(
    title: String,
    topicSummary: String,
    questionCount: Int,
    pyqCount: Int,
    accuracyPercent: Double?,
    onPracticeClick: () -> Unit,
    onNotesClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val colors = DishaTheme.colors
    SketchCard(
        modifier = modifier.fillMaxWidth(),
        seed = title.hashCode(),
        contentPadding = PaddingValues(14.dp),
        onClick = onPracticeClick,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = DishaTheme.typography.cardTitle,
                    color = colors.inkPrimary,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = topicSummary,
                    style = DishaTheme.typography.bodySmall,
                    color = colors.inkSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (accuracyPercent != null) {
                val tone = when {
                    accuracyPercent >= 75.0 -> InkBadgeTone.SUCCESS
                    accuracyPercent >= 50.0 -> InkBadgeTone.AMBER
                    else -> InkBadgeTone.DANGER
                }
                InkBadge(
                    text = "${accuracyPercent.toInt()}% acc",
                    tone = tone,
                )
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                InkBadge(text = "$questionCount Qs", tone = InkBadgeTone.NEUTRAL)
                if (pyqCount > 0) {
                    InkBadge(text = "$pyqCount PYQs", tone = InkBadgeTone.AMBER)
                }
            }
            if (onNotesClick != null) {
                SketchButton(
                    text = "Notes",
                    variant = SketchButtonVariant.GHOST,
                    onClick = onNotesClick,
                )
            }
        }
    }
}

@Composable
fun QuestionCard(
    questionNumberLabel: String,
    stem: String,
    isBookmarked: Boolean,
    onToggleBookmark: () -> Unit,
    modifier: Modifier = Modifier,
    pyqBadge: String? = null,
    marksBadge: String? = null,
    calmExamMode: Boolean = false,
) {
    val colors = DishaTheme.colors
    SketchCard(
        modifier = modifier.fillMaxWidth(),
        seed = questionNumberLabel.hashCode(),
        wobble = if (calmExamMode) 0.5.dp else 1.2.dp,
        elevated = !calmExamMode,
        contentPadding = PaddingValues(16.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                InkBadge(text = questionNumberLabel, tone = InkBadgeTone.BLUE_INK)
                if (!pyqBadge.isNullOrBlank()) {
                    InkBadge(text = pyqBadge, tone = InkBadgeTone.AMBER)
                }
                if (!marksBadge.isNullOrBlank()) {
                    InkBadge(text = marksBadge, tone = InkBadgeTone.NEUTRAL)
                }
            }
            SketchIconButton(
                icon = if (isBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                contentDescription = if (isBookmarked) "Remove bookmark" else "Bookmark question",
                selected = isBookmarked,
                onClick = onToggleBookmark,
            )
        }
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = stem,
            style = DishaTheme.typography.questionStem,
            color = colors.inkPrimary,
        )
    }
}

/**
 * Structured, Looseleaf-styled bilingual व्याख्या (Explanation) card displayed after answering
 * in Practice Mode and inside Mock Test Solutions/Review.
 * Always renders a clear correct-answer highlight + Hindi & English explanation with Devanagari-safe spacing.
 */
@Composable
fun ExplanationCard(
    correctAnswerLabel: String,
    explanationHi: String,
    explanationEn: String,
    isCorrect: Boolean?,
    language: com.disha.app.domain.model.StudyLanguage,
    modifier: Modifier = Modifier,
    userAnswerLabel: String? = null,
    topicTag: String? = null,
    onAddToFlashcards: (() -> Unit)? = null,
) {
    val colors = DishaTheme.colors
    val cardBg = when (isCorrect) {
        true -> colors.tintMint
        false -> colors.paperHighlight
        null -> colors.paperParchment
    }
    val cardBorder = when (isCorrect) {
        true -> colors.successGreen.copy(alpha = 0.65f)
        false -> colors.coralPrimary.copy(alpha = 0.65f)
        null -> colors.inkStrokeSubtle
    }
    val stripColor = when (isCorrect) {
        true -> colors.successGreen
        false -> colors.coralPrimary
        null -> colors.blueInk
    }

    SketchCard(
        modifier = modifier.fillMaxWidth(),
        seed = (correctAnswerLabel + explanationHi.take(12)).hashCode(),
        backgroundColor = cardBg,
        borderColor = cardBorder,
        accentStripColor = stripColor,
        wobble = 0.7.dp,
        elevated = false,
        contentPadding = PaddingValues(16.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            InkBadge(
                text = when (isCorrect) {
                    true -> "सही उत्तर (+2.00) · व्याख्या"
                    false -> "गलत उत्तर (-0.67) · व्याख्या"
                    null -> "व्याख्या · Solution"
                },
                tone = when (isCorrect) {
                    true -> InkBadgeTone.SUCCESS
                    false -> InkBadgeTone.DANGER
                    null -> InkBadgeTone.BLUE_INK
                },
            )
            if (onAddToFlashcards != null) {
                SketchButton(
                    text = "+ Flashcard",
                    variant = SketchButtonVariant.GHOST,
                    onClick = onAddToFlashcards,
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Highlighted Correct Answer Block
        Text(
            text = "सही उत्तर · Correct Answer: $correctAnswerLabel",
            style = DishaTheme.typography.label,
            color = colors.successGreen,
        )
        if (isCorrect == false && !userAnswerLabel.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = "आपका उत्तर · Your Choice: $userAnswerLabel",
                style = DishaTheme.typography.bodySmall,
                color = colors.correctionRed,
            )
        }

        Spacer(modifier = Modifier.height(10.dp))
        HandDrawnDivider(seed = correctAnswerLabel.hashCode(), color = colors.inkStrokeSubtle)
        Spacer(modifier = Modifier.height(10.dp))

        val showHindi = language != com.disha.app.domain.model.StudyLanguage.ENGLISH || explanationEn == explanationHi
        val showEnglish = language != com.disha.app.domain.model.StudyLanguage.HINDI && explanationEn.trim() != explanationHi.trim()

        if (showHindi) {
            Text(
                text = "व्याख्या (मुख्य परीक्षा तथ्य)",
                style = DishaTheme.typography.marginNote,
                color = colors.blueInk,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = explanationHi,
                style = DishaTheme.typography.body,
                color = colors.inkPrimary,
            )
        }

        if (showHindi && showEnglish) {
            Spacer(modifier = Modifier.height(10.dp))
            HandDrawnDivider(seed = explanationEn.hashCode(), color = colors.inkStrokeSubtle)
            Spacer(modifier = Modifier.height(10.dp))
        }

        if (showEnglish) {
            Text(
                text = "Explanation (Key Exam Fact)",
                style = DishaTheme.typography.marginNote,
                color = colors.blueInk,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = explanationEn,
                style = DishaTheme.typography.bodySmall,
                color = colors.inkSecondary,
            )
        }

        if (!topicTag.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(10.dp))
            InkBadge(
                text = "Topic: $topicTag",
                tone = InkBadgeTone.NEUTRAL,
            )
        }
    }
}

/**
 * Peak-End Rule celebratory "Got Done" screen shown after completing a Practice Set,
 * Flashcard Deck, or Mock Test — never drops users silently back to Home.
 * Includes animated Goal-Gradient ring, subtle haptic feedback, identity-based habit badge,
 * varied reward copy, and an optional "Ask After a Win" reminder prompt.
 */
@Composable
fun GotDoneCelebrationCard(
    headline: String,
    subtitle: String,
    scoreValue: String,
    scoreLabel: String,
    completionFraction: Float,
    identityBadge: String,
    streakDays: Int,
    primaryActionLabel: String,
    onPrimaryAction: () -> Unit,
    modifier: Modifier = Modifier,
    secondaryActionLabel: String? = null,
    onSecondaryAction: (() -> Unit)? = null,
    showPostWinReminderAsk: Boolean = false,
    onEnableReminder: (() -> Unit)? = null,
) {
    val colors = DishaTheme.colors
    val haptics = androidx.compose.ui.platform.LocalHapticFeedback.current
    var played by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }

    androidx.compose.runtime.LaunchedEffect(Unit) {
        if (!played) {
            played = true
            runCatching {
                haptics.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
            }
        }
    }

    val animatedProgress by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (played) completionFraction.coerceIn(0.08f, 1f) else 0f,
        animationSpec = androidx.compose.animation.core.tween(durationMillis = 650),
        label = "celebration_ring",
    )

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        EditorialDarkCard(seed = headline.hashCode()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                InkBadge(text = identityBadge, tone = InkBadgeTone.DARK_ON_CHARCOAL)
                InkBadge(text = "${streakDays.coerceAtLeast(1)}d streak", tone = InkBadgeTone.SUCCESS)
            }
            Spacer(modifier = Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = headline,
                        style = DishaTheme.typography.displayTitle,
                        color = colors.onDarkAnchor,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = subtitle,
                        style = DishaTheme.typography.bodySmall,
                        color = colors.onDarkAnchorMuted,
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                SketchGoalRing(
                    progress = animatedProgress,
                    centerValue = scoreValue,
                    centerSubtitle = scoreLabel,
                    ringColor = colors.successGreen,
                    trackColor = colors.darkAnchorStroke,
                    textColor = colors.onDarkAnchor,
                    subTextColor = colors.onDarkAnchorMuted,
                    sizeDp = 90.dp,
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
            SketchButton(
                text = primaryActionLabel,
                variant = SketchButtonVariant.CORAL,
                onClick = onPrimaryAction,
                modifier = Modifier.fillMaxWidth(),
            )
            if (!secondaryActionLabel.isNullOrBlank() && onSecondaryAction != null) {
                Spacer(modifier = Modifier.height(8.dp))
                SketchButton(
                    text = secondaryActionLabel,
                    variant = SketchButtonVariant.SECONDARY,
                    onClick = onSecondaryAction,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        // Ask After a Win: gentle opt-in reminder nudge only after a completed session
        if (showPostWinReminderAsk && onEnableReminder != null) {
            SketchCard(
                seed = 777,
                backgroundColor = colors.tintButter,
                borderColor = colors.coralPrimary.copy(alpha = 0.45f),
                contentPadding = PaddingValues(14.dp),
            ) {
                Text(
                    text = "Protect your streak tomorrow",
                    style = DishaTheme.typography.cardTitle,
                    color = colors.inkPrimary,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Turn on one calm daily reminder so you never lose momentum on your Rajasthan GK goal.",
                    style = DishaTheme.typography.bodySmall,
                    color = colors.inkSecondary,
                )
                Spacer(modifier = Modifier.height(10.dp))
                SketchButton(
                    text = "Enable Daily Reminder",
                    variant = SketchButtonVariant.PRIMARY,
                    onClick = onEnableReminder,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

enum class DoodleKind {
    OPEN_NOTEBOOK,
    COMPASS_PEN,
    HOURGLASS,
    SEARCH_LENS,
    ADMIN_SHIELD,
}

@Composable
fun IllustratedEmptyState(
    title: String,
    description: String,
    doodle: DoodleKind,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null,
) {
    val colors = DishaTheme.colors
    SketchCard(
        modifier = modifier.fillMaxWidth(),
        seed = title.hashCode(),
        backgroundColor = colors.paperSurface,
        contentPadding = PaddingValues(24.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            DoodleIllustration(kind = doodle, modifier = Modifier.size(92.dp))
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = title,
                style = DishaTheme.typography.sectionHeader,
                color = colors.inkPrimary,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = description,
                style = DishaTheme.typography.bodySmall,
                color = colors.inkSecondary,
                textAlign = TextAlign.Center,
            )
            if (actionLabel != null && onActionClick != null) {
                Spacer(modifier = Modifier.height(16.dp))
                SketchButton(
                    text = actionLabel,
                    variant = SketchButtonVariant.ACCENT,
                    onClick = onActionClick,
                )
            }
        }
    }
}

@Composable
fun DoodleIllustration(
    kind: DoodleKind,
    modifier: Modifier = Modifier,
) {
    val colors = DishaTheme.colors
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        when (kind) {
            DoodleKind.OPEN_NOTEBOOK -> {
                // Soft paper highlight circle behind doodle
                drawCircle(
                    color = colors.amberContainer,
                    radius = w * 0.42f,
                    center = Offset(w * 0.5f, h * 0.52f),
                )
                val leftPage = Path().apply {
                    moveTo(w * 0.14f, h * 0.28f)
                    quadraticTo(w * 0.34f, h * 0.22f, w * 0.5f, h * 0.30f)
                    lineTo(w * 0.5f, h * 0.76f)
                    quadraticTo(w * 0.33f, h * 0.69f, w * 0.14f, h * 0.75f)
                    close()
                }
                val rightPage = Path().apply {
                    moveTo(w * 0.5f, h * 0.30f)
                    quadraticTo(w * 0.66f, h * 0.22f, w * 0.86f, h * 0.28f)
                    lineTo(w * 0.86f, h * 0.75f)
                    quadraticTo(w * 0.67f, h * 0.69f, w * 0.5f, h * 0.76f)
                    close()
                }
                drawPath(leftPage, colors.paperSurface)
                drawPath(rightPage, colors.paperSurface)
                drawPath(leftPage, colors.inkStroke, style = stroke)
                drawPath(rightPage, colors.inkStroke, style = stroke)
                // Ruled text lines
                for (i in 0..2) {
                    val y = h * (0.42f + i * 0.10f)
                    drawLine(colors.blueInk, Offset(w * 0.22f, y), Offset(w * 0.43f, y), 1.6.dp.toPx(), StrokeCap.Round)
                    drawLine(colors.inkStrokeSubtle, Offset(w * 0.57f, y), Offset(w * 0.78f, y), 1.6.dp.toPx(), StrokeCap.Round)
                }
            }

            DoodleKind.COMPASS_PEN -> {
                drawCircle(colors.blueInkContainer, w * 0.4f, Offset(w * 0.5f, h * 0.5f))
                val nib = Path().apply {
                    moveTo(w * 0.5f, h * 0.18f)
                    lineTo(w * 0.68f, h * 0.56f)
                    lineTo(w * 0.5f, h * 0.82f)
                    lineTo(w * 0.32f, h * 0.56f)
                    close()
                }
                drawPath(nib, colors.paperSurface)
                drawPath(nib, colors.inkStroke, style = stroke)
                drawLine(colors.blueInk, Offset(w * 0.5f, h * 0.18f), Offset(w * 0.5f, h * 0.52f), 2.dp.toPx(), StrokeCap.Round)
                drawCircle(colors.amberHighlight, 4.dp.toPx(), Offset(w * 0.5f, h * 0.54f))
            }

            DoodleKind.HOURGLASS -> {
                drawCircle(colors.successGreenContainer, w * 0.4f, Offset(w * 0.5f, h * 0.5f))
                val frame = Path().apply {
                    moveTo(w * 0.28f, h * 0.20f)
                    lineTo(w * 0.72f, h * 0.20f)
                    lineTo(w * 0.52f, h * 0.50f)
                    lineTo(w * 0.72f, h * 0.80f)
                    lineTo(w * 0.28f, h * 0.80f)
                    lineTo(w * 0.48f, h * 0.50f)
                    close()
                }
                drawPath(frame, colors.paperSurface)
                drawPath(frame, colors.inkStroke, style = stroke)
                drawLine(colors.amberHighlight, Offset(w * 0.38f, h * 0.73f), Offset(w * 0.62f, h * 0.73f), 3.dp.toPx(), StrokeCap.Round)
            }

            DoodleKind.SEARCH_LENS -> {
                drawCircle(colors.blueInkContainer, w * 0.36f, Offset(w * 0.45f, h * 0.45f))
                val circle = SketchInkEngine.buildSketchCirclePath(Offset(w * 0.44f, h * 0.44f), w * 0.24f, 33, 1.5f)
                drawPath(circle, colors.paperSurface)
                drawPath(circle, colors.inkStroke, style = stroke)
                drawLine(colors.blueInk, Offset(w * 0.62f, h * 0.62f), Offset(w * 0.82f, h * 0.82f), 3.5.dp.toPx(), StrokeCap.Round)
            }

            DoodleKind.ADMIN_SHIELD -> {
                drawCircle(colors.reviewIndigoContainer, w * 0.4f, Offset(w * 0.5f, h * 0.5f))
                val shield = Path().apply {
                    moveTo(w * 0.5f, h * 0.18f)
                    lineTo(w * 0.78f, h * 0.30f)
                    quadraticTo(w * 0.76f, h * 0.66f, w * 0.5f, h * 0.84f)
                    quadraticTo(w * 0.24f, h * 0.66f, w * 0.22f, h * 0.30f)
                    close()
                }
                drawPath(shield, colors.paperSurface)
                drawPath(shield, colors.inkStroke, style = stroke)
                val check = SketchInkEngine.buildSketchCheckmarkPath(w * 0.42f, 88)
                check.translate(Offset(w * 0.29f, h * 0.30f))
                drawPath(check, colors.successGreen, style = stroke)
            }
        }
    }
}
