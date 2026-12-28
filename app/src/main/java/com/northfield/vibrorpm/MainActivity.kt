package com.northfield.vibrorpm

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.northfield.vibrorpm.ui.WorkbenchScreen
import com.northfield.vibrorpm.ui.WorkbenchViewModel
import com.northfield.vibrorpm.ui.theme.VibroRpmTheme

class MainActivity : ComponentActivity() {

    private val viewModel: WorkbenchViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        if (savedInstanceState == null) {
            handleShortcutIntent(intent)
        }

        setContent {
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            VibroRpmTheme(dynamicColor = state.dynamicColorEnabled) {
                WorkbenchScreen(viewModel = viewModel)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleShortcutIntent(intent)
    }

    override fun onResume() {
        super.onResume()
        viewModel.onResume()
    }

    private fun handleShortcutIntent(intent: Intent?) {
        val action = intent?.action ?: return
        if (action == ACTION_QUICK_CHECK || action == ACTION_BEARINGS) {
            viewModel.handleShortcutAction(action)
            intent.action = null
        }
    }

    companion object {
        const val ACTION_QUICK_CHECK = "com.northfield.vibrorpm.ACTION_QUICK_CHECK"
        const val ACTION_BEARINGS = "com.northfield.vibrorpm.ACTION_BEARINGS"
    }
}
