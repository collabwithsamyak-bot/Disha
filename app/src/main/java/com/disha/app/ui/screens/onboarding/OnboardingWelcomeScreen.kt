package com.disha.app.ui.screens.onboarding

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.disha.app.domain.model.StudyLanguage
import com.disha.app.ui.designsystem.DishaBrandMark
import com.disha.app.ui.designsystem.DishaTheme
import com.disha.app.ui.designsystem.EditorialDarkCard
import com.disha.app.ui.designsystem.HandDrawnDivider
import com.disha.app.ui.designsystem.InkBadge
import com.disha.app.ui.designsystem.InkBadgeTone
import com.disha.app.ui.designsystem.LanguageSegmentedToggle
import com.disha.app.ui.designsystem.NotebookTab
import com.disha.app.ui.designsystem.PaperBackground
import com.disha.app.ui.designsystem.PaperPattern
import com.disha.app.ui.designsystem.SketchButton
import com.disha.app.ui.designsystem.SketchButtonVariant
import com.disha.app.ui.designsystem.SketchCard
import com.disha.app.ui.designsystem.SketchGoalRing
import com.disha.app.ui.designsystem.SketchIconButton
import com.disha.app.ui.designsystem.SketchProgressBar
import com.disha.app.ui.designsystem.SketchTextField
import kotlinx.coroutines.delay

private enum class OnboardingStep(val endowedProgress: Float, val label: String) {
    VALUE_PREVIEW(0.22f, "Step 1 of 4 · Preview"),
    GOAL_SELECT(0.48f, "Step 2 of 4 · Goal"),
    PERSONALIZE(0.72f, "Step 3 of 4 · Plan"),
    PREPARING(0.86f, "Personalizing Plan…"),
    AUTH_GATE(0.94f, "Step 4 · Save Plan"),
}

private enum class AuthFormMode {
    SIGN_IN,
    SIGN_UP,
}

private data class ExamGoalOption(
    val examId: String,
    val title: String,
    val subtitle: String,
    val identityTag: String,
)

private val PRIMARY_ONBOARDING_EXAMS = listOf(
    ExamGoalOption("rpsc-ras", "RPSC RAS", "Pre & Mains · State PSC", "Consistent RAS Aspirant"),
    ExamGoalOption("rpsc-si", "RPSC SI", "Sub-Inspector & PC", "Focused SI Aspirant"),
    ExamGoalOption("rssb-cet", "RSSB CET (Grad)", "Patwar · Jr. Acct · TRA", "Focused CET Scholar"),
    ExamGoalOption("rssb-cet-12th", "RSSB CET (12th)", "LDC · Constable · Forest", "Focused CET Scholar"),
    ExamGoalOption("raj-patwar", "RSSB Patwar", "Revenue & Rajasthan GK", "Disciplined Patwar Aspirant"),
    ExamGoalOption("rssb-vdo", "RSSB VDO", "Gram Vikas Adhikari", "Committed VDO Aspirant"),
    ExamGoalOption("reet", "REET / 3rd Gr.", "Level 1, 2 & Mains", "Dedicated Teaching Aspirant"),
    ExamGoalOption("raj-police", "Raj. Police", "Constable Recruitment", "Disciplined Police Aspirant"),
)

private val MORE_ONBOARDING_EXAMS = listOf(
    ExamGoalOption("rpsc-eo-ro", "RPSC EO / RO", "Municipalities & GK", "Focused EO/RO Aspirant"),
    ExamGoalOption("rpsc-lecturer", "1st Gr. Lecturer", "RPSC School Lecturer", "Dedicated Lecturer Aspirant"),
    ExamGoalOption("rpsc-2nd-grade", "2nd Gr. Teacher", "RPSC Senior Teacher", "Dedicated Teacher Aspirant"),
    ExamGoalOption("rssb-jr-accountant", "Jr. Accountant", "RSSB Finance & TRA", "Focused Accounts Aspirant"),
    ExamGoalOption("rssb-ldc", "RSSB LDC", "Clerk Grade-II", "Consistent LDC Aspirant"),
    ExamGoalOption("rssb-forest-guard", "Forest Guard", "Vanpal & Vanrakshak", "Dedicated Forest Aspirant"),
    ExamGoalOption("rssb-ia", "Informatics Asst.", "Suchna Sahayak (IA)", "Focused IT Aspirant"),
    ExamGoalOption("rssb-pashu-parichar", "Pashu Parichar", "Animal Attendant", "Consistent State Aspirant"),
)

private val ALL_ONBOARDING_EXAMS = PRIMARY_ONBOARDING_EXAMS + MORE_ONBOARDING_EXAMS

/**
 * High-retention 4-step onboarding flow -> Mandatory Sign-In:
 * 1. Value Before Auth (real RPSC RAS Prelims Dec 2026 preview + progress ring)
 * 2. Goal First (complete RPSC/RSSB target exam + daily question target + Hindi-default language)
 * 3. Personalize & Brief 1.4s Preparation Transition
 * 4. Mandatory Sign-In / Sign-Up (Google OAuth with provider check + Email; zero Skip bypass)
 */
@Composable
fun OnboardingWelcomeScreen(
    googleOAuthUrl: String?,
    isAuthenticating: Boolean,
    authError: String?,
    onApplyGoalSelection: (examId: String, dailyTarget: Int, language: StudyLanguage) -> Unit,
    onGoogleSignIn: ((String) -> Unit) -> Unit,
    onSignInWithEmail: (String, String, String) -> Unit,
    onSignUpWithEmail: (String, String, String) -> Unit,
    onResendConfirmation: (String) -> Unit,
    onClearError: () -> Unit,
) {
    val colors = DishaTheme.colors
    val uriHandler = LocalUriHandler.current

    var step by remember { mutableStateOf(OnboardingStep.VALUE_PREVIEW) }
    var selectedExamId by remember { mutableStateOf("rpsc-ras") }
    var showMoreExams by remember { mutableStateOf(false) }
    var dailyTarget by remember { mutableIntStateOf(20) }
    var selectedLanguage by remember { mutableStateOf(StudyLanguage.HINDI) }
    var displayName by remember { mutableStateOf("") }
    var authMode by remember { mutableStateOf(AuthFormMode.SIGN_UP) }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }

    val selectedGoal = ALL_ONBOARDING_EXAMS.firstOrNull { it.examId == selectedExamId } ?: PRIMARY_ONBOARDING_EXAMS.first()
    val animatedProgress by animateFloatAsState(
        targetValue = step.endowedProgress,
        animationSpec = tween(durationMillis = 360),
        label = "onboarding_endowed_progress",
    )

    // Brief 1.4s Preparation Transition to build commitment and perceived personalization
    LaunchedEffect(step) {
        if (step == OnboardingStep.PREPARING) {
            onApplyGoalSelection(selectedExamId, dailyTarget, selectedLanguage)
            delay(1350L)
            step = OnboardingStep.AUTH_GATE
        }
    }

    PaperBackground(pattern = PaperPattern.RULED, showMarginLine = true) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Masthead + Endowed Progress Bar (starts at 22%, never 0%, badge never clips)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            if (step != OnboardingStep.VALUE_PREVIEW && step != OnboardingStep.PREPARING) {
                                SketchIconButton(
                                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = "Previous step",
                                    onClick = {
                                        step = when (step) {
                                            OnboardingStep.GOAL_SELECT -> OnboardingStep.VALUE_PREVIEW
                                            OnboardingStep.PERSONALIZE -> OnboardingStep.GOAL_SELECT
                                            OnboardingStep.AUTH_GATE -> OnboardingStep.PERSONALIZE
                                            else -> OnboardingStep.VALUE_PREVIEW
                                        }
                                    },
                                )
                            } else {
                                DishaBrandMark()
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "DISHA · दिशा",
                                    style = DishaTheme.typography.sectionHeader,
                                    color = colors.inkPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = step.label,
                                    style = DishaTheme.typography.badge,
                                    color = colors.coralPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        InkBadge(
                            text = "${(animatedProgress * 100).toInt()}% ready",
                            tone = InkBadgeTone.BLUE_INK,
                        )
                    }
                    SketchProgressBar(
                        progress = animatedProgress,
                        fillColor = colors.coralPrimary,
                        height = 8.dp,
                        seed = 2026,
                    )
                }
            }

            item {
                AnimatedContent(
                    targetState = step,
                    transitionSpec = { fadeIn(tween(240)) togetherWith fadeOut(tween(180)) },
                    label = "onboarding_step_content",
                ) { activeStep ->
                    when (activeStep) {
                        OnboardingStep.VALUE_PREVIEW -> {
                            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                                EditorialDarkCard(seed = 77) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            InkBadge(
                                                text = "RPSC · RSSB · RAJASTHAN GK",
                                                tone = InkBadgeTone.DARK_ON_CHARCOAL,
                                            )
                                            Spacer(modifier = Modifier.height(10.dp))
                                            Text(
                                                text = "Master Rajasthan GK in 10 Minutes a Day",
                                                style = DishaTheme.typography.displayTitle,
                                                color = colors.onDarkAnchor,
                                            )
                                        }
                                        SketchGoalRing(
                                            progress = 0.78f,
                                            centerValue = "6,771",
                                            centerSubtitle = "bilingual Qs",
                                            ringColor = colors.coralPrimary,
                                            trackColor = colors.darkAnchorStroke,
                                            textColor = colors.onDarkAnchor,
                                            subTextColor = colors.onDarkAnchorMuted,
                                            sizeDp = 82.dp,
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Text(
                                        text = "Real exam-pattern questions with instant Hindi + English व्याख्या, SM-2 flashcards, and distraction-free mock tests.",
                                        style = DishaTheme.typography.bodySmall,
                                        color = colors.onDarkAnchorMuted,
                                    )
                                }

                                // Real Visual Mini-Preview of Disha's Bilingual व्याख्या Experience
                                SketchCard(
                                    seed = 84,
                                    backgroundColor = colors.paperSurface,
                                    borderColor = colors.inkStrokeSubtle,
                                    accentStripColor = colors.successGreen,
                                    contentPadding = PaddingValues(16.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        InkBadge(text = "RPSC RAS Prelims · Dec 2026", tone = InkBadgeTone.AMBER)
                                        InkBadge(text = "Live Preview", tone = InkBadgeTone.SUCCESS)
                                    }
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Text(
                                        text = "‘मदील’ निम्नलिखित में से किससे संबंधित है?\n'Madeel' is related to which of the following?",
                                        style = DishaTheme.typography.questionStem,
                                        color = colors.inkPrimary,
                                    )
                                    Spacer(modifier = Modifier.height(10.dp))
                                    SketchCard(
                                        seed = 85,
                                        backgroundColor = colors.tintMint,
                                        borderColor = colors.successGreen.copy(alpha = 0.55f),
                                        wobble = 0.5.dp,
                                        elevated = false,
                                        contentPadding = PaddingValues(12.dp),
                                    ) {
                                        Text(
                                            text = "✓ (A) वस्त्र एवं आभूषण · Clothing and ornaments",
                                            style = DishaTheme.typography.label,
                                            color = colors.successGreen,
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = "व्याख्या: मदील राजस्थान में दशहरे के अवसर पर पहनी जाने वाली पारंपरिक पगड़ी है।",
                                            style = DishaTheme.typography.bodySmall,
                                            color = colors.inkPrimary,
                                        )
                                    }
                                }

                                // Primary Single-Line CTA (Von Restorff + Fitts's Law)
                                SketchButton(
                                    text = "Get started →",
                                    leadingIcon = Icons.AutoMirrored.Rounded.ArrowForward,
                                    variant = SketchButtonVariant.CORAL,
                                    onClick = { step = OnboardingStep.GOAL_SELECT },
                                    modifier = Modifier.fillMaxWidth(),
                                )

                                SketchButton(
                                    text = "Already have an account? Log in",
                                    variant = SketchButtonVariant.GHOST,
                                    onClick = {
                                        authMode = AuthFormMode.SIGN_IN
                                        onClearError()
                                        step = OnboardingStep.AUTH_GATE
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        }

                        OnboardingStep.GOAL_SELECT -> {
                            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                                SketchCard(
                                    seed = 101,
                                    backgroundColor = colors.paperSurface,
                                    contentPadding = PaddingValues(15.dp),
                                ) {
                                    Text(
                                        text = "Which Rajasthan exam are you targeting?",
                                        style = DishaTheme.typography.sectionHeader,
                                        color = colors.inkPrimary,
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "Covers all major RPSC & RSSB exams with exact marking scheme.",
                                        style = DishaTheme.typography.bodySmall,
                                        color = colors.inkSecondary,
                                    )
                                    Spacer(modifier = Modifier.height(12.dp))

                                    val visibleExams = if (showMoreExams) ALL_ONBOARDING_EXAMS else PRIMARY_ONBOARDING_EXAMS
                                    visibleExams.chunked(2).forEach { pair ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            pair.forEach { opt ->
                                                val selected = selectedExamId == opt.examId
                                                SketchCard(
                                                    seed = opt.examId.hashCode(),
                                                    backgroundColor = if (selected) colors.tintPeach else colors.paperCanvas,
                                                    borderColor = if (selected) colors.coralPrimary else colors.inkStrokeSubtle,
                                                    wobble = 0.6.dp,
                                                    elevated = selected,
                                                    contentPadding = PaddingValues(11.dp),
                                                    onClick = { selectedExamId = opt.examId },
                                                    modifier = Modifier.weight(1f),
                                                ) {
                                                    Text(
                                                        text = opt.title,
                                                        style = DishaTheme.typography.label,
                                                        color = colors.inkPrimary,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                    )
                                                    Spacer(modifier = Modifier.height(2.dp))
                                                    Text(
                                                        text = opt.subtitle,
                                                        style = DishaTheme.typography.badge,
                                                        color = if (selected) colors.coralPrimary else colors.inkSecondary,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                    )
                                                }
                                            }
                                            if (pair.size == 1) {
                                                Spacer(modifier = Modifier.weight(1f))
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(8.dp))
                                    }

                                    SketchButton(
                                        text = if (showMoreExams) "Show fewer exams" else "More RPSC / RSSB exams (+${MORE_ONBOARDING_EXAMS.size})",
                                        variant = SketchButtonVariant.GHOST,
                                        onClick = { showMoreExams = !showMoreExams },
                                        modifier = Modifier.fillMaxWidth(),
                                    )

                                    Spacer(modifier = Modifier.height(4.dp))
                                    HandDrawnDivider(seed = 102)
                                    Spacer(modifier = Modifier.height(10.dp))

                                    Text(
                                        text = "Daily study goal",
                                        style = DishaTheme.typography.cardTitle,
                                        color = colors.inkPrimary,
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        listOf(10, 20, 30).forEach { qty ->
                                            NotebookTab(
                                                label = "$qty Qs / day",
                                                selected = dailyTarget == qty,
                                                onClick = { dailyTarget = qty },
                                                modifier = Modifier.weight(1f),
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(12.dp))
                                    Text(
                                        text = "Study language (default: हिन्दी)",
                                        style = DishaTheme.typography.cardTitle,
                                        color = colors.inkPrimary,
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    LanguageSegmentedToggle(
                                        selected = selectedLanguage,
                                        onSelect = { selectedLanguage = it },
                                    )
                                }

                                SketchButton(
                                    text = "Continue →",
                                    leadingIcon = Icons.AutoMirrored.Rounded.ArrowForward,
                                    variant = SketchButtonVariant.CORAL,
                                    onClick = { step = OnboardingStep.PERSONALIZE },
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        }

                        OnboardingStep.PERSONALIZE -> {
                            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                                SketchCard(
                                    seed = 110,
                                    backgroundColor = colors.paperSurface,
                                    contentPadding = PaddingValues(16.dp),
                                ) {
                                    InkBadge(text = selectedGoal.identityTag, tone = InkBadgeTone.AMBER)
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Text(
                                        text = "Personalize your study notebook",
                                        style = DishaTheme.typography.sectionHeader,
                                        color = colors.inkPrimary,
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = "We pre-filled your ${selectedGoal.title} blueprint with $dailyTarget daily questions in ${selectedLanguage.shortLabel}, instant व्याख्या, and SM-2 revision decks.",
                                        style = DishaTheme.typography.bodySmall,
                                        color = colors.inkSecondary,
                                    )
                                    Spacer(modifier = Modifier.height(14.dp))
                                    SketchTextField(
                                        value = displayName,
                                        onValueChange = { displayName = it },
                                        placeholder = "e.g., Aarav Sharma",
                                        label = "What should we call you?",
                                    )
                                    Spacer(modifier = Modifier.height(12.dp))
                                    SketchCard(
                                        seed = 111,
                                        backgroundColor = colors.paperHighlight,
                                        borderColor = colors.inkStrokeSubtle,
                                        wobble = 0.5.dp,
                                        elevated = false,
                                        contentPadding = PaddingValues(12.dp),
                                    ) {
                                        Text(
                                            text = "Pre-filled Track · ${selectedGoal.title}",
                                            style = DishaTheme.typography.label,
                                            color = colors.blueInk,
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = "• $dailyTarget MCQs/day (~$dailyTarget min) in ${selectedLanguage.shortLabel}\n• Today's One Thing: $dailyTarget-Question Daily Quiz\n• Offline Room library + Supabase streak backup",
                                            style = DishaTheme.typography.bodySmall,
                                            color = colors.inkPrimary,
                                        )
                                    }
                                }

                                SketchButton(
                                    text = "Build my plan →",
                                    leadingIcon = Icons.Rounded.AutoAwesome,
                                    variant = SketchButtonVariant.CORAL,
                                    onClick = { step = OnboardingStep.PREPARING },
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        }

                        OnboardingStep.PREPARING -> {
                            EditorialDarkCard(seed = 120) {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    SketchGoalRing(
                                        progress = 0.88f,
                                        centerValue = "88%",
                                        centerSubtitle = "ready",
                                        ringColor = colors.successGreen,
                                        trackColor = colors.darkAnchorStroke,
                                        textColor = colors.onDarkAnchor,
                                        subTextColor = colors.onDarkAnchorMuted,
                                        sizeDp = 96.dp,
                                    )
                                    Text(
                                        text = "Personalizing your Rajasthan GK plan…",
                                        style = DishaTheme.typography.sectionHeader,
                                        color = colors.onDarkAnchor,
                                    )
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        listOf(
                                            "Configuring ${selectedGoal.title} blueprint & marking scheme",
                                            "Setting ${selectedLanguage.shortLabel} medium & detailed व्याख्या",
                                            "Building your $dailyTarget-Question Daily Quiz goal ring",
                                        ).forEach { line ->
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.CheckCircle,
                                                    contentDescription = null,
                                                    tint = colors.successGreen,
                                                    modifier = Modifier.size(18.dp),
                                                )
                                                Text(
                                                    text = line,
                                                    style = DishaTheme.typography.bodySmall,
                                                    color = colors.onDarkAnchorMuted,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        OnboardingStep.AUTH_GATE -> {
                            SketchCard(
                                seed = 88,
                                backgroundColor = colors.paperSurface,
                                borderColor = colors.inkStrokeSubtle,
                                contentPadding = PaddingValues(16.dp),
                            ) {
                                InkBadge(text = "Plan Ready · ${selectedGoal.title}", tone = InkBadgeTone.SUCCESS)
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "Save Your Study Plan",
                                    style = DishaTheme.typography.sectionHeader,
                                    color = colors.inkPrimary,
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Sign in once so your streak, bookmarks, and mock scores sync automatically — full offline study works after login.",
                                    style = DishaTheme.typography.bodySmall,
                                    color = colors.inkSecondary,
                                )

                                if (!googleOAuthUrl.isNullOrBlank()) {
                                    Spacer(modifier = Modifier.height(12.dp))
                                    SketchButton(
                                        text = if (isAuthenticating) "Connecting…" else "Continue with Google",
                                        leadingIcon = Icons.Rounded.AccountCircle,
                                        variant = SketchButtonVariant.CORAL,
                                        enabled = !isAuthenticating,
                                        onClick = {
                                            onClearError()
                                            onApplyGoalSelection(selectedExamId, dailyTarget, selectedLanguage)
                                            onGoogleSignIn { verifiedUrl ->
                                                uriHandler.openUri(verifiedUrl)
                                            }
                                        },
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        HandDrawnDivider(seed = 89, modifier = Modifier.weight(1f))
                                        Text(
                                            text = "or with Email",
                                            style = DishaTheme.typography.marginNote,
                                            color = colors.inkTertiary,
                                        )
                                        HandDrawnDivider(seed = 90, modifier = Modifier.weight(1f))
                                    }
                                }

                                Spacer(modifier = Modifier.height(12.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    NotebookTab(
                                        label = "Create Account",
                                        selected = authMode == AuthFormMode.SIGN_UP,
                                        onClick = {
                                            authMode = AuthFormMode.SIGN_UP
                                            onClearError()
                                        },
                                        modifier = Modifier.weight(1f),
                                    )
                                    NotebookTab(
                                        label = "Sign In",
                                        selected = authMode == AuthFormMode.SIGN_IN,
                                        onClick = {
                                            authMode = AuthFormMode.SIGN_IN
                                            onClearError()
                                        },
                                        modifier = Modifier.weight(1f),
                                    )
                                }

                                AnimatedVisibility(
                                    visible = !authError.isNullOrBlank(),
                                    enter = fadeIn(),
                                    exit = fadeOut(),
                                ) {
                                    val errText = authError.orEmpty()
                                    val needsVerification = errText.contains("verify", ignoreCase = true) ||
                                        errText.contains("confirmation", ignoreCase = true)
                                    Column {
                                        Spacer(modifier = Modifier.height(10.dp))
                                        SketchCard(
                                            seed = 91,
                                            backgroundColor = colors.correctionRedContainer,
                                            borderColor = colors.correctionRed.copy(alpha = 0.6f),
                                            wobble = 0.4.dp,
                                            elevated = false,
                                            contentPadding = PaddingValues(10.dp),
                                        ) {
                                            Text(
                                                text = errText,
                                                style = DishaTheme.typography.bodySmall,
                                                color = colors.correctionRed,
                                            )
                                            if (needsVerification && email.trim().contains("@")) {
                                                Spacer(modifier = Modifier.height(6.dp))
                                                SketchButton(
                                                    text = "Resend verification email",
                                                    variant = SketchButtonVariant.SECONDARY,
                                                    enabled = !isAuthenticating,
                                                    onClick = { onResendConfirmation(email.trim()) },
                                                )
                                            }
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(12.dp))
                                AnimatedVisibility(visible = authMode == AuthFormMode.SIGN_UP) {
                                    Column {
                                        SketchTextField(
                                            value = displayName,
                                            onValueChange = { displayName = it },
                                            placeholder = "e.g., Aarav Sharma",
                                            label = "Full Name",
                                        )
                                        Spacer(modifier = Modifier.height(10.dp))
                                    }
                                }

                                SketchTextField(
                                    value = email,
                                    onValueChange = {
                                        email = it
                                        if (authError != null) onClearError()
                                    },
                                    placeholder = "aspirant@example.com",
                                    label = "Email Address",
                                    keyboardType = KeyboardType.Email,
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                SketchTextField(
                                    value = password,
                                    onValueChange = {
                                        password = it
                                        if (authError != null) onClearError()
                                    },
                                    placeholder = "Minimum 6 characters",
                                    label = "Password",
                                    keyboardType = KeyboardType.Password,
                                )
                                Spacer(modifier = Modifier.height(14.dp))

                                val isFormValid = email.trim().contains("@") && password.length >= 6 && !isAuthenticating
                                SketchButton(
                                    text = when {
                                        isAuthenticating -> "Signing in…"
                                        authMode == AuthFormMode.SIGN_IN -> "Sign In & Enter"
                                        else -> "Start My Plan →"
                                    },
                                    leadingIcon = if (authMode == AuthFormMode.SIGN_IN) Icons.AutoMirrored.Rounded.ArrowForward else Icons.Rounded.CheckCircleOutline,
                                    variant = if (googleOAuthUrl.isNullOrBlank()) SketchButtonVariant.CORAL else SketchButtonVariant.PRIMARY,
                                    enabled = isFormValid,
                                    onClick = {
                                        onApplyGoalSelection(selectedExamId, dailyTarget, selectedLanguage)
                                        val cleanName = displayName.trim().ifBlank {
                                            email.trim().substringBefore("@").replaceFirstChar { it.uppercase() }
                                        }
                                        if (authMode == AuthFormMode.SIGN_IN) {
                                            onSignInWithEmail(email.trim(), password, cleanName)
                                        } else {
                                            onSignUpWithEmail(email.trim(), password, cleanName)
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                )

                                Spacer(modifier = Modifier.height(10.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Lock,
                                        contentDescription = null,
                                        tint = colors.inkTertiary,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Text(
                                        text = "Secured by Supabase Auth · Offline ready after login",
                                        style = DishaTheme.typography.badge,
                                        color = colors.inkTertiary,
                                    )
                                }
                            }
                        }
                    }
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
        }
    }
}
