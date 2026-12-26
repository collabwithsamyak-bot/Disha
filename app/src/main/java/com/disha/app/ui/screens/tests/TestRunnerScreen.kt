package com.disha.app.ui.screens.tests

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.OutlinedFlag
import androidx.compose.material3.AlertDialog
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
import androidx.compose.ui.unit.sp
import com.disha.app.data.repository.InProgressTestSnapshot
import com.disha.app.domain.model.MockTestModel
import com.disha.app.domain.model.MockTestQuestionResolver
import com.disha.app.domain.model.PaletteQuestionState
import com.disha.app.domain.model.QuestionModel
import com.disha.app.domain.model.QuestionResponseRecord
import com.disha.app.domain.model.StudyLanguage
import com.disha.app.ui.designsystem.DishaTheme
import com.disha.app.ui.designsystem.DoodleKind
import com.disha.app.ui.designsystem.HandDrawnDivider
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
import com.disha.app.ui.designsystem.SketchIconButton
import com.disha.app.ui.designsystem.SketchRadioButton
import com.disha.app.ui.designsystem.sketchSurface
import kotlinx.coroutines.delay
import java.util.Locale

/**
 * Full-screen distraction-free CBT Mock Test interface.
 * Zero ads. Prioritizes speed, accuracy, timer clarity, auto-save, 5-state palette, and RPSC marking fidelity.
 */
@Composable
fun TestRunnerScreen(
    test: MockTestModel?,
    allQuestions: List<QuestionModel>,
    initialRequestedCount: Int?,
    userDailyTarget: Int,
    existingSnapshot: InProgressTestSnapshot?,
    defaultLanguage: StudyLanguage,
    onSetLanguage: (StudyLanguage) -> Unit = {},
    onToggleBookmark: (String, Boolean) -> Unit,
    onSaveSnapshot: (InProgressTestSnapshot) -> Unit,
    onSubmitTest: (MockTestModel, List<QuestionModel>, Map<String, QuestionResponseRecord>, Int, Boolean) -> Unit,
    onExit: () -> Unit,
) {
    val colors = DishaTheme.colors

    if (test == null || allQuestions.isEmpty()) {
        PaperBackground(pattern = PaperPattern.CLEAN) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                contentAlignment = Alignment.Center,
            ) {
                IllustratedEmptyState(
                    title = "Mock test unavailable",
                    description = "This test's questions are not loaded locally yet.",
                    doodle = DoodleKind.HOURGLASS,
                    actionLabel = "Go Back",
                    onActionClick = onExit,
                )
            }
        }
        return
    }

    val initialTarget = initialRequestedCount
        ?.takeIf { it > 0 }
        ?: MockTestQuestionResolver.defaultTargetCount(test, userDailyTarget)
    var selectedCount by remember(test.id, initialTarget) { mutableIntStateOf(initialTarget) }

    val questions = remember(test.id, allQuestions, selectedCount) {
        MockTestQuestionResolver.resolveQuestions(
            test = test,
            allQuestions = allQuestions,
            targetCount = selectedCount,
        )
    }
    val effectiveDurationMinutes = remember(test.id, questions.size) {
        MockTestQuestionResolver.resolveDurationMinutes(test, questions.size)
    }

    var started by remember(test.id) { mutableStateOf(existingSnapshot != null) }
    var agreedInstructions by remember(test.id) { mutableStateOf(false) }
    var language by remember(test.id, defaultLanguage) { mutableStateOf(defaultLanguage) }

    val totalSeconds = effectiveDurationMinutes * 60
    var currentIndex by remember(test.id) { mutableIntStateOf(existingSnapshot?.currentQuestionIndex ?: 0) }
    var remainingSeconds by remember(test.id, totalSeconds) {
        mutableIntStateOf(existingSnapshot?.remainingSeconds ?: totalSeconds)
    }
    var elapsedSeconds by remember(test.id) { mutableIntStateOf(existingSnapshot?.elapsedSeconds ?: 0) }
    val responses = remember(test.id) {
        mutableStateMapOf<String, QuestionResponseRecord>().apply {
            existingSnapshot?.responses?.let { putAll(it) }
        }
    }

    var showPaletteDialog by remember { mutableStateOf(false) }
    var showSubmitDialog by remember { mutableStateOf(false) }
    var submittedGuard by remember(test.id) { mutableStateOf(false) }

    fun persistProgress() {
        if (!submittedGuard) {
            onSaveSnapshot(
                InProgressTestSnapshot(
                    testId = test.id,
                    currentQuestionIndex = currentIndex,
                    remainingSeconds = remainingSeconds,
                    elapsedSeconds = elapsedSeconds,
                    responses = responses.toMap(),
                    updatedAtMillis = System.currentTimeMillis(),
                )
            )
        }
    }

    fun markVisited(idx: Int) {
        val q = questions.getOrNull(idx) ?: return
        val existing = responses[q.id]
        if (existing == null) {
            responses[q.id] = QuestionResponseRecord(
                questionId = q.id,
                subjectId = q.subjectId,
                chapterId = q.chapterId,
                selectedOptionIndex = null,
                isVisited = true,
            )
        } else if (!existing.isVisited) {
            responses[q.id] = existing.copy(isVisited = true)
        }
    }

    // Countdown timer + per-question time tracking + auto-submit at 00:00
    LaunchedEffect(started, submittedGuard) {
        if (!started || submittedGuard) return@LaunchedEffect
        markVisited(currentIndex)
        while (remainingSeconds > 0 && !submittedGuard) {
            delay(1000L)
            remainingSeconds--
            elapsedSeconds++
            val q = questions.getOrNull(currentIndex)
            if (q != null) {
                val cur = responses[q.id] ?: QuestionResponseRecord(q.id, q.subjectId, q.chapterId, null, isVisited = true)
                responses[q.id] = cur.copy(timeSpentSeconds = cur.timeSpentSeconds + 1, isVisited = true)
            }
            if (elapsedSeconds % 10 == 0) {
                persistProgress()
            }
        }
        if (remainingSeconds <= 0 && !submittedGuard) {
            submittedGuard = true
            onSubmitTest(test, questions, responses.toMap(), elapsedSeconds, true)
        }
    }

    // ---- Step 1: Pre-Test Instructions Screen ----
    if (!started) {
        PaperBackground(pattern = PaperPattern.RULED) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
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
                            onClick = onExit,
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Examination Instructions",
                                style = DishaTheme.typography.sectionHeader.copy(fontSize = 18.sp, lineHeight = 24.sp),
                                color = colors.inkPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = test.localizedTitle(language),
                                style = DishaTheme.typography.bodySmall,
                                color = colors.inkSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }

                item {
                    SketchCard(
                        seed = 701,
                        backgroundColor = colors.paperHighlight,
                        accentStripColor = colors.blueInk,
                        contentPadding = PaddingValues(14.dp),
                    ) {
                        Text(
                            text = "Paper Blueprint & Marking Scheme",
                            style = DishaTheme.typography.cardTitle,
                            color = colors.inkPrimary,
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            InkBadge(text = "${questions.size} Questions", tone = InkBadgeTone.BLUE_INK)
                            InkBadge(text = "$effectiveDurationMinutes Minutes", tone = InkBadgeTone.AMBER)
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "Select Question Count",
                            style = DishaTheme.typography.badge,
                            color = colors.inkSecondary,
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            listOf(10, 20, 30, 50).forEach { count ->
                                NotebookTab(
                                    label = "$count Qs",
                                    selected = selectedCount == count,
                                    onClick = {
                                        selectedCount = count
                                        remainingSeconds = MockTestQuestionResolver.resolveDurationMinutes(
                                            test,
                                            count.coerceAtMost(allQuestions.size),
                                        ) * 60
                                    },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                        if (allQuestions.size < selectedCount) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Showing all ${questions.size} locally synced questions. More packs sync automatically in the background.",
                                style = DishaTheme.typography.badge,
                                color = colors.coralPrimary,
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "• Correct Answer: +${String.format(Locale.US, "%.2f", test.markingScheme.correctMarks)} marks\n" +
                                "• Incorrect Answer: -${String.format(Locale.US, "%.2f", test.markingScheme.negativeMarks)} marks (${test.markingScheme.formattedSummary()})\n" +
                                "• Unanswered: ${String.format(Locale.US, "%.2f", test.markingScheme.unansweredMarks)} marks\n" +
                                "• Auto-Save & Auto-Submit when timer hits 00:00.\n" +
                                "• Answered & Marked for Review questions ARE evaluated.",
                            style = DishaTheme.typography.bodySmall,
                            color = colors.inkPrimary,
                        )
                    }
                }

                item {
                    SketchCard(seed = 702, contentPadding = PaddingValues(14.dp)) {
                        Text(
                            text = "Test Language (default: हिन्दी · switchable anytime)",
                            style = DishaTheme.typography.label,
                            color = colors.inkSecondary,
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        LanguageSegmentedToggle(
                            selected = language,
                            onSelect = { chosen ->
                                language = chosen
                                onSetLanguage(chosen)
                            },
                        )
                    }
                }

                item {
                    SketchCard(seed = 703, contentPadding = PaddingValues(14.dp)) {
                        SketchCheckbox(
                            checked = agreedInstructions,
                            onCheckedChange = { agreedInstructions = it },
                            label = "I have read the marking scheme and am ready to begin.",
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        SketchButton(
                            text = "Begin Mock Test (${questions.size} Qs)",
                            variant = SketchButtonVariant.CORAL,
                            enabled = agreedInstructions,
                            onClick = {
                                markVisited(0)
                                started = true
                                persistProgress()
                            },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }
        return
    }

    // ---- Step 2: Active Full-Screen CBT Runner ----
    val safeIndex = currentIndex.coerceIn(0, questions.lastIndex)
    if (safeIndex != currentIndex) currentIndex = safeIndex
    val activeQuestion = questions[safeIndex]
    val activeResponse = responses[activeQuestion.id] ?: QuestionResponseRecord(
        questionId = activeQuestion.id,
        subjectId = activeQuestion.subjectId,
        chapterId = activeQuestion.chapterId,
        selectedOptionIndex = null,
        isVisited = true,
    )
    val options = activeQuestion.options(language)

    val distinctSubjects = remember(questions) { questions.map { it.subjectId }.distinct() }
    val lowTime = remainingSeconds < 120
    val formattedTimer = String.format(
        Locale.US,
        "%02d:%02d",
        remainingSeconds / 60,
        remainingSeconds % 60,
    )

    PaperBackground(pattern = PaperPattern.CLEAN) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Crisp top exam header: Exit/Save, Countdown Timer, Language Switch, Palette Trigger, Submit
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.paperSurface)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SketchIconButton(
                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Save and exit test",
                    onClick = {
                        persistProgress()
                        onExit()
                    },
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = formattedTimer,
                        style = DishaTheme.typography.tabularNumber,
                        color = if (lowTime) colors.correctionRed else colors.inkPrimary,
                    )
                    Text(
                        text = "Q${currentIndex + 1}/${questions.size} · ${test.markingScheme.formattedSummary()}",
                        style = DishaTheme.typography.badge,
                        color = colors.inkSecondary,
                        maxLines = 1,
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
                SketchIconButton(
                    icon = Icons.Rounded.Apps,
                    contentDescription = "Open question palette",
                    onClick = { showPaletteDialog = true },
                )
                SketchButton(
                    text = "Submit",
                    variant = SketchButtonVariant.ACCENT,
                    onClick = { showSubmitDialog = true },
                )
            }

            HandDrawnDivider(seed = 801)

            // Section jump strip
            if (distinctSubjects.size > 1) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    distinctSubjects.forEach { subjId ->
                        val firstIdx = questions.indexOfFirst { it.subjectId == subjId }
                        val label = subjId.replace("-", " ").replaceFirstChar { it.uppercase() }
                        NotebookTab(
                            label = label,
                            selected = activeQuestion.subjectId == subjId,
                            onClick = {
                                if (firstIdx >= 0) {
                                    currentIndex = firstIdx
                                    markVisited(firstIdx)
                                    persistProgress()
                                }
                            },
                        )
                    }
                }
            }

            // Question & Options scroll area
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                item {
                    QuestionCard(
                        questionNumberLabel = "Question ${currentIndex + 1}",
                        stem = activeQuestion.stem(language),
                        isBookmarked = activeQuestion.isBookmarked,
                        onToggleBookmark = { onToggleBookmark(activeQuestion.id, activeQuestion.isBookmarked) },
                        pyqBadge = activeQuestion.pyqLabel,
                        marksBadge = if (activeResponse.isMarkedForReview) "Marked for Review" else null,
                        calmExamMode = true,
                    )
                }

                items(options.size) { idx ->
                    val isSelected = activeResponse.selectedOptionIndex == idx
                    SketchCard(
                        seed = 900 + idx,
                        backgroundColor = if (isSelected) colors.blueInkContainer else colors.paperSurface,
                        borderColor = if (isSelected) colors.blueInk else colors.inkStroke,
                        wobble = 0.4.dp,
                        elevated = false,
                        contentPadding = PaddingValues(14.dp),
                        onClick = {
                            responses[activeQuestion.id] = activeResponse.copy(
                                selectedOptionIndex = idx,
                                isVisited = true,
                            )
                            persistProgress()
                        },
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            InkBadge(
                                text = ('A' + idx).toString(),
                                tone = if (isSelected) InkBadgeTone.BLUE_INK else InkBadgeTone.NEUTRAL,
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
            }

            // Bottom CBT Control Dock: Clear, Mark for Review, Previous, Save & Next
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.paperSurface)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    SketchButton(
                        text = "Clear",
                        variant = SketchButtonVariant.SECONDARY,
                        enabled = activeResponse.selectedOptionIndex != null,
                        onClick = {
                            responses[activeQuestion.id] = activeResponse.copy(selectedOptionIndex = null)
                            persistProgress()
                        },
                        modifier = Modifier.weight(1f),
                    )
                    SketchButton(
                        text = if (activeResponse.isMarkedForReview) "Unmark" else "Mark Review",
                        leadingIcon = if (activeResponse.isMarkedForReview) Icons.Rounded.Flag else Icons.Rounded.OutlinedFlag,
                        variant = SketchButtonVariant.SECONDARY,
                        onClick = {
                            responses[activeQuestion.id] = activeResponse.copy(
                                isMarkedForReview = !activeResponse.isMarkedForReview,
                                isVisited = true,
                            )
                            persistProgress()
                        },
                        modifier = Modifier.weight(1.3f),
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    SketchButton(
                        text = "Previous",
                        variant = SketchButtonVariant.SECONDARY,
                        enabled = currentIndex > 0,
                        onClick = {
                            if (currentIndex > 0) {
                                currentIndex--
                                markVisited(currentIndex)
                                persistProgress()
                            }
                        },
                        modifier = Modifier.weight(1f),
                    )
                    if (currentIndex < questions.lastIndex) {
                        SketchButton(
                            text = "Save & Next",
                            variant = SketchButtonVariant.PRIMARY,
                            onClick = {
                                currentIndex++
                                markVisited(currentIndex)
                                persistProgress()
                            },
                            modifier = Modifier.weight(1.4f),
                        )
                    } else {
                        SketchButton(
                            text = "Review & Submit",
                            leadingIcon = Icons.Rounded.DoneAll,
                            variant = SketchButtonVariant.ACCENT,
                            onClick = { showSubmitDialog = true },
                            modifier = Modifier.weight(1.4f),
                        )
                    }
                }
            }
        }
    }

    // ---- 5-State CBT Question Palette Modal ----
    if (showPaletteDialog) {
        val stateCounts = questions.groupingBy { q ->
            responses[q.id]?.paletteState() ?: PaletteQuestionState.NOT_VISITED
        }.eachCount()

        AlertDialog(
            onDismissRequest = { showPaletteDialog = false },
            containerColor = colors.paperSurface,
            title = {
                Text(
                    text = "Question Palette",
                    style = DishaTheme.typography.sectionHeader,
                    color = colors.inkPrimary,
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        InkBadge(
                            text = "Ans: ${stateCounts[PaletteQuestionState.ANSWERED] ?: 0}",
                            tone = InkBadgeTone.SUCCESS,
                        )
                        InkBadge(
                            text = "Skip: ${stateCounts[PaletteQuestionState.NOT_ANSWERED] ?: 0}",
                            tone = InkBadgeTone.DANGER,
                        )
                        InkBadge(
                            text = "Rev: ${(stateCounts[PaletteQuestionState.MARKED_FOR_REVIEW] ?: 0) + (stateCounts[PaletteQuestionState.ANSWERED_AND_MARKED] ?: 0)}",
                            tone = InkBadgeTone.REVIEW,
                        )
                    }
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(5),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.height(220.dp),
                    ) {
                        itemsIndexed(questions) { idx, q ->
                            val st = responses[q.id]?.paletteState() ?: PaletteQuestionState.NOT_VISITED
                            val (bg, border, fg) = when (st) {
                                PaletteQuestionState.ANSWERED -> Triple(colors.successGreenContainer, colors.successGreen, colors.successGreen)
                                PaletteQuestionState.NOT_ANSWERED -> Triple(colors.correctionRedContainer, colors.correctionRed, colors.correctionRed)
                                PaletteQuestionState.MARKED_FOR_REVIEW -> Triple(colors.reviewIndigoContainer, colors.reviewIndigo, colors.reviewIndigo)
                                PaletteQuestionState.ANSWERED_AND_MARKED -> Triple(colors.reviewIndigoContainer, colors.successGreen, colors.reviewIndigo)
                                PaletteQuestionState.NOT_VISITED -> Triple(colors.paperSurfaceAlt, colors.inkStrokeSubtle, colors.inkSecondary)
                            }
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .sketchSurface(
                                        fillColor = bg,
                                        strokeColor = if (idx == currentIndex) colors.inkPrimary else border,
                                        cornerRadius = 10.dp,
                                        strokeWidth = if (idx == currentIndex) 2.2.dp else 1.3.dp,
                                        wobble = 0.5.dp,
                                        shadowOffset = 0.dp,
                                        seed = idx + 10,
                                    )
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        currentIndex = idx
                                        markVisited(idx)
                                        persistProgress()
                                        showPaletteDialog = false
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = "${idx + 1}",
                                    style = DishaTheme.typography.label,
                                    color = fg,
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                SketchButton(
                    text = "Close",
                    variant = SketchButtonVariant.SECONDARY,
                    onClick = { showPaletteDialog = false },
                )
            },
        )
    }

    // ---- Manual Submission Confirmation Dialog ----
    if (showSubmitDialog) {
        val answeredCount = questions.count { responses[it.id]?.selectedOptionIndex != null }
        val markedCount = questions.count { responses[it.id]?.isMarkedForReview == true }
        val unansweredCount = questions.size - answeredCount

        AlertDialog(
            onDismissRequest = { showSubmitDialog = false },
            containerColor = colors.paperSurface,
            title = {
                Text(
                    text = "Submit Mock Test?",
                    style = DishaTheme.typography.sectionHeader,
                    color = colors.inkPrimary,
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Time remaining: $formattedTimer",
                        style = DishaTheme.typography.label,
                        color = colors.blueInk,
                    )
                    Text(
                        text = "• Answered: $answeredCount\n• Unanswered: $unansweredCount\n• Marked for Review: $markedCount",
                        style = DishaTheme.typography.body,
                        color = colors.inkPrimary,
                    )
                    Text(
                        text = "Your exact RPSC score (${test.markingScheme.formattedSummary()}) and detailed bilingual solutions will be generated immediately.",
                        style = DishaTheme.typography.bodySmall,
                        color = colors.inkSecondary,
                    )
                }
            },
            confirmButton = {
                SketchButton(
                    text = "Confirm Submit",
                    variant = SketchButtonVariant.ACCENT,
                    onClick = {
                        showSubmitDialog = false
                        if (!submittedGuard) {
                            submittedGuard = true
                            onSubmitTest(test, questions, responses.toMap(), elapsedSeconds, false)
                        }
                    },
                )
            },
            dismissButton = {
                SketchButton(
                    text = "Resume Test",
                    variant = SketchButtonVariant.SECONDARY,
                    onClick = { showSubmitDialog = false },
                )
            },
        )
    }
}
