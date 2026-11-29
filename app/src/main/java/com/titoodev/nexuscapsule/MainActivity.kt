package com.titoodev.nexuscapsule

import android.content.res.Configuration
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.titoodev.nexuscapsule.ui.navigation.NexusCapsuleRoot
import com.titoodev.nexuscapsule.ui.state.MainUiViewModel
import com.titoodev.nexuscapsule.ui.state.MainUiViewModelFactory
import com.titoodev.nexuscapsule.ui.theme.NexusCapsuleTheme

class MainActivity : ComponentActivity() {

    private val appContainer by lazy {
        (application as NexusCapsuleApp).appContainer
    }

    private val viewModel: MainUiViewModel by viewModels {
        MainUiViewModelFactory(appContainer)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        window.isNavigationBarContrastEnforced = false

        window.decorView.setOnApplyWindowInsetsListener { view, insets ->
            viewModel.refreshSystemState(this)
            view.onApplyWindowInsets(insets)
        }

        setContent {
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
                viewModel.refreshSystemState(this@MainActivity)
            }

            NexusCapsuleTheme(
                themeMode = uiState.preferences.colors.themeMode,
                colorSource = uiState.preferences.colors.colorSource,
                customAccentArgb = uiState.preferences.colors.customAccentArgb
            ) {
                NexusCapsuleRoot(
                    uiState = uiState,
                    viewModel = viewModel
                )
            }
        }
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        viewModel.refreshSystemState(this)
    }
}
