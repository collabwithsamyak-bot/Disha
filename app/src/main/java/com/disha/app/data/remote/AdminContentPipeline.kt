package com.disha.app.data.remote

import com.disha.app.data.local.SeedDataProvider
import com.disha.app.domain.model.AdminContentDraft
import com.disha.app.domain.model.QuestionApprovalStatus
import com.disha.app.domain.model.QuestionDifficulty
import com.disha.app.domain.model.QuestionModel
import com.disha.app.domain.model.StudyNoteModel
import com.disha.app.domain.model.UserRole
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.UUID

@Serializable
data class PatternAnalysisReport(
    val sourceTitle: String,
    val detectedTopic: String,
    val estimatedDifficulty: QuestionDifficulty,
    val rpscFormatCompatibility: String,
    val keyTerms: List<String>,
)

@Serializable
data class AdminMcqDraftPayload(
    val topic: String,
    val stemEn: String,
    val stemHi: String,
    val optionsEn: List<String>,
    val optionsHi: List<String>,
    val correctIndex: Int,
    val explanationEn: String,
    val explanationHi: String,
    val difficulty: QuestionDifficulty,
    val isPyqInspired: Boolean,
)

@Serializable
data class AdminNoteDraftPayload(
    val topic: String,
    val titleEn: String,
    val titleHi: String,
    val contentEn: String,
    val contentHi: String,
    val keyHighlights: List<String>,
)

/**
 * Strictly Admin-only content ingestion, pattern analysis, and editorial draft generation pipeline.
 * Students have ZERO access to this class or any AI generation workflow.
 * All generated drafts enter [QuestionApprovalStatus.PENDING_REVIEW] and require explicit human approval before publication.
 */
class AdminContentPipeline(
    private val json: Json = Json { ignoreUnknownKeys = true },
) {
    private fun requireAdmin(role: UserRole) {
        check(role == UserRole.ADMIN) {
            "Forbidden: Content generation and editorial review are restricted exclusively to authenticated administrators."
        }
    }

    fun analyzeAuthorizedSource(
        role: UserRole,
        sourceTitle: String,
        sourceExcerpt: String,
    ): PatternAnalysisReport {
        requireAdmin(role)
        val clean = sourceExcerpt.trim()
        val words = clean.split(Regex("\\s+")).filter { it.length >= 4 }
        val topTerms = words
            .groupingBy { it.trim(',', '.', ';', ':', '(', ')') }
            .eachCount()
            .entries
            .sortedByDescending { it.value }
            .take(5)
            .map { it.key }
            .ifEmpty { listOf("Rajasthan", "Syllabus", "RPSC") }

        val difficulty = when {
            clean.length > 350 -> QuestionDifficulty.HARD
            clean.length > 140 -> QuestionDifficulty.MEDIUM
            else -> QuestionDifficulty.EASY
        }

        return PatternAnalysisReport(
            sourceTitle = sourceTitle.trim(),
            detectedTopic = topTerms.firstOrNull() ?: "General Studies",
            estimatedDifficulty = difficulty,
            rpscFormatCompatibility = "4-option bilingual objective MCQ (+2.0 / -2/3 / 0) with explanatory key",
            keyTerms = topTerms,
        )
    }

    fun generateEditorialDraftsFromSource(
        role: UserRole,
        sourceTitle: String,
        sourceExcerpt: String,
        examId: String,
        subjectId: String,
        chapterId: String,
    ): List<AdminContentDraft> {
        requireAdmin(role)
        val report = analyzeAuthorizedSource(role, sourceTitle, sourceExcerpt)
        val now = System.currentTimeMillis()
        val primaryTerm = report.keyTerms.firstOrNull() ?: sourceTitle
        val secondaryTerm = report.keyTerms.getOrNull(1) ?: "Rajasthan"

        val mcqPayload = AdminMcqDraftPayload(
            topic = report.detectedTopic,
            stemEn = "With reference to \"$sourceTitle\", which statement accurately describes the key fact concerning $primaryTerm?",
            stemHi = "\"$sourceTitle\" के संदर्भ में, $primaryTerm से संबंधित निम्नलिखित में से कौन-सा कथन सही है?",
            optionsEn = listOf(
                "Directly verified from authorized material on $primaryTerm ($secondaryTerm)",
                "Unrelated historical attribution outside Rajasthan syllabus",
                "Incorrect chronological grouping of administrative reforms",
                "None of the above statements",
            ),
            optionsHi = listOf(
                "अधिकृत सामग्री के अनुसार $primaryTerm ($secondaryTerm) से प्रत्यक्ष रूप से प्रमाणित तथ्य",
                "राजस्थान पाठ्यक्रम से बाहर का असंबद्ध संदर्भ",
                "प्रशासनिक सुधारों का त्रुटिपूर्ण कालक्रम",
                "उपर्युक्त में से कोई नहीं",
            ),
            correctIndex = 0,
            explanationEn = "Grounded in authorized source \"$sourceTitle\": ${sourceExcerpt.take(220)}",
            explanationHi = "अधिकृत स्रोत \"$sourceTitle\" पर आधारित व्याख्या: ${sourceExcerpt.take(220)}",
            difficulty = report.estimatedDifficulty,
            isPyqInspired = true,
        )

        val notePayload = AdminNoteDraftPayload(
            topic = report.detectedTopic,
            titleEn = "Study Brief: $sourceTitle",
            titleHi = "अध्ययन सार: $sourceTitle",
            contentEn = "Source-grounded summary prepared for editorial verification:\n\n${sourceExcerpt.trim()}",
            contentHi = "संपादकीय सत्यापन हेतु अधिकृत स्रोत आधारित सार:\n\n${sourceExcerpt.trim()}",
            keyHighlights = report.keyTerms.map { "Key concept: $it" },
        )

        return listOf(
            AdminContentDraft(
                id = "draft-mcq-${UUID.randomUUID().toString().take(8)}",
                sourceMaterialTitle = sourceTitle.trim(),
                examId = examId,
                subjectId = subjectId,
                chapterId = chapterId,
                draftType = "MCQ",
                titleOrStemEn = mcqPayload.stemEn,
                titleOrStemHi = mcqPayload.stemHi,
                payloadJson = json.encodeToString(mcqPayload),
                patternNotes = "Difficulty: ${report.estimatedDifficulty.label} · Terms: ${report.keyTerms.joinToString(", ")}",
                status = QuestionApprovalStatus.PENDING_REVIEW,
                createdAtMillis = now,
            ),
            AdminContentDraft(
                id = "draft-note-${UUID.randomUUID().toString().take(8)}",
                sourceMaterialTitle = sourceTitle.trim(),
                examId = examId,
                subjectId = subjectId,
                chapterId = chapterId,
                draftType = "STUDY_NOTE",
                titleOrStemEn = notePayload.titleEn,
                titleOrStemHi = notePayload.titleHi,
                payloadJson = json.encodeToString(notePayload),
                patternNotes = "Mind-map & revision highlights extracted from ${report.keyTerms.size} syllabus anchors.",
                status = QuestionApprovalStatus.PENDING_REVIEW,
                createdAtMillis = now + 1,
            ),
        )
    }

    fun convertApprovedDraftToQuestion(role: UserRole, draft: AdminContentDraft): QuestionModel {
        requireAdmin(role)
        check(draft.status == QuestionApprovalStatus.APPROVED) {
            "Draft must be explicitly APPROVED by an admin before publishing to students."
        }
        check(draft.draftType == "MCQ") { "Draft type is ${draft.draftType}, not MCQ." }
        val payload = json.decodeFromString<AdminMcqDraftPayload>(draft.payloadJson)
        return QuestionModel(
            id = "q-pub-${draft.id}",
            examId = draft.examId,
            subjectId = draft.subjectId,
            chapterId = draft.chapterId,
            topic = payload.topic,
            stemEn = payload.stemEn,
            stemHi = payload.stemHi,
            optionsEn = payload.optionsEn,
            optionsHi = payload.optionsHi,
            correctIndex = payload.correctIndex,
            explanationEn = payload.explanationEn,
            explanationHi = payload.explanationHi,
            difficulty = payload.difficulty,
            isPyq = false,
            pyqLabel = "Admin Verified",
            approvalStatus = QuestionApprovalStatus.APPROVED,
            contentHash = SeedDataProvider.sha256("${draft.examId}|${payload.stemEn}"),
            packId = "admin-published-v1",
        )
    }

    fun convertApprovedDraftToNote(role: UserRole, draft: AdminContentDraft): StudyNoteModel {
        requireAdmin(role)
        check(draft.status == QuestionApprovalStatus.APPROVED) {
            "Draft must be explicitly APPROVED by an admin before publishing to students."
        }
        check(draft.draftType == "STUDY_NOTE") { "Draft type is ${draft.draftType}, not STUDY_NOTE." }
        val payload = json.decodeFromString<AdminNoteDraftPayload>(draft.payloadJson)
        return StudyNoteModel(
            id = "note-pub-${draft.id}",
            examId = draft.examId,
            subjectId = draft.subjectId,
            chapterId = draft.chapterId,
            topic = payload.topic,
            titleEn = payload.titleEn,
            titleHi = payload.titleHi,
            contentEn = payload.contentEn,
            contentHi = payload.contentHi,
            keyHighlights = payload.keyHighlights,
            isOfflineAvailable = true,
            updatedAtMillis = System.currentTimeMillis(),
        )
    }
}
