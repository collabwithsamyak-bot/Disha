package com.disha.app.domain.model

import kotlinx.serialization.Serializable

@Serializable
enum class StudyLanguage(val code: String, val displayLabel: String, val shortLabel: String) {
    HINDI("hi", "हिन्दी", "हिन्दी"),
    ENGLISH("en", "English", "English"),
    BILINGUAL("bi", "Bilingual (हिं + EN)", "Bilingual"),
}

@Serializable
enum class ThemeMode(val label: String) {
    LIGHT("Light Paper"),
    DARK("Dark Charcoal"),
    SYSTEM("Follow System"),
}

@Serializable
enum class UserRole {
    STUDENT,
    ADMIN,
}

@Serializable
enum class QuestionDifficulty(val label: String) {
    EASY("Easy"),
    MEDIUM("Medium"),
    HARD("Hard"),
}

@Serializable
enum class QuestionApprovalStatus {
    DRAFT,
    PENDING_REVIEW,
    APPROVED,
    REJECTED,
}

@Serializable
enum class PaletteQuestionState {
    NOT_VISITED,
    NOT_ANSWERED,
    ANSWERED,
    MARKED_FOR_REVIEW,
    ANSWERED_AND_MARKED,
}

@Serializable
enum class MockTestCategory(val label: String) {
    FULL_MOCK("Full Mock"),
    SECTIONAL("Sectional"),
    CHAPTER("Chapter Test"),
    DAILY_QUIZ("Daily Quiz"),
    PYQ_PAPER("Previous Year Paper"),
}

@Serializable
data class MarkingScheme(
    val correctMarks: Double = 2.0,
    val negativeMarks: Double = 2.0 / 3.0,
    val unansweredMarks: Double = 0.0,
) {
    fun formattedSummary(): String {
        val negText = when {
            negativeMarks <= 0.0 -> "No negative"
            kotlin.math.abs(negativeMarks - (2.0 / 3.0)) < 0.001 -> "-2/3 (-0.67)"
            else -> "-${String.format(java.util.Locale.US, "%.2f", negativeMarks)}"
        }
        return "+${String.format(java.util.Locale.US, "%.1f", correctMarks)} / $negText / 0"
    }
}

@Serializable
data class ExamModel(
    val id: String,
    val nameEn: String,
    val nameHi: String,
    val category: String,
    val conductingBody: String,
    val descriptionEn: String,
    val descriptionHi: String,
    val totalQuestions: Int,
    val totalMarks: Double,
    val durationMinutes: Int,
    val markingScheme: MarkingScheme,
    val syllabusHighlights: List<String>,
    val latestUpdate: String,
) {
    fun localizedName(lang: StudyLanguage): String = when (lang) {
        StudyLanguage.HINDI -> nameHi
        StudyLanguage.ENGLISH -> nameEn
        StudyLanguage.BILINGUAL -> "$nameEn · $nameHi"
    }
}

@Serializable
data class SubjectModel(
    val id: String,
    val examIds: List<String>,
    val nameEn: String,
    val nameHi: String,
    val description: String,
    val orderIndex: Int,
) {
    fun localizedName(lang: StudyLanguage): String = when (lang) {
        StudyLanguage.HINDI -> nameHi
        StudyLanguage.ENGLISH -> nameEn
        StudyLanguage.BILINGUAL -> "$nameEn ($nameHi)"
    }
}

@Serializable
data class ChapterModel(
    val id: String,
    val subjectId: String,
    val nameEn: String,
    val nameHi: String,
    val topics: List<String>,
    val orderIndex: Int,
) {
    fun localizedName(lang: StudyLanguage): String = when (lang) {
        StudyLanguage.HINDI -> nameHi
        StudyLanguage.ENGLISH -> nameEn
        StudyLanguage.BILINGUAL -> "$nameEn · $nameHi"
    }
}

@Serializable
data class QuestionModel(
    val id: String,
    val examId: String,
    val subjectId: String,
    val chapterId: String,
    val topic: String,
    val stemEn: String,
    val stemHi: String,
    val optionsEn: List<String>,
    val optionsHi: List<String>,
    val correctIndex: Int,
    val explanationEn: String,
    val explanationHi: String,
    val difficulty: QuestionDifficulty,
    val isPyq: Boolean = false,
    val pyqLabel: String? = null,
    val isBookmarked: Boolean = false,
    val approvalStatus: QuestionApprovalStatus = QuestionApprovalStatus.APPROVED,
    val contentHash: String = "",
    val packId: String = "core-rajasthan-v1",
) {
    fun stem(lang: StudyLanguage): String = when (lang) {
        StudyLanguage.HINDI -> stemHi
        StudyLanguage.ENGLISH -> stemEn
        StudyLanguage.BILINGUAL -> "$stemHi\n\n$stemEn"
    }

    fun options(lang: StudyLanguage): List<String> = when (lang) {
        StudyLanguage.HINDI -> optionsHi
        StudyLanguage.ENGLISH -> optionsEn
        StudyLanguage.BILINGUAL -> optionsHi.zip(optionsEn) { hi, en -> "$hi / $en" }
    }

    fun explanation(lang: StudyLanguage): String = when (lang) {
        StudyLanguage.HINDI -> resolvedExplanationHi()
        StudyLanguage.ENGLISH -> resolvedExplanationEn()
        StudyLanguage.BILINGUAL -> "${resolvedExplanationHi()}\n\n${resolvedExplanationEn()}"
    }

    fun correctOptionLabel(lang: StudyLanguage): String {
        val letter = ('A' + correctIndex.coerceIn(0, 3))
        val text = options(lang).getOrElse(correctIndex) { "" }.trim()
        return if (text.isNotBlank()) "($letter) $text" else "($letter)"
    }

    fun hasSubstantiveExplanation(): Boolean =
        !isWeakExplanation(explanationHi) && !isWeakExplanation(explanationEn)

    fun resolvedExplanationHi(): String {
        val hi = explanationHi.trim()
        if (!isWeakExplanation(hi)) return hi
        val en = explanationEn.trim()
        if (!isWeakExplanation(en)) return en
        val answerText = optionsHi.getOrElse(correctIndex) { "" }.ifBlank {
            optionsEn.getOrElse(correctIndex) { "" }
        }
        val letter = ('A' + correctIndex.coerceIn(0, 3))
        return "सही उत्तर ($letter) $answerText है। यह प्रश्न '$topic' अध्याय के प्रमुख परीक्षा तथ्य पर आधारित है।"
    }

    fun resolvedExplanationEn(): String {
        val en = explanationEn.trim()
        if (!isWeakExplanation(en)) return en
        val hi = explanationHi.trim()
        if (!isWeakExplanation(hi)) return hi
        val answerText = optionsEn.getOrElse(correctIndex) { "" }.ifBlank {
            optionsHi.getOrElse(correctIndex) { "" }
        }
        val letter = ('A' + correctIndex.coerceIn(0, 3))
        return "The correct answer is ($letter) $answerText. This key exam fact is part of the $topic syllabus."
    }

    companion object {
        private val PLACEHOLDER_EXPLANATIONS = setOf(
            "n/a", "na", "none", "null", "tbd", "todo", "-", "--", "...",
            "see above", "same as above", "correct", "answer", "व्याख्या", "उपर्युक्त",
        )

        fun isWeakExplanation(text: String?): Boolean {
            val trimmed = text?.trim().orEmpty()
            if (trimmed.length < 12) return true
            val normalized = trimmed.lowercase().trimEnd('.', '।', '!', ':', ';')
            if (normalized in PLACEHOLDER_EXPLANATIONS) return true
            if (normalized.startsWith("see above") || normalized.startsWith("same as above")) return true
            val wordCount = trimmed.split(Regex("\\s+")).count { it.isNotBlank() }
            return wordCount < 3
        }
    }
}

@Serializable
data class MockTestModel(
    val id: String,
    val examId: String,
    val titleEn: String,
    val titleHi: String,
    val category: MockTestCategory,
    val durationMinutes: Int,
    val questionIds: List<String>,
    val sectionLabels: List<String>,
    val markingScheme: MarkingScheme,
    val isPyqPaper: Boolean = false,
    val pyqYear: Int? = null,
) {
    fun localizedTitle(lang: StudyLanguage): String = when (lang) {
        StudyLanguage.HINDI -> titleHi
        StudyLanguage.ENGLISH -> titleEn
        StudyLanguage.BILINGUAL -> "$titleEn · $titleHi"
    }
}

@Serializable
data class QuestionResponseRecord(
    val questionId: String,
    val subjectId: String,
    val chapterId: String,
    val selectedOptionIndex: Int?,
    val isMarkedForReview: Boolean = false,
    val isVisited: Boolean = false,
    val timeSpentSeconds: Int = 0,
) {
    fun paletteState(): PaletteQuestionState = when {
        selectedOptionIndex != null && isMarkedForReview -> PaletteQuestionState.ANSWERED_AND_MARKED
        selectedOptionIndex != null -> PaletteQuestionState.ANSWERED
        isMarkedForReview -> PaletteQuestionState.MARKED_FOR_REVIEW
        isVisited -> PaletteQuestionState.NOT_ANSWERED
        else -> PaletteQuestionState.NOT_VISITED
    }
}

@Serializable
data class SubjectPerformance(
    val subjectId: String,
    val subjectName: String,
    val totalQuestions: Int,
    val attempted: Int,
    val correct: Int,
    val incorrect: Int,
    val score: Double,
    val maxScore: Double,
    val accuracyPercent: Double,
    val timeSpentSeconds: Int,
)

@Serializable
data class ChapterPerformance(
    val chapterId: String,
    val chapterName: String,
    val subjectId: String,
    val attempted: Int,
    val correct: Int,
    val accuracyPercent: Double,
)

@Serializable
data class TestAttemptResult(
    val attemptId: String,
    val testId: String,
    val testTitle: String,
    val examId: String,
    val completedAtMillis: Long,
    val totalQuestions: Int,
    val attempted: Int,
    val correct: Int,
    val incorrect: Int,
    val unanswered: Int,
    val score: Double,
    val maxScore: Double,
    val accuracyPercent: Double,
    val timeSpentSeconds: Int,
    val autoSubmitted: Boolean,
    val responses: List<QuestionResponseRecord>,
)

@Serializable
data class StudyNoteModel(
    val id: String,
    val examId: String,
    val subjectId: String,
    val chapterId: String,
    val topic: String,
    val titleEn: String,
    val titleHi: String,
    val contentEn: String,
    val contentHi: String,
    val keyHighlights: List<String>,
    val isBookmarked: Boolean = false,
    val isOfflineAvailable: Boolean = true,
    val readingProgress: Float = 0f,
    val updatedAtMillis: Long = 0L,
    val isPersonalNote: Boolean = false,
) {
    fun localizedTitle(lang: StudyLanguage): String = when (lang) {
        StudyLanguage.HINDI -> titleHi
        StudyLanguage.ENGLISH -> titleEn
        StudyLanguage.BILINGUAL -> "$titleEn · $titleHi"
    }

    fun localizedContent(lang: StudyLanguage): String = when (lang) {
        StudyLanguage.HINDI -> contentHi
        StudyLanguage.ENGLISH -> contentEn
        StudyLanguage.BILINGUAL -> "$contentHi\n\n---\n\n$contentEn"
    }
}

@Serializable
data class FlashcardModel(
    val id: String,
    val examId: String,
    val subjectId: String,
    val chapterId: String,
    val frontEn: String,
    val frontHi: String,
    val backEn: String,
    val backHi: String,
    val easeFactor: Double = 2.5,
    val intervalDays: Int = 0,
    val repetitions: Int = 0,
    val nextReviewAtMillis: Long = 0L,
    val lastRating: Int = 0,
) {
    fun front(lang: StudyLanguage): String = when (lang) {
        StudyLanguage.HINDI -> frontHi
        StudyLanguage.ENGLISH -> frontEn
        StudyLanguage.BILINGUAL -> "$frontHi\n\n$frontEn"
    }

    fun back(lang: StudyLanguage): String = when (lang) {
        StudyLanguage.HINDI -> backHi
        StudyLanguage.ENGLISH -> backEn
        StudyLanguage.BILINGUAL -> "$backHi\n\n$backEn"
    }
}

@Serializable
data class UserPreferencesModel(
    val displayName: String = "Aspirant",
    val email: String = "",
    val selectedExamId: String = "rpsc-ras",
    val language: StudyLanguage = StudyLanguage.HINDI,
    val themeMode: ThemeMode = ThemeMode.LIGHT,
    val dailyQuestionTarget: Int = 20,
    val dailyFlashcardTarget: Int = 10,
    val noteFontSizeSp: Float = 15f,
    val notificationsEnabled: Boolean = true,
    val currentStreakDays: Int = 0,
    val lastActiveDateIso: String = "",
    val questionsPracticedToday: Int = 0,
    val flashcardsReviewedToday: Int = 0,
    val isSignedIn: Boolean = false,
    val role: UserRole = UserRole.STUDENT,
)

@Serializable
data class ContentPackModel(
    val packId: String,
    val examId: String,
    val title: String,
    val description: String,
    val version: Int,
    val questionCount: Int,
    val noteCount: Int,
    val compressedSizeKb: Int,
    val sha256Checksum: String,
    val downloadUrl: String,
    val isDownloaded: Boolean = false,
    val isVerified: Boolean = false,
    val lastSyncedAtMillis: Long = 0L,
)

@Serializable
data class AdminContentDraft(
    val id: String,
    val sourceMaterialTitle: String,
    val examId: String,
    val subjectId: String,
    val chapterId: String,
    val draftType: String, // "MCQ", "STUDY_NOTE", "MIND_MAP"
    val titleOrStemEn: String,
    val titleOrStemHi: String,
    val payloadJson: String,
    val patternNotes: String,
    val status: QuestionApprovalStatus,
    val reviewerComment: String = "",
    val createdAtMillis: Long = 0L,
    val publishedAtMillis: Long? = null,
)
