package com.disha.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.disha.app.domain.model.ThemeMode
import com.disha.app.ui.designsystem.DishaNotebookTheme
import com.disha.app.ui.navigation.DishaAppRoot
import com.disha.app.ui.state.DishaViewModel

class MainActivity : ComponentActivity() {
    private var pendingOAuthCallbackUri by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        captureOAuthIntent(intent)
        val app = application as DishaApplication

        setContent {
            val vm: DishaViewModel = viewModel(factory = DishaViewModel.factory(app.repository))
            val state by vm.uiState.collectAsStateWithLifecycle()

            LaunchedEffect(pendingOAuthCallbackUri) {
                val callback = pendingOAuthCallbackUri
                if (!callback.isNullOrBlank()) {
                    pendingOAuthCallbackUri = null
                    vm.completeOAuthCallback(callback)
                }
            }

            val darkTheme = when (state.preferences.themeMode) {
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
            }

            DishaNotebookTheme(darkTheme = darkTheme) {
                DishaAppRoot(
                    viewModel = vm,
                    initialSignedInHint = app.hasPersistedSession(),
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        captureOAuthIntent(intent)
    }

    private fun captureOAuthIntent(intent: Intent?) {
        val data = intent?.data ?: return
        if (data.scheme == "com.disha.app" && data.host == "auth-callback") {
            pendingOAuthCallbackUri = data.toString()
        }
    }
}
