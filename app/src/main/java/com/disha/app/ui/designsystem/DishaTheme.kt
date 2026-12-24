package com.disha.app.ui.designsystem

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Disha Academic Notebook Palette synthesized from:
 * - Looseleaf (deterministic ink strokes & warm paper)
 * - VoltAgent/awesome-design-md:
 *   - anthropic/DESIGN.md (warm ivory #FAF9F5, espresso ink #141413, oat pills #E8E6DC, hairlines #DEDCD1)
 *   - claude/DESIGN.md (warm coral CTA #CC785C, parchment card #EFE9DE, dark anchor band #181715)
 *   - notion/DESIGN.md & todoist/DESIGN.md (calm pastel semantic tiles: mint, peach, butter, lavender)
 */
@Immutable
data class DishaColors(
    val isDark: Boolean,
    val paperCanvas: Color,
    val paperSurface: Color,
    val paperParchment: Color,
    val paperSurfaceAlt: Color,
    val paperHighlight: Color,
    // Claude-inspired high-contrast dark charcoal anchor card (works in both light & dark modes)
    val darkAnchorSurface: Color,
    val darkAnchorElevated: Color,
    val onDarkAnchor: Color,
    val onDarkAnchorMuted: Color,
    val darkAnchorStroke: Color,
    // Ink & Hairlines
    val inkPrimary: Color,
    val inkSecondary: Color,
    val inkTertiary: Color,
    val inkStroke: Color,
    val inkStrokeSubtle: Color,
    val inkShadow: Color,
    val ruledLine: Color,
    val marginLine: Color,
    // Brand & Editorial Accents
    val coralPrimary: Color,
    val coralPressed: Color,
    val onCoral: Color,
    val blueInk: Color,
    val blueInkContainer: Color,
    val amberHighlight: Color,
    val amberContainer: Color,
    val correctionRed: Color,
    val correctionRedContainer: Color,
    val successGreen: Color,
    val successGreenContainer: Color,
    val reviewIndigo: Color,
    val reviewIndigoContainer: Color,
    val onAccent: Color,
    // Notion/Todoist calm pastel tile tints
    val tintMint: Color,
    val tintPeach: Color,
    val tintButter: Color,
    val tintLavender: Color,
    val tintSky: Color,
)

val LightNotebookColors = DishaColors(
    isDark = false,
    paperCanvas = Color(0xFFFAF9F5),
    paperSurface = Color(0xFFFFFFFF),
    paperParchment = Color(0xFFEFE9DE),
    paperSurfaceAlt = Color(0xFFE8E6DC),
    paperHighlight = Color(0xFFF8F5E8),
    darkAnchorSurface = Color(0xFF181715),
    darkAnchorElevated = Color(0xFF262421),
    onDarkAnchor = Color(0xFFFAF9F5),
    onDarkAnchorMuted = Color(0xFFB5AFA6),
    darkAnchorStroke = Color(0xFF47433D),
    inkPrimary = Color(0xFF141413),
    inkSecondary = Color(0xFF5E5D59),
    inkTertiary = Color(0xFF87867F),
    inkStroke = Color(0xFF3A3630),
    inkStrokeSubtle = Color(0xFFDEDCD1),
    inkShadow = Color(0x16141413),
    ruledLine = Color(0x115E5D59),
    marginLine = Color(0x20CC785C),
    coralPrimary = Color(0xFFCC785C),
    coralPressed = Color(0xFFA9583E),
    onCoral = Color(0xFFFFFFFF),
    blueInk = Color(0xFF2B547E),
    blueInkContainer = Color(0xFFDCECFA),
    amberHighlight = Color(0xFFCC785C),
    amberContainer = Color(0xFFFFE8D4),
    correctionRed = Color(0xFFB4433B),
    correctionRedContainer = Color(0xFFF7DFDD),
    successGreen = Color(0xFF2E6F4E),
    successGreenContainer = Color(0xFFD9F3E1),
    reviewIndigo = Color(0xFF5B4B8A),
    reviewIndigoContainer = Color(0xFFE6E0F5),
    onAccent = Color(0xFFFAF9F5),
    tintMint = Color(0xFFEBF5F0),
    tintPeach = Color(0xFFFFEFE5),
    tintButter = Color(0xFFFFF5DB),
    tintLavender = Color(0xFFEEEAF9),
    tintSky = Color(0xFFEAF3FC),
)

val DarkNotebookColors = DishaColors(
    isDark = true,
    paperCanvas = Color(0xFF161513),
    paperSurface = Color(0xFF22201D),
    paperParchment = Color(0xFF2A2723),
    paperSurfaceAlt = Color(0xFF312E29),
    paperHighlight = Color(0xFF342C22),
    darkAnchorSurface = Color(0xFF2A2622),
    darkAnchorElevated = Color(0xFF35302B),
    onDarkAnchor = Color(0xFFFAF9F5),
    onDarkAnchorMuted = Color(0xFFC2BBB0),
    darkAnchorStroke = Color(0xFF6B655C),
    inkPrimary = Color(0xFFFAF9F5),
    inkSecondary = Color(0xFFB5AEA1),
    inkTertiary = Color(0xFF8A857B),
    inkStroke = Color(0xFF9C9488),
    inkStrokeSubtle = Color(0xFF3B3833),
    inkShadow = Color(0x4D000000),
    ruledLine = Color(0x12B5AEA1),
    marginLine = Color(0x24E29A7C),
    coralPrimary = Color(0xFFD9876B),
    coralPressed = Color(0xFFBE6E52),
    onCoral = Color(0xFF181715),
    blueInk = Color(0xFF7AAAD6),
    blueInkContainer = Color(0xFF233344),
    amberHighlight = Color(0xFFE29A7C),
    amberContainer = Color(0xFF3D2E23),
    correctionRed = Color(0xFFE07A72),
    correctionRedContainer = Color(0xFF3D2422),
    successGreen = Color(0xFF69B38B),
    successGreenContainer = Color(0xFF1E3429),
    reviewIndigo = Color(0xFFA799D6),
    reviewIndigoContainer = Color(0xFF2D273D),
    onAccent = Color(0xFF181715),
    tintMint = Color(0xFF1E2D26),
    tintPeach = Color(0xFF33261F),
    tintButter = Color(0xFF332D1D),
    tintLavender = Color(0xFF2A2638),
    tintSky = Color(0xFF1F2B38),
)

@Immutable
data class DishaSpacing(
    val xxs: Dp = 4.dp,
    val xs: Dp = 8.dp,
    val sm: Dp = 12.dp,
    val md: Dp = 16.dp,
    val lg: Dp = 20.dp,
    val xl: Dp = 28.dp,
    val xxl: Dp = 36.dp,
)

@Immutable
data class DishaTypographySet(
    val displayTitle: TextStyle,
    val sectionHeader: TextStyle,
    val cardTitle: TextStyle,
    val questionStem: TextStyle,
    val body: TextStyle,
    val bodySmall: TextStyle,
    val label: TextStyle,
    val badge: TextStyle,
    val marginNote: TextStyle,
    val tabularNumber: TextStyle,
)

private val DevanagariSafePlatformStyle = PlatformTextStyle(includeFontPadding = true)

val DishaTypography = DishaTypographySet(
    displayTitle = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.Bold,
        fontSize = 26.sp,
        lineHeight = 35.sp,
        letterSpacing = (-0.4).sp,
        platformStyle = DevanagariSafePlatformStyle,
    ),
    sectionHeader = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 28.sp,
        letterSpacing = (-0.2).sp,
        platformStyle = DevanagariSafePlatformStyle,
    ),
    cardTitle = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 24.sp,
        platformStyle = DevanagariSafePlatformStyle,
    ),
    questionStem = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 16.sp,
        lineHeight = 26.sp,
        platformStyle = DevanagariSafePlatformStyle,
    ),
    body = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 24.sp,
        platformStyle = DevanagariSafePlatformStyle,
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 13.5.sp,
        lineHeight = 20.sp,
        platformStyle = DevanagariSafePlatformStyle,
    ),
    label = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        lineHeight = 19.sp,
        letterSpacing = 0.15.sp,
        platformStyle = DevanagariSafePlatformStyle,
    ),
    badge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 11.5.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.25.sp,
        platformStyle = DevanagariSafePlatformStyle,
    ),
    marginNote = TextStyle(
        fontFamily = FontFamily.Serif,
        fontStyle = FontStyle.Italic,
        fontWeight = FontWeight.Medium,
        fontSize = 12.5.sp,
        lineHeight = 18.sp,
        platformStyle = DevanagariSafePlatformStyle,
    ),
    tabularNumber = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 18.sp,
        lineHeight = 24.sp,
        fontFeatureSettings = "tnum",
        platformStyle = DevanagariSafePlatformStyle,
    ),
)

val LocalDishaColors = staticCompositionLocalOf { LightNotebookColors }
val LocalDishaSpacing = staticCompositionLocalOf { DishaSpacing() }
val LocalDishaTypography = staticCompositionLocalOf { DishaTypography }

object DishaTheme {
    val colors: DishaColors
        @Composable get() = LocalDishaColors.current

    val spacing: DishaSpacing
        @Composable get() = LocalDishaSpacing.current

    val typography: DishaTypographySet
        @Composable get() = LocalDishaTypography.current
}

@Composable
fun DishaNotebookTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val palette = if (darkTheme) DarkNotebookColors else LightNotebookColors

    val materialScheme = if (darkTheme) {
        darkColorScheme(
            primary = palette.coralPrimary,
            onPrimary = palette.onCoral,
            primaryContainer = palette.amberContainer,
            secondary = palette.blueInk,
            onSecondary = palette.onAccent,
            background = palette.paperCanvas,
            onBackground = palette.inkPrimary,
            surface = palette.paperSurface,
            onSurface = palette.inkPrimary,
            surfaceVariant = palette.paperSurfaceAlt,
            onSurfaceVariant = palette.inkSecondary,
            outline = palette.inkStrokeSubtle,
            error = palette.correctionRed,
        )
    } else {
        lightColorScheme(
            primary = palette.coralPrimary,
            onPrimary = palette.onCoral,
            primaryContainer = palette.amberContainer,
            secondary = palette.blueInk,
            onSecondary = palette.onAccent,
            background = palette.paperCanvas,
            onBackground = palette.inkPrimary,
            surface = palette.paperSurface,
            onSurface = palette.inkPrimary,
            surfaceVariant = palette.paperSurfaceAlt,
            onSurfaceVariant = palette.inkSecondary,
            outline = palette.inkStrokeSubtle,
            error = palette.correctionRed,
        )
    }

    val materialTypography = Typography(
        headlineMedium = DishaTypography.displayTitle,
        titleLarge = DishaTypography.sectionHeader,
        titleMedium = DishaTypography.cardTitle,
        bodyLarge = DishaTypography.body,
        bodyMedium = DishaTypography.bodySmall,
        labelLarge = DishaTypography.label,
        labelSmall = DishaTypography.badge,
    )

    CompositionLocalProvider(
        LocalDishaColors provides palette,
        LocalDishaSpacing provides DishaSpacing(),
        LocalDishaTypography provides DishaTypography,
    ) {
        MaterialTheme(
            colorScheme = materialScheme,
            typography = materialTypography,
            content = content,
        )
    }
}
