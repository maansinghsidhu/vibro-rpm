package com.northfield.vibrorpm

import android.app.Application
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.lifecycle.SavedStateHandle
import androidx.test.core.app.ApplicationProvider
import com.northfield.vibrorpm.ui.WorkbenchScreen
import com.northfield.vibrorpm.ui.WorkbenchViewModel
import com.northfield.vibrorpm.ui.theme.VibroRpmTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w412dp-h915dp-420dpi")
class VibroRpmUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun workbench_renders_spectrum_bearings_and_paywall_preview() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = WorkbenchViewModel(app, SavedStateHandle())

        composeRule.setContent {
            VibroRpmTheme {
                WorkbenchScreen(viewModel = vm)
            }
        }

        composeRule.onNodeWithTag("txt_rms_velocity").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("canvas_dual_fft_waterfall").performScrollTo().assertIsDisplayed()

        // Switch to Bearings & BPF tab and verify fault frequency readouts
        composeRule.onNodeWithTag("tab_bearings").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("txt_freq_bpfo").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("txt_freq_bpfi").performScrollTo().assertIsDisplayed()

        // Capture snapshot and check Assets & History tab
        composeRule.onNodeWithTag("btn_capture_snapshot").performScrollTo().performClick()
        composeRule.onNodeWithTag("tab_assets").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("btn_add_machine").performScrollTo().assertIsDisplayed()

        // Open Pro Paywall and verify annual plan + offline preview toggle
        composeRule.onNodeWithTag("btn_pro_paywall").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("btn_plan_vibrorpm_pro_yearly").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("switch_debug_pro_preview").performScrollTo().performClick()
        composeRule.onNodeWithTag("btn_close_paywall").performScrollTo().performClick()
    }
}
