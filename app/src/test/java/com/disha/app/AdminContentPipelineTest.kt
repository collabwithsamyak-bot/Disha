package com.disha.app

import com.disha.app.data.remote.AdminContentPipeline
import com.disha.app.domain.model.QuestionApprovalStatus
import com.disha.app.domain.model.UserRole
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class AdminContentPipelineTest {

    private val pipeline = AdminContentPipeline()

    @Test
    fun `students are strictly blocked from content generation and analysis`() {
        try {
            pipeline.generateEditorialDraftsFromSource(
                role = UserRole.STUDENT,
                sourceTitle = "Authorized RPSC Notes",
                sourceExcerpt = "Kalibangan archaeological site in Hanumangarh yielded pre-Harappan ploughed fields.",
                examId = "rpsc-ras",
                subjectId = "raj-history",
                chapterId = "ch-mewar-marwar",
            )
            fail("Students must never be permitted to invoke admin generation pipeline.")
        } catch (expected: IllegalStateException) {
            assertTrue(expected.message!!.contains("Forbidden"))
        }
    }

    @Test
    fun `generated drafts require explicit admin approval before publication`() {
        val drafts = pipeline.generateEditorialDraftsFromSource(
            role = UserRole.ADMIN,
            sourceTitle = "RPSC RAS 2023 Official Paper",
            sourceExcerpt = "Panchayati Raj was inaugurated at Bagdari village in Nagaur district on 2 October 1959.",
            examId = "rpsc-ras",
            subjectId = "polity",
            chapterId = "ch-panchayati-raj",
        )
        assertEquals(2, drafts.size)
        assertTrue(drafts.all { it.status == QuestionApprovalStatus.PENDING_REVIEW })

        val mcqDraft = drafts.first { it.draftType == "MCQ" }
        // Attempt publishing before approval must fail
        try {
            pipeline.convertApprovedDraftToQuestion(UserRole.ADMIN, mcqDraft)
            fail("PENDING_REVIEW drafts must not publish to students.")
        } catch (expected: IllegalStateException) {
            assertTrue(expected.message!!.contains("APPROVED"))
        }

        // After explicit admin approval, conversion succeeds with APPROVED status and deduplication hash
        val approved = mcqDraft.copy(status = QuestionApprovalStatus.APPROVED)
        val publishedQuestion = pipeline.convertApprovedDraftToQuestion(UserRole.ADMIN, approved)
        assertEquals(QuestionApprovalStatus.APPROVED, publishedQuestion.approvalStatus)
        assertTrue(publishedQuestion.contentHash.length == 64)
    }
}
