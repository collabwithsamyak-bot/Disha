package com.disha.app.data.remote

import com.disha.app.BuildConfig
import com.disha.app.domain.model.ContentPackModel
import com.disha.app.domain.model.FlashcardModel
import com.disha.app.domain.model.TestAttemptResult
import com.disha.app.domain.model.UserPreferencesModel
import com.disha.app.domain.model.UserRole
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.android.Android
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive
import java.net.URLEncoder
import java.util.UUID

data class AuthSessionResult(
    val success: Boolean,
    val userId: String,
    val displayName: String,
    val email: String,
    val role: UserRole,
    val isAnonymous: Boolean,
    val message: String,
)

@Serializable
private data class EmailPasswordRequest(
    val email: String,
    val password: String,
)

@Serializable
private data class SupabaseAuthResponse(
    @SerialName("access_token") val accessToken: String = "",
    val user: SupabaseUserDto? = null,
)

@Serializable
private data class SupabaseUserDto(
    val id: String = "",
    val email: String? = null,
    @SerialName("is_anonymous") val isAnonymous: Boolean = false,
    @SerialName("app_metadata") val appMetadata: JsonObject? = null,
    @SerialName("user_metadata") val userMetadata: JsonObject? = null,
)

@Serializable
private data class SupabaseProfileRow(
    @SerialName("user_id") val userId: String,
    @SerialName("display_name") val displayName: String,
    val email: String,
    @SerialName("selected_exam_id") val selectedExamId: String,
    val language: String,
    @SerialName("theme_mode") val themeMode: String,
    @SerialName("daily_question_target") val dailyQuestionTarget: Int,
    @SerialName("daily_flashcard_target") val dailyFlashcardTarget: Int,
    @SerialName("current_streak_days") val currentStreakDays: Int,
    @SerialName("last_active_date_iso") val lastActiveDateIso: String,
)

@Serializable
private data class SupabaseAttemptRow(
    @SerialName("attempt_id") val attemptId: String,
    @SerialName("user_id") val userId: String,
    @SerialName("test_id") val testId: String,
    @SerialName("test_title") val testTitle: String,
    @SerialName("exam_id") val examId: String,
    @SerialName("completed_at_millis") val completedAtMillis: Long,
    @SerialName("total_questions") val totalQuestions: Int,
    val attempted: Int,
    val correct: Int,
    val incorrect: Int,
    val unanswered: Int,
    val score: Double,
    @SerialName("max_score") val maxScore: Double,
    @SerialName("accuracy_percent") val accuracyPercent: Double,
    @SerialName("time_spent_seconds") val timeSpentSeconds: Int,
    @SerialName("auto_submitted") val autoSubmitted: Boolean,
)

@Serializable
private data class SupabaseBookmarkRow(
    @SerialName("user_id") val userId: String,
    @SerialName("item_type") val itemType: String,
    @SerialName("item_id") val itemId: String,
)

@Serializable
private data class SupabaseFlashcardStateRow(
    @SerialName("user_id") val userId: String,
    @SerialName("flashcard_id") val flashcardId: String,
    @SerialName("ease_factor") val easeFactor: Double,
    @SerialName("interval_days") val intervalDays: Int,
    val repetitions: Int,
    @SerialName("next_review_at_millis") val nextReviewAtMillis: Long,
    @SerialName("last_rating") val lastRating: Int,
)

@Serializable
private data class SupabasePackManifestRow(
    @SerialName("pack_id") val packId: String,
    @SerialName("exam_id") val examId: String,
    val title: String,
    val description: String,
    val version: Int = 1,
    @SerialName("question_count") val questionCount: Int = 0,
    @SerialName("note_count") val noteCount: Int = 0,
    @SerialName("compressed_size_kb") val compressedSizeKb: Int = 0,
    @SerialName("sha256_checksum") val sha256Checksum: String,
    @SerialName("download_url") val downloadUrl: String,
)

/**
 * Clean Ktor-based Supabase Auth + PostgREST gateway.
 * - Reads SUPABASE_URL and SUPABASE_ANON_KEY from BuildConfig (loaded from local.properties / CI secrets).
 * - Works seamlessly offline when credentials are omitted, falling back to local Room study profiles.
 * - Syncs profiles, test attempts, bookmarks, SM-2 flashcard states, and approved Cloudflare R2 pack manifests.
 */
class SupabaseGateway(
    private val supabaseUrl: String = BuildConfig.SUPABASE_URL.trim().trimEnd('/'),
    private val supabaseAnonKey: String = BuildConfig.SUPABASE_ANON_KEY.trim(),
    engine: HttpClientEngine = Android.create(),
) {
    private val jsonConfig = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private val client: HttpClient = HttpClient(engine) {
        install(ContentNegotiation) {
            json(jsonConfig)
        }
    }

    @Volatile
    var activeUserId: String = ""
        private set

    @Volatile
    var activeAccessToken: String = ""
        private set

    val isSupabaseConfigured: Boolean
        get() = supabaseUrl.isNotBlank() && supabaseAnonKey.isNotBlank()

    fun restoreSession(userId: String, accessToken: String = "") {
        activeUserId = userId
        activeAccessToken = accessToken
    }

    fun buildGoogleOAuthUrl(redirectTo: String = "com.disha.app://auth-callback"): String? {
        if (!isSupabaseConfigured) return null
        val encoded = URLEncoder.encode(redirectTo, Charsets.UTF_8.name())
        return "$supabaseUrl/auth/v1/authorize?provider=google&redirect_to=$encoded"
    }

    suspend fun signInWithEmail(
        email: String,
        password: String,
        displayNameFallback: String,
    ): AuthSessionResult {
        val cleanEmail = email.trim().lowercase()
        if (cleanEmail.isBlank() || !cleanEmail.contains("@")) {
            return AuthSessionResult(false, "", "", "", UserRole.STUDENT, false, "Enter a valid email address.")
        }
        if (password.length < 6) {
            return AuthSessionResult(false, "", "", "", UserRole.STUDENT, false, "Password must be at least 6 characters.")
        }

        val fallbackName = displayNameFallback.ifBlank {
            cleanEmail.substringBefore("@").replaceFirstChar { it.uppercase() }
        }

        if (!isSupabaseConfigured) {
            val localUid = "local-${cleanEmail.hashCode().toUInt().toString(16)}"
            activeUserId = localUid
            activeAccessToken = ""
            return AuthSessionResult(
                success = true,
                userId = localUid,
                displayName = fallbackName,
                email = cleanEmail,
                role = UserRole.STUDENT,
                isAnonymous = false,
                message = "Signed in locally (offline Room profile). Add SUPABASE_URL & SUPABASE_ANON_KEY in local.properties for cloud sync.",
            )
        }

        return try {
            val response = client.post("$supabaseUrl/auth/v1/token?grant_type=password") {
                header("apikey", supabaseAnonKey)
                contentType(ContentType.Application.Json)
                setBody(EmailPasswordRequest(cleanEmail, password))
            }
            if (!response.status.isSuccess()) {
                return AuthSessionResult(
                    success = false,
                    userId = "",
                    displayName = "",
                    email = "",
                    role = UserRole.STUDENT,
                    isAnonymous = false,
                    message = "Supabase sign-in failed (HTTP ${response.status.value}). Verify credentials or register first.",
                )
            }
            val body = response.body<SupabaseAuthResponse>()
            val user = body.user
            val uid = user?.id.orEmpty()
            val roleStr = user?.appMetadata?.get("role")?.jsonPrimitive?.contentOrNull
            val role = if (roleStr.equals("admin", ignoreCase = true)) UserRole.ADMIN else UserRole.STUDENT
            val name = user?.userMetadata?.get("full_name")?.jsonPrimitive?.contentOrNull
                ?: user?.userMetadata?.get("display_name")?.jsonPrimitive?.contentOrNull
                ?: fallbackName

            activeUserId = uid
            activeAccessToken = body.accessToken
            AuthSessionResult(
                success = true,
                userId = uid,
                displayName = name,
                email = user?.email ?: cleanEmail,
                role = role,
                isAnonymous = user?.isAnonymous == true,
                message = "Signed in with Supabase.",
            )
        } catch (t: Throwable) {
            AuthSessionResult(
                success = false,
                userId = "",
                displayName = "",
                email = "",
                role = UserRole.STUDENT,
                isAnonymous = false,
                message = "Network error during Supabase sign-in: ${t.message ?: "offline"}",
            )
        }
    }

    suspend fun signInAnonymously(displayName: String = "Aspirant"): AuthSessionResult {
        val cleanName = displayName.ifBlank { "Aspirant" }
        if (!isSupabaseConfigured) {
            val localUid = "anon-${UUID.randomUUID().toString().take(8)}"
            activeUserId = localUid
            activeAccessToken = ""
            return AuthSessionResult(
                success = true,
                userId = localUid,
                displayName = cleanName,
                email = "",
                role = UserRole.STUDENT,
                isAnonymous = true,
                message = "Anonymous offline study session started.",
            )
        }

        return try {
            val response = client.post("$supabaseUrl/auth/v1/signup") {
                header("apikey", supabaseAnonKey)
                contentType(ContentType.Application.Json)
                setBody(emptyMap<String, String>())
            }
            if (!response.status.isSuccess()) {
                return AuthSessionResult(
                    success = false,
                    userId = "",
                    displayName = "",
                    email = "",
                    role = UserRole.STUDENT,
                    isAnonymous = true,
                    message = "Supabase anonymous sign-in failed (HTTP ${response.status.value}).",
                )
            }
            val body = response.body<SupabaseAuthResponse>()
            val uid = body.user?.id.orEmpty()
            activeUserId = uid
            activeAccessToken = body.accessToken
            AuthSessionResult(
                success = true,
                userId = uid,
                displayName = cleanName,
                email = "",
                role = UserRole.STUDENT,
                isAnonymous = true,
                message = "Signed in anonymously with Supabase.",
            )
        } catch (t: Throwable) {
            AuthSessionResult(
                success = false,
                userId = "",
                displayName = "",
                email = "",
                role = UserRole.STUDENT,
                isAnonymous = true,
                message = "Anonymous sign-in unavailable offline: ${t.message ?: "offline"}",
            )
        }
    }

    suspend fun signOut() {
        val token = activeAccessToken
        activeUserId = ""
        activeAccessToken = ""
        if (isSupabaseConfigured && token.isNotBlank()) {
            runCatching {
                client.post("$supabaseUrl/auth/v1/logout") {
                    header("apikey", supabaseAnonKey)
                    header(HttpHeaders.Authorization, "Bearer $token")
                }
            }
        }
    }

    private fun authBearerOrAnon(): String =
        if (activeAccessToken.isNotBlank()) "Bearer $activeAccessToken" else "Bearer $supabaseAnonKey"

    suspend fun syncProfile(prefs: UserPreferencesModel): Boolean {
        if (!isSupabaseConfigured || activeUserId.isBlank() || activeAccessToken.isBlank()) return false
        return runCatching {
            val row = SupabaseProfileRow(
                userId = activeUserId,
                displayName = prefs.displayName,
                email = prefs.email,
                selectedExamId = prefs.selectedExamId,
                language = prefs.language.name,
                themeMode = prefs.themeMode.name,
                dailyQuestionTarget = prefs.dailyQuestionTarget,
                dailyFlashcardTarget = prefs.dailyFlashcardTarget,
                currentStreakDays = prefs.currentStreakDays,
                lastActiveDateIso = prefs.lastActiveDateIso,
            )
            val response = client.post("$supabaseUrl/rest/v1/profiles") {
                header("apikey", supabaseAnonKey)
                header(HttpHeaders.Authorization, authBearerOrAnon())
                header("Prefer", "resolution=merge-duplicates")
                contentType(ContentType.Application.Json)
                setBody(row)
            }
            response.status.isSuccess()
        }.getOrDefault(false)
    }

    suspend fun syncTestAttempt(attempt: TestAttemptResult): Boolean {
        if (!isSupabaseConfigured || activeUserId.isBlank() || activeAccessToken.isBlank()) return false
        return runCatching {
            val row = SupabaseAttemptRow(
                attemptId = attempt.attemptId,
                userId = activeUserId,
                testId = attempt.testId,
                testTitle = attempt.testTitle,
                examId = attempt.examId,
                completedAtMillis = attempt.completedAtMillis,
                totalQuestions = attempt.totalQuestions,
                attempted = attempt.attempted,
                correct = attempt.correct,
                incorrect = attempt.incorrect,
                unanswered = attempt.unanswered,
                score = attempt.score,
                maxScore = attempt.maxScore,
                accuracyPercent = attempt.accuracyPercent,
                timeSpentSeconds = attempt.timeSpentSeconds,
                autoSubmitted = attempt.autoSubmitted,
            )
            val response = client.post("$supabaseUrl/rest/v1/test_attempts") {
                header("apikey", supabaseAnonKey)
                header(HttpHeaders.Authorization, authBearerOrAnon())
                header("Prefer", "resolution=merge-duplicates")
                contentType(ContentType.Application.Json)
                setBody(row)
            }
            response.status.isSuccess()
        }.getOrDefault(false)
    }

    suspend fun syncBookmarks(
        bookmarkedQuestionIds: List<String>,
        bookmarkedNoteIds: List<String>,
    ): Boolean {
        if (!isSupabaseConfigured || activeUserId.isBlank() || activeAccessToken.isBlank()) return false
        val rows = bookmarkedQuestionIds.map { SupabaseBookmarkRow(activeUserId, "QUESTION", it) } +
            bookmarkedNoteIds.map { SupabaseBookmarkRow(activeUserId, "NOTE", it) }
        if (rows.isEmpty()) return true
        return runCatching {
            val response = client.post("$supabaseUrl/rest/v1/user_bookmarks") {
                header("apikey", supabaseAnonKey)
                header(HttpHeaders.Authorization, authBearerOrAnon())
                header("Prefer", "resolution=merge-duplicates")
                contentType(ContentType.Application.Json)
                setBody(rows)
            }
            response.status.isSuccess()
        }.getOrDefault(false)
    }

    suspend fun syncFlashcardStates(cards: List<FlashcardModel>): Boolean {
        if (!isSupabaseConfigured || activeUserId.isBlank() || activeAccessToken.isBlank()) return false
        val reviewed = cards.filter { it.lastRating > 0 || it.repetitions > 0 }
        if (reviewed.isEmpty()) return true
        return runCatching {
            val rows = reviewed.map { card ->
                SupabaseFlashcardStateRow(
                    userId = activeUserId,
                    flashcardId = card.id,
                    easeFactor = card.easeFactor,
                    intervalDays = card.intervalDays,
                    repetitions = card.repetitions,
                    nextReviewAtMillis = card.nextReviewAtMillis,
                    lastRating = card.lastRating,
                )
            }
            val response = client.post("$supabaseUrl/rest/v1/flashcard_states") {
                header("apikey", supabaseAnonKey)
                header(HttpHeaders.Authorization, authBearerOrAnon())
                header("Prefer", "resolution=merge-duplicates")
                contentType(ContentType.Application.Json)
                setBody(rows)
            }
            response.status.isSuccess()
        }.getOrDefault(false)
    }

    suspend fun fetchApprovedPackManifests(): List<ContentPackModel> {
        if (!isSupabaseConfigured) return emptyList()
        return runCatching {
            val response = client.get("$supabaseUrl/rest/v1/content_pack_manifests?approved=eq.true&select=*") {
                header("apikey", supabaseAnonKey)
                header(HttpHeaders.Authorization, authBearerOrAnon())
            }
            if (!response.status.isSuccess()) return@runCatching emptyList()
            response.body<List<SupabasePackManifestRow>>().map { row ->
                ContentPackModel(
                    packId = row.packId,
                    examId = row.examId,
                    title = row.title,
                    description = row.description,
                    version = row.version,
                    questionCount = row.questionCount,
                    noteCount = row.noteCount,
                    compressedSizeKb = row.compressedSizeKb,
                    sha256Checksum = row.sha256Checksum,
                    downloadUrl = row.downloadUrl,
                    isDownloaded = false,
                    isVerified = false,
                )
            }
        }.getOrDefault(emptyList())
    }
}
