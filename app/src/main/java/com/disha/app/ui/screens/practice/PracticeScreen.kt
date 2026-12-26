package com.disha.app.ui.screens.practice

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.disha.app.data.ads.AdPolicyManager
import com.disha.app.data.ads.AppSurface
import com.disha.app.domain.model.QuestionModel
import com.disha.app.domain.model.QuestionResponseRecord
import com.disha.app.domain.model.StudyCurriculumCatalog
import com.disha.app.domain.model.StudyLanguage
import com.disha.app.domain.scoring.RpscScoringEngine
import com.disha.app.ui.components.AdMobBannerBar
import com.disha.app.ui.components.AdMobNativeFeedCard
import com.disha.app.ui.designsystem.DishaTheme
import com.disha.app.ui.designsystem.DoodleKind
import com.disha.app.ui.designsystem.ExplanationCard
import com.disha.app.ui.designsystem.IllustratedEmptyState
import com.disha.app.ui.designsystem.InkBadge
import com.disha.app.ui.designsystem.InkBadgeTone
import com.disha.app.ui.designsystem.LanguageSegmentedToggle
import com.disha.app.ui.designsystem.NotebookSectionHeader
import com.disha.app.ui.designsystem.NotebookTab
import com.disha.app.ui.designsystem.PaperBackground
import com.disha.app.ui.designsystem.PaperPattern
import com.disha.app.ui.designsystem.QuestionCard
import com.disha.app.ui.designsystem.SketchButton
import com.disha.app.ui.designsystem.SketchButtonVariant
import com.disha.app.ui.designsystem.SketchCard
import com.disha.app.ui.designsystem.SketchCheckbox
import com.disha.app.ui.designsystem.SketchGoalRing
import com.disha.app.ui.designsystem.SketchIconButton
import com.disha.app.ui.designsystem.SketchProgressBar
import com.disha.app.ui.state.DishaAppUiState
import kotlinx.coroutines.delay

/**
 * Structured Practice Hub: Subject (6 Rajasthan pillars) -> Topic -> Focused 10/20/30-question Sets.
 * - Subtle Native Advanced card every 4th topic card + Adaptive Banner ONLY in the browse list.
 * - ZERO ads inside the active quiz player or post-practice summary.
 */
@Composable
fun PracticeScreen(
    state: DishaAppUiState,
    adPolicyManager: AdPolicyManager,
    initialChapterId: String? = null,
    initialPillarId: String? = null,
    initialBookmarkedOnly: Boolean = false,
    onToggleBookmark: (String, Boolean) -> Unit,
    onAddToFlashcards: (QuestionModel) -> Unit,
    onOpenNote: (String) -> Unit,
    onRecordPracticeSession: (String, String, List<QuestionModel>, Map<String, QuestionResponseRecord>, Int) -> Unit,
    onOpenFlashcards: () -> Unit,
    onSetLanguage: (StudyLanguage) -> Unit = {},
    onEnableNotifications: () -> Unit = {},
) {
    val colors = DishaTheme.colors
    val lang = state.preferences.language
    val adFreeUntil by adPolicyManager.adFreeUntilMillis.collectAsStateWithLifecycle()
    val nowMs = System.currentTimeMillis()
    val adsAllowedHere = adFreeUntil <= nowMs

    var selectedPillarId by remember(initialPillarId) { mutableStateOf(initialPillarId) }
    var setSize by remember(state.preferences.dailyQuestionTarget) {
        mutableIntStateOf(
            when (state.preferences.dailyQuestionTarget) {
                10, 20, 30 -> state.preferences.dailyQuestionTarget
                else -> 20
            }
        )
    }
    var timedMode by remember { mutableStateOf(false) }
    var activeSessionTitle by remember { mutableStateOf<String?>(null) }
    var activeSessionQuestions by remember { mutableStateOf<List<QuestionModel>>(emptyList()) }

    LaunchedEffect(initialChapterId, initialBookmarkedOnly, state.questions.size) {
        if (initialBookmarkedOnly) {
            val saved = state.questions.filter { it.isBookmarked }
            activeSessionTitle = "Saved Questions Revision"
            activeSessionQuestions = saved.take(setSize)
        } else if (!initialChapterId.isNullOrBlank()) {
            val ch = state.chapters.firstOrNull { it.id == initialChapterId }
            val qs = state.questions.filter { it.chapterId == initialChapterId }
            if (qs.isNotEmpty()) {
                activeSessionTitle = ch?.localizedName(lang) ?: "Topic Practice"
                activeSessionQuestions = qs.take(setSize)
            }
        }
    }

    // Strictly ad-free quiz player
    if (activeSessionTitle != null) {
        PracticeRunnerView(
            title = activeSessionTitle!!,
            questions = activeSessionQuestions,
            initialLanguage = lang,
            timedMode = timedMode,
            streakDays = state.preferences.currentStreakDays,
            notificationsEnabled = state.preferences.notificationsEnabled,
            onEnableNotifications = onEnableNotifications,
            onToggleBookmark = onToggleBookmark,
            onAddToFlashcards = onAddToFlashcards,
            onExit = {
                activeSessionTitle = null
                activeSessionQuestions = emptyList()
            },
            onFinish = { responses, elapsedSec ->
                onRecordPracticeSession(
                    activeSessionTitle ?: "Practice Set",
                    state.preferences.selectedExamId,
                    activeSessionQuestions,
                    responses,
                    elapsedSec,
                )
            },
        )
        return
    }

    val questionsByPillar = remember(state.questions) {
        state.questions.groupBy { StudyCurriculumCatalog.pillarIdForQuestion(it) }
    }
    val attemptedIds = remember(state.attempts) {
        state.attempts.flatMap { it.responses }.filter { it.selectedOptionIndex != null }.map { it.questionId }.toSet()
    }
    val activePillar = StudyCurriculumCatalog.pillars.firstOrNull { it.id == selectedPillarId }

    PaperBackground(pattern = PaperPattern.RULED) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                NotebookSectionHeader(
                    title = if (activePillar == null) "Subject-wise Practice" else activePillar.localizedTitle(lang),
                    annotation = if (activePillar == null) {
                        "Choose a subject to practice focused sets with व्याख्या"
                    } else {
                        "Pick a topic & set size (10, 20, or 30 questions)"
                    },
                    actionLabel = if (activePillar != null) "All Subjects" else "Saved",
                    onActionClick = {
                        if (activePillar != null) {
                            selectedPillarId = null
                        } else {
                            activeSessionTitle = "Saved Questions Revision"
                            activeSessionQuestions = state.questions.filter { it.isBookmarked }.take(setSize)
                        }
                    },
                    underlineColor = colors.blueInk,
                )
            }

            item {
                LanguageSegmentedToggle(
                    selected = lang,
                    onSelect = onSetLanguage,
                )
            }

            // Focused Set Size selector + quick sprint bar
            item {
                SketchCard(
                    seed = 301,
                    backgroundColor = colors.tintPeach,
                    borderColor = colors.coralPrimary.copy(alpha = 0.35f),
                    accentStripColor = colors.coralPrimary,
                    contentPadding = PaddingValues(14.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Quiz Set Length",
                            style = DishaTheme.typography.cardTitle,
                            color = colors.inkPrimary,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(10, 20, 30).forEach { count ->
                                NotebookTab(
                                    label = "$count Qs",
                                    selected = setSize == count,
                                    onClick = { setSize = count },
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    SketchCheckbox(
                        checked = timedMode,
                        onCheckedChange = { timedMode = it },
                        label = "Timed Quiz Mode (60 sec / question)",
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        val pool = if (activePillar != null) {
                            val pillarPool = questionsByPillar[activePillar.id].orEmpty()
                            if (pillarPool.size >= setSize) pillarPool else (pillarPool + state.questions).distinctBy { it.id }
                        } else {
                            state.questions
                        }
                        SketchButton(
                            text = if (activePillar != null) "Quick Set ($setSize Qs)" else "Quick Mix ($setSize Qs)",
                            leadingIcon = if (timedMode) Icons.Rounded.Timer else Icons.Rounded.Shuffle,
                            variant = SketchButtonVariant.CORAL,
                            enabled = pool.isNotEmpty(),
                            onClick = {
                                activeSessionTitle = if (activePillar != null) {
                                    "${activePillar.localizedTitle(lang)} · Quick Set"
                                } else {
                                    "Rajasthan GK Mixed Quiz"
                                }
                                activeSessionQuestions = pool.shuffled().take(setSize)
                            },
                            modifier = Modifier.weight(1f),
                        )
                        SketchButton(
                            text = "Flashcards",
                            leadingIcon = Icons.Rounded.Style,
                            variant = SketchButtonVariant.SECONDARY,
                            onClick = onOpenFlashcards,
                        )
                    }
                }
            }

            if (activePillar == null) {
                // Level 1: Clean 6-Subject Rajasthan Pillar List with Looseleaf pastel icon wells
                itemsIndexed(StudyCurriculumCatalog.pillars, key = { _, p -> p.id }) { idx, pillar ->
                    val pillarQs = questionsByPillar[pillar.id].orEmpty()
                    val practicedCount = pillarQs.count { it.id in attemptedIds }
                    val progress = if (pillarQs.isEmpty()) 0f else (practicedCount.toFloat() / pillarQs.size.toFloat()).coerceIn(0f, 1f)
                    val topicsCount = StudyCurriculumCatalog.groupIntoTopics(pillar, pillarQs) { it.chapterId }.size
                    val (wellTint, iconTint) = when (pillar.id) {
                        "bhugol" -> colors.tintMint to colors.successGreen
                        "itihas" -> colors.tintPeach to colors.coralPrimary
                        "kala-sanskriti" -> colors.tintLavender to colors.reviewIndigo
                        "rajvyavastha" -> colors.tintSky to colors.blueInk
                        "arthvyavastha" -> colors.tintButter to colors.amberHighlight
                        else -> colors.paperParchment to colors.inkPrimary
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        SketchCard(
                            seed = pillar.id.hashCode(),
                            onClick = { selectedPillarId = pillar.id },
                            contentPadding = PaddingValues(14.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(RoundedCornerShape(11.dp))
                                        .background(wellTint),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = pillar.icon,
                                        contentDescription = pillar.titleEn,
                                        tint = iconTint,
                                        modifier = Modifier.size(22.dp),
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = pillar.localizedTitle(lang),
                                        style = DishaTheme.typography.cardTitle,
                                        color = colors.inkPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = pillar.subtitle,
                                        style = DishaTheme.typography.bodySmall,
                                        color = colors.inkSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                    contentDescription = "Open ${pillar.titleEn}",
                                    tint = colors.blueInk,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = if (topicsCount > 0) "$topicsCount topic modules" else "Ready to practice",
                                    style = DishaTheme.typography.badge,
                                    color = colors.inkTertiary,
                                )
                                Text(
                                    text = "${(progress * 100).toInt()}% practiced",
                                    style = DishaTheme.typography.badge,
                                    color = colors.blueInk,
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            SketchProgressBar(progress = progress, seed = pillar.id.hashCode())
                        }
                        if (adsAllowedHere && adPolicyManager.isNativeAdAllowed(AppSurface.PRACTICE, idx + 1, nowMs)) {
                            AdMobNativeFeedCard()
                        }
                    }
                }
            } else {
                // Level 2: Topic Cards -> Bite-sized numbered 10/20/25-question sets
                val pillarQs = questionsByPillar[activePillar.id].orEmpty()
                val topicBuckets = StudyCurriculumCatalog.groupIntoTopics(activePillar, pillarQs) { it.chapterId }

                if (topicBuckets.isEmpty()) {
                    item {
                        IllustratedEmptyState(
                            title = "Preparing this subject",
                            description = "Questions for ${activePillar.localizedTitle(lang)} are syncing in the background.",
                            doodle = DoodleKind.OPEN_NOTEBOOK,
                            actionLabel = "All Subjects",
                            onActionClick = { selectedPillarId = null },
                        )
                    }
                } else {
                    itemsIndexed(topicBuckets, key = { _, b -> b.topicId }) { idx, bucket ->
                        val prevSection = if (idx > 0) topicBuckets[idx - 1].localizedSection(lang) else null
                        val currentSection = bucket.localizedSection(lang)
                        val showSectionHeader = currentSection != null && currentSection != prevSection
                        val practicedInTopic = bucket.items.count { it.id in attemptedIds }
                        val progress = if (bucket.items.isEmpty()) 0f else (practicedInTopic.toFloat() / bucket.items.size.toFloat()).coerceIn(0f, 1f)
                        val chunkedSets = bucket.items.chunked(setSize)
                        val matchingNote = state.notes.firstOrNull { n ->
                            StudyCurriculumCatalog.pillarIdForNote(n) == activePillar.id &&
                                bucket.items.firstOrNull()?.chapterId == n.chapterId
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            if (showSectionHeader) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = if (idx == 0) 0.dp else 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    InkBadge(
                                        text = currentSection!!,
                                        tone = InkBadgeTone.REVIEW,
                                    )
                                }
                            }
                            SketchCard(
                                seed = bucket.topicId.hashCode(),
                                contentPadding = PaddingValues(14.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(colors.paperParchment),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = bucket.orderNumber.toString().padStart(2, '0'),
                                            style = DishaTheme.typography.label,
                                            color = colors.inkPrimary,
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = bucket.localizedTitle(lang),
                                            style = DishaTheme.typography.cardTitle,
                                            color = colors.inkPrimary,
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = "$practicedInTopic/${bucket.items.size} solved · ${chunkedSets.size} ${if (chunkedSets.size == 1) "set" else "sets"}",
                                            style = DishaTheme.typography.bodySmall,
                                            color = colors.inkSecondary,
                                        )
                                    }
                                    SketchGoalRing(
                                        progress = progress,
                                        centerValue = "${(progress * 100).toInt()}%",
                                        centerSubtitle = "done",
                                        ringColor = colors.successGreen,
                                        trackColor = colors.inkStrokeSubtle,
                                        textColor = colors.inkPrimary,
                                        subTextColor = colors.inkTertiary,
                                        sizeDp = 54.dp,
                                    )
                                }
                                Spacer(modifier = Modifier.height(10.dp))

                                // Focused numbered practice sets (Set 1, Set 2, ...) so huge banks are bite-sized
                                if (chunkedSets.size > 1) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        chunkedSets.take(12).forEachIndexed { setIdx, setQuestions ->
                                            NotebookTab(
                                                label = "Set ${setIdx + 1}",
                                                selected = false,
                                                onClick = {
                                                    activeSessionTitle = "${bucket.titleHi} · Set ${setIdx + 1}"
                                                    activeSessionQuestions = setQuestions
                                                },
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(10.dp))
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    SketchButton(
                                        text = "Practice ($setSize Qs)",
                                        leadingIcon = Icons.Rounded.PlayArrow,
                                        variant = SketchButtonVariant.PRIMARY,
                                        onClick = {
                                            activeSessionTitle = bucket.numberedLabel(lang)
                                            val unattempted = bucket.items.filter { it.id !in attemptedIds }
                                            val topicPicked = (if (unattempted.size >= setSize) unattempted else bucket.items)
                                                .shuffled()
                                                .take(setSize)
                                            val pickedIds = topicPicked.map { it.id }.toSet()
                                            val filled = if (topicPicked.size >= setSize) {
                                                topicPicked
                                            } else {
                                                val needed = setSize - topicPicked.size
                                                val fromPillar = pillarQs.filter { it.id !in pickedIds }.shuffled()
                                                val fromRest = state.questions.filter { it.id !in pickedIds && it !in fromPillar }.shuffled()
                                                topicPicked + (fromPillar + fromRest).take(needed)
                                            }
                                            activeSessionQuestions = filled
                                        },
                                        modifier = Modifier.weight(1f),
                                    )
                                    if (matchingNote != null) {
                                        SketchButton(
                                            text = "Notes",
                                            variant = SketchButtonVariant.SECONDARY,
                                            onClick = { onOpenNote(matchingNote.id) },
                                        )
                                    }
                                }
                            }
                            if (adsAllowedHere && adPolicyManager.isNativeAdAllowed(AppSurface.PRACTICE, idx + 1, nowMs)) {
                                AdMobNativeFeedCard()
                            }
                        }
                    }
                }
            }

            // Real Anchored Adaptive Banner ONLY at the bottom of Practice browse list (never in quiz player)
            if (adsAllowedHere && adPolicyManager.isBannerAllowed(AppSurface.PRACTICE, nowMs)) {
                item {
                    AdMobBannerBar()
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun PracticeRunnerView(
    title: String,
    questions: List<QuestionModel>,
    initialLanguage: StudyLanguage,
    timedMode: Boolean,
    streakDays: Int,
    notificationsEnabled: Boolean,
    onEnableNotifications: () -> Unit,
    onToggleBookmark: (String, Boolean) -> Unit,
    onAddToFlashcards: (QuestionModel) -> Unit,
    onExit: () -> Unit,
    onFinish: (Map<String, QuestionResponseRecord>, Int) -> Unit,
) {
    val colors = DishaTheme.colors
    var language by remember { mutableStateOf(initialLanguage) }
    var currentIndex by remember { mutableIntStateOf(0) }
    val responses = remember { mutableStateMapOf<String, QuestionResponseRecord>() }
    var elapsedSeconds by remember { mutableIntStateOf(0) }
    var finished by remember { mutableStateOf(false) }

    LaunchedEffect(finished) {
        while (!finished) {
            delay(1000L)
            elapsedSeconds++
        }
    }

    PaperBackground(pattern = PaperPattern.CLEAN) {
        if (questions.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.Center,
            ) {
                IllustratedEmptyState(
                    title = "No questions in this selection",
                    description = "Save questions during practice or pick a subject module to get started.",
                    doodle = DoodleKind.OPEN_NOTEBOOK,
                    actionLabel = "Back to Practice",
                    onActionClick = onExit,
                )
            }
            return@PaperBackground
        }

        if (finished) {
            val summary = RpscScoringEngine.evaluateAttempt(
                attemptId = "preview",
                testId = "practice",
                testTitle = title,
                examId = questions.first().examId,
                questions = questions,
                responsesByQuestionId = responses.toMap(),
                totalTimeSpentSeconds = elapsedSeconds,
                autoSubmitted = false,
            )
            val celebrationHeadline = when {
                summary.accuracyPercent >= 85.0 -> "Outstanding Accuracy!"
                summary.accuracyPercent >= 65.0 -> "Solid Practice Win!"
                else -> "Session Completed!"
            }
            val identityAward = when {
                summary.accuracyPercent >= 80.0 -> "Sharp Exam Performer"
                else -> "Consistent Aspirant"
            }
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                item {
                    com.disha.app.ui.designsystem.GotDoneCelebrationCard(
                        headline = celebrationHeadline,
                        subtitle = "$title · Net RPSC Score ${RpscScoringEngine.formatScore(summary.score)} / ${RpscScoringEngine.formatScore(summary.maxScore)} (${summary.correct} correct, ${summary.incorrect} wrong).",
                        scoreValue = "${summary.accuracyPercent.toInt()}%",
                        scoreLabel = "accuracy",
                        completionFraction = (summary.accuracyPercent / 100.0).toFloat(),
                        identityBadge = identityAward,
                        streakDays = streakDays + 1,
                        primaryActionLabel = "Done · Back to Practice",
                        onPrimaryAction = onExit,
                        showPostWinReminderAsk = !notificationsEnabled,
                        onEnableReminder = onEnableNotifications,
                    )
                }
            }
            return@PaperBackground
        }

        val question = questions[currentIndex]
        val currentRecord = responses[question.id]
        val selectedIndex = currentRecord?.selectedOptionIndex
        val options = question.options(language)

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
                        contentDescription = "Exit practice",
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
                        val timerLabel = if (timedMode) {
                            val totalLimit = questions.size * 60
                            val rem = (totalLimit - elapsedSeconds).coerceAtLeast(0)
                            " · ${rem / 60}m ${rem % 60}s left"
                        } else {
                            " · ${elapsedSeconds / 60}m ${elapsedSeconds % 60}s"
                        }
                        Text(
                            text = "Question ${currentIndex + 1} of ${questions.size}$timerLabel",
                            style = DishaTheme.typography.bodySmall,
                            color = colors.inkSecondary,
                        )
                    }
                    SketchButton(
                        text = when (language) {
                            StudyLanguage.ENGLISH -> "EN"
                            StudyLanguage.HINDI -> "हिं"
                            StudyLanguage.BILINGUAL -> "BI"
                        },
                        variant = SketchButtonVariant.SECONDARY,
                        onClick = {
                            language = when (language) {
                                StudyLanguage.BILINGUAL -> StudyLanguage.HINDI
                                StudyLanguage.HINDI -> StudyLanguage.ENGLISH
                                StudyLanguage.ENGLISH -> StudyLanguage.BILINGUAL
                            }
                        },
                    )
                }
            }

            item {
                SketchProgressBar(
                    progress = (currentIndex + 1).toFloat() / questions.size.toFloat(),
                    fillColor = colors.blueInk,
                )
            }

            item {
                QuestionCard(
                    questionNumberLabel = "Q${currentIndex + 1}",
                    stem = question.stem(language),
                    isBookmarked = question.isBookmarked,
                    onToggleBookmark = { onToggleBookmark(question.id, question.isBookmarked) },
                    pyqBadge = question.pyqLabel,
                    marksBadge = "+2.0 / -0.67",
                    calmExamMode = true,
                )
            }

            items(options.indices.toList(), key = { "${question.id}_opt_$it" }) { idx ->
                val isSelected = selectedIndex == idx
                val isAnswered = selectedIndex != null
                val isCorrectOption = idx == question.correctIndex
                val bg = when {
                    isAnswered && isCorrectOption -> colors.successGreenContainer
                    isAnswered && isSelected && !isCorrectOption -> colors.correctionRedContainer
                    isSelected -> colors.blueInkContainer
                    else -> colors.paperSurface
                }
                val border = when {
                    isAnswered && isCorrectOption -> colors.successGreen
                    isAnswered && isSelected && !isCorrectOption -> colors.correctionRed
                    isSelected -> colors.blueInk
                    else -> colors.inkStroke
                }

                SketchCard(
                    seed = idx * 31 + currentIndex,
                    backgroundColor = bg,
                    borderColor = border,
                    wobble = 0.6.dp,
                    elevated = false,
                    contentPadding = PaddingValues(14.dp),
                    onClick = {
                        if (!isAnswered) {
                            responses[question.id] = QuestionResponseRecord(
                                questionId = question.id,
                                subjectId = question.subjectId,
                                chapterId = question.chapterId,
                                selectedOptionIndex = idx,
                                isVisited = true,
                                timeSpentSeconds = 15,
                            )
                        }
                    },
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        InkBadge(
                            text = ('A' + idx).toString(),
                            tone = when {
                                isAnswered && isCorrectOption -> InkBadgeTone.SUCCESS
                                isAnswered && isSelected -> InkBadgeTone.DANGER
                                else -> InkBadgeTone.NEUTRAL
                            },
                        )
                        Text(
                            text = options[idx],
                            style = DishaTheme.typography.body,
                            color = colors.inkPrimary,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            item {
                AnimatedVisibility(
                    visible = selectedIndex != null,
                    enter = fadeIn() + expandVertically(),
                ) {
                    if (selectedIndex != null) {
                        val isRight = selectedIndex == question.correctIndex
                        ExplanationCard(
                            correctAnswerLabel = question.correctOptionLabel(language),
                            userAnswerLabel = if (!isRight) "(${'A' + selectedIndex}) ${options.getOrElse(selectedIndex) { "" }}" else null,
                            explanationHi = question.resolvedExplanationHi(),
                            explanationEn = question.resolvedExplanationEn(),
                            isCorrect = isRight,
                            language = language,
                            topicTag = question.topic,
                            onAddToFlashcards = { onAddToFlashcards(question) },
                        )
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    SketchButton(
                        text = "Previous",
                        variant = SketchButtonVariant.SECONDARY,
                        enabled = currentIndex > 0,
                        onClick = { currentIndex-- },
                        modifier = Modifier.weight(1f),
                    )
                    if (currentIndex < questions.lastIndex) {
                        SketchButton(
                            text = "Next Question",
                            variant = SketchButtonVariant.PRIMARY,
                            onClick = { currentIndex++ },
                            modifier = Modifier.weight(1f),
                        )
                    } else {
                        SketchButton(
                            text = "Finish & Save",
                            leadingIcon = Icons.Rounded.CheckCircle,
                            variant = SketchButtonVariant.ACCENT,
                            onClick = {
                                finished = true
                                onFinish(responses.toMap(), elapsedSeconds)
                            },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }
}
