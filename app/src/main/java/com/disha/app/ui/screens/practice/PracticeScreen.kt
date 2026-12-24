package com.disha.app.ui.screens.practice

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.disha.app.data.ads.AdPolicyManager
import com.disha.app.data.ads.AppSurface
import com.disha.app.domain.model.QuestionModel
import com.disha.app.domain.model.QuestionResponseRecord
import com.disha.app.domain.model.StudyCurriculumCatalog
import com.disha.app.domain.model.StudyLanguage
import com.disha.app.domain.scoring.RpscScoringEngine
import com.disha.app.ui.components.AdMobBannerBar
import com.disha.app.ui.designsystem.DishaTheme
import com.disha.app.ui.designsystem.DoodleKind
import com.disha.app.ui.designsystem.IllustratedEmptyState
import com.disha.app.ui.designsystem.InkBadge
import com.disha.app.ui.designsystem.InkBadgeTone
import com.disha.app.ui.designsystem.NotebookSectionHeader
import com.disha.app.ui.designsystem.NotebookTab
import com.disha.app.ui.designsystem.PaperBackground
import com.disha.app.ui.designsystem.PaperPattern
import com.disha.app.ui.designsystem.QuestionCard
import com.disha.app.ui.designsystem.SketchButton
import com.disha.app.ui.designsystem.SketchButtonVariant
import com.disha.app.ui.designsystem.SketchCard
import com.disha.app.ui.designsystem.SketchCheckbox
import com.disha.app.ui.designsystem.SketchIconButton
import com.disha.app.ui.designsystem.SketchProgressBar
import com.disha.app.ui.state.DishaAppUiState
import kotlinx.coroutines.delay

/**
 * Structured Practice Hub: Subject (6 Rajasthan pillars) -> Topic -> Focused 10/20/25-question Sets.
 * - Banner ad ONLY at the bottom of the browse/subject list.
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
) {
    val colors = DishaTheme.colors
    val lang = state.preferences.language

    var selectedPillarId by remember(initialPillarId) { mutableStateOf(initialPillarId) }
    var setSize by remember { mutableIntStateOf(20) }
    var timedMode by remember { mutableStateOf(false) }
    var activeSessionTitle by remember { mutableStateOf<String?>(null) }
    var activeSessionQuestions by remember { mutableStateOf<List<QuestionModel>>(emptyList()) }

    LaunchedEffect(initialChapterId, initialBookmarkedOnly, state.questions.size) {
        if (initialBookmarkedOnly) {
            val saved = state.questions.filter { it.isBookmarked }
            activeSessionTitle = "Saved Questions Revision"
            activeSessionQuestions = saved.take(25)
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
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                NotebookSectionHeader(
                    title = if (activePillar == null) "Subject-wise Practice" else activePillar.localizedTitle(lang),
                    annotation = if (activePillar == null) {
                        "Choose a subject to practice focused sets with व्याख्या"
                    } else {
                        "Pick a topic & set size (10, 20, or 25 questions)"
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
                            listOf(10, 20, 25).forEach { count ->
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
                            questionsByPillar[activePillar.id].orEmpty()
                        } else {
                            state.questions
                        }
                        SketchButton(
                            text = if (activePillar != null) "Quick ${activePillar.titleHi} Set ($setSize Qs)" else "Quick Mix ($setSize Qs)",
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
                // Level 1: Clean 6-Subject Rajasthan Pillar List (No cluttered raw counts!)
                items(StudyCurriculumCatalog.pillars, key = { it.id }) { pillar ->
                    val pillarQs = questionsByPillar[pillar.id].orEmpty()
                    val practicedCount = pillarQs.count { it.id in attemptedIds }
                    val progress = if (pillarQs.isEmpty()) 0f else (practicedCount.toFloat() / pillarQs.size.toFloat()).coerceIn(0f, 1f)
                    val topicsCount = StudyCurriculumCatalog.groupIntoTopics(pillar, pillarQs) { it.chapterId }.size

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
                            Icon(
                                imageVector = pillar.icon,
                                contentDescription = pillar.titleEn,
                                tint = colors.coralPrimary,
                                modifier = Modifier.size(28.dp),
                            )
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
                    items(topicBuckets, key = { it.topicId }) { bucket ->
                        val practicedInTopic = bucket.items.count { it.id in attemptedIds }
                        val progress = if (bucket.items.isEmpty()) 0f else (practicedInTopic.toFloat() / bucket.items.size.toFloat()).coerceIn(0f, 1f)
                        val chunkedSets = bucket.items.chunked(setSize)
                        val matchingNote = state.notes.firstOrNull { n ->
                            StudyCurriculumCatalog.pillarIdForNote(n) == activePillar.id &&
                                bucket.items.firstOrNull()?.chapterId == n.chapterId
                        }

                        SketchCard(
                            seed = bucket.topicId.hashCode(),
                            contentPadding = PaddingValues(14.dp),
                        ) {
                            Text(
                                text = bucket.localizedTitle(lang),
                                style = DishaTheme.typography.cardTitle,
                                color = colors.inkPrimary,
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            SketchProgressBar(
                                progress = progress,
                                fillColor = colors.successGreen,
                                height = 8.dp,
                                seed = bucket.topicId.hashCode(),
                            )
                            Spacer(modifier = Modifier.height(10.dp))

                            // Focused numbered practice sets (Set 1, Set 2, ...) so huge banks are bite-sized
                            if (chunkedSets.size > 1) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    chunkedSets.take(12).forEachIndexed { idx, setQuestions ->
                                        NotebookTab(
                                            label = "Set ${idx + 1}",
                                            selected = false,
                                            onClick = {
                                                activeSessionTitle = "${bucket.titleHi} · Set ${idx + 1}"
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
                                        activeSessionTitle = bucket.localizedTitle(lang)
                                        val unattempted = bucket.items.filter { it.id !in attemptedIds }
                                        activeSessionQuestions = (if (unattempted.size >= setSize) unattempted else bucket.items)
                                            .shuffled()
                                            .take(setSize)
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
                    }
                }
            }

            // Real AdMob Banner ONLY at the bottom of Practice browse list (never in quiz player)
            if (adPolicyManager.isBannerAllowed(AppSurface.PRACTICE)) {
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
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                item {
                    NotebookSectionHeader(
                        title = "Practice Summary",
                        annotation = title,
                        underlineColor = colors.successGreen,
                    )
                }
                item {
                    SketchCard(seed = 505, backgroundColor = colors.paperHighlight) {
                        Text(
                            text = "RPSC Score: ${RpscScoringEngine.formatScore(summary.score)} / ${RpscScoringEngine.formatScore(summary.maxScore)}",
                            style = DishaTheme.typography.displayTitle,
                            color = colors.inkPrimary,
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            InkBadge(text = "Correct: ${summary.correct}", tone = InkBadgeTone.SUCCESS)
                            InkBadge(text = "Wrong: ${summary.incorrect}", tone = InkBadgeTone.DANGER)
                            InkBadge(text = "Accuracy: ${summary.accuracyPercent.toInt()}%", tone = InkBadgeTone.BLUE_INK)
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "Recorded into your preparation analytics.",
                            style = DishaTheme.typography.bodySmall,
                            color = colors.inkSecondary,
                        )
                    }
                }
                item {
                    SketchButton(
                        text = "Done · Back to Practice",
                        variant = SketchButtonVariant.PRIMARY,
                        onClick = onExit,
                        modifier = Modifier.fillMaxWidth(),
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

            if (selectedIndex != null) {
                item {
                    val isRight = selectedIndex == question.correctIndex
                    SketchCard(
                        seed = 612,
                        backgroundColor = if (isRight) colors.successGreenContainer else colors.paperHighlight,
                        borderColor = if (isRight) colors.successGreen else colors.amberHighlight,
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            InkBadge(
                                text = if (isRight) "Correct (+2.00) · व्याख्या" else "Incorrect (-0.67) · व्याख्या",
                                tone = if (isRight) InkBadgeTone.SUCCESS else InkBadgeTone.DANGER,
                            )
                            SketchButton(
                                text = "+ Flashcard",
                                variant = SketchButtonVariant.GHOST,
                                onClick = { onAddToFlashcards(question) },
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = question.explanation(language),
                            style = DishaTheme.typography.body,
                            color = colors.inkPrimary,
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
