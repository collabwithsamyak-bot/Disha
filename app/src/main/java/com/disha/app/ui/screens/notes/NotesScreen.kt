package com.disha.app.ui.screens.notes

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.disha.app.domain.model.StudyCurriculumCatalog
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

private enum class NotesShelfMode {
    LIBRARY,
    SAVED,
    PERSONAL,
}

/**
 * Structured Subject -> Expandable Topic Chapter notes shelf & distraction-free reader.
 * Strictly ad-free. Never dumps 1,000+ notes into a single flat list.
 */
@Composable
fun NotesScreen(
    state: DishaAppUiState,
    initialNoteId: String? = null,
    onToggleNoteBookmark: (String, Boolean) -> Unit,
    onUpdateReadingProgress: (String, Float) -> Unit,
    onAddHighlight: (StudyNoteModel, String) -> Unit,
    onSetFontSize: (Float) -> Unit,
    onSetLanguage: (com.disha.app.domain.model.StudyLanguage) -> Unit = {},
    onSavePersonalNote: (String, String, String, String, String) -> Unit,
    onDeletePersonalNote: (String) -> Unit,
) {
    val colors = DishaTheme.colors
    val lang = state.preferences.language

    var shelfMode by remember { mutableStateOf(NotesShelfMode.LIBRARY) }
    var expandedPillarId by remember { mutableStateOf<String?>(null) }
    var selectedTopicId by remember { mutableStateOf<String?>(null) }
    var visibleLimit by remember(selectedTopicId, shelfMode) { mutableIntStateOf(20) }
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
            onSetLanguage = onSetLanguage,
            onToggleBookmark = { onToggleNoteBookmark(openedNote.id, openedNote.isBookmarked) },
            onUpdateProgress = { progress -> onUpdateReadingProgress(openedNote.id, progress) },
            onAddHighlight = { highlight -> onAddHighlight(openedNote, highlight) },
        )
        return
    }

    val libraryNotesByPillar = remember(state.notes) {
        state.notes.filter { !it.isPersonalNote }.groupBy { StudyCurriculumCatalog.pillarIdForNote(it) }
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
                    title = "Study Notes",
                    annotation = "Ad-free offline reading · Organized by subject & chapter",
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
                                val defaultSubj = state.subjects.firstOrNull()?.id ?: "raj-history"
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
                                shelfMode = NotesShelfMode.PERSONAL
                            },
                        )
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    NotebookTab(
                        label = "Subjects",
                        selected = shelfMode == NotesShelfMode.LIBRARY,
                        onClick = {
                            shelfMode = NotesShelfMode.LIBRARY
                            selectedTopicId = null
                        },
                    )
                    NotebookTab(
                        label = "Saved",
                        selected = shelfMode == NotesShelfMode.SAVED,
                        onClick = {
                            shelfMode = NotesShelfMode.SAVED
                            selectedTopicId = null
                        },
                    )
                    NotebookTab(
                        label = "My Notes",
                        selected = shelfMode == NotesShelfMode.PERSONAL,
                        onClick = {
                            shelfMode = NotesShelfMode.PERSONAL
                            selectedTopicId = null
                        },
                    )
                }
            }

            when (shelfMode) {
                NotesShelfMode.LIBRARY -> {
                    val activePillar = StudyCurriculumCatalog.pillars.firstOrNull { it.id == expandedPillarId }
                    val activeTopic = if (activePillar != null && selectedTopicId != null) {
                        StudyCurriculumCatalog
                            .groupIntoTopics(activePillar, libraryNotesByPillar[activePillar.id].orEmpty()) { it.chapterId }
                            .firstOrNull { it.topicId == selectedTopicId }
                    } else null

                    if (activeTopic != null && activePillar != null) {
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                SketchIconButton(
                                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = "Back to subjects",
                                    onClick = { selectedTopicId = null },
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = activePillar.localizedTitle(lang),
                                        style = DishaTheme.typography.badge,
                                        color = colors.blueInk,
                                    )
                                    Text(
                                        text = activeTopic.localizedTitle(lang),
                                        style = DishaTheme.typography.cardTitle,
                                        color = colors.inkPrimary,
                                    )
                                }
                            }
                        }

                        val shownNotes = activeTopic.items.take(visibleLimit)
                        items(shownNotes, key = { it.id }) { note ->
                            NoteSummaryRowCard(
                                note = note,
                                lang = lang,
                                onOpen = { openedNoteId = note.id },
                                onToggleBookmark = { onToggleNoteBookmark(note.id, note.isBookmarked) },
                                onDelete = null,
                            )
                        }

                        if (activeTopic.items.size > visibleLimit) {
                            item {
                                SketchButton(
                                    text = "Show More Chapters (${activeTopic.items.size - visibleLimit} remaining)",
                                    variant = SketchButtonVariant.SECONDARY,
                                    onClick = { visibleLimit += 25 },
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        }
                    } else {
                        // Clean expandable Subject -> Topic Chapter tree
                        items(StudyCurriculumCatalog.pillars, key = { it.id }) { pillar ->
                            val pillarNotes = libraryNotesByPillar[pillar.id].orEmpty()
                            val topicBuckets = StudyCurriculumCatalog.groupIntoTopics(pillar, pillarNotes) { it.chapterId }
                            val isExpanded = expandedPillarId == pillar.id
                            val avgProgress = if (pillarNotes.isEmpty()) 0f else {
                                pillarNotes.map { it.readingProgress }.average().toFloat().coerceIn(0f, 1f)
                            }

                            SketchCard(
                                seed = pillar.id.hashCode(),
                                backgroundColor = if (isExpanded) colors.paperHighlight else colors.paperSurface,
                                onClick = { expandedPillarId = if (isExpanded) null else pillar.id },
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
                                        tint = colors.blueInk,
                                        modifier = Modifier.size(26.dp),
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = pillar.localizedTitle(lang),
                                            style = DishaTheme.typography.cardTitle,
                                            color = colors.inkPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = pillar.subtitle,
                                            style = DishaTheme.typography.bodySmall,
                                            color = colors.inkSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    Icon(
                                        imageVector = if (isExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                        contentDescription = if (isExpanded) "Collapse" else "Expand",
                                        tint = colors.inkSecondary,
                                    )
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                SketchProgressBar(
                                    progress = avgProgress,
                                    fillColor = colors.successGreen,
                                    height = 7.dp,
                                    seed = pillar.id.hashCode(),
                                )

                                if (isExpanded) {
                                    Spacer(modifier = Modifier.height(12.dp))
                                    HandDrawnDivider(seed = pillar.id.hashCode() + 1)
                                    Spacer(modifier = Modifier.height(10.dp))
                                    if (topicBuckets.isEmpty()) {
                                        Text(
                                            text = "Notes for this subject are syncing in the background.",
                                            style = DishaTheme.typography.bodySmall,
                                            color = colors.inkSecondary,
                                        )
                                    } else {
                                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                            var lastSection: String? = null
                                            topicBuckets.forEach { bucket ->
                                                val sectionLabel = bucket.localizedSection(lang)
                                                if (sectionLabel != null && sectionLabel != lastSection) {
                                                    lastSection = sectionLabel
                                                    Text(
                                                        text = sectionLabel,
                                                        style = DishaTheme.typography.badge,
                                                        color = colors.coralPrimary,
                                                        modifier = Modifier.padding(top = 4.dp, bottom = 2.dp),
                                                    )
                                                }
                                                val readCount = bucket.items.count { it.readingProgress >= 0.99f }
                                                val topicProgress = if (bucket.items.isEmpty()) 0f else {
                                                    readCount.toFloat() / bucket.items.size.toFloat()
                                                }
                                                SketchCard(
                                                    seed = bucket.topicId.hashCode(),
                                                    backgroundColor = colors.paperSurface,
                                                    elevated = false,
                                                    contentPadding = PaddingValues(12.dp),
                                                    onClick = { selectedTopicId = bucket.topicId },
                                                ) {
                                                    Text(
                                                        text = bucket.numberedLabel(lang),
                                                        style = DishaTheme.typography.label,
                                                        color = colors.inkPrimary,
                                                    )
                                                    Spacer(modifier = Modifier.height(4.dp))
                                                    Text(
                                                        text = "${(topicProgress * 100).toInt()}% completed · ${bucket.items.size} chapters",
                                                        style = DishaTheme.typography.bodySmall,
                                                        color = colors.inkSecondary,
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                NotesShelfMode.SAVED -> {
                    val saved = state.notes.filter { it.isBookmarked }
                    if (saved.isEmpty()) {
                        item {
                            IllustratedEmptyState(
                                title = "No saved notes yet",
                                description = "Tap the bookmark icon on any chapter note to keep it handy here for quick revision.",
                                doodle = DoodleKind.OPEN_NOTEBOOK,
                                actionLabel = "Browse Subjects",
                                onActionClick = { shelfMode = NotesShelfMode.LIBRARY },
                            )
                        }
                    } else {
                        items(saved, key = { it.id }) { note ->
                            NoteSummaryRowCard(
                                note = note,
                                lang = lang,
                                onOpen = { openedNoteId = note.id },
                                onToggleBookmark = { onToggleNoteBookmark(note.id, note.isBookmarked) },
                                onDelete = if (note.isPersonalNote) ({ onDeletePersonalNote(note.id) }) else null,
                            )
                        }
                    }
                }

                NotesShelfMode.PERSONAL -> {
                    val personal = state.notes.filter { it.isPersonalNote }
                    if (personal.isEmpty()) {
                        item {
                            IllustratedEmptyState(
                                title = "Your personal notebook is empty",
                                description = "Tap '+ My Note' to save your own Rajasthan GK tricks, dates, and mnemonics offline.",
                                doodle = DoodleKind.OPEN_NOTEBOOK,
                                actionLabel = "+ Write Note",
                                onActionClick = { showComposer = true },
                            )
                        }
                    } else {
                        items(personal, key = { it.id }) { note ->
                            NoteSummaryRowCard(
                                note = note,
                                lang = lang,
                                onOpen = { openedNoteId = note.id },
                                onToggleBookmark = { onToggleNoteBookmark(note.id, note.isBookmarked) },
                                onDelete = { onDeletePersonalNote(note.id) },
                            )
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun NoteSummaryRowCard(
    note: StudyNoteModel,
    lang: com.disha.app.domain.model.StudyLanguage,
    onOpen: () -> Unit,
    onToggleBookmark: () -> Unit,
    onDelete: (() -> Unit)?,
) {
    val colors = DishaTheme.colors
    SketchCard(
        seed = note.id.hashCode(),
        accentStripColor = if (note.isPersonalNote) colors.amberHighlight else colors.blueInk,
        onClick = onOpen,
        contentPadding = PaddingValues(14.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = note.localizedTitle(lang),
                    style = DishaTheme.typography.cardTitle,
                    color = colors.inkPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = note.localizedContent(lang).replace("\n", " ").take(115) + "…",
                    style = DishaTheme.typography.bodySmall,
                    color = colors.inkSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                SketchIconButton(
                    icon = if (note.isBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                    contentDescription = "Bookmark note",
                    selected = note.isBookmarked,
                    onClick = onToggleBookmark,
                )
                if (onDelete != null) {
                    SketchIconButton(
                        icon = Icons.Rounded.Delete,
                        contentDescription = "Delete personal note",
                        tint = colors.correctionRed,
                        onClick = onDelete,
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        SketchProgressBar(
            progress = note.readingProgress,
            fillColor = colors.successGreen,
            height = 7.dp,
            seed = note.id.hashCode(),
        )
    }
}

@Composable
private fun NoteReaderView(
    note: StudyNoteModel,
    fontSizeSp: Float,
    language: com.disha.app.domain.model.StudyLanguage,
    onBack: () -> Unit,
    onSetFontSize: (Float) -> Unit,
    onSetLanguage: (com.disha.app.domain.model.StudyLanguage) -> Unit,
    onToggleBookmark: () -> Unit,
    onUpdateProgress: (Float) -> Unit,
    onAddHighlight: (String) -> Unit,
) {
    val colors = DishaTheme.colors
    var customHighlight by remember { mutableStateOf("") }
    val resolvedTitle = note.localizedTitle(language).trim()
    val resolvedTopic = note.topic.trim()
    val normTitle = resolvedTitle.lowercase().replace(Regex("\\s+"), " ")
    val normTopic = resolvedTopic.lowercase().replace(Regex("\\s+"), " ")
    val showTopicEyebrow = resolvedTopic.isNotBlank() &&
        normTopic != normTitle &&
        !normTitle.contains(normTopic) &&
        !normTopic.contains(normTitle)

    PaperBackground(pattern = PaperPattern.RULED, showMarginLine = true) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Compact utility bar: Back on left, A- / A+ / Bookmark cleanly grouped on right
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    SketchIconButton(
                        icon = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back to notes",
                        onClick = onBack,
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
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
            }

            // Full-width, never-squeezed, non-duplicated chapter title + compact language switcher
            item {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (showTopicEyebrow) {
                        Text(
                            text = resolvedTopic,
                            style = DishaTheme.typography.badge,
                            color = colors.blueInk,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Text(
                        text = resolvedTitle,
                        style = DishaTheme.typography.sectionHeader,
                        color = colors.inkPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    com.disha.app.ui.designsystem.LanguageSegmentedToggle(
                        selected = language,
                        onSelect = onSetLanguage,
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
