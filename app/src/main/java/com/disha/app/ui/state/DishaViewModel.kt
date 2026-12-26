package com.disha.app.ui.state

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.disha.app.data.remote.PackDownloadResult
import com.disha.app.data.repository.DishaRepository
import com.disha.app.data.repository.InProgressTestSnapshot
import com.disha.app.domain.model.AdminContentDraft
import com.disha.app.domain.model.ChapterModel
import com.disha.app.domain.model.ChapterPerformance
import com.disha.app.domain.model.ContentPackModel
import com.disha.app.domain.model.ExamModel
import com.disha.app.domain.model.FlashcardModel
import com.disha.app.domain.model.MockTestModel
import com.disha.app.domain.model.QuestionModel
import com.disha.app.domain.model.QuestionResponseRecord
import com.disha.app.domain.model.StudyLanguage
import com.disha.app.domain.model.StudyNoteModel
import com.disha.app.domain.model.SubjectModel
import com.disha.app.domain.model.SubjectPerformance
import com.disha.app.domain.model.TestAttemptResult
import com.disha.app.domain.model.ThemeMode
import com.disha.app.domain.model.UserPreferencesModel
import com.disha.app.domain.scoring.FlashcardRating
import com.disha.app.domain.scoring.RpscScoringEngine
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class DishaAppUiState(
    val isLoading: Boolean = true,
    val preferences: UserPreferencesModel = UserPreferencesModel(),
    val exams: List<ExamModel> = emptyList(),
    val subjects: List<SubjectModel> = emptyList(),
    val chapters: List<ChapterModel> = emptyList(),
    val questions: List<QuestionModel> = emptyList(),
    val mockTests: List<MockTestModel> = emptyList(),
    val inProgressTests: List<InProgressTestSnapshot> = emptyList(),
    val attempts: List<TestAttemptResult> = emptyList(),
    val notes: List<StudyNoteModel> = emptyList(),
    val flashcards: List<FlashcardModel> = emptyList(),
    val contentPacks: List<ContentPackModel> = emptyList(),
    val adminDrafts: List<AdminContentDraft> = emptyList(),
) {
    val selectedExam: ExamModel?
        get() = exams.firstOrNull { it.id == preferences.selectedExamId } ?: exams.firstOrNull()

    val subjectPerformances: List<SubjectPerformance>
        get() = RpscScoringEngine.computeSubjectPerformance(
            attempts = attempts,
            questionsById = questions.associateBy { it.id },
            subjectsById = subjects.associateBy { it.id },
            scheme = selectedExam?.markingScheme ?: RpscScoringEngine.DEFAULT_RPSC_SCHEME,
        )

    val chapterPerformances: List<ChapterPerformance>
        get() = RpscScoringEngine.computeChapterPerformance(
            attempts = attempts,
            questionsById = questions.associateBy { it.id },
            chaptersById = chapters.associateBy { it.id },
        )

    val overallAccuracyPercent: Double
        get() {
            val totalAttempted = attempts.sumOf { it.attempted }
            if (totalAttempted == 0) return 0.0
            val totalCorrect = attempts.sumOf { it.correct }
            return RpscScoringEngine.roundToTwoDecimals((totalCorrect.toDouble() / totalAttempted.toDouble()) * 100.0)
        }

    val dueFlashcards: List<FlashcardModel>
        get() {
            val now = System.currentTimeMillis()
            return flashcards.filter { it.nextReviewAtMillis <= now }
        }
}

class DishaViewModel(
    val repository: DishaRepository,
) : ViewModel() {

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private val _lastSubmittedAttemptId = MutableStateFlow<String?>(null)
    val lastSubmittedAttemptId: StateFlow<String?> = _lastSubmittedAttemptId.asStateFlow()

    private val catalogFlow = combine(
        repository.examsFlow,
        repository.subjectsFlow,
        repository.chaptersFlow,
        repository.approvedQuestionsFlow,
        repository.mockTestsFlow,
    ) { exams, subjects, chapters, questions, tests ->
        CatalogBundle(exams, subjects, chapters, questions, tests)
    }

    private val studyDataFlow = combine(
        repository.inProgressTestsFlow,
        repository.attemptsFlow,
        repository.notesFlow,
        repository.flashcardsFlow,
        repository.packsFlow,
    ) { inProgress, attempts, notes, flashcards, packs ->
        StudyBundle(inProgress, attempts, notes, flashcards, packs)
    }

    val uiState: StateFlow<DishaAppUiState> = combine(
        repository.preferencesFlow,
        catalogFlow,
        studyDataFlow,
        repository.adminDraftsFlow,
    ) { prefs, catalog, study, drafts ->
        DishaAppUiState(
            isLoading = catalog.exams.isEmpty(),
            preferences = prefs,
            exams = catalog.exams,
            subjects = catalog.subjects,
            chapters = catalog.chapters,
            questions = catalog.questions,
            mockTests = catalog.tests,
            inProgressTests = study.inProgress,
            attempts = study.attempts,
            notes = study.notes,
            flashcards = study.flashcards,
            contentPacks = study.packs,
            adminDrafts = drafts,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = DishaAppUiState(),
    )

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
        }
    }

    fun clearStatusBanner() {
        _statusBanner.value = null
    }

    fun selectExam(examId: String) {
        viewModelScope.launch {
            repository.updatePreferences { it.copy(selectedExamId = examId) }
            _statusBanner.value = "Target exam updated."
        }
    }

    fun setLanguage(language: StudyLanguage) {
        viewModelScope.launch {
            repository.updatePreferences { it.copy(language = language) }
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            repository.updatePreferences { it.copy(themeMode = mode) }
        }
    }

    fun setDailyTarget(questionsPerDay: Int) {
        viewModelScope.launch {
            repository.updatePreferences { it.copy(dailyQuestionTarget = questionsPerDay.coerceIn(5, 150)) }
        }
    }

    fun applyOnboardingGoal(
        examId: String,
        dailyQuestionTarget: Int,
        language: StudyLanguage = StudyLanguage.HINDI,
    ) {
        viewModelScope.launch {
            repository.updatePreferences {
                it.copy(
                    selectedExamId = examId,
                    dailyQuestionTarget = dailyQuestionTarget.coerceIn(5, 150),
                    language = language,
                )
            }
        }
    }

    fun setNoteFontSize(sp: Float) {
        viewModelScope.launch {
            repository.updatePreferences { it.copy(noteFontSizeSp = sp.coerceIn(13f, 22f)) }
        }
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.updatePreferences { it.copy(notificationsEnabled = enabled) }
        }
    }

    fun updateDisplayName(name: String) {
        if (name.isBlank()) return
        viewModelScope.launch {
            repository.updatePreferences { it.copy(displayName = name.trim()) }
            _statusBanner.value = "Profile name updated."
        }
    }

    private val _authInProgress = MutableStateFlow(false)
    val authInProgress: StateFlow<Boolean> = _authInProgress.asStateFlow()

    private val _authError = MutableStateFlow<String?>(null)
    val authError: StateFlow<String?> = _authError.asStateFlow()

    fun clearAuthError() {
        _authError.value = null
    }

    fun googleOAuthUrl(): String? = repository.buildGoogleOAuthUrl()

    fun launchGoogleSignIn(onReadyToOpenUrl: (String) -> Unit) {
        val url = repository.buildGoogleOAuthUrl()
        if (url.isNullOrBlank()) {
            _authError.value = "Google Sign-In is unavailable in offline mode. Please sign in with Email below."
            return
        }
        viewModelScope.launch {
            _authInProgress.value = true
            _authError.value = null
            val (enabled, errMsg) = repository.checkGoogleProviderEnabled()
            _authInProgress.value = false
            if (enabled) {
                onReadyToOpenUrl(url)
            } else {
                _authError.value = errMsg ?: "Google Sign-In is not enabled yet. Please use Email Sign-In below."
            }
        }
    }

    fun resendConfirmationEmail(email: String) {
        viewModelScope.launch {
            _authInProgress.value = true
            val res = repository.resendConfirmationEmail(email)
            _authInProgress.value = false
            if (res.success) {
                _authError.value = null
                _statusBanner.value = res.message
            } else {
                _authError.value = res.message
            }
        }
    }

    fun signIn(email: String, password: String, displayName: String) {
        viewModelScope.launch {
            _authInProgress.value = true
            _authError.value = null
            val res = repository.signIn(email, password, displayName)
            _authInProgress.value = false
            if (res.success) {
                _statusBanner.value = res.message
            } else {
                _authError.value = res.message
            }
        }
    }

    fun signUp(email: String, password: String, displayName: String) {
        viewModelScope.launch {
            _authInProgress.value = true
            _authError.value = null
            val res = repository.signUp(email, password, displayName)
            _authInProgress.value = false
            if (res.success) {
                _statusBanner.value = res.message
            } else {
                _authError.value = res.message
            }
        }
    }

    fun completeOAuthCallback(callbackUri: String) {
        viewModelScope.launch {
            _authInProgress.value = true
            _authError.value = null
            val res = repository.completeOAuthCallback(callbackUri)
            _authInProgress.value = false
            if (res.success) {
                _statusBanner.value = res.message
            } else {
                _authError.value = res.message
            }
        }
    }

    fun signInAnonymously(displayName: String) {
        viewModelScope.launch {
            val res = repository.signInAnonymously(displayName)
            _statusBanner.value = res.message
        }
    }

    fun signOut() {
        viewModelScope.launch {
            repository.signOut()
            _statusBanner.value = "Signed out."
        }
    }

    fun deleteAccountAndData() {
        viewModelScope.launch {
            _authInProgress.value = true
            val res = repository.deleteAccountAndLocalData()
            _authInProgress.value = false
            if (res.success) {
                _authError.value = null
                _statusBanner.value = res.message
            } else {
                _authError.value = res.message
                _statusBanner.value = res.message
            }
        }
    }

    fun toggleAdminEditorialRole(enabled: Boolean, staffEmail: String = "editor@disha.app") {
        viewModelScope.launch {
            repository.setAdminEditorialSession(enabled, staffEmail)
            _statusBanner.value = if (enabled) {
                "Admin Editorial Session enabled."
            } else {
                "Returned to Student mode."
            }
        }
    }

    fun toggleQuestionBookmark(questionId: String, currentlyBookmarked: Boolean) {
        viewModelScope.launch {
            repository.toggleQuestionBookmark(questionId, !currentlyBookmarked)
        }
    }

    fun recordPracticeSession(
        title: String,
        examId: String,
        questions: List<QuestionModel>,
        responses: Map<String, QuestionResponseRecord>,
        timeSpentSeconds: Int,
        onComplete: (TestAttemptResult) -> Unit = {},
    ) {
        viewModelScope.launch {
            val res = repository.recordPracticeSession(title, examId, questions, responses, timeSpentSeconds)
            _lastSubmittedAttemptId.value = res.attemptId
            onComplete(res)
        }
    }

    fun saveInProgressTest(snapshot: InProgressTestSnapshot) {
        viewModelScope.launch {
            repository.saveInProgressTest(snapshot)
        }
    }

    fun submitMockTest(
        test: MockTestModel,
        questions: List<QuestionModel>,
        responses: Map<String, QuestionResponseRecord>,
        elapsedSeconds: Int,
        autoSubmitted: Boolean,
        onSubmitted: (TestAttemptResult) -> Unit,
    ) {
        viewModelScope.launch {
            val result = repository.submitMockTest(test, questions, responses, elapsedSeconds, autoSubmitted)
            _lastSubmittedAttemptId.value = result.attemptId
            onSubmitted(result)
        }
    }

    fun toggleNoteBookmark(noteId: String, currentlyBookmarked: Boolean) {
        viewModelScope.launch {
            repository.toggleNoteBookmark(noteId, !currentlyBookmarked)
        }
    }

    fun updateNoteReadingProgress(noteId: String, progress: Float) {
        viewModelScope.launch {
            repository.updateNoteProgress(noteId, progress)
        }
    }

    fun addNoteHighlight(note: StudyNoteModel, text: String) {
        viewModelScope.launch {
            repository.addNoteHighlight(note, text)
            _statusBanner.value = "Highlight added to notebook."
        }
    }

    fun savePersonalNote(examId: String, subjectId: String, chapterId: String, title: String, content: String) {
        if (title.isBlank() || content.isBlank()) return
        viewModelScope.launch {
            repository.savePersonalNote(examId, subjectId, chapterId, title, content)
            _statusBanner.value = "Personal note saved offline."
        }
    }

    fun deletePersonalNote(noteId: String) {
        viewModelScope.launch {
            repository.deletePersonalNote(noteId)
            _statusBanner.value = "Personal note deleted."
        }
    }

    fun reviewFlashcard(card: FlashcardModel, rating: FlashcardRating) {
        viewModelScope.launch {
            val next = repository.reviewFlashcard(card, rating)
            _statusBanner.value = "Scheduled again in ${next.intervalDays} day(s)."
        }
    }

    fun addQuestionToFlashcards(question: QuestionModel) {
        viewModelScope.launch {
            repository.createFlashcardFromQuestion(question)
            _statusBanner.value = "Added to spaced-repetition flashcards."
        }
    }

    fun downloadContentPack(pack: ContentPackModel) {
        viewModelScope.launch {
            when (val res = repository.downloadAndVerifyPack(pack)) {
                is PackDownloadResult.VerifiedSuccess -> {
                    val fcPart = if (res.payload.flashcards.isNotEmpty()) ", ${res.payload.flashcards.size} flashcards" else ""
                    _statusBanner.value =
                        "Saved offline · ${res.payload.questions.size} questions, ${res.payload.notes.size} notes$fcPart added."
                }
                is PackDownloadResult.IntegrityMismatch -> {
                    _statusBanner.value = "Could not verify study pack. Please try again."
                }
                is PackDownloadResult.Failure -> {
                    _statusBanner.value = res.message
                }
            }
        }
    }

    // ---- Admin Editorial Actions ----

    fun adminGenerateDrafts(
        sourceTitle: String,
        sourceExcerpt: String,
        examId: String,
        subjectId: String,
        chapterId: String,
    ) {
        viewModelScope.launch {
            runCatching {
                repository.adminGenerateDrafts(sourceTitle, sourceExcerpt, examId, subjectId, chapterId)
            }.onSuccess { drafts ->
                _statusBanner.value = "Generated ${drafts.size} drafts for Admin review (not visible to students until approved & published)."
            }.onFailure { err ->
                _statusBanner.value = err.message ?: "Draft generation failed."
            }
        }
    }

    fun adminReviewDraft(draftId: String, approve: Boolean, comment: String) {
        viewModelScope.launch {
            runCatching {
                repository.adminReviewDraft(draftId, approve, comment)
            }.onSuccess {
                _statusBanner.value = if (approve) "Draft approved. Ready to publish." else "Draft rejected."
            }.onFailure { err ->
                _statusBanner.value = err.message
            }
        }
    }

    fun adminPublishDraft(draftId: String) {
        viewModelScope.launch {
            runCatching {
                repository.adminPublishApprovedDraft(draftId)
            }.onSuccess { ok ->
                _statusBanner.value = if (ok) {
                    "Published approved content to student question/notes bank."
                } else {
                    "Only APPROVED drafts can be published."
                }
            }.onFailure { err ->
                _statusBanner.value = err.message
            }
        }
    }

    private data class CatalogBundle(
        val exams: List<ExamModel>,
        val subjects: List<SubjectModel>,
        val chapters: List<ChapterModel>,
        val questions: List<QuestionModel>,
        val tests: List<MockTestModel>,
    )

    private data class StudyBundle(
        val inProgress: List<InProgressTestSnapshot>,
        val attempts: List<TestAttemptResult>,
        val notes: List<StudyNoteModel>,
        val flashcards: List<FlashcardModel>,
        val packs: List<ContentPackModel>,
    )

    companion object {
        fun factory(repository: DishaRepository): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return DishaViewModel(repository) as T
            }
        }
    }
}
