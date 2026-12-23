package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.model.ThemeMode
import com.example.ui.navigation.MyTargetApp
import com.example.ui.theme.MyTargetAppTheme
import com.example.ui.viewmodel.MyTargetViewModel

class MainActivity : ComponentActivity() {

    private val viewModel: MyTargetViewModel by viewModels {
        val app = application as MyTargetApplication
        MyTargetViewModel.Factory(app.repository)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            val darkTheme = when (state.settings.themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }
            MyTargetAppTheme(darkTheme = darkTheme) {
                MyTargetApp(viewModel = viewModel)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshTodayDate()
    }
}
