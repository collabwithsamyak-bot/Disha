package com.disha.app.ui.screens.notes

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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.disha.app.domain.model.StudyNoteModel
import com.disha.app.ui.designsystem.DishaTheme
import com.disha.app.ui.designsystem.DoodleKind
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
import com.disha.app.ui.designsystem.SketchProgressBar
import com.disha.app.ui.designsystem.SketchTextField
import com.disha.app.ui.state.DishaAppUiState

/**
 * Notebook-inspired study notes reader & personal notes shelf.
 * Strictly ad-free. Supports adjustable font size, bilingual rendering, bookmarks, highlights, and offline reading progress.
 */
@Composable
fun NotesScreen(
    state: DishaAppUiState,
    initialNoteId: String? = null,
    onToggleNoteBookmark: (String, Boolean) -> Unit,
    onUpdateReadingProgress: (String, Float) -> Unit,
    onAddHighlight: (StudyNoteModel, String) -> Unit,
    onSetFontSize: (Float) -> Unit,
    onSavePersonalNote: (String, String, String, String, String) -> Unit,
    onDeletePersonalNote: (String) -> Unit,
) {
    val colors = DishaTheme.colors
    val lang = state.preferences.language

    var selectedSubjectId by remember { mutableStateOf<String?>(null) }
    var showBookmarkedOnly by remember { mutableStateOf(false) }
    var showComposer by remember { mutableStateOf(false) }
    var openedNoteId by remember { mutableStateOf<String?>(initialNoteId) }

    LaunchedEffect(initialNoteId) {
        if (!initialNoteId.isNullOrBlank()) {
            openedNoteId = initialNoteId
        }
    }

    val openedNote = state.notes.firstOrNull { it.id == openedNoteId }
    if (openedNote != null) {
        NoteReaderView(
            note = openedNote,
            fontSizeSp = state.preferences.noteFontSizeSp,
            language = lang,
            onBack = { openedNoteId = null },
            onSetFontSize = onSetFontSize,
            onToggleBookmark = { onToggleNoteBookmark(openedNote.id, openedNote.isBookmarked) },
            onUpdateProgress = { progress -> onUpdateReadingProgress(openedNote.id, progress) },
            onAddHighlight = { highlight -> onAddHighlight(openedNote, highlight) },
        )
        return
    }

    val filteredNotes = remember(state.notes, selectedSubjectId, showBookmarkedOnly) {
        state.notes.filter { note ->
            val subjOk = selectedSubjectId == null || note.subjectId == selectedSubjectId
            val bmOk = !showBookmarkedOnly || note.isBookmarked
            subjOk && bmOk
        }
    }

    var newTitle by remember { mutableStateOf("") }
    var newContent by remember { mutableStateOf("") }

    PaperBackground(pattern = PaperPattern.RULED, showMarginLine = true) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                NotebookSectionHeader(
                    title = "Study Notebook & Notes",
                    annotation = "Ad-free offline reading · Bilingual Hindi + English",
                    actionLabel = if (showComposer) "Close" else "+ My Note",
                    onActionClick = { showComposer = !showComposer },
                    underlineColor = colors.blueInk,
                )
            }

            if (showComposer) {
                item {
                    SketchCard(seed = 921, backgroundColor = colors.paperHighlight) {
                        Text(
                            text = "Write Personal Study Note (Saved Offline)",
                            style = DishaTheme.typography.cardTitle,
                            color = colors.inkPrimary,
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        SketchTextField(
                            value = newTitle,
                            onValueChange = { newTitle = it },
                            placeholder = "Heading (e.g., Mewar Chronology Tricks)",
                            label = "Title",
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        SketchTextField(
                            value = newContent,
                            onValueChange = { newContent = it },
                            placeholder = "Write revision points, dates, or mnemonics…",
                            label = "Notes",
                            singleLine = false,
                            minLines = 4,
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        SketchButton(
                            text = "Save to Notebook",
                            leadingIcon = Icons.Rounded.Add,
                            variant = SketchButtonVariant.ACCENT,
                            enabled = newTitle.isNotBlank() && newContent.isNotBlank(),
                            onClick = {
                                val defaultSubj = selectedSubjectId ?: state.subjects.firstOrNull()?.id ?: "raj-history"
                                val defaultCh = state.chapters.firstOrNull { it.subjectId == defaultSubj }?.id ?: "ch-mewar-marwar"
                                onSavePersonalNote(
                                    state.preferences.selectedExamId,
                                    defaultSubj,
                                    defaultCh,
                                    newTitle,
                                    newContent,
                                )
                                newTitle = ""
                                newContent = ""
                                showComposer = false
                            },
                        )
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    NotebookTab(
                        label = "All (${state.notes.size})",
                        selected = selectedSubjectId == null && !showBookmarkedOnly,
                        onClick = {
                            selectedSubjectId = null
                            showBookmarkedOnly = false
                        },
                    )
                    NotebookTab(
                        label = "Bookmarked",
                        selected = showBookmarkedOnly,
                        onClick = { showBookmarkedOnly = !showBookmarkedOnly },
                    )
                    state.subjects.forEach { subj ->
                        NotebookTab(
                            label = subj.nameEn.substringBefore(","),
                            selected = selectedSubjectId == subj.id && !showBookmarkedOnly,
                            onClick = {
                                showBookmarkedOnly = false
                                selectedSubjectId = subj.id
                            },
                        )
                    }
                }
            }

            if (filteredNotes.isEmpty()) {
                item {
                    IllustratedEmptyState(
                        title = "No notebook pages found",
                        description = "Clear filters or tap '+ My Note' to write your own offline study sheet.",
                        doodle = DoodleKind.OPEN_NOTEBOOK,
                        actionLabel = "Show All Notes",
                        onActionClick = {
                            selectedSubjectId = null
                            showBookmarkedOnly = false
                        },
                    )
                }
            } else {
                items(filteredNotes, key = { it.id }) { note ->
                    SketchCard(
                        seed = note.id.hashCode(),
                        accentStripColor = if (note.isPersonalNote) colors.amberHighlight else colors.blueInk,
                        onClick = { openedNoteId = note.id },
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    InkBadge(
                                        text = if (note.isPersonalNote) "My Note" else note.topic,
                                        tone = if (note.isPersonalNote) InkBadgeTone.AMBER else InkBadgeTone.BLUE_INK,
                                    )
                                    if (note.isOfflineAvailable) {
                                        InkBadge(text = "Offline", tone = InkBadgeTone.SUCCESS)
                                    }
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = note.localizedTitle(lang),
                                    style = DishaTheme.typography.cardTitle,
                                    color = colors.inkPrimary,
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                SketchIconButton(
                                    icon = if (note.isBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                                    contentDescription = "Bookmark note",
                                    selected = note.isBookmarked,
                                    onClick = { onToggleNoteBookmark(note.id, note.isBookmarked) },
                                )
                                if (note.isPersonalNote) {
                                    SketchIconButton(
                                        icon = Icons.Rounded.Delete,
                                        contentDescription = "Delete personal note",
                                        tint = colors.correctionRed,
                                        onClick = { onDeletePersonalNote(note.id) },
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = note.localizedContent(lang).take(130) + "…",
                            style = DishaTheme.typography.bodySmall,
                            color = colors.inkSecondary,
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        SketchProgressBar(
                            progress = note.readingProgress,
                            fillColor = colors.successGreen,
                            height = 9.dp,
                            seed = note.id.hashCode(),
                        )
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun NoteReaderView(
    note: StudyNoteModel,
    fontSizeSp: Float,
    language: com.disha.app.domain.model.StudyLanguage,
    onBack: () -> Unit,
    onSetFontSize: (Float) -> Unit,
    onToggleBookmark: () -> Unit,
    onUpdateProgress: (Float) -> Unit,
    onAddHighlight: (String) -> Unit,
) {
    val colors = DishaTheme.colors
    var customHighlight by remember { mutableStateOf("") }

    PaperBackground(pattern = PaperPattern.RULED, showMarginLine = true) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    SketchIconButton(
                        icon = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back to notes list",
                        onClick = onBack,
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = note.topic,
                            style = DishaTheme.typography.marginNote,
                            color = colors.blueInk,
                        )
                        Text(
                            text = note.localizedTitle(language),
                            style = DishaTheme.typography.cardTitle,
                            color = colors.inkPrimary,
                        )
                    }
                    SketchButton(
                        text = "A-",
                        variant = SketchButtonVariant.SECONDARY,
                        onClick = { onSetFontSize(fontSizeSp - 1.5f) },
                    )
                    SketchButton(
                        text = "A+",
                        variant = SketchButtonVariant.SECONDARY,
                        onClick = { onSetFontSize(fontSizeSp + 1.5f) },
                    )
                    SketchIconButton(
                        icon = if (note.isBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                        contentDescription = "Toggle note bookmark",
                        selected = note.isBookmarked,
                        onClick = onToggleBookmark,
                    )
                }
            }

            item {
                SketchCard(seed = note.id.hashCode(), backgroundColor = colors.paperSurface) {
                    Text(
                        text = note.localizedContent(language),
                        style = DishaTheme.typography.body.copy(
                            fontSize = fontSizeSp.sp,
                            lineHeight = (fontSizeSp * 1.58f).sp,
                        ),
                        color = colors.inkPrimary,
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    HandDrawnDivider(withCenterMotif = true, seed = 930)
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Reading progress: ${(note.readingProgress * 100).toInt()}%",
                            style = DishaTheme.typography.label,
                            color = colors.inkSecondary,
                        )
                        SketchButton(
                            text = if (note.readingProgress >= 1f) "Completed ✓" else "Mark as Read",
                            variant = if (note.readingProgress >= 1f) SketchButtonVariant.SECONDARY else SketchButtonVariant.CORAL,
                            onClick = { onUpdateProgress(if (note.readingProgress >= 1f) 0.5f else 1f) },
                        )
                    }
                }
            }

            // Key Highlights Callout Sheet
            item {
                SketchCard(
                    seed = 940,
                    backgroundColor = colors.tintButter,
                    borderColor = colors.coralPrimary.copy(alpha = 0.45f),
                    accentStripColor = colors.coralPrimary,
                ) {
                    Text(
                        text = "Important Notebook Highlights",
                        style = DishaTheme.typography.cardTitle,
                        color = colors.inkPrimary,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    if (note.keyHighlights.isEmpty()) {
                        Text(
                            text = "No highlights yet. Add your own key takeaway below.",
                            style = DishaTheme.typography.bodySmall,
                            color = colors.inkSecondary,
                        )
                    } else {
                        note.keyHighlights.forEach { hl ->
                            Text(
                                text = "• $hl",
                                style = DishaTheme.typography.bodySmall,
                                color = colors.inkPrimary,
                                modifier = Modifier.padding(vertical = 3.dp),
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    SketchTextField(
                        value = customHighlight,
                        onValueChange = { customHighlight = it },
                        placeholder = "Add a margin highlight or exam tip…",
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    SketchButton(
                        text = "Pin Highlight",
                        variant = SketchButtonVariant.SECONDARY,
                        enabled = customHighlight.isNotBlank(),
                        onClick = {
                            onAddHighlight(customHighlight)
                            customHighlight = ""
                        },
                    )
                }
            }
        }
    }
}
