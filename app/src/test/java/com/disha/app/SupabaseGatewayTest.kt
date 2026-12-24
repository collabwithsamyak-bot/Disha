package com.disha.app

import com.disha.app.data.local.SeedDataProvider
import com.disha.app.data.remote.SupabaseGateway
import com.disha.app.domain.model.TestAttemptResult
import com.disha.app.domain.model.UserPreferencesModel
import com.disha.app.domain.model.UserRole
import com.disha.app.domain.scoring.FlashcardRating
import com.disha.app.domain.scoring.SpacedRepetitionEngine
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SupabaseGatewayTest {

    @Test
    fun `unconfigured supabase gateway operates cleanly in offline Room mode`() = runTest {
        val mockEngine = MockEngine { respond("{}", HttpStatusCode.OK) }
        val gateway = SupabaseGateway(
            supabaseUrl = "",
            supabaseAnonKey = "",
            engine = mockEngine,
        )
        assertFalse(gateway.isSupabaseConfigured)
        assertNull(gateway.buildGoogleOAuthUrl())

        val emailRes = gateway.signInWithEmail("aspirant@rajasthan.in", "secret123", "Aarav")
        assertTrue(emailRes.success)
        assertEquals("Aarav", emailRes.displayName)
        assertEquals(UserRole.STUDENT, emailRes.role)

        val anonRes = gateway.signInAnonymously("Guest")
        assertTrue(anonRes.success)
        assertTrue(anonRes.isAnonymous)

        assertFalse(gateway.syncProfile(UserPreferencesModel()))
        assertTrue(gateway.fetchApprovedPackManifests().isEmpty())
    }

    @Test
    fun `configured supabase gateway handles email auth, admin role claim, PostgREST sync, and R2 manifest fetch`() = runTest {
        val observedPaths = mutableListOf<String>()
        val mockEngine = MockEngine { request ->
            observedPaths += request.url.encodedPath
            assertEquals("anon-test-key", request.headers["apikey"])
            when {
                request.url.encodedPath.endsWith("/auth/v1/token") -> {
                    respond(
                        content = """
                            {
                              "access_token": "jwt-token-xyz",
                              "user": {
                                "id": "user-uuid-123",
                                "email": "editor@disha.app",
                                "is_anonymous": false,
                                "app_metadata": { "role": "admin" },
                                "user_metadata": { "full_name": "Chief Editor" }
                              }
                            }
                        """.trimIndent(),
                        status = HttpStatusCode.OK,
                        headers = headersOf(HttpHeaders.ContentType, "application/json"),
                    )
                }

                request.url.encodedPath.endsWith("/rest/v1/content_pack_manifests") -> {
                    assertTrue(request.url.parameters["approved"] == "eq.true")
                    respond(
                        content = """
                            [
                              {
                                "pack_id": "rpsc-ras-2026-v2",
                                "exam_id": "rpsc-ras",
                                "title": "RPSC RAS 2026 Pack",
                                "description": "Updated R2 pack",
                                "version": 2,
                                "question_count": 250,
                                "note_count": 18,
                                "compressed_size_kb": 420,
                                "sha256_checksum": "abcdef123456",
                                "download_url": "https://packs.disha.app/v1/rpsc-ras-2026-v2.json.gz"
                              }
                            ]
                        """.trimIndent(),
                        status = HttpStatusCode.OK,
                        headers = headersOf(HttpHeaders.ContentType, "application/json"),
                    )
                }

                request.url.encodedPath.contains("/rest/v1/") -> {
                    assertEquals("Bearer jwt-token-xyz", request.headers[HttpHeaders.Authorization])
                    assertEquals("resolution=merge-duplicates", request.headers["Prefer"])
                    respond(
                        content = "[]",
                        status = HttpStatusCode.Created,
                        headers = headersOf(HttpHeaders.ContentType, "application/json"),
                    )
                }

                request.url.encodedPath.endsWith("/auth/v1/logout") -> {
                    respond("", HttpStatusCode.NoContent)
                }

                else -> respond("{}", HttpStatusCode.NotFound)
            }
        }

        val gateway = SupabaseGateway(
            supabaseUrl = "https://demo.supabase.co",
            supabaseAnonKey = "anon-test-key",
            engine = mockEngine,
        )

        assertTrue(gateway.isSupabaseConfigured)
        val oauthUrl = gateway.buildGoogleOAuthUrl()
        assertNotNull(oauthUrl)
        assertTrue(oauthUrl!!.startsWith("https://demo.supabase.co/auth/v1/authorize?provider=google"))

        val auth = gateway.signInWithEmail("editor@disha.app", "strongpass", "Fallback")
        assertTrue(auth.success)
        assertEquals("user-uuid-123", auth.userId)
        assertEquals("Chief Editor", auth.displayName)
        assertEquals(UserRole.ADMIN, auth.role)

        assertTrue(gateway.syncProfile(UserPreferencesModel(displayName = "Chief Editor", email = "editor@disha.app")))

        val attempt = TestAttemptResult(
            attemptId = "att-1",
            testId = "test-ras-full-1",
            testTitle = "RAS Mock 1",
            examId = "rpsc-ras",
            completedAtMillis = 1766500000000L,
            totalQuestions = 10,
            attempted = 8,
            correct = 6,
            incorrect = 2,
            unanswered = 2,
            score = 10.67,
            maxScore = 20.0,
            accuracyPercent = 75.0,
            timeSpentSeconds = 420,
            autoSubmitted = false,
            responses = emptyList(),
        )
        assertTrue(gateway.syncTestAttempt(attempt))
        assertTrue(gateway.syncBookmarks(listOf("q-his-01"), listOf("note-mewar-forts")))

        val reviewedCard = SpacedRepetitionEngine.review(SeedDataProvider.flashcards.first(), FlashcardRating.GOOD)
        assertTrue(gateway.syncFlashcardStates(listOf(reviewedCard)))

        val manifests = gateway.fetchApprovedPackManifests()
        assertEquals(1, manifests.size)
        assertEquals("rpsc-ras-2026-v2", manifests.first().packId)
        assertEquals(250, manifests.first().questionCount)

        gateway.signOut()
        assertEquals("", gateway.activeAccessToken)
        assertTrue(observedPaths.any { it.endsWith("/rest/v1/profiles") })
        assertTrue(observedPaths.any { it.endsWith("/rest/v1/test_attempts") })
        assertTrue(observedPaths.any { it.endsWith("/rest/v1/user_bookmarks") })
        assertTrue(observedPaths.any { it.endsWith("/rest/v1/flashcard_states") })
        assertTrue(observedPaths.any { it.endsWith("/rest/v1/content_pack_manifests") })
    }
}
