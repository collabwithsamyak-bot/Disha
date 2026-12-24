package com.disha.app.ui.screens.search

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import com.disha.app.ui.designsystem.DishaTheme
import com.disha.app.ui.designsystem.DoodleKind
import com.disha.app.ui.designsystem.IllustratedEmptyState
import com.disha.app.ui.designsystem.InkBadge
import com.disha.app.ui.designsystem.InkBadgeTone
import com.disha.app.ui.designsystem.PaperBackground
import com.disha.app.ui.designsystem.PaperPattern
import com.disha.app.ui.designsystem.SketchCard
import com.disha.app.ui.designsystem.SketchIconButton
import com.disha.app.ui.designsystem.SketchTextField
import com.disha.app.ui.state.DishaAppUiState

private data class GlobalSearchHit(
    val id: String,
    val type: String,
    val tone: InkBadgeTone,
    val title: String,
    val subtitle: String,
    val onOpen: () -> Unit,
)

@Composable
fun SearchScreen(
    state: DishaAppUiState,
    onBack: () -> Unit,
    onOpenExam: (String) -> Unit,
    onOpenChapter: (String) -> Unit,
    onOpenNote: (String) -> Unit,
    onOpenTest: (String) -> Unit,
) {
    val colors = DishaTheme.colors
    val lang = state.preferences.language
    var query by remember { mutableStateOf("") }

    val hits = remember(query, state) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return@remember emptyList<GlobalSearchHit>()
        buildList {
            state.exams.filter {
                it.nameEn.lowercase().contains(q) || it.nameHi.lowercase().contains(q) || it.conductingBody.lowercase().contains(q)
            }.forEach { exam ->
                add(
                    GlobalSearchHit(
                        id = "exam_${exam.id}",
                        type = "Exam",
                        tone = InkBadgeTone.BLUE_INK,
                        title = exam.localizedName(lang),
                        subtitle = "${exam.conductingBody} · ${exam.markingScheme.formattedSummary()}",
                        onOpen = { onOpenExam(exam.id) },
                    )
                )
            }
            state.chapters.filter {
                it.nameEn.lowercase().contains(q) || it.nameHi.lowercase().contains(q) || it.topics.any { t -> t.lowercase().contains(q) }
            }.forEach { ch ->
                add(
                    GlobalSearchHit(
                        id = "ch_${ch.id}",
                        type = "Chapter",
                        tone = InkBadgeTone.AMBER,
                        title = ch.localizedName(lang),
                        subtitle = ch.topics.joinToString(" · "),
                        onOpen = { onOpenChapter(ch.id) },
                    )
                )
            }
            state.mockTests.filter {
                it.titleEn.lowercase().contains(q) || it.titleHi.lowercase().contains(q)
            }.forEach { test ->
                add(
                    GlobalSearchHit(
                        id = "test_${test.id}",
                        type = "Mock Test",
                        tone = InkBadgeTone.REVIEW,
                        title = test.localizedTitle(lang),
                        subtitle = "${test.questionIds.size} Qs · ${test.durationMinutes} min",
                        onOpen = { onOpenTest(test.id) },
                    )
                )
            }
            state.notes.filter {
                it.titleEn.lowercase().contains(q) || it.titleHi.lowercase().contains(q) ||
                    it.contentEn.lowercase().contains(q) || it.contentHi.lowercase().contains(q)
            }.forEach { note ->
                add(
                    GlobalSearchHit(
                        id = "note_${note.id}",
                        type = "Note",
                        tone = InkBadgeTone.SUCCESS,
                        title = note.localizedTitle(lang),
                        subtitle = note.topic,
                        onOpen = { onOpenNote(note.id) },
                    )
                )
            }
            state.questions.filter {
                it.stemEn.lowercase().contains(q) || it.stemHi.lowercase().contains(q) ||
                    it.topic.lowercase().contains(q) || (it.pyqLabel?.lowercase()?.contains(q) == true)
            }.take(12).forEach { question ->
                add(
                    GlobalSearchHit(
                        id = "q_${question.id}",
                        type = if (question.isPyq) "PYQ" else "Question",
                        tone = if (question.isPyq) InkBadgeTone.AMBER else InkBadgeTone.NEUTRAL,
                        title = question.stem(lang).take(110),
                        subtitle = question.pyqLabel ?: question.topic,
                        onOpen = { onOpenChapter(question.chapterId) },
                    )
                )
            }
        }
    }

    PaperBackground(pattern = PaperPattern.RULED) {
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
                    Text(
                        text = "Search Notebook & Question Bank",
                        style = DishaTheme.typography.sectionHeader,
                        color = colors.inkPrimary,
                    )
                }
            }

            item {
                SketchTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = "Search Aravalli, आरपीएससी, Kalibangan, RPSC, Notes…",
                    leadingIcon = Icons.Rounded.Search,
                )
            }

            if (query.isBlank()) {
                item {
                    IllustratedEmptyState(
                        title = "Search across everything offline",
                        description = "Find Rajasthan exams, subjects, chapters, PYQs, mock tests, and bilingual Hindi/English study notes instantaneously.",
                        doodle = DoodleKind.SEARCH_LENS,
                    )
                }
            } else if (hits.isEmpty()) {
                item {
                    IllustratedEmptyState(
                        title = "No matches for \"$query\"",
                        description = "Try searching for Mewar, Aravalli, Panchayati Raj, RAS, Patwar, or कालीबंगा.",
                        doodle = DoodleKind.SEARCH_LENS,
                    )
                }
            } else {
                item {
                    Text(
                        text = "${hits.size} result(s) found",
                        style = DishaTheme.typography.label,
                        color = colors.inkSecondary,
                    )
                }
                items(hits, key = { it.id }) { hit ->
                    SketchCard(
                        seed = hit.id.hashCode(),
                        onClick = hit.onOpen,
                        contentPadding = PaddingValues(14.dp),
                    ) {
                        InkBadge(text = hit.type, tone = hit.tone)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = hit.title,
                            style = DishaTheme.typography.cardTitle,
                            color = colors.inkPrimary,
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = hit.subtitle,
                            style = DishaTheme.typography.bodySmall,
                            color = colors.inkSecondary,
                        )
                    }
                }
            }
        }
    }
}
