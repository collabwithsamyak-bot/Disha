package com.disha.app.domain.scoring

import com.disha.app.domain.model.ChapterModel
import com.disha.app.domain.model.ChapterPerformance
import com.disha.app.domain.model.MarkingScheme
import com.disha.app.domain.model.QuestionModel
import com.disha.app.domain.model.QuestionResponseRecord
import com.disha.app.domain.model.SubjectModel
import com.disha.app.domain.model.SubjectPerformance
import com.disha.app.domain.model.TestAttemptResult
import java.util.Locale
import kotlin.math.roundToLong

/**
 * Pure, deterministic floating-point scoring and performance analytics engine.
 * Preserves RPSC marking scheme (+2.0 correct, -2/3 incorrect, 0.0 unanswered) using Double precision.
 */
object RpscScoringEngine {

    val DEFAULT_RPSC_SCHEME = MarkingScheme(
        correctMarks = 2.0,
        negativeMarks = 2.0 / 3.0,
        unansweredMarks = 0.0,
    )

    fun evaluateAttempt(
        attemptId: String,
        testId: String,
        testTitle: String,
        examId: String,
        questions: List<QuestionModel>,
        responsesByQuestionId: Map<String, QuestionResponseRecord>,
        scheme: MarkingScheme = DEFAULT_RPSC_SCHEME,
        totalTimeSpentSeconds: Int,
        autoSubmitted: Boolean,
        completedAtMillis: Long = System.currentTimeMillis(),
    ): TestAttemptResult {
        var correct = 0
        var incorrect = 0
        var unanswered = 0

        val normalizedResponses = questions.map { q ->
            val rec = responsesByQuestionId[q.id] ?: QuestionResponseRecord(
                questionId = q.id,
                subjectId = q.subjectId,
                chapterId = q.chapterId,
                selectedOptionIndex = null,
            )
            when (rec.selectedOptionIndex) {
                null -> unanswered++
                q.correctIndex -> correct++
                else -> incorrect++
            }
            rec
        }

        val attempted = correct + incorrect
        val rawScore = (correct * scheme.correctMarks) -
            (incorrect * scheme.negativeMarks) +
            (unanswered * scheme.unansweredMarks)
        val maxScore = questions.size * scheme.correctMarks
        val accuracy = if (attempted == 0) 0.0 else (correct.toDouble() / attempted.toDouble()) * 100.0

        return TestAttemptResult(
            attemptId = attemptId,
            testId = testId,
            testTitle = testTitle,
            examId = examId,
            completedAtMillis = completedAtMillis,
            totalQuestions = questions.size,
            attempted = attempted,
            correct = correct,
            incorrect = incorrect,
            unanswered = unanswered,
            score = roundToTwoDecimals(rawScore),
            maxScore = roundToTwoDecimals(maxScore),
            accuracyPercent = roundToTwoDecimals(accuracy),
            timeSpentSeconds = totalTimeSpentSeconds.coerceAtLeast(0),
            autoSubmitted = autoSubmitted,
            responses = normalizedResponses,
        )
    }

    fun computeRawScore(
        correct: Int,
        incorrect: Int,
        unanswered: Int = 0,
        scheme: MarkingScheme = DEFAULT_RPSC_SCHEME,
    ): Double {
        return (correct * scheme.correctMarks) -
            (incorrect * scheme.negativeMarks) +
            (unanswered * scheme.unansweredMarks)
    }

    fun computeSubjectPerformance(
        attempts: List<TestAttemptResult>,
        questionsById: Map<String, QuestionModel>,
        subjectsById: Map<String, SubjectModel>,
        scheme: MarkingScheme = DEFAULT_RPSC_SCHEME,
    ): List<SubjectPerformance> {
        val grouped = attempts.flatMap { it.responses }.groupBy { it.subjectId }
        return grouped.mapNotNull { (subjectId, records) ->
            val subject = subjectsById[subjectId] ?: return@mapNotNull null
            var correct = 0
            var incorrect = 0
            var timeSpent = 0
            records.forEach { rec ->
                timeSpent += rec.timeSpentSeconds
                val q = questionsById[rec.questionId] ?: return@forEach
                when (rec.selectedOptionIndex) {
                    null -> Unit
                    q.correctIndex -> correct++
                    else -> incorrect++
                }
            }
            val attempted = correct + incorrect
            val score = computeRawScore(correct, incorrect, records.size - attempted, scheme)
            val maxScore = records.size * scheme.correctMarks
            val accuracy = if (attempted == 0) 0.0 else (correct.toDouble() / attempted.toDouble()) * 100.0
            SubjectPerformance(
                subjectId = subjectId,
                subjectName = subject.nameEn,
                totalQuestions = records.size,
                attempted = attempted,
                correct = correct,
                incorrect = incorrect,
                score = roundToTwoDecimals(score),
                maxScore = roundToTwoDecimals(maxScore),
                accuracyPercent = roundToTwoDecimals(accuracy),
                timeSpentSeconds = timeSpent,
            )
        }.sortedByDescending { it.attempted }
    }

    fun computeChapterPerformance(
        attempts: List<TestAttemptResult>,
        questionsById: Map<String, QuestionModel>,
        chaptersById: Map<String, ChapterModel>,
    ): List<ChapterPerformance> {
        val grouped = attempts.flatMap { it.responses }.groupBy { it.chapterId }
        return grouped.mapNotNull { (chapterId, records) ->
            val chapter = chaptersById[chapterId] ?: return@mapNotNull null
            var correct = 0
            var attempted = 0
            records.forEach { rec ->
                val q = questionsById[rec.questionId] ?: return@forEach
                if (rec.selectedOptionIndex != null) {
                    attempted++
                    if (rec.selectedOptionIndex == q.correctIndex) correct++
                }
            }
            if (attempted == 0) return@mapNotNull null
            ChapterPerformance(
                chapterId = chapterId,
                chapterName = chapter.nameEn,
                subjectId = chapter.subjectId,
                attempted = attempted,
                correct = correct,
                accuracyPercent = roundToTwoDecimals((correct.toDouble() / attempted.toDouble()) * 100.0),
            )
        }.sortedBy { it.accuracyPercent }
    }

    fun formatScore(score: Double): String = String.format(Locale.US, "%.2f", score)

    fun roundToTwoDecimals(value: Double): Double = (value * 100.0).roundToLong() / 100.0
}
