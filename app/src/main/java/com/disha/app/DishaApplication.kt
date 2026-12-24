package com.disha.app

import android.app.Application
import com.disha.app.data.local.DishaDatabase
import com.disha.app.data.remote.CloudflareR2PackClient
import com.disha.app.data.remote.SupabaseGateway
import com.disha.app.data.repository.DishaRepository
import com.disha.app.data.sync.ContentSyncWorker
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.io.File

class DishaApplication : Application() {
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    lateinit var repository: DishaRepository
        private set

    override fun onCreate() {
        super.onCreate()
        val database = DishaDatabase.getInstance(this)
        val packCacheDir = File(filesDir, "content_packs")
        repository = DishaRepository(
            db = database,
            r2PackClient = CloudflareR2PackClient(packCacheDir),
            supabaseGateway = SupabaseGateway(),
        )
        appScope.launch {
            repository.ensureSeeded()
        }
        ContentSyncWorker.enqueueImmediateSync(this)
        ContentSyncWorker.schedulePeriodicSync(this)
    }
}
