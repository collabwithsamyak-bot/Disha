package com.disha.app

import com.disha.app.data.local.SeedDataProvider
import com.disha.app.domain.model.MarkingScheme
import com.disha.app.domain.model.PaletteQuestionState
import com.disha.app.domain.model.QuestionResponseRecord
import com.disha.app.domain.scoring.RpscScoringEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RpscScoringEngineTest {

    @Test
    fun `rpsc marking scheme calculates exact floating point score for fractional negative marks`() {
        val raw = RpscScoringEngine.computeRawScore(correct = 5, incorrect = 1, unanswered = 4)
        // 5 * 2.0 - 1 * (2/3) = 9.333333...
        assertEquals(9.333333, raw, 0.0001)
        assertEquals(9.33, RpscScoringEngine.roundToTwoDecimals(raw), 0.0001)
    }

    @Test
    fun `rpsc marking scheme yields exact integer when wrong count is multiple of three`() {
        val raw = RpscScoringEngine.computeRawScore(correct = 10, incorrect = 3, unanswered = 2)
        // 20.0 - 3 * (2/3) = 18.0
        assertEquals(18.0, raw, 0.000001)
    }

    @Test
    fun `rpsc marking scheme supports negative net score accurately`() {
        val raw = RpscScoringEngine.computeRawScore(correct = 0, incorrect = 2, unanswered = 3)
        assertEquals(-1.33, RpscScoringEngine.roundToTwoDecimals(raw), 0.0001)
    }

    @Test
    fun `reet qualifying scheme applies zero negative marking`() {
        val reetScheme = MarkingScheme(correctMarks = 1.0, negativeMarks = 0.0, unansweredMarks = 0.0)
        val raw = RpscScoringEngine.computeRawScore(correct = 7, incorrect = 5, unanswered = 0, scheme = reetScheme)
        assertEquals(7.0, raw, 0.0001)
    }

    @Test
    fun `evaluateAttempt handles zero attempted without NaN and computes subject and chapter analytics`() {
        val sampleQs = SeedDataProvider.questions.take(4)
        val emptyResult = RpscScoringEngine.evaluateAttempt(
            attemptId = "a0",
            testId = "t0",
            testTitle = "Empty Test",
            examId = "rpsc-ras",
            questions = sampleQs,
            responsesByQuestionId = emptyMap(),
            totalTimeSpentSeconds = 30,
            autoSubmitted = false,
        )
        assertEquals(0.0, emptyResult.score, 0.0001)
        assertEquals(0.0, emptyResult.accuracyPercent, 0.0001)
        assertEquals(4, emptyResult.unanswered)

        val responses = mapOf(
            sampleQs[0].id to QuestionResponseRecord(sampleQs[0].id, sampleQs[0].subjectId, sampleQs[0].chapterId, sampleQs[0].correctIndex, isVisited = true, timeSpentSeconds = 20),
            sampleQs[1].id to QuestionResponseRecord(sampleQs[1].id, sampleQs[1].subjectId, sampleQs[1].chapterId, (sampleQs[1].correctIndex + 1) % 4, isVisited = true, timeSpentSeconds = 25),
            sampleQs[2].id to QuestionResponseRecord(sampleQs[2].id, sampleQs[2].subjectId, sampleQs[2].chapterId, sampleQs[2].correctIndex, isMarkedForReview = true, isVisited = true, timeSpentSeconds = 15),
        )
        val graded = RpscScoringEngine.evaluateAttempt(
            attemptId = "a1",
            testId = "t1",
            testTitle = "RAS Mock",
            examId = "rpsc-ras",
            questions = sampleQs,
            responsesByQuestionId = responses,
            totalTimeSpentSeconds = 60,
            autoSubmitted = true,
        )
        // 2 correct (+4.0), 1 wrong (-0.6667), 1 skipped (0) -> 3.33
        assertEquals(3.33, graded.score, 0.001)
        assertEquals(8.0, graded.maxScore, 0.001)
        assertEquals(66.67, graded.accuracyPercent, 0.01)
        assertTrue(graded.autoSubmitted)

        val subjects = RpscScoringEngine.computeSubjectPerformance(
            attempts = listOf(graded),
            questionsById = sampleQs.associateBy { it.id },
            subjectsById = SeedDataProvider.subjects.associateBy { it.id },
        )
        assertTrue(subjects.isNotEmpty())
        assertEquals(60, subjects.sumOf { it.timeSpentSeconds })
    }

    @Test
    fun `palette state reflects all five CBT question states accurately`() {
        val base = QuestionResponseRecord("q1", "s1", "c1", selectedOptionIndex = null, isMarkedForReview = false, isVisited = false)
        assertEquals(PaletteQuestionState.NOT_VISITED, base.paletteState())
        assertEquals(PaletteQuestionState.NOT_ANSWERED, base.copy(isVisited = true).paletteState())
        assertEquals(PaletteQuestionState.ANSWERED, base.copy(selectedOptionIndex = 2, isVisited = true).paletteState())
        assertEquals(PaletteQuestionState.MARKED_FOR_REVIEW, base.copy(isMarkedForReview = true, isVisited = true).paletteState())
        assertEquals(PaletteQuestionState.ANSWERED_AND_MARKED, base.copy(selectedOptionIndex = 1, isMarkedForReview = true, isVisited = true).paletteState())
    }
}
