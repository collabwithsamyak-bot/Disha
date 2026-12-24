package com.disha.app.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "exams")
data class ExamEntity(
    @PrimaryKey val id: String,
    val nameEn: String,
    val nameHi: String,
    val category: String,
    val conductingBody: String,
    val descriptionEn: String,
    val descriptionHi: String,
    val totalQuestions: Int,
    val totalMarks: Double,
    val durationMinutes: Int,
    val correctMarks: Double,
    val negativeMarks: Double,
    val unansweredMarks: Double,
    val syllabusHighlightsJson: String,
    val latestUpdate: String,
)

@Entity(tableName = "subjects")
data class SubjectEntity(
    @PrimaryKey val id: String,
    val examIdsJson: String,
    val nameEn: String,
    val nameHi: String,
    val description: String,
    val orderIndex: Int,
)

@Entity(
    tableName = "chapters",
    indices = [Index("subjectId")],
)
data class ChapterEntity(
    @PrimaryKey val id: String,
    val subjectId: String,
    val nameEn: String,
    val nameHi: String,
    val topicsJson: String,
    val orderIndex: Int,
)

@Entity(
    tableName = "questions",
    indices = [
        Index("examId"),
        Index("subjectId"),
        Index("chapterId"),
        Index("approvalStatus"),
        Index(value = ["contentHash"], unique = true),
    ],
)
data class QuestionEntity(
    @PrimaryKey val id: String,
    val examId: String,
    val subjectId: String,
    val chapterId: String,
    val topic: String,
    val stemEn: String,
    val stemHi: String,
    val optionsEnJson: String,
    val optionsHiJson: String,
    val correctIndex: Int,
    val explanationEn: String,
    val explanationHi: String,
    val difficulty: String,
    val isPyq: Boolean,
    val pyqLabel: String?,
    val isBookmarked: Boolean,
    val approvalStatus: String,
    val contentHash: String,
    val packId: String,
)

@Entity(
    tableName = "mock_tests",
    indices = [Index("examId")],
)
data class MockTestEntity(
    @PrimaryKey val id: String,
    val examId: String,
    val titleEn: String,
    val titleHi: String,
    val category: String,
    val durationMinutes: Int,
    val questionIdsJson: String,
    val sectionLabelsJson: String,
    val correctMarks: Double,
    val negativeMarks: Double,
    val unansweredMarks: Double,
    val isPyqPaper: Boolean,
    val pyqYear: Int?,
)

@Entity(tableName = "in_progress_tests")
data class InProgressTestEntity(
    @PrimaryKey val testId: String,
    val currentQuestionIndex: Int,
    val remainingSeconds: Int,
    val elapsedSeconds: Int,
    val responsesJson: String,
    val updatedAtMillis: Long,
)

@Entity(
    tableName = "test_attempts",
    indices = [Index("examId"), Index("completedAtMillis")],
)
data class TestAttemptEntity(
    @PrimaryKey val attemptId: String,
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
    val responsesJson: String,
)

@Entity(
    tableName = "study_notes",
    indices = [Index("subjectId"), Index("chapterId")],
)
data class StudyNoteEntity(
    @PrimaryKey val id: String,
    val examId: String,
    val subjectId: String,
    val chapterId: String,
    val topic: String,
    val titleEn: String,
    val titleHi: String,
    val contentEn: String,
    val contentHi: String,
    val keyHighlightsJson: String,
    val isBookmarked: Boolean,
    val isOfflineAvailable: Boolean,
    val readingProgress: Float,
    val updatedAtMillis: Long,
    val isPersonalNote: Boolean,
)

@Entity(
    tableName = "flashcards",
    indices = [Index("subjectId"), Index("nextReviewAtMillis")],
)
data class FlashcardEntity(
    @PrimaryKey val id: String,
    val examId: String,
    val subjectId: String,
    val chapterId: String,
    val frontEn: String,
    val frontHi: String,
    val backEn: String,
    val backHi: String,
    val easeFactor: Double,
    val intervalDays: Int,
    val repetitions: Int,
    val nextReviewAtMillis: Long,
    val lastRating: Int,
)

@Entity(tableName = "user_preferences")
data class UserPreferencesEntity(
    @PrimaryKey val id: Int = 1,
    val displayName: String,
    val email: String,
    val selectedExamId: String,
    val language: String,
    val themeMode: String,
    val dailyQuestionTarget: Int,
    val dailyFlashcardTarget: Int,
    val noteFontSizeSp: Float,
    val notificationsEnabled: Boolean,
    val currentStreakDays: Int,
    val lastActiveDateIso: String,
    val questionsPracticedToday: Int,
    val flashcardsReviewedToday: Int,
    val isSignedIn: Boolean,
    val role: String,
)

@Entity(tableName = "content_packs")
data class ContentPackEntity(
    @PrimaryKey val packId: String,
    val examId: String,
    val title: String,
    val description: String,
    val version: Int,
    val questionCount: Int,
    val noteCount: Int,
    val compressedSizeKb: Int,
    val sha256Checksum: String,
    val downloadUrl: String,
    val isDownloaded: Boolean,
    val isVerified: Boolean,
    val lastSyncedAtMillis: Long,
)

@Entity(
    tableName = "admin_drafts",
    indices = [Index("status")],
)
data class AdminDraftEntity(
    @PrimaryKey val id: String,
    val sourceMaterialTitle: String,
    val examId: String,
    val subjectId: String,
    val chapterId: String,
    val draftType: String,
    val titleOrStemEn: String,
    val titleOrStemHi: String,
    val payloadJson: String,
    val patternNotes: String,
    val status: String,
    val reviewerComment: String,
    val createdAtMillis: Long,
    val publishedAtMillis: Long?,
)
