package com.disha.app.domain.scoring

import com.disha.app.domain.model.FlashcardModel
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * SM-2 Spaced Repetition scheduling engine for revision flashcards.
 * Ratings:
 *  - AGAIN (1): reset repetitions, schedule in 1 day (or immediate session retry)
 *  - HARD  (3): slight ease penalty, gentle interval growth
 *  - GOOD  (4): standard interval growth (1 -> 6 -> interval * ease)
 *  - EASY  (5): ease boost, accelerated interval growth
 */
enum class FlashcardRating(val quality: Int, val label: String) {
    AGAIN(1, "Again"),
    HARD(3, "Hard"),
    GOOD(4, "Good"),
    EASY(5, "Easy"),
}

object SpacedRepetitionEngine {
    private const val ONE_DAY_MILLIS = 24L * 60L * 60L * 1000L

    fun review(
        card: FlashcardModel,
        rating: FlashcardRating,
        nowMillis: Long = System.currentTimeMillis(),
    ): FlashcardModel {
        val q = rating.quality
        val newEase = max(
            1.3,
            card.easeFactor + (0.1 - (5 - q) * (0.08 + (5 - q) * 0.02))
        )

        val (newReps, newInterval) = if (q < 3) {
            0 to 1
        } else {
            val reps = card.repetitions + 1
            val interval = when (reps) {
                1 -> if (rating == FlashcardRating.EASY) 3 else 1
                2 -> if (rating == FlashcardRating.HARD) 4 else 6
                else -> {
                    val multiplier = when (rating) {
                        FlashcardRating.HARD -> 1.2
                        FlashcardRating.EASY -> newEase * 1.25
                        else -> newEase
                    }
                    max(1, (card.intervalDays * multiplier).roundToInt())
                }
            }
            reps to interval
        }

        return card.copy(
            easeFactor = (newEase * 100.0).roundToInt() / 100.0,
            intervalDays = newInterval,
            repetitions = newReps,
            nextReviewAtMillis = nowMillis + (newInterval * ONE_DAY_MILLIS),
            lastRating = q,
        )
    }
}
