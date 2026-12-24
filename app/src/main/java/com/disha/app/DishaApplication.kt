package com.disha.app

import android.app.Application
import android.content.Context
import com.disha.app.data.ads.AdPolicyManager
import com.disha.app.data.local.DishaDatabase
import com.disha.app.data.remote.AuthSessionResult
import com.disha.app.data.remote.CloudflareR2PackClient
import com.disha.app.data.remote.SupabaseGateway
import com.disha.app.data.repository.DishaRepository
import com.disha.app.data.sync.ContentSyncWorker
import com.google.android.gms.ads.MobileAds
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.io.File

class DishaApplication : Application() {
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    lateinit var repository: DishaRepository
        private set

    private val sessionPrefs by lazy {
        getSharedPreferences("disha_auth_session_prefs", Context.MODE_PRIVATE)
    }

    private val adPrefs by lazy {
        getSharedPreferences("disha_ad_policy_prefs", Context.MODE_PRIVATE)
    }

    fun hasPersistedSession(): Boolean =
        sessionPrefs.getBoolean("is_signed_in", false) &&
            sessionPrefs.getString("user_id", "").orEmpty().isNotBlank()

    private fun persistAuthSession(result: AuthSessionResult) {
        sessionPrefs.edit()
            .putBoolean("is_signed_in", true)
            .putString("user_id", result.userId)
            .putString("access_token", result.accessToken)
            .putString("refresh_token", result.refreshToken)
            .putString("email", result.email)
            .putString("display_name", result.displayName)
            .apply()
    }

    private fun clearAuthSession() {
        sessionPrefs.edit().clear().apply()
    }

    fun triggerImmediateBackgroundSync() {
        ContentSyncWorker.enqueueImmediateSync(this)
    }

    override fun onCreate() {
        super.onCreate()
        val database = DishaDatabase.getInstance(this)
        val packCacheDir = File(filesDir, "content_packs")
        val gateway = SupabaseGateway()

        // Restore persisted Supabase session before first screen renders so returning users stay signed in offline & online
        val savedUid = sessionPrefs.getString("user_id", "").orEmpty()
        val savedAccess = sessionPrefs.getString("access_token", "").orEmpty()
        val savedRefresh = sessionPrefs.getString("refresh_token", "").orEmpty()
        if (savedUid.isNotBlank()) {
            gateway.restoreSession(savedUid, savedAccess, savedRefresh)
        }

        val adPolicyManager = AdPolicyManager(
            initialAdFreeUntilMillis = adPrefs.getLong("ad_free_until_millis", 0L),
            onPersistAdFreeUntil = { untilMs ->
                adPrefs.edit().putLong("ad_free_until_millis", untilMs).apply()
            },
        )

        repository = DishaRepository(
            db = database,
            r2PackClient = CloudflareR2PackClient(packCacheDir),
            supabaseGateway = gateway,
            adPolicyManager = adPolicyManager,
            onAuthSessionUpdated = { result ->
                if (result != null && result.success) {
                    persistAuthSession(result)
                    ContentSyncWorker.enqueueImmediateSync(this@DishaApplication)
                } else {
                    clearAuthSession()
                }
            },
        )

        appScope.launch {
            repository.ensureSeeded()
            if (savedRefresh.isNotBlank()) {
                repository.refreshPersistedSessionIfOnline(savedRefresh)
            }
            runCatching { MobileAds.initialize(this@DishaApplication) {} }
        }
        ContentSyncWorker.enqueueImmediateSync(this)
        ContentSyncWorker.schedulePeriodicSync(this)
    }
}
