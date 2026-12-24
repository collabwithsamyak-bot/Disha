package com.disha.app.ui.screens.admin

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
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Publish
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.disha.app.domain.model.QuestionApprovalStatus
import com.disha.app.domain.model.UserRole
import com.disha.app.ui.designsystem.DishaTheme
import com.disha.app.ui.designsystem.DoodleKind
import com.disha.app.ui.designsystem.HandDrawnDivider
import com.disha.app.ui.designsystem.IllustratedEmptyState
import com.disha.app.ui.designsystem.InkBadge
import com.disha.app.ui.designsystem.InkBadgeTone
import com.disha.app.ui.designsystem.NotebookSectionHeader
import com.disha.app.ui.designsystem.PaperBackground
import com.disha.app.ui.designsystem.PaperPattern
import com.disha.app.ui.designsystem.SketchButton
import com.disha.app.ui.designsystem.SketchButtonVariant
import com.disha.app.ui.designsystem.SketchCard
import com.disha.app.ui.designsystem.SketchIconButton
import com.disha.app.ui.designsystem.SketchTextField
import com.disha.app.ui.state.DishaAppUiState

/**
 * Isolated Admin Content Management Studio.
 * Enforces strict human-in-the-loop approval before ANY generated content can become visible to students.
 * Strictly ad-free and completely inaccessible to Student accounts.
 */
@Composable
fun AdminStudioScreen(
    state: DishaAppUiState,
    onBack: () -> Unit,
    onGenerateDrafts: (String, String, String, String, String) -> Unit,
    onReviewDraft: (String, Boolean, String) -> Unit,
    onPublishDraft: (String) -> Unit,
) {
    val colors = DishaTheme.colors

    if (state.preferences.role != UserRole.ADMIN) {
        PaperBackground(pattern = PaperPattern.CLEAN) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.Center,
            ) {
                IllustratedEmptyState(
                    title = "Admin Editorial Access Required",
                    description = "AI-assisted content authoring and editorial review are restricted exclusively to authorized Disha administrators. Students only view verified, published materials.",
                    doodle = DoodleKind.ADMIN_SHIELD,
                    actionLabel = "Return to Study Desk",
                    onActionClick = onBack,
                )
            }
        }
        return
    }

    var sourceTitle by remember { mutableStateOf("") }
    var sourceExcerpt by remember { mutableStateOf("") }
    var reviewerComment by remember { mutableStateOf("") }

    val targetExamId = state.preferences.selectedExamId
    val targetSubjectId = state.subjects.firstOrNull()?.id ?: "raj-history"
    val targetChapterId = state.chapters.firstOrNull { it.subjectId == targetSubjectId }?.id ?: "ch-mewar-marwar"

    PaperBackground(pattern = PaperPattern.DOT_GRID) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    SketchIconButton(
                        icon = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Exit Admin Studio",
                        onClick = onBack,
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Admin Content Studio",
                            style = DishaTheme.typography.sectionHeader,
                            color = colors.inkPrimary,
                        )
                        Text(
                            text = "Upload → Analyze → Generate → Review → Approve → Publish",
                            style = DishaTheme.typography.badge,
                            color = colors.reviewIndigo,
                        )
                    }
                    InkBadge(text = "ADMIN ONLY", tone = InkBadgeTone.REVIEW)
                }
            }

            // Stage 1-3: Authorized Material Ingestion & Draft Generation
            item {
                SketchCard(seed = 950, backgroundColor = colors.paperHighlight, borderColor = colors.reviewIndigo) {
                    Text(
                        text = "1–3. Authorized Source Upload & Candidate Generation",
                        style = DishaTheme.typography.cardTitle,
                        color = colors.inkPrimary,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Paste authorized RPSC syllabus extracts or verified previous-year paper text. Generated candidates enter PENDING_REVIEW and remain invisible to students until explicitly approved & published.",
                        style = DishaTheme.typography.bodySmall,
                        color = colors.inkSecondary,
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    SketchTextField(
                        value = sourceTitle,
                        onValueChange = { sourceTitle = it },
                        placeholder = "Source Title (e.g., RPSC RAS 2023 Official Paper — Mewar History)",
                        label = "Authorized Material Title",
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    SketchTextField(
                        value = sourceExcerpt,
                        onValueChange = { sourceExcerpt = it },
                        placeholder = "Paste verified source notes or PYQ analysis text…",
                        label = "Authorized Source Content",
                        singleLine = false,
                        minLines = 4,
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    SketchButton(
                        text = "Analyze Pattern & Generate Drafts",
                        leadingIcon = Icons.Rounded.AutoFixHigh,
                        variant = SketchButtonVariant.ACCENT,
                        enabled = sourceTitle.isNotBlank() && sourceExcerpt.length >= 20,
                        onClick = {
                            onGenerateDrafts(sourceTitle, sourceExcerpt, targetExamId, targetSubjectId, targetChapterId)
                            sourceTitle = ""
                            sourceExcerpt = ""
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            // Stage 4-6: Editorial Review Queue
            item {
                NotebookSectionHeader(
                    title = "4–6. Editorial Review Queue (${state.adminDrafts.size})",
                    annotation = "Zero automatic publication — explicit approval required",
                    underlineColor = colors.reviewIndigo,
                )
            }

            if (state.adminDrafts.isEmpty()) {
                item {
                    IllustratedEmptyState(
                        title = "Editorial queue is empty",
                        description = "Submit an authorized syllabus excerpt above to analyze exam patterns and generate bilingual MCQ + Study Note drafts for review.",
                        doodle = DoodleKind.ADMIN_SHIELD,
                    )
                }
            } else {
                items(state.adminDrafts, key = { it.id }) { draft ->
                    val statusTone = when (draft.status) {
                        QuestionApprovalStatus.APPROVED -> InkBadgeTone.SUCCESS
                        QuestionApprovalStatus.REJECTED -> InkBadgeTone.DANGER
                        QuestionApprovalStatus.PENDING_REVIEW -> InkBadgeTone.AMBER
                        QuestionApprovalStatus.DRAFT -> InkBadgeTone.NEUTRAL
                    }
                    SketchCard(seed = draft.id.hashCode()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                InkBadge(text = draft.draftType, tone = InkBadgeTone.BLUE_INK)
                                InkBadge(text = draft.status.name, tone = statusTone)
                                if (draft.publishedAtMillis != null) {
                                    InkBadge(text = "PUBLISHED", tone = InkBadgeTone.SUCCESS)
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = draft.titleOrStemEn,
                            style = DishaTheme.typography.cardTitle,
                            color = colors.inkPrimary,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = draft.titleOrStemHi,
                            style = DishaTheme.typography.bodySmall,
                            color = colors.inkSecondary,
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Source: ${draft.sourceMaterialTitle} · ${draft.patternNotes}",
                            style = DishaTheme.typography.badge,
                            color = colors.inkTertiary,
                        )
                        if (draft.reviewerComment.isNotBlank()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Reviewer Note: ${draft.reviewerComment}",
                                style = DishaTheme.typography.marginNote,
                                color = colors.blueInk,
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        HandDrawnDivider(seed = draft.id.hashCode() + 3)
                        Spacer(modifier = Modifier.height(10.dp))

                        if (draft.publishedAtMillis == null) {
                            SketchTextField(
                                value = reviewerComment,
                                onValueChange = { reviewerComment = it },
                                placeholder = "Optional editorial verification note…",
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                SketchButton(
                                    text = "Approve",
                                    leadingIcon = Icons.Rounded.Check,
                                    variant = SketchButtonVariant.PRIMARY,
                                    onClick = { onReviewDraft(draft.id, true, reviewerComment) },
                                    modifier = Modifier.weight(1f),
                                )
                                SketchButton(
                                    text = "Reject",
                                    leadingIcon = Icons.Rounded.Close,
                                    variant = SketchButtonVariant.DANGER,
                                    onClick = { onReviewDraft(draft.id, false, reviewerComment) },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            if (draft.status == QuestionApprovalStatus.APPROVED) {
                                Spacer(modifier = Modifier.height(8.dp))
                                SketchButton(
                                    text = "Publish Approved Content to Students",
                                    leadingIcon = Icons.Rounded.Publish,
                                    variant = SketchButtonVariant.ACCENT,
                                    onClick = { onPublishDraft(draft.id) },
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}
