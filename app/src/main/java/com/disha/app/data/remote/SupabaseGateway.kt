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
import io.ktor.client.statement.bodyAsText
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
    val accessToken: String = "",
    val refreshToken: String = "",
)

@Serializable
private data class EmailPasswordRequest(
    val email: String,
    val password: String,
)

@Serializable
private data class EmailSignUpRequest(
    val email: String,
    val password: String,
    val data: Map<String, String> = emptyMap(),
)

@Serializable
private data class RefreshTokenRequest(
    @SerialName("refresh_token") val refreshToken: String,
)

@Serializable
private data class SupabaseAuthResponse(
    @SerialName("access_token") val accessToken: String = "",
    @SerialName("refresh_token") val refreshToken: String = "",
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
private data class SupabaseAuthErrorDto(
    val code: Int? = null,
    @SerialName("error_code") val errorCode: String? = null,
    val msg: String? = null,
    val message: String? = null,
    val error: String? = null,
    @SerialName("error_description") val errorDescription: String? = null,
)

@Serializable
private data class SupabaseAuthSettingsDto(
    val external: Map<String, Boolean> = emptyMap(),
)

@Serializable
private data class ResendConfirmationRequest(
    val type: String = "signup",
    val email: String,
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
 * - Supports Email Sign-In, Email Sign-Up, Google OAuth deep-link callback, and refresh-token session persistence.
 * - Syncs profiles, test attempts, bookmarks, SM-2 flashcard states, and approved Cloudflare Edge pack manifests.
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

    @Volatile
    var activeRefreshToken: String = ""
        private set

    val isSupabaseConfigured: Boolean
        get() = supabaseUrl.isNotBlank() && supabaseAnonKey.isNotBlank()

    fun restoreSession(userId: String, accessToken: String = "", refreshToken: String = "") {
        activeUserId = userId
        activeAccessToken = accessToken
        activeRefreshToken = refreshToken
    }

    fun buildGoogleOAuthUrl(redirectTo: String = "com.disha.app://auth-callback"): String? {
        if (!isSupabaseConfigured) return null
        val encoded = URLEncoder.encode(redirectTo, Charsets.UTF_8.name())
        return "$supabaseUrl/auth/v1/authorize?provider=google&redirect_to=$encoded"
    }

    /**
     * Pre-flight check against Supabase Auth settings so users are never dumped into a raw
     * Chrome JSON error (`Unsupported provider: provider is not enabled`) when Google OAuth is off.
     */
    suspend fun checkGoogleProviderEnabled(): Pair<Boolean, String?> {
        if (!isSupabaseConfigured) {
            return false to "Google Sign-In is unavailable in offline mode. Please use Email Sign-In."
        }
        return try {
            val response = client.get("$supabaseUrl/auth/v1/settings") {
                header("apikey", supabaseAnonKey)
            }
            if (!response.status.isSuccess()) {
                return true to null
            }
            val raw = response.bodyAsText()
            val settings = runCatching { jsonConfig.decodeFromString<SupabaseAuthSettingsDto>(raw) }.getOrNull()
            val googleEnabled = settings?.external?.get("google")
            if (googleEnabled == false) {
                false to "Google Sign-In is being configured on the server. Please continue with Email Sign-In below."
            } else {
                true to null
            }
        } catch (_: Throwable) {
            true to null
        }
    }

    suspend fun resendConfirmationEmail(email: String): AuthSessionResult {
        val cleanEmail = email.trim().lowercase()
        if (cleanEmail.isBlank() || !cleanEmail.contains("@")) {
            return AuthSessionResult(false, "", "", "", UserRole.STUDENT, false, "Enter your email address first.")
        }
        if (!isSupabaseConfigured) {
            return AuthSessionResult(false, "", "", "", UserRole.STUDENT, false, "Cloud auth is not configured.")
        }
        return try {
            val response = client.post("$supabaseUrl/auth/v1/resend") {
                header("apikey", supabaseAnonKey)
                contentType(ContentType.Application.Json)
                setBody(ResendConfirmationRequest(type = "signup", email = cleanEmail))
            }
            if (!response.status.isSuccess()) {
                val raw = runCatching { response.bodyAsText() }.getOrDefault("")
                return AuthSessionResult(
                    success = false,
                    userId = "",
                    displayName = "",
                    email = cleanEmail,
                    role = UserRole.STUDENT,
                    isAnonymous = false,
                    message = parseAuthErrorMessage(response.status.value, raw, isSignUp = false),
                )
            }
            AuthSessionResult(
                success = true,
                userId = "",
                displayName = "",
                email = cleanEmail,
                role = UserRole.STUDENT,
                isAnonymous = false,
                message = "Verification email resent to $cleanEmail. Check your inbox (and Spam), then tap Sign In.",
            )
        } catch (t: Throwable) {
            AuthSessionResult(false, "", "", cleanEmail, UserRole.STUDENT, false, "Network error: ${t.message ?: "offline"}")
        }
    }

    internal fun parseAuthErrorMessage(statusCode: Int, rawBody: String, isSignUp: Boolean): String {
        val parsed = runCatching { jsonConfig.decodeFromString<SupabaseAuthErrorDto>(rawBody) }.getOrNull()
        val code = parsed?.errorCode?.lowercase().orEmpty()
        val msg = listOfNotNull(parsed?.msg, parsed?.errorDescription, parsed?.message, parsed?.error)
            .firstOrNull { it.isNotBlank() }
            .orEmpty()
        val lowerMsg = msg.lowercase()

        return when {
            code == "email_not_confirmed" || lowerMsg.contains("email not confirmed") ->
                "Your email is not verified yet. Open the confirmation link in your inbox (or Spam folder), then tap Sign In."
            code == "invalid_credentials" || lowerMsg.contains("invalid login credentials") ->
                "Incorrect password, or no account exists for this email yet. Double-check your password or tap 'Create Account'."
            code == "user_not_found" || lowerMsg.contains("user not found") ->
                "No account exists with this email. Tap 'Create Account' to register."
            code == "user_already_exists" || code == "email_exists" || lowerMsg.contains("already registered") || lowerMsg.contains("already exists") ->
                "An account with this email already exists. Switch to 'Sign In' instead."
            code == "weak_password" || lowerMsg.contains("password should be at least") ->
                "Password is too weak. Please use at least 6 characters."
            code == "over_email_send_rate_limit" || code == "over_request_rate_limit" || statusCode == 429 ->
                "Too many attempts right now. Please wait a minute and try again."
            code == "provider_disabled" || lowerMsg.contains("unsupported provider") || lowerMsg.contains("provider is not enabled") ->
                "This sign-in provider is not enabled on the server yet. Please use Email Sign-In."
            code == "signup_disabled" ->
                "New sign-ups are temporarily disabled on the server."
            msg.isNotBlank() ->
                msg
            isSignUp ->
                "Sign-up failed (HTTP $statusCode). If you already registered, switch to 'Sign In'."
            else ->
                "Sign-in failed (HTTP $statusCode). Check your email/password or create an account."
        }
    }

    private fun extractUserResult(
        user: SupabaseUserDto?,
        accessToken: String,
        refreshToken: String,
        emailFallback: String,
        nameFallback: String,
        message: String,
    ): AuthSessionResult {
        val uid = user?.id.orEmpty()
        val roleStr = user?.appMetadata?.get("role")?.jsonPrimitive?.contentOrNull
        val role = if (roleStr.equals("admin", ignoreCase = true)) UserRole.ADMIN else UserRole.STUDENT
        val name = user?.userMetadata?.get("full_name")?.jsonPrimitive?.contentOrNull
            ?: user?.userMetadata?.get("display_name")?.jsonPrimitive?.contentOrNull
            ?: user?.userMetadata?.get("name")?.jsonPrimitive?.contentOrNull
            ?: nameFallback

        activeUserId = uid
        activeAccessToken = accessToken
        if (refreshToken.isNotBlank()) activeRefreshToken = refreshToken
        return AuthSessionResult(
            success = true,
            userId = uid,
            displayName = name,
            email = user?.email ?: emailFallback,
            role = role,
            isAnonymous = user?.isAnonymous == true,
            message = message,
            accessToken = accessToken,
            refreshToken = refreshToken,
        )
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
            activeRefreshToken = ""
            return AuthSessionResult(
                success = true,
                userId = localUid,
                displayName = fallbackName,
                email = cleanEmail,
                role = UserRole.STUDENT,
                isAnonymous = false,
                message = "Signed in locally (offline Room profile).",
            )
        }

        return try {
            val response = client.post("$supabaseUrl/auth/v1/token?grant_type=password") {
                header("apikey", supabaseAnonKey)
                contentType(ContentType.Application.Json)
                setBody(EmailPasswordRequest(cleanEmail, password))
            }
            if (!response.status.isSuccess()) {
                val rawBody = runCatching { response.bodyAsText() }.getOrDefault("")
                return AuthSessionResult(
                    success = false,
                    userId = "",
                    displayName = "",
                    email = "",
                    role = UserRole.STUDENT,
                    isAnonymous = false,
                    message = parseAuthErrorMessage(response.status.value, rawBody, isSignUp = false),
                )
            }
            val body = response.body<SupabaseAuthResponse>()
            extractUserResult(
                user = body.user,
                accessToken = body.accessToken,
                refreshToken = body.refreshToken,
                emailFallback = cleanEmail,
                nameFallback = fallbackName,
                message = "Welcome back! Syncing your study progress…",
            )
        } catch (t: Throwable) {
            AuthSessionResult(
                success = false,
                userId = "",
                displayName = "",
                email = "",
                role = UserRole.STUDENT,
                isAnonymous = false,
                message = "Network error during sign-in: ${t.message ?: "offline"}",
            )
        }
    }

    suspend fun signUpWithEmail(
        email: String,
        password: String,
        displayName: String,
    ): AuthSessionResult {
        val cleanEmail = email.trim().lowercase()
        if (cleanEmail.isBlank() || !cleanEmail.contains("@")) {
            return AuthSessionResult(false, "", "", "", UserRole.STUDENT, false, "Enter a valid email address.")
        }
        if (password.length < 6) {
            return AuthSessionResult(false, "", "", "", UserRole.STUDENT, false, "Password must be at least 6 characters.")
        }

        val cleanName = displayName.trim().ifBlank {
            cleanEmail.substringBefore("@").replaceFirstChar { it.uppercase() }
        }

        if (!isSupabaseConfigured) {
            val localUid = "local-${cleanEmail.hashCode().toUInt().toString(16)}"
            activeUserId = localUid
            activeAccessToken = ""
            activeRefreshToken = ""
            return AuthSessionResult(
                success = true,
                userId = localUid,
                displayName = cleanName,
                email = cleanEmail,
                role = UserRole.STUDENT,
                isAnonymous = false,
                message = "Account created locally (offline mode).",
            )
        }

        return try {
            val response = client.post("$supabaseUrl/auth/v1/signup") {
                header("apikey", supabaseAnonKey)
                contentType(ContentType.Application.Json)
                setBody(EmailSignUpRequest(cleanEmail, password, mapOf("full_name" to cleanName)))
            }
            if (!response.status.isSuccess()) {
                val rawBody = runCatching { response.bodyAsText() }.getOrDefault("")
                return AuthSessionResult(
                    success = false,
                    userId = "",
                    displayName = "",
                    email = "",
                    role = UserRole.STUDENT,
                    isAnonymous = false,
                    message = parseAuthErrorMessage(response.status.value, rawBody, isSignUp = true),
                )
            }
            val body = response.body<SupabaseAuthResponse>()
            if (body.accessToken.isBlank() && body.user != null) {
                return AuthSessionResult(
                    success = false,
                    userId = body.user.id,
                    displayName = cleanName,
                    email = cleanEmail,
                    role = UserRole.STUDENT,
                    isAnonymous = false,
                    message = "Account created! Check your inbox (and Spam folder) for the verification link, then tap Sign In.",
                )
            }
            extractUserResult(
                user = body.user,
                accessToken = body.accessToken,
                refreshToken = body.refreshToken,
                emailFallback = cleanEmail,
                nameFallback = cleanName,
                message = "Account created! Syncing your Disha notebook…",
            )
        } catch (t: Throwable) {
            AuthSessionResult(
                success = false,
                userId = "",
                displayName = "",
                email = "",
                role = UserRole.STUDENT,
                isAnonymous = false,
                message = "Network error during sign-up: ${t.message ?: "offline"}",
            )
        }
    }

    suspend fun refreshSession(refreshToken: String = activeRefreshToken): AuthSessionResult? {
        if (!isSupabaseConfigured || refreshToken.isBlank()) return null
        return runCatching {
            val response = client.post("$supabaseUrl/auth/v1/token?grant_type=refresh_token") {
                header("apikey", supabaseAnonKey)
                contentType(ContentType.Application.Json)
                setBody(RefreshTokenRequest(refreshToken))
            }
            if (!response.status.isSuccess()) return@runCatching null
            val body = response.body<SupabaseAuthResponse>()
            extractUserResult(
                user = body.user,
                accessToken = body.accessToken,
                refreshToken = body.refreshToken.ifBlank { refreshToken },
                emailFallback = body.user?.email.orEmpty(),
                nameFallback = "Aspirant",
                message = "Session refreshed.",
            )
        }.getOrNull()
    }

    /**
     * Completes a Supabase Google OAuth redirect (`com.disha.app://auth-callback#access_token=...&refresh_token=...`).
     */
    suspend fun completeOAuthCallback(callbackUri: String): AuthSessionResult {
        val params = parseAuthParams(callbackUri)
        val accessToken = params["access_token"].orEmpty()
        val refreshToken = params["refresh_token"].orEmpty()
        if (accessToken.isBlank()) {
            val errDesc = params["error_description"] ?: "Google sign-in was cancelled or incomplete."
            return AuthSessionResult(false, "", "", "", UserRole.STUDENT, false, errDesc)
        }
        if (!isSupabaseConfigured) {
            return AuthSessionResult(false, "", "", "", UserRole.STUDENT, false, "Supabase is not configured.")
        }
        return try {
            val response = client.get("$supabaseUrl/auth/v1/user") {
                header("apikey", supabaseAnonKey)
                header(HttpHeaders.Authorization, "Bearer $accessToken")
            }
            if (!response.status.isSuccess()) {
                return AuthSessionResult(false, "", "", "", UserRole.STUDENT, false, "Could not verify Google account (HTTP ${response.status.value}).")
            }
            val user = response.body<SupabaseUserDto>()
            extractUserResult(
                user = user,
                accessToken = accessToken,
                refreshToken = refreshToken,
                emailFallback = user.email.orEmpty(),
                nameFallback = user.email?.substringBefore("@")?.replaceFirstChar { it.uppercase() } ?: "Aspirant",
                message = "Signed in with Google! Syncing your study progress…",
            )
        } catch (t: Throwable) {
            AuthSessionResult(false, "", "", "", UserRole.STUDENT, false, "Could not complete Google sign-in: ${t.message ?: "offline"}")
        }
    }

    private fun parseAuthParams(uri: String): Map<String, String> {
        val result = mutableMapOf<String, String>()
        val parts = listOfNotNull(
            uri.substringAfter("#", "").takeIf { it != uri && it.isNotBlank() },
            uri.substringAfter("?", "").substringBefore("#").takeIf { it != uri && it.isNotBlank() },
        )
        parts.forEach { segment ->
            segment.split("&").forEach { pair ->
                val idx = pair.indexOf('=')
                if (idx > 0) {
                    val key = pair.substring(0, idx)
                    val value = java.net.URLDecoder.decode(pair.substring(idx + 1), Charsets.UTF_8.name())
                    result[key] = value
                }
            }
        }
        return result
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
        activeRefreshToken = ""
        if (isSupabaseConfigured && token.isNotBlank()) {
            runCatching {
                client.post("$supabaseUrl/auth/v1/logout") {
                    header("apikey", supabaseAnonKey)
                    header(HttpHeaders.Authorization, "Bearer $token")
                }
            }
        }
    }

    /**
     * Permanently deletes the signed-in user's cloud data and Supabase Auth record
     * via the `public.delete_my_account()` RPC (Google Play Account Deletion compliance).
     */
    suspend fun deleteAccount(): AuthSessionResult {
        if (!isSupabaseConfigured || activeAccessToken.isBlank()) {
            activeUserId = ""
            activeAccessToken = ""
            activeRefreshToken = ""
            return AuthSessionResult(
                success = true,
                userId = "",
                displayName = "",
                email = "",
                role = UserRole.STUDENT,
                isAnonymous = false,
                message = "Local study data cleared.",
            )
        }
        return try {
            suspend fun callDeleteRpc(bearerToken: String) =
                client.post("$supabaseUrl/rest/v1/rpc/delete_my_account") {
                    header("apikey", supabaseAnonKey)
                    header(HttpHeaders.Authorization, "Bearer $bearerToken")
                    contentType(ContentType.Application.Json)
                    setBody(emptyMap<String, String>())
                }

            var response = callDeleteRpc(activeAccessToken)
            if (response.status.value == 401 && activeRefreshToken.isNotBlank()) {
                val refreshed = refreshSession(activeRefreshToken)
                if (refreshed?.success == true && activeAccessToken.isNotBlank()) {
                    response = callDeleteRpc(activeAccessToken)
                }
            }

            if (!response.status.isSuccess()) {
                val raw = runCatching { response.bodyAsText() }.getOrDefault("")
                return AuthSessionResult(
                    success = false,
                    userId = activeUserId,
                    displayName = "",
                    email = "",
                    role = UserRole.STUDENT,
                    isAnonymous = false,
                    message = "Could not delete cloud account (HTTP ${response.status.value}). ${raw.take(120)}".trim(),
                )
            }

            activeUserId = ""
            activeAccessToken = ""
            activeRefreshToken = ""
            AuthSessionResult(
                success = true,
                userId = "",
                displayName = "",
                email = "",
                role = UserRole.STUDENT,
                isAnonymous = false,
                message = "Your Disha account and all study data have been permanently deleted.",
            )
        } catch (t: Throwable) {
            AuthSessionResult(
                success = false,
                userId = activeUserId,
                displayName = "",
                email = "",
                role = UserRole.STUDENT,
                isAnonymous = false,
                message = "Account deletion requires an internet connection: ${t.message ?: "offline"}",
            )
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
