package com.disha.app

import com.disha.app.domain.model.FlashcardModel
import com.disha.app.domain.scoring.FlashcardRating
import com.disha.app.domain.scoring.SpacedRepetitionEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SpacedRepetitionEngineTest {

    private fun sampleCard() = FlashcardModel(
        id = "fc-test",
        examId = "rpsc-ras",
        subjectId = "raj-history",
        chapterId = "ch-mewar-marwar",
        frontEn = "Front",
        frontHi = "अग्र",
        backEn = "Back",
        backHi = "उत्तर",
    )

    @Test
    fun `good ratings grow intervals from 1 to 6 to ease-multiplied days`() {
        val t0 = 1_000_000L
        val r1 = SpacedRepetitionEngine.review(sampleCard(), FlashcardRating.GOOD, t0)
        assertEquals(1, r1.repetitions)
        assertEquals(1, r1.intervalDays)

        val r2 = SpacedRepetitionEngine.review(r1, FlashcardRating.GOOD, t0)
        assertEquals(2, r2.repetitions)
        assertEquals(6, r2.intervalDays)

        val r3 = SpacedRepetitionEngine.review(r2, FlashcardRating.GOOD, t0)
        assertEquals(3, r3.repetitions)
        assertTrue(r3.intervalDays >= 12)
        assertTrue(r3.nextReviewAtMillis > t0)
    }

    @Test
    fun `again rating resets repetitions and respects minimum ease floor`() {
        var card = sampleCard().copy(repetitions = 4, intervalDays = 20, easeFactor = 1.4)
        repeat(5) {
            card = SpacedRepetitionEngine.review(card, FlashcardRating.AGAIN, 1_000_000L)
        }
        assertEquals(0, card.repetitions)
        assertEquals(1, card.intervalDays)
        assertTrue(card.easeFactor >= 1.3)
    }
}
