package com.disha.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.disha.app.domain.model.ThemeMode
import com.disha.app.ui.designsystem.DishaNotebookTheme
import com.disha.app.ui.navigation.DishaAppRoot
import com.disha.app.ui.state.DishaViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val app = application as DishaApplication

        setContent {
            val vm: DishaViewModel = viewModel(factory = DishaViewModel.factory(app.repository))
            val state by vm.uiState.collectAsStateWithLifecycle()
            val darkTheme = when (state.preferences.themeMode) {
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
            }

            DishaNotebookTheme(darkTheme = darkTheme) {
                DishaAppRoot(
                    viewModel = vm,
                    initialOnboardingCompleted = app.hasCompletedOnboarding(),
                    onMarkOnboardingCompleted = { app.markOnboardingCompleted() },
                )
            }
        }
    }
}
