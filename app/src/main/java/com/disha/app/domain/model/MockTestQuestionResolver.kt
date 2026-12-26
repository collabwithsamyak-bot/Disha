package com.disha.app.domain.model

import kotlin.math.ceil
import kotlin.math.max
import kotlin.random.Random

/**
 * Resolves the exact question list and realistic duration for any mock test or daily quiz.
 *
 * Guarantees:
 * - Strictly serves the exact `requestedCount` selected by the user (e.g., 10 / 20 / 30 / 50 Qs)
 *   whenever the local Room database contains at least that many approved questions.
 * - Never caps a 30-question Daily Quiz at 6 hardcoded starter IDs once full content packs are synced.
 * - Pulls first from the test's curated seed IDs, then prioritizes matching PYQ / exam / balanced
 *   6-pillar Rajasthan GK subjects, and finally tops up from the full question pool with zero duplicates.
 */
object MockTestQuestionResolver {

    fun defaultTargetCount(test: MockTestModel, userDailyTarget: Int): Int {
        val safeDaily = userDailyTarget.coerceIn(10, 50)
        return when (test.category) {
            MockTestCategory.DAILY_QUIZ -> safeDaily
            MockTestCategory.FULL_MOCK -> max(test.questionIds.size, 50)
            MockTestCategory.PYQ_PAPER -> max(test.questionIds.size, 30)
            MockTestCategory.SECTIONAL -> max(test.questionIds.size, 30)
            MockTestCategory.CHAPTER -> max(test.questionIds.size, 20)
        }
    }

    fun resolveQuestions(
        test: MockTestModel,
        allQuestions: List<QuestionModel>,
        targetCount: Int,
        seedSalt: Long = 0L,
    ): List<QuestionModel> {
        if (allQuestions.isEmpty() || targetCount <= 0) return emptyList()
        val effectiveTarget = targetCount.coerceAtMost(allQuestions.size)
        val byId = allQuestions.associateBy { it.id }

        val selected = LinkedHashMap<String, QuestionModel>(effectiveTarget)

        // 1. Start with valid curated question IDs from the test blueprint (up to effectiveTarget)
        for (qid in test.questionIds) {
            if (selected.size >= effectiveTarget) break
            val q = byId[qid]
            if (q != null) {
                selected[q.id] = q
            }
        }

        if (selected.size >= effectiveTarget) {
            return selected.values.toList()
        }

        // 2. Pull remaining questions with deterministic shuffling + balanced pillar diversity
        val remainingPool = allQuestions.filter { it.id !in selected }
        val rng = Random(test.id.hashCode().toLong() * 31L + seedSalt)

        val prioritized = buildList {
            if (test.isPyqPaper) {
                addAll(remainingPool.filter { it.isPyq }.shuffled(rng))
            }
            val examMatched = remainingPool.filter { it.examId == test.examId && (!test.isPyqPaper || !it.isPyq) }
            addAll(interleaveByPillar(examMatched, rng))
            val otherRemaining = remainingPool.filter { it.examId != test.examId && (!test.isPyqPaper || !it.isPyq) }
            addAll(interleaveByPillar(otherRemaining, rng))
        }

        for (q in prioritized) {
            if (selected.size >= effectiveTarget) break
            selected.putIfAbsent(q.id, q)
        }

        return selected.values.toList()
    }

    private fun interleaveByPillar(questions: List<QuestionModel>, rng: Random): List<QuestionModel> {
        if (questions.isEmpty()) return emptyList()
        val buckets = questions
            .groupBy { StudyCurriculumCatalog.pillarIdForQuestion(it) }
            .values
            .map { it.shuffled(rng).iterator() }
            .shuffled(rng)

        val result = ArrayList<QuestionModel>(questions.size)
        var added = true
        while (added) {
            added = false
            for (iter in buckets) {
                if (iter.hasNext()) {
                    result.add(iter.next())
                    added = true
                }
            }
        }
        return result
    }

    /**
     * Scales exam duration proportionally to the resolved question count:
     * - Daily Quiz: ~1.0 min/question (min 5 min)
     * - Full / Sectional / PYQ / Chapter Mock: ~1.2 min/question (RPSC 180 min / 150 Qs pace)
     */
    fun resolveDurationMinutes(test: MockTestModel, resolvedQuestionCount: Int): Int {
        if (resolvedQuestionCount <= 0) return test.durationMinutes.coerceAtLeast(5)
        if (resolvedQuestionCount == test.questionIds.size && test.durationMinutes >= resolvedQuestionCount) {
            return test.durationMinutes
        }
        return when (test.category) {
            MockTestCategory.DAILY_QUIZ -> max(5, resolvedQuestionCount)
            else -> max(5, ceil(resolvedQuestionCount * 1.2).toInt())
        }
    }
}
