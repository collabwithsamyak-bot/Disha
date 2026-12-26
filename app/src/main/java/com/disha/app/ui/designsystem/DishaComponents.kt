package com.disha.app.ui.designsystem

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.disha.app.domain.model.StudyLanguage
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

enum class PaperPattern {
    CLEAN,
    RULED,
    DOT_GRID,
}

/**
 * Signature Disha geometric radial compass-star emblem (inspired by Anthropic's radial mark
 * and Looseleaf's hand-drawn ink craft).
 */
@Composable
fun DishaBrandMark(
    modifier: Modifier = Modifier,
    color: Color = DishaTheme.colors.coralPrimary,
    inkColor: Color = DishaTheme.colors.inkPrimary,
) {
    Canvas(modifier = modifier.size(28.dp)) {
        val c = Offset(size.width / 2f, size.height / 2f)
        val rOuter = size.minDimension * 0.44f
        val rInner = size.minDimension * 0.24f
        val stroke = 2.dp.toPx()

        for (i in 0 until 8) {
            val angle = (i * PI / 4.0)
            val len = if (i % 2 == 0) rOuter else rInner
            val end = Offset(
                x = c.x + (cos(angle) * len).toFloat(),
                y = c.y + (sin(angle) * len).toFloat(),
            )
            drawLine(
                color = if (i % 2 == 0) color else inkColor,
                start = c,
                end = end,
                strokeWidth = stroke,
                cap = StrokeCap.Round,
            )
        }
        drawCircle(color = inkColor, radius = 2.4.dp.toPx(), center = c)
    }
}

/**
 * Hand-drawn circular study goal ring (Todoist productivity gauge × Looseleaf ink stroke).
 */
@Composable
fun SketchGoalRing(
    progress: Float,
    centerValue: String,
    centerSubtitle: String,
    modifier: Modifier = Modifier,
    ringColor: Color = DishaTheme.colors.coralPrimary,
    trackColor: Color = DishaTheme.colors.darkAnchorStroke,
    textColor: Color = DishaTheme.colors.onDarkAnchor,
    subTextColor: Color = DishaTheme.colors.onDarkAnchorMuted,
    sizeDp: Dp = 84.dp,
) {
    val clamped = progress.coerceIn(0f, 1f)
    Box(
        modifier = modifier.size(sizeDp),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = 6.5.dp.toPx()
            val inset = strokePx / 2f + 2.dp.toPx()
            val arcSize = Size(size.width - inset * 2f, size.height - inset * 2f)
            val topLeft = Offset(inset, inset)

            // Sketchy subtle outer guide circle
            val outerRing = SketchInkEngine.buildSketchCirclePath(
                center = Offset(size.width / 2f, size.height / 2f),
                radius = (size.minDimension / 2f) - inset,
                seed = 707,
                wobblePx = 0.8.dp.toPx(),
            )
            drawPath(
                path = outerRing,
                color = trackColor,
                style = Stroke(width = strokePx, cap = StrokeCap.Round),
            )

            if (clamped > 0.01f) {
                drawArc(
                    color = ringColor,
                    startAngle = -90f,
                    sweepAngle = 360f * clamped,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round),
                )
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = centerValue,
                style = DishaTheme.typography.tabularNumber,
                color = textColor,
            )
            Text(
                text = centerSubtitle,
                style = DishaTheme.typography.badge,
                color = subTextColor,
            )
        }
    }
}

/**
 * Claude-inspired dark charcoal editorial anchor card (#181715) with warm ivory typography
 * and hand-drawn chalk-ink border for high-impact pacing contrast on cream pages.
 */
@Composable
fun EditorialDarkCard(
    modifier: Modifier = Modifier,
    seed: Int = 55,
    contentPadding: PaddingValues = PaddingValues(18.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = DishaTheme.colors
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .sketchSurface(
                fillColor = colors.darkAnchorSurface,
                strokeColor = colors.darkAnchorStroke,
                shadowColor = colors.inkShadow,
                cornerRadius = 16.dp,
                strokeWidth = 1.4.dp,
                wobble = 1.2.dp,
                shadowOffset = 3.dp,
                seed = seed,
            )
            .clip(shape)
            .let { if (onClick != null) it.clickable(onClick = onClick) else it }
            .padding(contentPadding),
        content = content,
    )
}

/**
 * Notion / Todoist pastel-tinted tactile notebook tile for high-frequency study shortcuts.
 */
@Composable
fun TintedActionTile(
    title: String,
    subtitle: String,
    badge: String,
    icon: ImageVector,
    tintBackground: Color,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    seed: Int = title.hashCode(),
) {
    val colors = DishaTheme.colors
    SketchCard(
        modifier = modifier,
        seed = seed,
        backgroundColor = tintBackground,
        borderColor = accentColor.copy(alpha = 0.45f),
        wobble = 1.1.dp,
        elevated = true,
        contentPadding = PaddingValues(14.dp),
        onClick = onClick,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(accentColor.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(19.dp),
                )
            }
            Text(
                text = badge,
                style = DishaTheme.typography.badge,
                color = accentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = title,
            style = DishaTheme.typography.cardTitle,
            color = colors.inkPrimary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = subtitle,
            style = DishaTheme.typography.bodySmall,
            color = colors.inkSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun PaperBackground(
    modifier: Modifier = Modifier,
    pattern: PaperPattern = PaperPattern.RULED,
    showMarginLine: Boolean = false,
    content: @Composable BoxScope.() -> Unit,
) {
    val colors = DishaTheme.colors
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.paperCanvas)
    ) {
        if (pattern != PaperPattern.CLEAN) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val lineGap = 34.dp.toPx()
                when (pattern) {
                    PaperPattern.RULED -> {
                        var y = lineGap
                        while (y < size.height) {
                            drawLine(
                                color = colors.ruledLine,
                                start = Offset(0f, y),
                                end = Offset(size.width, y),
                                strokeWidth = 1.dp.toPx(),
                            )
                            y += lineGap
                        }
                        if (showMarginLine) {
                            val marginX = 24.dp.toPx()
                            drawLine(
                                color = colors.marginLine,
                                start = Offset(marginX, 0f),
                                end = Offset(marginX, size.height),
                                strokeWidth = 1.dp.toPx(),
                            )
                        }
                    }

                    PaperPattern.DOT_GRID -> {
                        val dotGap = 24.dp.toPx()
                        val dotRadius = 1.1.dp.toPx()
                        var y = dotGap
                        while (y < size.height) {
                            var x = dotGap
                            while (x < size.width) {
                                drawCircle(
                                    color = colors.ruledLine,
                                    radius = dotRadius,
                                    center = Offset(x, y),
                                )
                                x += dotGap
                            }
                            y += dotGap
                        }
                    }

                    PaperPattern.CLEAN -> Unit
                }
            }
        }
        content()
    }
}

@Composable
fun SketchCard(
    modifier: Modifier = Modifier,
    seed: Int = 101,
    backgroundColor: Color = DishaTheme.colors.paperSurface,
    borderColor: Color = DishaTheme.colors.inkStrokeSubtle,
    accentStripColor: Color? = null,
    cornerRadius: Dp = 14.dp,
    strokeWidth: Dp = 1.3.dp,
    wobble: Dp = 1.1.dp,
    elevated: Boolean = true,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = DishaTheme.colors
    val shape = RoundedCornerShape(cornerRadius)
    val baseModifier = modifier
        .sketchSurface(
            fillColor = backgroundColor,
            strokeColor = borderColor,
            shadowColor = if (elevated) colors.inkShadow else Color.Transparent,
            cornerRadius = cornerRadius,
            strokeWidth = strokeWidth,
            wobble = wobble,
            shadowOffset = if (elevated) 2.dp else 0.dp,
            seed = seed,
        )
        .clip(shape)
        .let { m ->
            if (onClick != null) m.clickable(onClick = onClick) else m
        }

    Column(modifier = baseModifier) {
        if (accentStripColor != null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.5.dp)
                    .background(accentStripColor.copy(alpha = 0.85f))
            )
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(contentPadding),
            content = content,
        )
    }
}

enum class SketchButtonVariant {
    PRIMARY,
    CORAL,
    SECONDARY,
    ACCENT,
    DANGER,
    GHOST,
}

@Composable
fun SketchButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    variant: SketchButtonVariant = SketchButtonVariant.PRIMARY,
    leadingIcon: ImageVector? = null,
    enabled: Boolean = true,
    seed: Int = text.hashCode(),
) {
    val colors = DishaTheme.colors
    val (fill, stroke, contentColor) = when (variant) {
        SketchButtonVariant.PRIMARY -> Triple(colors.inkPrimary, colors.inkPrimary, colors.paperSurface)
        SketchButtonVariant.CORAL -> Triple(colors.coralPrimary, colors.coralPressed, colors.onCoral)
        SketchButtonVariant.SECONDARY -> Triple(colors.paperParchment, colors.inkStrokeSubtle, colors.inkPrimary)
        SketchButtonVariant.ACCENT -> Triple(colors.blueInk, colors.blueInk, colors.onAccent)
        SketchButtonVariant.DANGER -> Triple(colors.correctionRedContainer, colors.correctionRed, colors.correctionRed)
        SketchButtonVariant.GHOST -> Triple(Color.Transparent, Color.Transparent, colors.blueInk)
    }

    val surfaceMod = if (variant == SketchButtonVariant.GHOST) {
        modifier
    } else {
        modifier.sketchSurface(
            fillColor = fill,
            strokeColor = stroke,
            shadowColor = if (enabled && variant != SketchButtonVariant.SECONDARY) colors.inkShadow else Color.Transparent,
            cornerRadius = 11.dp,
            strokeWidth = 1.4.dp,
            wobble = 0.9.dp,
            shadowOffset = 2.dp,
            seed = seed,
        )
    }

    Row(
        modifier = surfaceMod
            .defaultMinSize(minWidth = 60.dp, minHeight = 48.dp)
            .clip(RoundedCornerShape(11.dp))
            .let { if (!enabled) it.alpha(0.48f) else it }
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (leadingIcon != null) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
        }
        Text(
            text = text,
            style = DishaTheme.typography.label,
            color = contentColor,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * Editorial callout with hanging opening quotation mark so every line of body text
 * snaps cleanly to the same left alignment rail.
 */
@Composable
fun HangingQuoteCallout(
    quote: String,
    attribution: String,
    modifier: Modifier = Modifier,
) {
    val colors = DishaTheme.colors
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Text(
            text = "“",
            style = DishaTheme.typography.displayTitle,
            color = colors.coralPrimary,
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "$quote”",
                style = DishaTheme.typography.body,
                color = colors.inkPrimary,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "— $attribution",
                style = DishaTheme.typography.marginNote,
                color = colors.inkSecondary,
            )
        }
    }
}

@Composable
fun SketchIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = DishaTheme.colors.inkPrimary,
    backgroundColor: Color = DishaTheme.colors.paperParchment,
    borderColor: Color = DishaTheme.colors.inkStrokeSubtle,
    selected: Boolean = false,
    seed: Int = contentDescription.hashCode(),
) {
    val colors = DishaTheme.colors
    val bg = if (selected) colors.blueInkContainer else backgroundColor
    val border = if (selected) colors.blueInk else borderColor
    val iconTint = if (selected) colors.blueInk else tint

    Box(
        modifier = modifier
            .size(48.dp)
            .sketchSurface(
                fillColor = bg,
                strokeColor = border,
                cornerRadius = 12.dp,
                strokeWidth = 1.2.dp,
                wobble = 0.8.dp,
                shadowOffset = 0.dp,
                seed = seed,
            )
            .clip(RoundedCornerShape(12.dp))
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = iconTint,
            modifier = Modifier.size(21.dp),
        )
    }
}

@Composable
fun NotebookSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    annotation: String? = null,
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null,
    underlineColor: Color = DishaTheme.colors.coralPrimary,
    seed: Int = title.hashCode(),
) {
    val colors = DishaTheme.colors
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Bottom,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            if (!annotation.isNullOrBlank()) {
                Text(
                    text = annotation,
                    style = DishaTheme.typography.marginNote,
                    color = colors.coralPrimary,
                )
            }
            Text(
                text = title,
                style = DishaTheme.typography.sectionHeader,
                color = colors.inkPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Canvas(
                modifier = Modifier
                    .width(56.dp)
                    .height(5.dp)
            ) {
                val path = SketchInkEngine.buildWavyLinePath(
                    startX = 0f,
                    endX = size.width,
                    y = size.height * 0.55f,
                    seed = seed,
                    amplitudePx = 1.4.dp.toPx(),
                    segments = 5,
                )
                drawPath(
                    path = path,
                    color = underlineColor,
                    style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round),
                )
            }
        }

        if (actionLabel != null && onActionClick != null) {
            Box(
                modifier = Modifier
                    .defaultMinSize(minHeight = 44.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(colors.paperParchment)
                    .clickable(onClick = onActionClick)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = actionLabel,
                    style = DishaTheme.typography.badge,
                    color = colors.inkPrimary,
                )
            }
        }
    }
}

@Composable
fun HandDrawnDivider(
    modifier: Modifier = Modifier,
    color: Color = DishaTheme.colors.inkStrokeSubtle,
    withCenterMotif: Boolean = false,
    seed: Int = 77,
) {
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(10.dp)
    ) {
        val midY = size.height / 2f
        if (!withCenterMotif) {
            val path = SketchInkEngine.buildWavyLinePath(
                startX = 0f,
                endX = size.width,
                y = midY,
                seed = seed,
                amplitudePx = 0.9.dp.toPx(),
                segments = 10,
            )
            drawPath(
                path = path,
                color = color,
                style = Stroke(width = 1.1.dp.toPx(), cap = StrokeCap.Round),
            )
        } else {
            val center = size.width / 2f
            val gap = 14.dp.toPx()
            val leftPath = SketchInkEngine.buildWavyLinePath(0f, (center - gap).coerceAtLeast(0f), midY, seed, 0.9.dp.toPx(), 5)
            val rightPath = SketchInkEngine.buildWavyLinePath((center + gap).coerceAtMost(size.width), size.width, midY, seed + 9, 0.9.dp.toPx(), 5)
            drawPath(leftPath, color, style = Stroke(1.1.dp.toPx(), cap = StrokeCap.Round))
            drawPath(rightPath, color, style = Stroke(1.1.dp.toPx(), cap = StrokeCap.Round))
            val d = 3.5.dp.toPx()
            val diamond = androidx.compose.ui.graphics.Path().apply {
                moveTo(center, midY - d)
                lineTo(center + d, midY)
                lineTo(center, midY + d)
                lineTo(center - d, midY)
                close()
            }
            drawPath(diamond, color, style = Stroke(1.2.dp.toPx(), join = StrokeJoin.Round))
        }
    }
}

@Composable
fun SketchProgressBar(
    progress: Float,
    modifier: Modifier = Modifier,
    fillColor: Color = DishaTheme.colors.coralPrimary,
    trackColor: Color = DishaTheme.colors.paperSurfaceAlt,
    borderColor: Color = DishaTheme.colors.inkStrokeSubtle,
    height: Dp = 10.dp,
    seed: Int = 42,
) {
    val clamped = progress.coerceIn(0f, 1f)
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
    ) {
        val radius = size.height / 2f
        val trackPath = SketchInkEngine.buildSketchRoundedRectPath(
            width = size.width,
            height = size.height,
            cornerRadius = radius,
            seed = seed,
            wobblePx = 0.6.dp.toPx(),
            insetPx = 0.8.dp.toPx(),
        )
        drawPath(trackPath, color = trackColor)
        if (clamped > 0.01f) {
            val fillWidth = (size.width * clamped).coerceAtLeast(size.height * 0.7f)
            val fillPath = SketchInkEngine.buildSketchRoundedRectPath(
                width = fillWidth,
                height = size.height,
                cornerRadius = radius,
                seed = seed + 3,
                wobblePx = 0.5.dp.toPx(),
                insetPx = 1.4.dp.toPx(),
            )
            drawPath(fillPath, color = fillColor)
        }
        drawPath(
            path = trackPath,
            color = borderColor,
            style = Stroke(width = 1.1.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
    }
}

@Composable
fun SketchCheckbox(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    seed: Int = label.hashCode(),
) {
    val colors = DishaTheme.colors
    Row(
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(role = Role.Checkbox) { onCheckedChange(!checked) }
            .padding(vertical = 6.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Canvas(modifier = Modifier.size(23.dp)) {
            val boxPath = SketchInkEngine.buildSketchRoundedRectPath(
                width = size.width,
                height = size.height,
                cornerRadius = 5.dp.toPx(),
                seed = seed,
                wobblePx = 0.7.dp.toPx(),
                insetPx = 1.5.dp.toPx(),
            )
            drawPath(
                path = boxPath,
                color = if (checked) colors.amberContainer else colors.paperSurface,
            )
            drawPath(
                path = boxPath,
                color = if (checked) colors.coralPrimary else colors.inkStroke,
                style = Stroke(width = 1.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
            )
            if (checked) {
                val tick = SketchInkEngine.buildSketchCheckmarkPath(size.width, seed + 5)
                drawPath(
                    path = tick,
                    color = colors.coralPrimary,
                    style = Stroke(width = 2.3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
                )
            }
        }
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = label,
            style = DishaTheme.typography.body,
            color = colors.inkPrimary,
        )
    }
}

@Composable
fun SketchRadioButton(
    selected: Boolean,
    onClick: () -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    seed: Int = label.hashCode(),
) {
    val colors = DishaTheme.colors
    Row(
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(role = Role.RadioButton, onClick = onClick)
            .padding(vertical = 6.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Canvas(modifier = Modifier.size(23.dp)) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val outer = SketchInkEngine.buildSketchCirclePath(
                center = center,
                radius = size.minDimension * 0.42f,
                seed = seed,
                wobblePx = 0.7.dp.toPx(),
            )
            drawPath(
                path = outer,
                color = if (selected) colors.amberContainer else colors.paperSurface,
            )
            drawPath(
                path = outer,
                color = if (selected) colors.coralPrimary else colors.inkStroke,
                style = Stroke(width = 1.5.dp.toPx(), cap = StrokeCap.Round),
            )
            if (selected) {
                val dot = SketchInkEngine.buildSketchCirclePath(
                    center = center,
                    radius = size.minDimension * 0.19f,
                    seed = seed + 13,
                    wobblePx = 0.4.dp.toPx(),
                )
                drawPath(path = dot, color = colors.coralPrimary)
            }
        }
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = label,
            style = DishaTheme.typography.body,
            color = colors.inkPrimary,
        )
    }
}

enum class InkBadgeTone {
    NEUTRAL,
    BLUE_INK,
    AMBER,
    SUCCESS,
    DANGER,
    REVIEW,
    DARK_ON_CHARCOAL,
}

@Composable
fun InkBadge(
    text: String,
    modifier: Modifier = Modifier,
    tone: InkBadgeTone = InkBadgeTone.NEUTRAL,
    seed: Int = text.hashCode(),
) {
    val colors = DishaTheme.colors
    val (bg, stroke, textColor) = when (tone) {
        InkBadgeTone.NEUTRAL -> Triple(colors.paperParchment, colors.inkStrokeSubtle, colors.inkSecondary)
        InkBadgeTone.BLUE_INK -> Triple(colors.blueInkContainer, colors.blueInk.copy(alpha = 0.45f), colors.blueInk)
        InkBadgeTone.AMBER -> Triple(colors.amberContainer, colors.coralPrimary.copy(alpha = 0.55f), colors.inkPrimary)
        InkBadgeTone.SUCCESS -> Triple(colors.successGreenContainer, colors.successGreen.copy(alpha = 0.45f), colors.successGreen)
        InkBadgeTone.DANGER -> Triple(colors.correctionRedContainer, colors.correctionRed.copy(alpha = 0.5f), colors.correctionRed)
        InkBadgeTone.REVIEW -> Triple(colors.reviewIndigoContainer, colors.reviewIndigo.copy(alpha = 0.45f), colors.reviewIndigo)
        InkBadgeTone.DARK_ON_CHARCOAL -> Triple(colors.darkAnchorElevated, colors.darkAnchorStroke, colors.onDarkAnchor)
    }

    Box(
        modifier = modifier
            .sketchSurface(
                fillColor = bg,
                strokeColor = stroke,
                cornerRadius = 999.dp,
                strokeWidth = 1.0.dp,
                wobble = 0.5.dp,
                shadowOffset = 0.dp,
                seed = seed,
            )
            .padding(horizontal = 10.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = DishaTheme.typography.badge,
            color = textColor,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * Clean 3-way persistent study language selector (हिन्दी | English | Bilingual).
 * Keeps every pill on a single crisp line with zero wrapping or clipping.
 */
@Composable
fun LanguageSegmentedToggle(
    selected: StudyLanguage,
    onSelect: (StudyLanguage) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        StudyLanguage.entries.forEach { lang ->
            NotebookTab(
                label = lang.shortLabel,
                selected = selected == lang,
                onClick = { onSelect(lang) },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

/**
 * Anthropic-inspired oat-toned pill tab with crisp editorial active state.
 */
@Composable
fun NotebookTab(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    seed: Int = label.hashCode(),
) {
    val colors = DishaTheme.colors
    Row(
        modifier = modifier
            .defaultMinSize(minHeight = 38.dp)
            .let { m ->
                if (selected) {
                    m.sketchSurface(
                        fillColor = colors.inkPrimary,
                        strokeColor = colors.inkPrimary,
                        cornerRadius = 999.dp,
                        strokeWidth = 1.2.dp,
                        wobble = 0.6.dp,
                        shadowOffset = 0.dp,
                        seed = seed,
                    )
                } else {
                    m.sketchSurface(
                        fillColor = colors.paperParchment,
                        strokeColor = colors.inkStrokeSubtle,
                        cornerRadius = 999.dp,
                        strokeWidth = 1.0.dp,
                        wobble = 0.5.dp,
                        shadowOffset = 0.dp,
                        seed = seed,
                    )
                }
            }
            .clip(RoundedCornerShape(999.dp))
            .clickable(role = Role.Tab, onClick = onClick)
            .padding(horizontal = 11.dp, vertical = 7.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (selected) {
            Box(
                modifier = Modifier
                    .size(5.dp)
                    .clip(CircleShape)
                    .background(colors.coralPrimary)
            )
            Spacer(modifier = Modifier.width(5.dp))
        }
        Text(
            text = label,
            style = DishaTheme.typography.badge,
            color = if (selected) colors.paperSurface else colors.inkSecondary,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

data class BottomNavDestination(
    val route: String,
    val label: String,
    val icon: ImageVector,
)

@Composable
fun HandDrawnBottomNavigation(
    items: List<BottomNavDestination>,
    currentRoute: String,
    onSelect: (BottomNavDestination) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = DishaTheme.colors
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(colors.paperSurface)
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(2.dp)
        ) {
            val line = SketchInkEngine.buildWavyLinePath(
                startX = 0f,
                endX = size.width,
                y = size.height / 2f,
                seed = 909,
                amplitudePx = 0.8.dp.toPx(),
                segments = 14,
            )
            drawPath(line, colors.inkStrokeSubtle, style = Stroke(1.2.dp.toPx(), cap = StrokeCap.Round))
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            items.forEach { item ->
                val isSelected = currentRoute == item.route
                val iconTint = if (isSelected) colors.coralPrimary else colors.inkSecondary
                val labelColor = if (isSelected) colors.inkPrimary else colors.inkSecondary
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 52.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .let { m ->
                            if (isSelected) {
                                m.sketchSurface(
                                    fillColor = colors.paperParchment,
                                    strokeColor = colors.coralPrimary.copy(alpha = 0.45f),
                                    cornerRadius = 12.dp,
                                    strokeWidth = 1.2.dp,
                                    wobble = 0.7.dp,
                                    shadowOffset = 0.dp,
                                    seed = item.route.hashCode(),
                                )
                            } else {
                                m
                            }
                        }
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            role = Role.Tab,
                            onClick = { onSelect(item) },
                        )
                        .padding(vertical = 6.dp, horizontal = 2.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Icon(
                        imageVector = item.icon,
                        contentDescription = item.label,
                        tint = iconTint,
                        modifier = Modifier.size(21.dp),
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = item.label,
                        style = DishaTheme.typography.badge.copy(
                            fontSize = 11.sp,
                            letterSpacing = 0.sp,
                        ),
                        color = labelColor,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
fun SketchTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    label: String? = null,
    leadingIcon: ImageVector? = null,
    singleLine: Boolean = true,
    minLines: Int = 1,
    keyboardType: androidx.compose.ui.text.input.KeyboardType = androidx.compose.ui.text.input.KeyboardType.Text,
    keyboardOptions: KeyboardOptions = KeyboardOptions(keyboardType = keyboardType),
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    seed: Int = placeholder.hashCode(),
) {
    val colors = DishaTheme.colors
    val visualTransformation = if (keyboardType == androidx.compose.ui.text.input.KeyboardType.Password) {
        androidx.compose.ui.text.input.PasswordVisualTransformation()
    } else {
        androidx.compose.ui.text.input.VisualTransformation.None
    }
    Column(modifier = modifier.fillMaxWidth()) {
        if (!label.isNullOrBlank()) {
            Text(
                text = label,
                style = DishaTheme.typography.label,
                color = colors.inkSecondary,
                modifier = Modifier.padding(bottom = 6.dp),
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 48.dp)
                .sketchSurface(
                    fillColor = colors.paperSurface,
                    strokeColor = colors.inkStrokeSubtle,
                    cornerRadius = 12.dp,
                    strokeWidth = 1.3.dp,
                    wobble = 0.8.dp,
                    shadowOffset = 0.dp,
                    seed = seed,
                )
                .padding(horizontal = 14.dp, vertical = 12.dp)
                .semantics { contentDescription = label ?: placeholder },
            verticalAlignment = if (singleLine) Alignment.CenterVertically else Alignment.Top,
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = colors.inkSecondary,
                    modifier = Modifier
                        .padding(end = 10.dp)
                        .size(20.dp),
                )
            }
            Box(modifier = Modifier.weight(1f)) {
                if (value.isEmpty()) {
                    Text(
                        text = placeholder,
                        style = DishaTheme.typography.body,
                        color = colors.inkTertiary,
                    )
                }
                CompositionLocalProvider(LocalContentColor provides colors.inkPrimary) {
                    BasicTextField(
                        value = value,
                        onValueChange = onValueChange,
                        singleLine = singleLine,
                        minLines = minLines,
                        visualTransformation = visualTransformation,
                        textStyle = DishaTheme.typography.body.merge(TextStyle(color = colors.inkPrimary)),
                        cursorBrush = SolidColor(colors.coralPrimary),
                        keyboardOptions = keyboardOptions,
                        keyboardActions = keyboardActions,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}
