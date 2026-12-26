package com.disha.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.disha.app.data.local.entity.AdminDraftEntity
import com.disha.app.data.local.entity.ChapterEntity
import com.disha.app.data.local.entity.ContentPackEntity
import com.disha.app.data.local.entity.ExamEntity
import com.disha.app.data.local.entity.FlashcardEntity
import com.disha.app.data.local.entity.InProgressTestEntity
import com.disha.app.data.local.entity.MockTestEntity
import com.disha.app.data.local.entity.QuestionEntity
import com.disha.app.data.local.entity.StudyNoteEntity
import com.disha.app.data.local.entity.SubjectEntity
import com.disha.app.data.local.entity.TestAttemptEntity
import com.disha.app.data.local.entity.UserPreferencesEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ExamDao {
    @Query("SELECT * FROM exams ORDER BY nameEn ASC")
    fun observeExams(): Flow<List<ExamEntity>>

    @Query("SELECT COUNT(*) FROM exams")
    suspend fun countExams(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExams(exams: List<ExamEntity>)

    @Query("SELECT * FROM subjects ORDER BY orderIndex ASC")
    fun observeSubjects(): Flow<List<SubjectEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSubjects(subjects: List<SubjectEntity>)

    @Query("SELECT * FROM chapters ORDER BY orderIndex ASC")
    fun observeChapters(): Flow<List<ChapterEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChapters(chapters: List<ChapterEntity>)
}

@Dao
interface QuestionDao {
    // Student queries strictly filter to APPROVED questions only.
    @Query("SELECT * FROM questions WHERE approvalStatus = 'APPROVED'")
    fun observeApprovedQuestions(): Flow<List<QuestionEntity>>

    @Query("SELECT * FROM questions WHERE approvalStatus = 'APPROVED' AND id IN (:ids)")
    suspend fun getApprovedQuestionsByIds(ids: List<String>): List<QuestionEntity>

    @Query("UPDATE questions SET isBookmarked = :bookmarked WHERE id = :questionId")
    suspend fun setBookmarked(questionId: String, bookmarked: Boolean)

    @Query("UPDATE questions SET isBookmarked = 0")
    suspend fun clearAllBookmarks()

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertQuestionsIgnoreDuplicates(questions: List<QuestionEntity>): List<Long>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertQuestions(questions: List<QuestionEntity>)
}

@Dao
interface MockTestDao {
    @Query("SELECT * FROM mock_tests")
    fun observeMockTests(): Flow<List<MockTestEntity>>

    @Query("SELECT * FROM mock_tests WHERE id = :testId LIMIT 1")
    suspend fun getMockTest(testId: String): MockTestEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMockTests(tests: List<MockTestEntity>)

    @Query("SELECT * FROM in_progress_tests WHERE testId = :testId LIMIT 1")
    suspend fun getInProgressTest(testId: String): InProgressTestEntity?

    @Query("SELECT * FROM in_progress_tests")
    fun observeInProgressTests(): Flow<List<InProgressTestEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveInProgressTest(entity: InProgressTestEntity)

    @Query("DELETE FROM in_progress_tests WHERE testId = :testId")
    suspend fun clearInProgressTest(testId: String)

    @Query("DELETE FROM in_progress_tests")
    suspend fun clearAllInProgressTests()

    @Query("SELECT * FROM test_attempts ORDER BY completedAtMillis DESC")
    fun observeAttempts(): Flow<List<TestAttemptEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAttempt(attempt: TestAttemptEntity)

    @Query("DELETE FROM test_attempts")
    suspend fun clearAllAttempts()
}

@Dao
interface NoteDao {
    @Query("SELECT * FROM study_notes ORDER BY updatedAtMillis DESC")
    fun observeNotes(): Flow<List<StudyNoteEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertNotes(notes: List<StudyNoteEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertNote(note: StudyNoteEntity)

    @Query("UPDATE study_notes SET isBookmarked = :bookmarked WHERE id = :noteId")
    suspend fun setBookmarked(noteId: String, bookmarked: Boolean)

    @Query("UPDATE study_notes SET isBookmarked = 0, readingProgress = 0")
    suspend fun resetAllStudyProgress()

    @Query("UPDATE study_notes SET readingProgress = :progress, updatedAtMillis = :updatedAt WHERE id = :noteId")
    suspend fun updateReadingProgress(noteId: String, progress: Float, updatedAt: Long)

    @Query("UPDATE study_notes SET keyHighlightsJson = :highlightsJson, updatedAtMillis = :updatedAt WHERE id = :noteId")
    suspend fun updateHighlights(noteId: String, highlightsJson: String, updatedAt: Long)

    @Query("DELETE FROM study_notes WHERE id = :noteId AND isPersonalNote = 1")
    suspend fun deletePersonalNote(noteId: String)

    @Query("DELETE FROM study_notes WHERE isPersonalNote = 1")
    suspend fun deleteAllPersonalNotes()
}

@Dao
interface FlashcardDao {
    @Query("SELECT * FROM flashcards ORDER BY nextReviewAtMillis ASC")
    fun observeFlashcards(): Flow<List<FlashcardEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFlashcards(cards: List<FlashcardEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFlashcard(card: FlashcardEntity)

    @Query("UPDATE flashcards SET easeFactor = 2.5, intervalDays = 0, repetitions = 0, nextReviewAtMillis = 0, lastRating = 0")
    suspend fun resetAllReviewStates()
}

@Dao
interface UserPrefsDao {
    @Query("SELECT * FROM user_preferences WHERE id = 1 LIMIT 1")
    fun observePreferences(): Flow<UserPreferencesEntity?>

    @Query("SELECT * FROM user_preferences WHERE id = 1 LIMIT 1")
    suspend fun getPreferences(): UserPreferencesEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPreferences(prefs: UserPreferencesEntity)
}

@Dao
interface PackDao {
    @Query("SELECT * FROM content_packs ORDER BY examId ASC, title ASC")
    fun observePacks(): Flow<List<ContentPackEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPacks(packs: List<ContentPackEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPack(pack: ContentPackEntity)
}

@Dao
interface AdminDraftDao {
    @Query("SELECT * FROM admin_drafts ORDER BY createdAtMillis DESC")
    fun observeDrafts(): Flow<List<AdminDraftEntity>>

    @Query("SELECT * FROM admin_drafts WHERE id = :draftId LIMIT 1")
    suspend fun getDraft(draftId: String): AdminDraftEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDraft(draft: AdminDraftEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDrafts(drafts: List<AdminDraftEntity>)
}
