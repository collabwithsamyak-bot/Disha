package com.disha.app.domain.model

import com.disha.app.data.local.SeedDataProvider
import com.disha.app.data.remote.SupabaseGateway
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MockTestQuestionResolverTest {

    private fun samplePool(count: Int): List<QuestionModel> = (1..count).map { idx ->
        val pillarChapters = listOf(
            "ch-bhugol-01",
            "ch-arthvyavastha-01",
            "ch-rajvyavastha-01",
            "ch-itihas-01",
            "ch-kala-01",
            "ch-gk-01",
        )
        QuestionModel(
            id = "q-test-%03d".format(idx),
            examId = if (idx % 2 == 0) "rpsc-ras" else "rssb-cet",
            subjectId = "raj-history",
            chapterId = pillarChapters[idx % pillarChapters.size],
            topic = "Topic $idx",
            stemEn = "Question $idx in English?",
            stemHi = "प्रश्न $idx हिन्दी में?",
            optionsEn = listOf("A", "B", "C", "D"),
            optionsHi = listOf("अ", "ब", "स", "द"),
            correctIndex = idx % 4,
            explanationEn = "Detailed explanation for question $idx.",
            explanationHi = "प्रश्न $idx की विस्तृत व्याख्या।",
            difficulty = QuestionDifficulty.MEDIUM,
            isPyq = idx % 3 == 0,
        )
    }

    @Test
    fun resolveQuestionsStrictlyServesRequestedCountBeyondSeedIds() {
        val pool = samplePool(60)
        val dailyQuiz = MockTestModel(
            id = "test-daily-quiz",
            examId = "rpsc-ras",
            titleEn = "Daily Capsule",
            titleHi = "दैनिक क्विज़",
            category = MockTestCategory.DAILY_QUIZ,
            durationMinutes = 8,
            questionIds = pool.take(6).map { it.id },
            sectionLabels = listOf("Daily Mix"),
            markingScheme = MarkingScheme(),
        )

        val resolved30 = MockTestQuestionResolver.resolveQuestions(dailyQuiz, pool, targetCount = 30)
        assertEquals(30, resolved30.size)
        assertEquals(30, resolved30.map { it.id }.toSet().size)
        // First 6 curated seed IDs are preserved
        assertTrue(resolved30.take(6).map { it.id }.containsAll(dailyQuiz.questionIds))
        assertEquals(30, MockTestQuestionResolver.resolveDurationMinutes(dailyQuiz, resolved30.size))
    }

    @Test
    fun resolveQuestionsCapsOnlyWhenDatabaseTrulyHasFewer() {
        val smallPool = samplePool(12)
        val dailyQuiz = MockTestModel(
            id = "test-daily-quiz",
            examId = "rpsc-ras",
            titleEn = "Daily Capsule",
            titleHi = "दैनिक क्विज़",
            category = MockTestCategory.DAILY_QUIZ,
            durationMinutes = 8,
            questionIds = smallPool.take(6).map { it.id },
            sectionLabels = listOf("Daily Mix"),
            markingScheme = MarkingScheme(),
        )

        val resolved = MockTestQuestionResolver.resolveQuestions(dailyQuiz, smallPool, targetCount = 30)
        assertEquals(12, resolved.size)
        assertEquals(12, resolved.map { it.id }.toSet().size)
    }

    @Test
    fun defaultLanguageIsHindiAndExamCatalogCoversMajorRpscRssbExams() {
        val prefs = UserPreferencesModel()
        assertEquals(StudyLanguage.HINDI, prefs.language)
        assertEquals(StudyLanguage.HINDI, StudyLanguage.entries.first())

        val examIds = SeedDataProvider.exams.map { it.id }.toSet()
        listOf(
            "rpsc-ras",
            "rpsc-si",
            "rssb-cet",
            "rssb-cet-12th",
            "raj-patwar",
            "rssb-vdo",
            "reet",
            "raj-3rd-grade",
            "rpsc-2nd-grade",
            "rpsc-lecturer",
            "rssb-jr-accountant",
            "rssb-ldc",
            "rpsc-eo-ro",
            "rssb-forest-guard",
            "raj-police",
            "rssb-ia",
            "rssb-pashu-parichar",
        ).forEach { expected ->
            assertTrue("Missing Rajasthan exam: $expected", expected in examIds)
        }
    }

    @Test
    fun supabaseAuthErrorParserDistinguishesSpecificCauses() {
        val gw = SupabaseGateway(supabaseUrl = "", supabaseAnonKey = "")

        val unconfirmed = gw.parseAuthErrorMessage(
            400,
            """{"code":400,"error_code":"email_not_confirmed","msg":"Email not confirmed"}""",
            isSignUp = false,
        )
        assertTrue(unconfirmed.contains("not verified", ignoreCase = true))

        val badCreds = gw.parseAuthErrorMessage(
            400,
            """{"code":400,"error_code":"invalid_credentials","msg":"Invalid login credentials"}""",
            isSignUp = false,
        )
        assertTrue(badCreds.contains("Incorrect password", ignoreCase = true))

        val providerOff = gw.parseAuthErrorMessage(
            400,
            """{"code":400,"error_code":"validation_failed","msg":"Unsupported provider: provider is not enabled"}""",
            isSignUp = false,
        )
        assertTrue(providerOff.contains("not enabled", ignoreCase = true))

        val exists = gw.parseAuthErrorMessage(
            422,
            """{"code":422,"error_code":"user_already_exists","msg":"User already registered"}""",
            isSignUp = true,
        )
        assertTrue(exists.contains("already exists", ignoreCase = true))
    }
}
