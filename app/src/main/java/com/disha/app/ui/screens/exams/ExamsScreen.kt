package com.disha.app.ui.screens.exams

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.disha.app.domain.model.ExamModel
import com.disha.app.ui.designsystem.DishaTheme
import com.disha.app.ui.designsystem.DoodleKind
import com.disha.app.ui.designsystem.ExamCard
import com.disha.app.ui.designsystem.HandDrawnDivider
import com.disha.app.ui.designsystem.IllustratedEmptyState
import com.disha.app.ui.designsystem.InkBadge
import com.disha.app.ui.designsystem.InkBadgeTone
import com.disha.app.ui.designsystem.NotebookSectionHeader
import com.disha.app.ui.designsystem.NotebookTab
import com.disha.app.ui.designsystem.PaperBackground
import com.disha.app.ui.designsystem.PaperPattern
import com.disha.app.ui.designsystem.SketchButton
import com.disha.app.ui.designsystem.SketchButtonVariant
import com.disha.app.ui.designsystem.SketchCard
import com.disha.app.ui.designsystem.SketchIconButton
import com.disha.app.ui.designsystem.SketchTextField
import com.disha.app.ui.state.DishaAppUiState

@Composable
fun ExamsScreen(
    state: DishaAppUiState,
    onBack: () -> Unit,
    onSelectExam: (String) -> Unit,
    onGoToPractice: () -> Unit,
    onGoToTests: () -> Unit,
) {
    val colors = DishaTheme.colors
    val lang = state.preferences.language
    var query by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("All") }
    var inspectedExam by remember { mutableStateOf<ExamModel?>(state.selectedExam) }

    val categories = remember(state.exams) {
        listOf("All") + state.exams.map { it.category }.distinct()
    }

    val filteredExams = remember(state.exams, query, selectedCategory) {
        state.exams.filter { exam ->
            val catOk = selectedCategory == "All" || exam.category == selectedCategory
            val q = query.trim().lowercase()
            val qOk = q.isEmpty() ||
                exam.nameEn.lowercase().contains(q) ||
                exam.nameHi.lowercase().contains(q) ||
                exam.conductingBody.lowercase().contains(q) ||
                exam.syllabusHighlights.any { it.lowercase().contains(q) }
            catOk && qOk
        }
    }

    PaperBackground(pattern = PaperPattern.RULED) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    SketchIconButton(
                        icon = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        onClick = onBack,
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Rajasthan Exams & Syllabus",
                            style = DishaTheme.typography.sectionHeader,
                            color = colors.inkPrimary,
                        )
                        Text(
                            text = "Choose your target examination goal",
                            style = DishaTheme.typography.bodySmall,
                            color = colors.inkSecondary,
                        )
                    }
                }
            }

            item {
                SketchTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = "Search RPSC RAS, CET, Patwar, REET, Police…",
                    leadingIcon = Icons.Rounded.Search,
                )
            }

            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    categories.forEach { cat ->
                        NotebookTab(
                            label = cat,
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                        )
                    }
                }
            }

            if (filteredExams.isEmpty()) {
                item {
                    IllustratedEmptyState(
                        title = "No matching exams",
                        description = "Try clearing filters or searching by RPSC, RSSB, REET, or Police.",
                        doodle = DoodleKind.SEARCH_LENS,
                        actionLabel = "Reset Filters",
                        onActionClick = {
                            query = ""
                            selectedCategory = "All"
                        },
                    )
                }
            } else {
                items(filteredExams, key = { it.id }) { exam ->
                    val isSelected = exam.id == state.preferences.selectedExamId
                    ExamCard(
                        title = exam.localizedName(lang),
                        conductingBody = exam.conductingBody,
                        patternSummary = "${exam.totalQuestions} Qs · ${exam.totalMarks.toInt()} Marks · ${exam.durationMinutes} min",
                        markingSummary = "Marking: ${exam.markingScheme.formattedSummary()}",
                        isSelected = isSelected,
                        badgeText = exam.category,
                        onClick = {
                            inspectedExam = exam
                            onSelectExam(exam.id)
                        },
                    )
                }
            }

            inspectedExam?.let { activeExam ->
                item {
                    NotebookSectionHeader(
                        title = "Syllabus & Exam Blueprint",
                        annotation = activeExam.nameEn,
                        underlineColor = colors.coralPrimary,
                    )
                }
                item {
                    com.disha.app.ui.designsystem.EditorialDarkCard(seed = activeExam.id.hashCode() + 9) {
                        InkBadge(text = activeExam.conductingBody, tone = InkBadgeTone.DARK_ON_CHARCOAL)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = activeExam.descriptionEn,
                            style = DishaTheme.typography.body,
                            color = colors.onDarkAnchor,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = activeExam.descriptionHi,
                            style = DishaTheme.typography.bodySmall,
                            color = colors.onDarkAnchorMuted,
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        HandDrawnDivider(color = colors.darkAnchorStroke, withCenterMotif = true, seed = 55)
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "Core Syllabus Pillars",
                            style = DishaTheme.typography.label,
                            color = colors.coralPrimary,
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        activeExam.syllabusHighlights.forEachIndexed { idx, bullet ->
                            Text(
                                text = "${idx + 1}. $bullet",
                                style = DishaTheme.typography.bodySmall,
                                color = colors.onDarkAnchor,
                                modifier = Modifier.padding(vertical = 2.dp),
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        InkBadge(text = activeExam.latestUpdate, tone = InkBadgeTone.AMBER)
                        Spacer(modifier = Modifier.height(14.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            SketchButton(
                                text = "Practice Syllabus",
                                variant = SketchButtonVariant.CORAL,
                                onClick = onGoToPractice,
                                modifier = Modifier.weight(1f),
                            )
                            SketchButton(
                                text = "Mock Tests",
                                variant = SketchButtonVariant.SECONDARY,
                                onClick = onGoToTests,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }
}
