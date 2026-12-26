package com.disha.app.ui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.disha.app.ui.designsystem.BottomNavDestination
import com.disha.app.ui.designsystem.DishaTheme
import com.disha.app.ui.designsystem.HandDrawnBottomNavigation
import com.disha.app.ui.screens.admin.AdminStudioScreen
import com.disha.app.ui.screens.analytics.AnalyticsScreen
import com.disha.app.ui.screens.exams.ExamsScreen
import com.disha.app.ui.screens.flashcards.FlashcardsScreen
import com.disha.app.ui.screens.home.HomeScreen
import com.disha.app.ui.screens.notes.NotesScreen
import com.disha.app.ui.screens.onboarding.OnboardingWelcomeScreen
import com.disha.app.ui.screens.practice.PracticeScreen
import com.disha.app.ui.screens.profile.ProfileScreen
import com.disha.app.ui.screens.search.SearchScreen
import com.disha.app.ui.screens.tests.TestResultScreen
import com.disha.app.ui.screens.tests.TestRunnerScreen
import com.disha.app.ui.screens.tests.TestsScreen
import com.disha.app.ui.state.DishaViewModel
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

object DishaRoutes {
    const val HOME = "home"
    const val PRACTICE = "practice"
    const val PRACTICE_CHAPTER = "practice?chapterId={chapterId}&pillarId={pillarId}&bookmarked={bookmarked}"
    const val TESTS = "tests"
    const val NOTES = "notes"
    const val NOTES_OPEN = "notes?noteId={noteId}"
    const val PROGRESS = "progress"
    const val EXAMS = "exams"
    const val FLASHCARDS = "flashcards"
    const val SEARCH = "search"
    const val PROFILE = "profile"
    const val ADMIN = "admin"
    const val TEST_RUNNER = "test_runner/{testId}?count={count}"
    const val TEST_RESULT = "test_result/{attemptId}"

    fun testRunner(testId: String, count: Int? = null): String =
        if (count != null && count > 0) "test_runner/$testId?count=$count" else "test_runner/$testId?count=0"
    fun testResult(attemptId: String) = "test_result/$attemptId"
    fun practicePillar(pillarId: String) = "practice?chapterId=&pillarId=$pillarId&bookmarked=false"
    fun practiceChapter(chapterId: String) = "practice?chapterId=$chapterId&pillarId=&bookmarked=false"
    fun practiceBookmarked() = "practice?chapterId=&pillarId=&bookmarked=true"
    fun openNote(noteId: String) = "notes?noteId=$noteId"
}

@Composable
fun DishaAppRoot(
    viewModel: DishaViewModel,
    initialSignedInHint: Boolean = false,
) {
    val navController = rememberNavController()
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val bannerMessage by viewModel.statusBanner.collectAsStateWithLifecycle()
    val authInProgress by viewModel.authInProgress.collectAsStateWithLifecycle()
    val authError by viewModel.authError.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    // Mandatory Sign-In Gate: returning signed-in users bypass smoothly via persisted session hint + Room preferences
    val isAuthenticated = state.preferences.isSignedIn || (state.isLoading && initialSignedInHint)
    if (!isAuthenticated) {
        OnboardingWelcomeScreen(
            googleOAuthUrl = viewModel.googleOAuthUrl(),
            isAuthenticating = authInProgress,
            authError = authError,
            onApplyGoalSelection = viewModel::applyOnboardingGoal,
            onGoogleSignIn = viewModel::launchGoogleSignIn,
            onSignInWithEmail = { email, password, name ->
                viewModel.signIn(email, password, name)
            },
            onSignUpWithEmail = { email, password, name ->
                viewModel.signUp(email, password, name)
            },
            onResendConfirmation = viewModel::resendConfirmationEmail,
            onClearError = viewModel::clearAuthError,
        )
        return
    }

    LaunchedEffect(bannerMessage) {
        if (!bannerMessage.isNullOrBlank()) {
            snackbarHostState.showSnackbar(bannerMessage!!)
            viewModel.clearStatusBanner()
        }
    }

    val bottomDestinations = remember {
        listOf(
            BottomNavDestination(DishaRoutes.HOME, "Home", Icons.Rounded.Home),
            BottomNavDestination(DishaRoutes.PRACTICE, "Practice", Icons.AutoMirrored.Rounded.MenuBook),
            BottomNavDestination(DishaRoutes.TESTS, "Tests", Icons.Rounded.Quiz),
            BottomNavDestination(DishaRoutes.NOTES, "Notes", Icons.Rounded.AutoStories),
            BottomNavDestination(DishaRoutes.PROGRESS, "Stats", Icons.Rounded.Insights),
        )
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: DishaRoutes.HOME
    val baseRoute = currentRoute.substringBefore("?")
    val showBottomBar = baseRoute in setOf(
        DishaRoutes.HOME,
        DishaRoutes.PRACTICE,
        DishaRoutes.TESTS,
        DishaRoutes.NOTES,
        DishaRoutes.PROGRESS,
    )

    val colors = DishaTheme.colors

    Scaffold(
        containerColor = colors.paperCanvas,
        snackbarHost = {
            SnackbarHost(hostState = snackbarHostState) { data ->
                Snackbar(
                    snackbarData = data,
                    containerColor = colors.inkPrimary,
                    contentColor = colors.paperSurface,
                )
            }
        },
        bottomBar = {
            if (showBottomBar) {
                HandDrawnBottomNavigation(
                    items = bottomDestinations,
                    currentRoute = baseRoute,
                    onSelect = { dest ->
                        if (baseRoute != dest.route) {
                            navController.navigate(dest.route) {
                                popUpTo(DishaRoutes.HOME) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    },
                )
            }
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            NavHost(
                navController = navController,
                startDestination = DishaRoutes.HOME,
                enterTransition = { androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(220)) },
                exitTransition = { androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(180)) },
            ) {
                composable(DishaRoutes.HOME) {
                    HomeScreen(
                        state = state,
                        adPolicyManager = viewModel.repository.adPolicyManager,
                        onOpenExams = { navController.navigate(DishaRoutes.EXAMS) },
                        onOpenSearch = { navController.navigate(DishaRoutes.SEARCH) },
                        onOpenProfile = { navController.navigate(DishaRoutes.PROFILE) },
                        onStartTest = { testId, count -> navController.navigate(DishaRoutes.testRunner(testId, count)) },
                        onOpenTests = {
                            navController.navigate(DishaRoutes.TESTS) {
                                popUpTo(DishaRoutes.HOME) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        onOpenPracticePillar = { pillarId -> navController.navigate(DishaRoutes.practicePillar(pillarId)) },
                        onOpenPracticeChapter = { chId -> navController.navigate(DishaRoutes.practiceChapter(chId)) },
                        onOpenBookmarkedPractice = { navController.navigate(DishaRoutes.practiceBookmarked()) },
                        onOpenFlashcards = { navController.navigate(DishaRoutes.FLASHCARDS) },
                        onOpenNote = { noteId -> navController.navigate(DishaRoutes.openNote(noteId)) },
                        onOpenAnalytics = { navController.navigate(DishaRoutes.PROGRESS) },
                        onSetLanguage = viewModel::setLanguage,
                        onUnlockAdFreePass = viewModel::grantAdFreeFocusPass,
                    )
                }

                composable(
                    route = DishaRoutes.PRACTICE_CHAPTER,
                    arguments = listOf(
                        navArgument("chapterId") { type = NavType.StringType; defaultValue = "" },
                        navArgument("pillarId") { type = NavType.StringType; defaultValue = "" },
                        navArgument("bookmarked") { type = NavType.BoolType; defaultValue = false },
                    ),
                ) { backStack ->
                    val chapterId = backStack.arguments?.getString("chapterId").orEmpty().ifBlank { null }
                    val pillarId = backStack.arguments?.getString("pillarId").orEmpty().ifBlank { null }
                    val bookmarked = backStack.arguments?.getBoolean("bookmarked") ?: false
                    PracticeScreen(
                        state = state,
                        adPolicyManager = viewModel.repository.adPolicyManager,
                        initialChapterId = chapterId,
                        initialPillarId = pillarId,
                        initialBookmarkedOnly = bookmarked,
                        onToggleBookmark = viewModel::toggleQuestionBookmark,
                        onAddToFlashcards = viewModel::addQuestionToFlashcards,
                        onOpenNote = { noteId -> navController.navigate(DishaRoutes.openNote(noteId)) },
                        onRecordPracticeSession = { title, examId, qs, res, sec ->
                            viewModel.recordPracticeSession(title, examId, qs, res, sec)
                        },
                        onOpenFlashcards = { navController.navigate(DishaRoutes.FLASHCARDS) },
                        onSetLanguage = viewModel::setLanguage,
                        onEnableNotifications = { viewModel.setNotificationsEnabled(true) },
                    )
                }

                composable(DishaRoutes.TESTS) {
                    TestsScreen(
                        state = state,
                        adPolicyManager = viewModel.repository.adPolicyManager,
                        onOpenTestInstructions = { testId, count -> navController.navigate(DishaRoutes.testRunner(testId, count)) },
                        onOpenAttemptResult = { attemptId -> navController.navigate(DishaRoutes.testResult(attemptId)) },
                        onSetLanguage = viewModel::setLanguage,
                        onUnlockAdFreePass = viewModel::grantAdFreeFocusPass,
                    )
                }

                composable(
                    route = DishaRoutes.TEST_RUNNER,
                    arguments = listOf(
                        navArgument("testId") { type = NavType.StringType },
                        navArgument("count") { type = NavType.IntType; defaultValue = 0 },
                    ),
                ) { backStack ->
                    val testId = backStack.arguments?.getString("testId").orEmpty()
                    val requestedCount = backStack.arguments?.getInt("count")?.takeIf { it > 0 }
                    val test = state.mockTests.firstOrNull { it.id == testId }
                    val snapshot = state.inProgressTests.firstOrNull { it.testId == testId }

                    TestRunnerScreen(
                        test = test,
                        allQuestions = state.questions,
                        initialRequestedCount = requestedCount,
                        userDailyTarget = state.preferences.dailyQuestionTarget,
                        existingSnapshot = snapshot,
                        defaultLanguage = state.preferences.language,
                        onSetLanguage = viewModel::setLanguage,
                        onToggleBookmark = viewModel::toggleQuestionBookmark,
                        onSaveSnapshot = viewModel::saveInProgressTest,
                        onSubmitTest = { mockTest, qs, resp, elapsed, auto ->
                            viewModel.submitMockTest(mockTest, qs, resp, elapsed, auto) { attempt ->
                                navController.navigate(DishaRoutes.testResult(attempt.attemptId)) {
                                    popUpTo(DishaRoutes.TEST_RUNNER) { inclusive = true }
                                }
                            }
                        },
                        onExit = { navController.popBackStack() },
                    )
                }

                composable(
                    route = DishaRoutes.TEST_RESULT,
                    arguments = listOf(navArgument("attemptId") { type = NavType.StringType }),
                ) { backStack ->
                    val attemptId = backStack.arguments?.getString("attemptId").orEmpty()
                    val attempt = state.attempts.firstOrNull { it.attemptId == attemptId }
                    TestResultScreen(
                        attempt = attempt,
                        state = state,
                        onBack = { navController.popBackStack() },
                        onToggleBookmark = viewModel::toggleQuestionBookmark,
                        onAddToFlashcards = viewModel::addQuestionToFlashcards,
                    )
                }

                composable(
                    route = DishaRoutes.NOTES_OPEN,
                    arguments = listOf(navArgument("noteId") { type = NavType.StringType; defaultValue = "" }),
                ) { backStack ->
                    val noteId = backStack.arguments?.getString("noteId").orEmpty().ifBlank { null }
                    NotesScreen(
                        state = state,
                        initialNoteId = noteId,
                        onToggleNoteBookmark = viewModel::toggleNoteBookmark,
                        onUpdateReadingProgress = viewModel::updateNoteReadingProgress,
                        onAddHighlight = viewModel::addNoteHighlight,
                        onSetFontSize = viewModel::setNoteFontSize,
                        onSetLanguage = viewModel::setLanguage,
                        onSavePersonalNote = viewModel::savePersonalNote,
                        onDeletePersonalNote = viewModel::deletePersonalNote,
                    )
                }

                composable(DishaRoutes.PROGRESS) {
                    AnalyticsScreen(
                        state = state,
                        onOpenAttemptResult = { attemptId -> navController.navigate(DishaRoutes.testResult(attemptId)) },
                        onPracticeWeakChapter = { chId -> navController.navigate(DishaRoutes.practiceChapter(chId)) },
                        onStartFirstTest = { navController.navigate(DishaRoutes.TESTS) },
                    )
                }

                composable(DishaRoutes.EXAMS) {
                    ExamsScreen(
                        state = state,
                        onBack = { navController.popBackStack() },
                        onSelectExam = viewModel::selectExam,
                        onGoToPractice = { navController.navigate(DishaRoutes.PRACTICE) },
                        onGoToTests = { navController.navigate(DishaRoutes.TESTS) },
                    )
                }

                composable(DishaRoutes.FLASHCARDS) {
                    FlashcardsScreen(
                        state = state,
                        onBack = { navController.popBackStack() },
                        onReviewCard = viewModel::reviewFlashcard,
                        onSetLanguage = viewModel::setLanguage,
                        onEnableNotifications = { viewModel.setNotificationsEnabled(true) },
                    )
                }

                composable(DishaRoutes.SEARCH) {
                    SearchScreen(
                        state = state,
                        onBack = { navController.popBackStack() },
                        onOpenExam = { examId ->
                            viewModel.selectExam(examId)
                            navController.navigate(DishaRoutes.EXAMS)
                        },
                        onOpenChapter = { chId -> navController.navigate(DishaRoutes.practiceChapter(chId)) },
                        onOpenNote = { noteId -> navController.navigate(DishaRoutes.openNote(noteId)) },
                        onOpenTest = { testId -> navController.navigate(DishaRoutes.testRunner(testId)) },
                    )
                }

                composable(DishaRoutes.PROFILE) {
                    ProfileScreen(
                        state = state,
                        googleOAuthUrl = viewModel.googleOAuthUrl(),
                        onBack = { navController.popBackStack() },
                        onUpdateName = viewModel::updateDisplayName,
                        onOpenExams = { navController.navigate(DishaRoutes.EXAMS) },
                        onSetLanguage = viewModel::setLanguage,
                        onSetTheme = viewModel::setThemeMode,
                        onSetDailyTarget = viewModel::setDailyTarget,
                        onSetNotifications = viewModel::setNotificationsEnabled,
                        onDownloadPack = viewModel::downloadContentPack,
                        onGoogleSignIn = viewModel::launchGoogleSignIn,
                        onSignIn = viewModel::signIn,
                        onSignInAnonymously = viewModel::signInAnonymously,
                        onSignOut = viewModel::signOut,
                        onToggleAdminRole = viewModel::toggleAdminEditorialRole,
                        onOpenAdminStudio = { navController.navigate(DishaRoutes.ADMIN) },
                    )
                }

                composable(DishaRoutes.ADMIN) {
                    AdminStudioScreen(
                        state = state,
                        onBack = { navController.popBackStack() },
                        onGenerateDrafts = viewModel::adminGenerateDrafts,
                        onReviewDraft = viewModel::adminReviewDraft,
                        onPublishDraft = viewModel::adminPublishDraft,
                    )
                }
            }
        }
    }
}
