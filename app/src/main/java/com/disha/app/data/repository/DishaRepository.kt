package com.disha.app.data.repository

import com.disha.app.data.local.DishaDatabase
import com.disha.app.data.local.SeedDataProvider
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
import com.disha.app.data.remote.AdminContentPipeline
import com.disha.app.data.remote.AuthSessionResult
import com.disha.app.data.remote.CloudflareR2PackClient
import com.disha.app.data.remote.PackDownloadResult
import com.disha.app.data.remote.SupabaseGateway
import com.disha.app.domain.model.AdminContentDraft
import com.disha.app.domain.model.ChapterModel
import com.disha.app.domain.model.ContentPackModel
import com.disha.app.domain.model.ExamModel
import com.disha.app.domain.model.FlashcardModel
import com.disha.app.domain.model.MarkingScheme
import com.disha.app.domain.model.MockTestCategory
import com.disha.app.domain.model.MockTestModel
import com.disha.app.domain.model.QuestionApprovalStatus
import com.disha.app.domain.model.QuestionDifficulty
import com.disha.app.domain.model.QuestionModel
import com.disha.app.domain.model.QuestionResponseRecord
import com.disha.app.domain.model.StudyLanguage
import com.disha.app.domain.model.StudyNoteModel
import com.disha.app.domain.model.SubjectModel
import com.disha.app.domain.model.TestAttemptResult
import com.disha.app.domain.model.ThemeMode
import com.disha.app.domain.model.UserPreferencesModel
import com.disha.app.domain.model.UserRole
import com.disha.app.domain.scoring.FlashcardRating
import com.disha.app.domain.scoring.RpscScoringEngine
import com.disha.app.domain.scoring.SpacedRepetitionEngine
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

data class InProgressTestSnapshot(
    val testId: String,
    val currentQuestionIndex: Int,
    val remainingSeconds: Int,
    val elapsedSeconds: Int,
    val responses: Map<String, QuestionResponseRecord>,
    val updatedAtMillis: Long,
)

data class CloudSyncSummary(
    val supabaseConfigured: Boolean,
    val profileSynced: Boolean,
    val attemptsSynced: Int,
    val bookmarksSynced: Boolean,
    val flashcardsSynced: Boolean,
    val manifestsFetched: Int,
)

class DishaRepository(
    private val db: DishaDatabase,
    private val r2PackClient: CloudflareR2PackClient,
    private val supabaseGateway: SupabaseGateway,
    val adminPipeline: AdminContentPipeline = AdminContentPipeline(),
    private val onAuthSessionUpdated: (AuthSessionResult?) -> Unit = {},
) {
    private val json = Json { ignoreUnknownKeys = true }

    val isSupabaseConfigured: Boolean
        get() = supabaseGateway.isSupabaseConfigured

    fun buildGoogleOAuthUrl(): String? = supabaseGateway.buildGoogleOAuthUrl()

    suspend fun checkGoogleProviderEnabled(): Pair<Boolean, String?> =
        supabaseGateway.checkGoogleProviderEnabled()

    suspend fun resendConfirmationEmail(email: String): AuthSessionResult =
        supabaseGateway.resendConfirmationEmail(email)

    val examsFlow: Flow<List<ExamModel>> = db.examDao().observeExams().map { list -> list.map { it.toModel() } }
    val subjectsFlow: Flow<List<SubjectModel>> = db.examDao().observeSubjects().map { list -> list.map { it.toModel() } }
    val chaptersFlow: Flow<List<ChapterModel>> = db.examDao().observeChapters().map { list -> list.map { it.toModel() } }
    val approvedQuestionsFlow: Flow<List<QuestionModel>> =
        db.questionDao().observeApprovedQuestions().map { list -> list.map { it.toModel() } }
    val mockTestsFlow: Flow<List<MockTestModel>> = db.mockTestDao().observeMockTests().map { list -> list.map { it.toModel() } }
    val inProgressTestsFlow: Flow<List<InProgressTestSnapshot>> =
        db.mockTestDao().observeInProgressTests().map { list -> list.map { it.toSnapshot() } }
    val attemptsFlow: Flow<List<TestAttemptResult>> =
        db.mockTestDao().observeAttempts().map { list -> list.map { it.toModel() } }
    val notesFlow: Flow<List<StudyNoteModel>> = db.noteDao().observeNotes().map { list -> list.map { it.toModel() } }
    val flashcardsFlow: Flow<List<FlashcardModel>> = db.flashcardDao().observeFlashcards().map { list -> list.map { it.toModel() } }
    val packsFlow: Flow<List<ContentPackModel>> = db.packDao().observePacks().map { list -> list.map { it.toModel() } }
    val adminDraftsFlow: Flow<List<AdminContentDraft>> =
        db.adminDraftDao().observeDrafts().map { list -> list.map { it.toModel() } }

    val preferencesFlow: Flow<UserPreferencesModel> = db.userPrefsDao().observePreferences().map {
        it?.toModel() ?: UserPreferencesModel()
    }

    suspend fun ensureSeeded() {
        val existingExamCount = db.examDao().countExams()
        if (existingExamCount == 0) {
            db.examDao().insertExams(SeedDataProvider.exams.map { it.toEntity() })
            db.examDao().insertSubjects(SeedDataProvider.subjects.map { it.toEntity() })
            db.examDao().insertChapters(SeedDataProvider.chapters.map { it.toEntity() })
            db.questionDao().insertQuestionsIgnoreDuplicates(SeedDataProvider.questions.map { it.toEntity() })
            db.mockTestDao().insertMockTests(SeedDataProvider.mockTests.map { it.toEntity() })
            db.noteDao().upsertNotes(SeedDataProvider.notes.map { it.toEntity() })
            db.flashcardDao().upsertFlashcards(SeedDataProvider.flashcards.map { it.toEntity() })
            db.packDao().upsertPacks(SeedDataProvider.contentPacks.map { it.toEntity() })
        } else if (existingExamCount < SeedDataProvider.exams.size) {
            // Upgrade existing installs cleanly with newly added RPSC & RSSB Rajasthan exams
            db.examDao().insertExams(SeedDataProvider.exams.map { it.toEntity() })
            db.examDao().insertSubjects(SeedDataProvider.subjects.map { it.toEntity() })
        }
        if (db.userPrefsDao().getPreferences() == null) {
            db.userPrefsDao().upsertPreferences(UserPreferencesModel().toEntity())
        }
    }

    private fun todayIso(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    suspend fun updatePreferences(transform: (UserPreferencesModel) -> UserPreferencesModel) {
        val current = db.userPrefsDao().getPreferences()?.toModel() ?: UserPreferencesModel()
        val updated = transform(current)
        db.userPrefsDao().upsertPreferences(updated.toEntity())
        supabaseGateway.syncProfile(updated)
    }

    private suspend fun recordStudyActivity(questionsDelta: Int = 0, flashcardsDelta: Int = 0) {
        val today = todayIso()
        updatePreferences { prefs ->
            val isSameDay = prefs.lastActiveDateIso == today
            val nextStreak = when {
                isSameDay && prefs.currentStreakDays > 0 -> prefs.currentStreakDays
                prefs.lastActiveDateIso.isBlank() -> 1
                else -> prefs.currentStreakDays + 1
            }
            prefs.copy(
                currentStreakDays = nextStreak,
                lastActiveDateIso = today,
                questionsPracticedToday = (if (isSameDay) prefs.questionsPracticedToday else 0) + questionsDelta,
                flashcardsReviewedToday = (if (isSameDay) prefs.flashcardsReviewedToday else 0) + flashcardsDelta,
            )
        }
    }

    suspend fun toggleQuestionBookmark(questionId: String, bookmarked: Boolean) {
        db.questionDao().setBookmarked(questionId, bookmarked)
        syncBookmarksToCloud()
    }

    private suspend fun syncBookmarksToCloud(): Boolean {
        val qIds = approvedQuestionsFlow.first().filter { it.isBookmarked }.map { it.id }
        val nIds = notesFlow.first().filter { it.isBookmarked }.map { it.id }
        return supabaseGateway.syncBookmarks(qIds, nIds)
    }

    suspend fun recordPracticeSession(
        title: String,
        examId: String,
        questions: List<QuestionModel>,
        responses: Map<String, QuestionResponseRecord>,
        timeSpentSeconds: Int,
    ): TestAttemptResult {
        val result = RpscScoringEngine.evaluateAttempt(
            attemptId = "prac-${UUID.randomUUID().toString().take(8)}",
            testId = "practice-session",
            testTitle = title,
            examId = examId,
            questions = questions,
            responsesByQuestionId = responses,
            scheme = RpscScoringEngine.DEFAULT_RPSC_SCHEME,
            totalTimeSpentSeconds = timeSpentSeconds,
            autoSubmitted = false,
        )
        db.mockTestDao().insertAttempt(result.toEntity())
        recordStudyActivity(questionsDelta = result.attempted.coerceAtLeast(1))
        supabaseGateway.syncTestAttempt(result)
        return result
    }

    suspend fun loadInProgressTest(testId: String): InProgressTestSnapshot? =
        db.mockTestDao().getInProgressTest(testId)?.toSnapshot()

    suspend fun saveInProgressTest(snapshot: InProgressTestSnapshot) {
        db.mockTestDao().saveInProgressTest(
            InProgressTestEntity(
                testId = snapshot.testId,
                currentQuestionIndex = snapshot.currentQuestionIndex,
                remainingSeconds = snapshot.remainingSeconds,
                elapsedSeconds = snapshot.elapsedSeconds,
                responsesJson = json.encodeToString(snapshot.responses),
                updatedAtMillis = System.currentTimeMillis(),
            )
        )
    }

    suspend fun submitMockTest(
        test: MockTestModel,
        questions: List<QuestionModel>,
        responses: Map<String, QuestionResponseRecord>,
        elapsedSeconds: Int,
        autoSubmitted: Boolean,
    ): TestAttemptResult {
        val result = RpscScoringEngine.evaluateAttempt(
            attemptId = "att-${UUID.randomUUID().toString().take(8)}",
            testId = test.id,
            testTitle = test.titleEn,
            examId = test.examId,
            questions = questions,
            responsesByQuestionId = responses,
            scheme = test.markingScheme,
            totalTimeSpentSeconds = elapsedSeconds,
            autoSubmitted = autoSubmitted,
        )
        db.mockTestDao().insertAttempt(result.toEntity())
        db.mockTestDao().clearInProgressTest(test.id)
        recordStudyActivity(questionsDelta = result.attempted.coerceAtLeast(1))
        supabaseGateway.syncTestAttempt(result)
        return result
    }

    suspend fun toggleNoteBookmark(noteId: String, bookmarked: Boolean) {
        db.noteDao().setBookmarked(noteId, bookmarked)
        syncBookmarksToCloud()
    }

    suspend fun updateNoteProgress(noteId: String, progress: Float) {
        db.noteDao().updateReadingProgress(noteId, progress.coerceIn(0f, 1f), System.currentTimeMillis())
    }

    suspend fun addNoteHighlight(note: StudyNoteModel, highlightText: String) {
        val clean = highlightText.trim()
        if (clean.isBlank()) return
        val updated = (note.keyHighlights + clean).distinct()
        db.noteDao().updateHighlights(note.id, json.encodeToString(updated), System.currentTimeMillis())
    }

    suspend fun savePersonalNote(examId: String, subjectId: String, chapterId: String, title: String, content: String) {
        val now = System.currentTimeMillis()
        val note = StudyNoteModel(
            id = "personal-${UUID.randomUUID().toString().take(8)}",
            examId = examId,
            subjectId = subjectId,
            chapterId = chapterId,
            topic = "Personal Study Note",
            titleEn = title.trim(),
            titleHi = title.trim(),
            contentEn = content.trim(),
            contentHi = content.trim(),
            keyHighlights = emptyList(),
            isBookmarked = false,
            isOfflineAvailable = true,
            readingProgress = 1f,
            updatedAtMillis = now,
            isPersonalNote = true,
        )
        db.noteDao().upsertNote(note.toEntity())
    }

    suspend fun deletePersonalNote(noteId: String) {
        db.noteDao().deletePersonalNote(noteId)
    }

    suspend fun reviewFlashcard(card: FlashcardModel, rating: FlashcardRating): FlashcardModel {
        val updated = SpacedRepetitionEngine.review(card, rating)
        db.flashcardDao().upsertFlashcard(updated.toEntity())
        recordStudyActivity(flashcardsDelta = 1)
        supabaseGateway.syncFlashcardStates(listOf(updated))
        return updated
    }

    suspend fun createFlashcardFromQuestion(question: QuestionModel) {
        val card = FlashcardModel(
            id = "fc-q-${question.id}",
            examId = question.examId,
            subjectId = question.subjectId,
            chapterId = question.chapterId,
            frontEn = question.stemEn,
            frontHi = question.stemHi,
            backEn = "Answer: ${question.optionsEn.getOrElse(question.correctIndex) { "" }}\n\n${question.explanationEn}",
            backHi = "उत्तर: ${question.optionsHi.getOrElse(question.correctIndex) { "" }}\n\n${question.explanationHi}",
        )
        db.flashcardDao().upsertFlashcard(card.toEntity())
    }

    suspend fun downloadAndVerifyPack(pack: ContentPackModel): PackDownloadResult {
        val result = r2PackClient.downloadAndVerifyPack(pack)
        if (result is PackDownloadResult.VerifiedSuccess) {
            db.questionDao().insertQuestionsIgnoreDuplicates(result.payload.questions.map { it.toEntity() })
            db.noteDao().upsertNotes(result.payload.notes.map { it.toEntity() })
            if (result.payload.flashcards.isNotEmpty()) {
                db.flashcardDao().upsertFlashcards(result.payload.flashcards.map { it.toEntity() })
            }
            db.packDao().upsertPack(
                pack.copy(
                    isDownloaded = true,
                    isVerified = true,
                    sha256Checksum = result.computedSha256,
                    lastSyncedAtMillis = System.currentTimeMillis(),
                ).toEntity()
            )
        }
        return result
    }

    private suspend fun persistSignedInUser(res: AuthSessionResult) {
        updatePreferences {
            it.copy(
                displayName = res.displayName,
                email = res.email,
                isSignedIn = true,
                role = res.role,
            )
        }
        onAuthSessionUpdated(res)
        runCatching { runBackgroundSync() }
    }

    suspend fun signIn(email: String, password: String, displayName: String): AuthSessionResult {
        val res = supabaseGateway.signInWithEmail(email, password, displayName)
        if (res.success) {
            persistSignedInUser(res)
        }
        return res
    }

    suspend fun signUp(email: String, password: String, displayName: String): AuthSessionResult {
        val res = supabaseGateway.signUpWithEmail(email, password, displayName)
        if (res.success) {
            persistSignedInUser(res)
        }
        return res
    }

    suspend fun completeOAuthCallback(callbackUri: String): AuthSessionResult {
        val res = supabaseGateway.completeOAuthCallback(callbackUri)
        if (res.success) {
            persistSignedInUser(res)
        }
        return res
    }

    suspend fun refreshPersistedSessionIfOnline(refreshToken: String) {
        val refreshed = supabaseGateway.refreshSession(refreshToken) ?: return
        if (refreshed.success) {
            onAuthSessionUpdated(refreshed)
        }
    }

    suspend fun signInAnonymously(displayName: String): AuthSessionResult {
        val res = supabaseGateway.signInAnonymously(displayName)
        if (res.success) {
            persistSignedInUser(res)
        }
        return res
    }

    suspend fun signOut() {
        supabaseGateway.signOut()
        onAuthSessionUpdated(null)
        updatePreferences {
            it.copy(isSignedIn = false, email = "", role = UserRole.STUDENT)
        }
    }

    suspend fun deleteAccountAndLocalData(): AuthSessionResult {
        val res = supabaseGateway.deleteAccount()
        if (!res.success) return res

        onAuthSessionUpdated(null)
        db.mockTestDao().clearAllAttempts()
        db.mockTestDao().clearAllInProgressTests()
        db.questionDao().clearAllBookmarks()
        db.noteDao().deleteAllPersonalNotes()
        db.noteDao().resetAllStudyProgress()
        db.flashcardDao().resetAllReviewStates()
        db.userPrefsDao().upsertPreferences(UserPreferencesModel().toEntity())
        return res
    }

    /**
     * Explicit Admin role elevation for verified staff editorial accounts (separated from student mode).
     */
    suspend fun setAdminEditorialSession(enabled: Boolean, staffEmail: String = "") {
        updatePreferences {
            it.copy(
                role = if (enabled) UserRole.ADMIN else UserRole.STUDENT,
                email = if (enabled && staffEmail.isNotBlank()) staffEmail else it.email,
            )
        }
    }

    // ---- ADMIN EDITORIAL WORKFLOWS (Strictly Role-Gated) ----

    suspend fun adminGenerateDrafts(
        sourceTitle: String,
        sourceExcerpt: String,
        examId: String,
        subjectId: String,
        chapterId: String,
    ): List<AdminContentDraft> {
        val role = db.userPrefsDao().getPreferences()?.toModel()?.role ?: UserRole.STUDENT
        val drafts = adminPipeline.generateEditorialDraftsFromSource(
            role = role,
            sourceTitle = sourceTitle,
            sourceExcerpt = sourceExcerpt,
            examId = examId,
            subjectId = subjectId,
            chapterId = chapterId,
        )
        db.adminDraftDao().upsertDrafts(drafts.map { it.toEntity() })
        return drafts
    }

    suspend fun adminReviewDraft(
        draftId: String,
        approve: Boolean,
        comment: String,
    ) {
        val role = db.userPrefsDao().getPreferences()?.toModel()?.role ?: UserRole.STUDENT
        check(role == UserRole.ADMIN) { "Admin privileges required for editorial review." }
        val existing = db.adminDraftDao().getDraft(draftId)?.toModel() ?: return
        val updated = existing.copy(
            status = if (approve) QuestionApprovalStatus.APPROVED else QuestionApprovalStatus.REJECTED,
            reviewerComment = comment.trim(),
        )
        db.adminDraftDao().upsertDraft(updated.toEntity())
    }

    suspend fun adminPublishApprovedDraft(draftId: String): Boolean {
        val role = db.userPrefsDao().getPreferences()?.toModel()?.role ?: UserRole.STUDENT
        check(role == UserRole.ADMIN) { "Admin privileges required to publish content." }
        val draft = db.adminDraftDao().getDraft(draftId)?.toModel() ?: return false
        if (draft.status != QuestionApprovalStatus.APPROVED) return false

        when (draft.draftType) {
            "MCQ" -> {
                val question = adminPipeline.convertApprovedDraftToQuestion(role, draft)
                db.questionDao().insertQuestionsIgnoreDuplicates(listOf(question.toEntity()))
            }
            "STUDY_NOTE" -> {
                val note = adminPipeline.convertApprovedDraftToNote(role, draft)
                db.noteDao().upsertNote(note.toEntity())
            }
            else -> return false
        }
        db.adminDraftDao().upsertDraft(draft.copy(publishedAtMillis = System.currentTimeMillis()).toEntity())
        return true
    }

    suspend fun runBackgroundSync(): CloudSyncSummary {
        ensureSeeded()
        if (!supabaseGateway.isSupabaseConfigured) {
            return CloudSyncSummary(
                supabaseConfigured = false,
                profileSynced = false,
                attemptsSynced = 0,
                bookmarksSynced = false,
                flashcardsSynced = false,
                manifestsFetched = 0,
            )
        }

        // 1. Fetch approved Cloudflare Edge content pack manifests from Supabase and auto-sync pending packs
        val existingById = packsFlow.first().associateBy { it.packId }
        val remoteManifests = supabaseGateway.fetchApprovedPackManifests()
        if (remoteManifests.isNotEmpty()) {
            val merged = remoteManifests.map { remote ->
                val local = existingById[remote.packId]
                val isUpToDate = local != null &&
                    local.version == remote.version &&
                    local.sha256Checksum.equals(remote.sha256Checksum, ignoreCase = true) &&
                    local.isDownloaded
                if (isUpToDate) {
                    remote.copy(
                        isDownloaded = true,
                        isVerified = local!!.isVerified,
                        lastSyncedAtMillis = local.lastSyncedAtMillis,
                    )
                } else {
                    remote
                }
            }
            db.packDao().upsertPacks(merged.map { it.toEntity() })

            // Silently download and cache any new or updated approved packs for instant offline study
            merged.filter { !it.isDownloaded }.forEach { pendingPack ->
                runCatching { downloadAndVerifyPack(pendingPack) }
            }
        }

        // 2. Silently push user profile, recent attempts, bookmarks, and SM-2 flashcard states
        val prefs = db.userPrefsDao().getPreferences()?.toModel()
        val profileOk = prefs?.let { supabaseGateway.syncProfile(it) } ?: false

        val recentAttempts = attemptsFlow.first().take(10)
        var syncedAttemptsCount = 0
        recentAttempts.forEach { att ->
            if (supabaseGateway.syncTestAttempt(att)) syncedAttemptsCount++
        }

        val bookmarksOk = syncBookmarksToCloud()
        val flashcardsOk = supabaseGateway.syncFlashcardStates(flashcardsFlow.first())

        return CloudSyncSummary(
            supabaseConfigured = true,
            profileSynced = profileOk,
            attemptsSynced = syncedAttemptsCount,
            bookmarksSynced = bookmarksOk,
            flashcardsSynced = flashcardsOk,
            manifestsFetched = remoteManifests.size,
        )
    }

    // ---- Entity <-> Domain Mappers ----

    private fun ExamModel.toEntity() = ExamEntity(
        id, nameEn, nameHi, category, conductingBody, descriptionEn, descriptionHi,
        totalQuestions, totalMarks, durationMinutes,
        markingScheme.correctMarks, markingScheme.negativeMarks, markingScheme.unansweredMarks,
        json.encodeToString(syllabusHighlights), latestUpdate,
    )

    private fun ExamEntity.toModel() = ExamModel(
        id, nameEn, nameHi, category, conductingBody, descriptionEn, descriptionHi,
        totalQuestions, totalMarks, durationMinutes,
        MarkingScheme(correctMarks, negativeMarks, unansweredMarks),
        json.decodeFromString(syllabusHighlightsJson), latestUpdate,
    )

    private fun SubjectModel.toEntity() = SubjectEntity(
        id, json.encodeToString(examIds), nameEn, nameHi, description, orderIndex,
    )

    private fun SubjectEntity.toModel() = SubjectModel(
        id, json.decodeFromString(examIdsJson), nameEn, nameHi, description, orderIndex,
    )

    private fun ChapterModel.toEntity() = ChapterEntity(
        id, subjectId, nameEn, nameHi, json.encodeToString(topics), orderIndex,
    )

    private fun ChapterEntity.toModel() = ChapterModel(
        id, subjectId, nameEn, nameHi, json.decodeFromString(topicsJson), orderIndex,
    )

    private fun QuestionModel.toEntity() = QuestionEntity(
        id, examId, subjectId, chapterId, topic, stemEn, stemHi,
        json.encodeToString(optionsEn), json.encodeToString(optionsHi),
        correctIndex, explanationEn, explanationHi, difficulty.name,
        isPyq, pyqLabel, isBookmarked, approvalStatus.name,
        contentHash.ifBlank { SeedDataProvider.sha256("$examId|$stemEn") },
        packId,
    )

    private fun QuestionEntity.toModel() = QuestionModel(
        id, examId, subjectId, chapterId, topic, stemEn, stemHi,
        json.decodeFromString(optionsEnJson), json.decodeFromString(optionsHiJson),
        correctIndex, explanationEn, explanationHi,
        QuestionDifficulty.valueOf(difficulty),
        isPyq, pyqLabel, isBookmarked,
        QuestionApprovalStatus.valueOf(approvalStatus),
        contentHash, packId,
    )

    private fun MockTestModel.toEntity() = MockTestEntity(
        id, examId, titleEn, titleHi, category.name, durationMinutes,
        json.encodeToString(questionIds), json.encodeToString(sectionLabels),
        markingScheme.correctMarks, markingScheme.negativeMarks, markingScheme.unansweredMarks,
        isPyqPaper, pyqYear,
    )

    private fun MockTestEntity.toModel() = MockTestModel(
        id, examId, titleEn, titleHi, MockTestCategory.valueOf(category), durationMinutes,
        json.decodeFromString(questionIdsJson), json.decodeFromString(sectionLabelsJson),
        MarkingScheme(correctMarks, negativeMarks, unansweredMarks),
        isPyqPaper, pyqYear,
    )

    private fun InProgressTestEntity.toSnapshot() = InProgressTestSnapshot(
        testId = testId,
        currentQuestionIndex = currentQuestionIndex,
        remainingSeconds = remainingSeconds,
        elapsedSeconds = elapsedSeconds,
        responses = json.decodeFromString(responsesJson),
        updatedAtMillis = updatedAtMillis,
    )

    private fun TestAttemptResult.toEntity() = TestAttemptEntity(
        attemptId, testId, testTitle, examId, completedAtMillis,
        totalQuestions, attempted, correct, incorrect, unanswered,
        score, maxScore, accuracyPercent, timeSpentSeconds, autoSubmitted,
        json.encodeToString(responses),
    )

    private fun TestAttemptEntity.toModel() = TestAttemptResult(
        attemptId, testId, testTitle, examId, completedAtMillis,
        totalQuestions, attempted, correct, incorrect, unanswered,
        score, maxScore, accuracyPercent, timeSpentSeconds, autoSubmitted,
        json.decodeFromString(responsesJson),
    )

    private fun StudyNoteModel.toEntity() = StudyNoteEntity(
        id, examId, subjectId, chapterId, topic, titleEn, titleHi, contentEn, contentHi,
        json.encodeToString(keyHighlights), isBookmarked, isOfflineAvailable, readingProgress, updatedAtMillis, isPersonalNote,
    )

    private fun StudyNoteEntity.toModel() = StudyNoteModel(
        id, examId, subjectId, chapterId, topic, titleEn, titleHi, contentEn, contentHi,
        json.decodeFromString(keyHighlightsJson), isBookmarked, isOfflineAvailable, readingProgress, updatedAtMillis, isPersonalNote,
    )

    private fun FlashcardModel.toEntity() = FlashcardEntity(
        id, examId, subjectId, chapterId, frontEn, frontHi, backEn, backHi,
        easeFactor, intervalDays, repetitions, nextReviewAtMillis, lastRating,
    )

    private fun FlashcardEntity.toModel() = FlashcardModel(
        id, examId, subjectId, chapterId, frontEn, frontHi, backEn, backHi,
        easeFactor, intervalDays, repetitions, nextReviewAtMillis, lastRating,
    )

    private fun UserPreferencesModel.toEntity() = UserPreferencesEntity(
        id = 1,
        displayName = displayName,
        email = email,
        selectedExamId = selectedExamId,
        language = language.name,
        themeMode = themeMode.name,
        dailyQuestionTarget = dailyQuestionTarget,
        dailyFlashcardTarget = dailyFlashcardTarget,
        noteFontSizeSp = noteFontSizeSp,
        notificationsEnabled = notificationsEnabled,
        currentStreakDays = currentStreakDays,
        lastActiveDateIso = lastActiveDateIso,
        questionsPracticedToday = questionsPracticedToday,
        flashcardsReviewedToday = flashcardsReviewedToday,
        isSignedIn = isSignedIn,
        role = role.name,
    )

    private fun UserPreferencesEntity.toModel() = UserPreferencesModel(
        displayName = displayName,
        email = email,
        selectedExamId = selectedExamId,
        language = StudyLanguage.valueOf(language),
        themeMode = ThemeMode.valueOf(themeMode),
        dailyQuestionTarget = dailyQuestionTarget,
        dailyFlashcardTarget = dailyFlashcardTarget,
        noteFontSizeSp = noteFontSizeSp,
        notificationsEnabled = notificationsEnabled,
        currentStreakDays = currentStreakDays,
        lastActiveDateIso = lastActiveDateIso,
        questionsPracticedToday = questionsPracticedToday,
        flashcardsReviewedToday = flashcardsReviewedToday,
        isSignedIn = isSignedIn,
        role = UserRole.valueOf(role),
    )

    private fun ContentPackModel.toEntity() = ContentPackEntity(
        packId, examId, title, description, version, questionCount, noteCount,
        compressedSizeKb, sha256Checksum, downloadUrl, isDownloaded, isVerified, lastSyncedAtMillis,
    )

    private fun ContentPackEntity.toModel() = ContentPackModel(
        packId, examId, title, description, version, questionCount, noteCount,
        compressedSizeKb, sha256Checksum, downloadUrl, isDownloaded, isVerified, lastSyncedAtMillis,
    )

    private fun AdminContentDraft.toEntity() = AdminDraftEntity(
        id, sourceMaterialTitle, examId, subjectId, chapterId, draftType,
        titleOrStemEn, titleOrStemHi, payloadJson, patternNotes,
        status.name, reviewerComment, createdAtMillis, publishedAtMillis,
    )

    private fun AdminDraftEntity.toModel() = AdminContentDraft(
        id, sourceMaterialTitle, examId, subjectId, chapterId, draftType,
        titleOrStemEn, titleOrStemHi, payloadJson, patternNotes,
        QuestionApprovalStatus.valueOf(status), reviewerComment, createdAtMillis, publishedAtMillis,
    )
}
