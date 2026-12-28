package com.northfield.vibrorpm.ui

import android.Manifest
import android.app.Activity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.northfield.vibrorpm.R
import com.northfield.vibrorpm.domain.AxisMode
import com.northfield.vibrorpm.domain.BenchFaultScenario
import com.northfield.vibrorpm.domain.IsoMachineClass
import com.northfield.vibrorpm.domain.SignalSource
import com.northfield.vibrorpm.ui.components.AddMachineDialog
import com.northfield.vibrorpm.ui.components.DualFftWaterfallCanvas
import com.northfield.vibrorpm.ui.components.IsoSeverityMeterBar
import com.northfield.vibrorpm.ui.components.PaywallModalSheet
import com.northfield.vibrorpm.ui.components.SettingsDialog
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun WorkbenchScreen(
    viewModel: WorkbenchViewModel,
    onOpenSettingsFromMain: () -> Unit = {},
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val activity = context as? Activity
    val snackbarHostState = remember { SnackbarHostState() }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            viewModel.toggleSignalSource()
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            viewModel.runAiNameplateAnalysis(uri)
        }
    }

    val jsonImportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            viewModel.importFleetJson(uri)
        }
    }

    LaunchedEffect(state.snackbarMessage) {
        val msg = state.snackbarMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearMessage()
        }
    }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .semantics { testTagsAsResourceId = true },
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            WorkbenchTopBar(
                signalSource = state.signalSource,
                isPro = state.billingState.isPro,
                onToggleSource = {
                    if (state.signalSource == SignalSource.BENCH_SIMULATOR &&
                        !viewModel.hasMicrophonePermission()
                    ) {
                        micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    } else {
                        viewModel.toggleSignalSource()
                    }
                },
                onOpenPaywall = { viewModel.setShowPaywall(true) },
                onOpenSettings = {
                    viewModel.setShowSettings(true)
                    onOpenSettingsFromMain()
                },
            )
        },
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .navigationBarsPadding()
                .imePadding(),
        ) {
            val isWide = maxWidth >= 720.dp
            if (isWide) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Column(
                        modifier = Modifier
                            .weight(0.52f)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        TelemetryAndCanvasPane(state = state, viewModel = viewModel)
                    }
                    Column(
                        modifier = Modifier
                            .weight(0.48f)
                            .fillMaxHeight(),
                    ) {
                        InspectorTabBar(
                            activeTab = state.activeTab,
                            onSelectTab = viewModel::selectTab,
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(top = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            InspectorDeckContent(
                                state = state,
                                viewModel = viewModel,
                                onRequestMic = { micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO) },
                                onPickNameplate = {
                                    photoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                    )
                                },
                                onImportJson = { jsonImportLauncher.launch(arrayOf("application/json", "text/*")) },
                                onSignInGoogle = { if (activity != null) viewModel.signInGoogle(activity) },
                                onShareIntent = { intent -> runCatching { context.startActivity(intent) } },
                            )
                        }
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    TelemetryAndCanvasPane(state = state, viewModel = viewModel)
                    InspectorTabBar(
                        activeTab = state.activeTab,
                        onSelectTab = viewModel::selectTab,
                    )
                    InspectorDeckContent(
                        state = state,
                        viewModel = viewModel,
                        onRequestMic = { micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO) },
                        onPickNameplate = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                            )
                        },
                        onImportJson = { jsonImportLauncher.launch(arrayOf("application/json", "text/*")) },
                        onSignInGoogle = { if (activity != null) viewModel.signInGoogle(activity) },
                        onShareIntent = { intent -> runCatching { context.startActivity(intent) } },
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }
    }

    if (state.showPaywall) {
        PaywallModalSheet(
            billingState = state.billingState,
            onSelectPlan = { productId ->
                if (activity != null) {
                    viewModel.launchBillingPlan(activity, productId)
                }
            },
            onRestorePurchases = viewModel::restorePurchases,
            onToggleDebugPreview = viewModel::setDebugProPreview,
            onDismiss = { viewModel.setShowPaywall(false) },
        )
    }

    if (state.showSettings) {
        SettingsDialog(
            dynamicColorEnabled = state.dynamicColorEnabled,
            debugProPreview = state.billingState.isDebugProPreview,
            onToggleDynamicColor = viewModel::setDynamicColor,
            onToggleDebugPro = viewModel::setDebugProPreview,
            onDismiss = { viewModel.setShowSettings(false) },
        )
    }

    if (state.showAddMachineDialog) {
        AddMachineDialog(
            onSave = viewModel::addMachine,
            onDismiss = { viewModel.setShowAddMachineDialog(false) },
        )
    }
}

@Composable
private fun WorkbenchTopBar(
    signalSource: SignalSource,
    isPro: Boolean,
    onToggleSource: () -> Unit,
    onOpenPaywall: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        tonalElevation = 2.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = stringResource(R.string.app_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                FilterChip(
                    selected = signalSource == SignalSource.LIVE_DUAL_FUSION,
                    onClick = onToggleSource,
                    label = {
                        Text(
                            text = if (signalSource == SignalSource.LIVE_DUAL_FUSION) {
                                stringResource(R.string.source_live_fusion)
                            } else {
                                stringResource(R.string.source_bench_sim)
                            },
                            style = MaterialTheme.typography.labelSmall,
                        )
                    },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("btn_source_toggle"),
                )
                FilledTonalButton(
                    onClick = onOpenPaywall,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("btn_pro_paywall"),
                ) {
                    Text(
                        text = if (isPro) {
                            stringResource(R.string.btn_pro_badge)
                        } else {
                            stringResource(R.string.btn_upgrade_pro)
                        },
                        style = MaterialTheme.typography.labelMedium,
                    )
                }
                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("btn_settings"),
                ) {
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = stringResource(R.string.btn_settings),
                    )
                }
            }
        }
    }
}

@Composable
private fun TelemetryAndCanvasPane(
    state: WorkbenchUiState,
    viewModel: WorkbenchViewModel,
) {
    IsoSeverityMeterBar(
        rmsVelocityMmS = state.snapshot.rmsVelocityMmS,
        peakAccelG = state.snapshot.peakAccelG,
        detectedRpm = state.snapshot.detectedRpm,
        effectiveRpm = state.cursors.rpm,
        isRpmLocked = state.isRpmLocked,
        isoZone = state.snapshot.isoZone,
        isoClass = state.isoClass,
    )

    DualFftWaterfallCanvas(
        snapshot = state.snapshot,
        waterfallHistory = state.waterfallHistory,
        cursors = state.cursors,
        cursorVisibility = state.cursorVisibility,
        onRpmDragged = { nextRpm -> viewModel.updateManualRpm(nextRpm, lock = true) },
    )

    // Primary quick-action instrumentation bar
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        OutlinedButton(
            onClick = viewModel::toggleRpmLock,
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 48.dp)
                .testTag("btn_lock_rpm"),
        ) {
            Icon(
                imageVector = if (state.isRpmLocked) Icons.Default.Lock else Icons.Default.LockOpen,
                contentDescription = null,
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = if (state.isRpmLocked) {
                    stringResource(R.string.btn_unlock_rpm)
                } else {
                    stringResource(R.string.btn_lock_rpm)
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Button(
            onClick = viewModel::captureSnapshot,
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 48.dp)
                .testTag("btn_capture_snapshot"),
        ) {
            Icon(imageVector = Icons.Default.Save, contentDescription = null)
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = stringResource(R.string.btn_capture_snapshot),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun InspectorTabBar(
    activeTab: WorkbenchTab,
    onSelectTab: (WorkbenchTab) -> Unit,
) {
    val tabs = listOf(
        WorkbenchTab.SPECTRUM to Pair(R.string.tab_spectrum, "tab_spectrum"),
        WorkbenchTab.BEARINGS to Pair(R.string.tab_bearings, "tab_bearings"),
        WorkbenchTab.ASSETS to Pair(R.string.tab_assets, "tab_assets"),
        WorkbenchTab.AI_SYNC to Pair(R.string.tab_ai_sync, "tab_ai_sync"),
    )
    TabRow(selectedTabIndex = tabs.indexOfFirst { it.first == activeTab }.coerceAtLeast(0)) {
        tabs.forEach { (tab, meta) ->
            val (labelRes, tag) = meta
            Tab(
                selected = activeTab == tab,
                onClick = { onSelectTab(tab) },
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag(tag),
                text = {
                    Text(
                        text = stringResource(labelRes),
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
            )
        }
    }
}

@Composable
private fun InspectorDeckContent(
    state: WorkbenchUiState,
    viewModel: WorkbenchViewModel,
    onRequestMic: () -> Unit,
    onPickNameplate: () -> Unit,
    onImportJson: () -> Unit,
    onSignInGoogle: () -> Unit,
    onShareIntent: (android.content.Intent) -> Unit,
) {
    when (state.activeTab) {
        WorkbenchTab.SPECTRUM -> SpectrumTabContent(
            state = state,
            viewModel = viewModel,
            onRequestMic = onRequestMic,
            onShareIntent = onShareIntent,
        )
        WorkbenchTab.BEARINGS -> BearingsTabContent(state = state, viewModel = viewModel)
        WorkbenchTab.ASSETS -> AssetsTabContent(
            state = state,
            viewModel = viewModel,
            onImportJson = onImportJson,
            onShareIntent = onShareIntent,
        )
        WorkbenchTab.AI_SYNC -> AiSyncTabContent(
            state = state,
            viewModel = viewModel,
            onPickNameplate = onPickNameplate,
            onSignInGoogle = onSignInGoogle,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SpectrumTabContent(
    state: WorkbenchUiState,
    viewModel: WorkbenchViewModel,
    onRequestMic: () -> Unit,
    onShareIntent: (android.content.Intent) -> Unit,
) {
    // Fault cursor overlay toggles
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        FilterChip(
            selected = state.cursorVisibility.showBpfo,
            onClick = { viewModel.toggleCursor(bpfo = !state.cursorVisibility.showBpfo) },
            label = { Text(stringResource(R.string.cursor_bpfo)) },
            modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("chip_cursor_bpfo"),
        )
        FilterChip(
            selected = state.cursorVisibility.showBpfi,
            onClick = { viewModel.toggleCursor(bpfi = !state.cursorVisibility.showBpfi) },
            label = { Text(stringResource(R.string.cursor_bpfi)) },
            modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("chip_cursor_bpfi"),
        )
        FilterChip(
            selected = state.cursorVisibility.showBsf,
            onClick = { viewModel.toggleCursor(bsf = !state.cursorVisibility.showBsf) },
            label = { Text(stringResource(R.string.cursor_bsf)) },
            modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("chip_cursor_bsf"),
        )
        FilterChip(
            selected = state.cursorVisibility.showFtf,
            onClick = { viewModel.toggleCursor(ftf = !state.cursorVisibility.showFtf) },
            label = { Text(stringResource(R.string.cursor_ftf)) },
            modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("chip_cursor_ftf"),
        )
        FilterChip(
            selected = state.cursorVisibility.showBpf,
            onClick = { viewModel.toggleCursor(bpf = !state.cursorVisibility.showBpf) },
            label = { Text(stringResource(R.string.cursor_bpf)) },
            modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("chip_cursor_bpf"),
        )
    }

    // Fine 1X RPM nudges + Auto Cepstrum
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        OutlinedButton(
            onClick = { viewModel.updateManualRpm(state.cursors.rpm - 60.0, lock = true) },
            modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("btn_rpm_minus"),
        ) {
            Text("-60 RPM")
        }
        OutlinedButton(
            onClick = { viewModel.updateManualRpm(state.cursors.rpm + 60.0, lock = true) },
            modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("btn_rpm_plus"),
        ) {
            Text("+60 RPM")
        }
        FilledTonalButton(
            onClick = viewModel::snapToAutoCepstrum,
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 48.dp)
                .testTag("btn_auto_cepstrum"),
        ) {
            Icon(imageVector = Icons.Default.Tune, contentDescription = null)
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = stringResource(R.string.btn_auto_cepstrum),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }

    // Bench fault scenarios
    Text(
        text = stringResource(R.string.label_bench_scenario),
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        val scenarios = listOf(
            BenchFaultScenario.HEALTHY_BALANCED to R.string.scenario_healthy,
            BenchFaultScenario.ROTOR_IMBALANCE_1X to R.string.scenario_imbalance,
            BenchFaultScenario.SHAFT_MISALIGNMENT_2X to R.string.scenario_misalignment,
            BenchFaultScenario.OUTER_RACE_BPFO to R.string.scenario_bpfo,
            BenchFaultScenario.INNER_RACE_BPFI to R.string.scenario_bpfi,
            BenchFaultScenario.HVAC_FAN_BLADE_PASS to R.string.scenario_fan_bpf,
        )
        items(scenarios) { (sc, resId) ->
            FilterChip(
                selected = state.scenario == sc,
                onClick = { viewModel.selectScenario(sc) },
                label = { Text(stringResource(resId)) },
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("chip_scenario_${sc.name}"),
            )
        }
    }

    // ISO Machine Class & Axis selectors
    Text(
        text = "${stringResource(R.string.label_iso_class)} · ${stringResource(R.string.label_axis_mode)}",
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        IsoMachineClass.entries.forEach { cls ->
            FilterChip(
                selected = state.isoClass == cls,
                onClick = { viewModel.selectIsoClass(cls) },
                label = { Text("ISO ${cls.code}") },
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("chip_iso_${cls.code}"),
            )
        }
        AxisMode.entries.forEach { axis ->
            FilterChip(
                selected = state.axisMode == axis,
                onClick = { viewModel.selectAxisMode(axis) },
                label = { Text(axis.labelKey) },
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("chip_axis_${axis.name}"),
            )
        }
    }

    // Dominant Spectral Peaks Table
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = stringResource(R.string.label_dominant_peaks),
                style = MaterialTheme.typography.titleSmall,
            )
            state.snapshot.topPeaks.take(5).forEachIndexed { idx, peak ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "${idx + 1}. ${viewModel.formatDouble(peak.frequencyHz, 1)} Hz ${peak.matchedLabel ?: ""}",
                        style = MaterialTheme.typography.labelMedium,
                    )
                    Text(
                        text = "${viewModel.formatDouble(peak.velocityMmS, 2)} mm/s · ${viewModel.formatDouble(peak.acousticDb.toDouble(), 0)} dB",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }
    }

    // Export Buttons + Mic Fusion trigger
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        OutlinedButton(
            onClick = { viewModel.exportCsvAndShare(onShareIntent) },
            modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("btn_export_csv"),
        ) {
            Icon(imageVector = Icons.Default.Share, contentDescription = null)
            Spacer(modifier = Modifier.width(4.dp))
            Text(stringResource(R.string.btn_export_csv))
        }
        OutlinedButton(
            onClick = { viewModel.exportPlainTextAndShare(onShareIntent) },
            modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("btn_export_txt"),
        ) {
            Text(stringResource(R.string.btn_export_txt))
        }
        FilledTonalButton(
            onClick = { viewModel.exportPdfCertificate(onShareIntent) },
            modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("btn_export_pdf"),
        ) {
            Icon(imageVector = Icons.Default.PictureAsPdf, contentDescription = null)
            Spacer(modifier = Modifier.width(4.dp))
            Text(stringResource(R.string.btn_export_pdf))
        }
        if (!viewModel.hasMicrophonePermission()) {
            OutlinedButton(
                onClick = onRequestMic,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("btn_grant_mic"),
            ) {
                Icon(imageVector = Icons.Default.Mic, contentDescription = null)
                Spacer(modifier = Modifier.width(4.dp))
                Text(stringResource(R.string.btn_grant_mic))
            }
        }
    }

    if (!state.lastExportPreview.isNullOrBlank()) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
            Text(
                text = state.lastExportPreview.lines().take(5).joinToString("\n"),
                style = MaterialTheme.typography.labelSmall,
                modifier = Modifier
                    .padding(10.dp)
                    .testTag("txt_export_preview"),
            )
        }
    }
}

@Composable
private fun BearingsTabContent(
    state: WorkbenchUiState,
    viewModel: WorkbenchViewModel,
) {
    Text(
        text = stringResource(R.string.bearing_preset_label),
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        items(state.bearingPresets) { bearing ->
            FilterChip(
                selected = bearing.code == state.activeBearing.code,
                onClick = { viewModel.selectBearing(bearing) },
                label = { Text(bearing.code) },
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("chip_bearing_${bearing.code.replace(" ", "_")}"),
            )
        }
    }

    // Bearing Fault Frequencies Readout Card
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = "${stringResource(R.string.label_fault_cursors_table)} @ ${state.cursors.rpm.toInt()} RPM",
                style = MaterialTheme.typography.titleSmall,
            )
            FaultRow("BPFO", "${viewModel.formatDouble(state.cursors.bpfoHz)} Hz", "txt_freq_bpfo")
            FaultRow("BPFI", "${viewModel.formatDouble(state.cursors.bpfiHz)} Hz", "txt_freq_bpfi")
            FaultRow("BSF", "${viewModel.formatDouble(state.cursors.bsfHz)} Hz", "txt_freq_bsf")
            FaultRow("FTF", "${viewModel.formatDouble(state.cursors.ftfHz)} Hz", "txt_freq_ftf")
            FaultRow("BPF (${state.bladeCount})", "${viewModel.formatDouble(state.cursors.bpfHz)} Hz", "txt_freq_bpf")
        }
    }

    // Fan blade count stepper
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "${stringResource(R.string.bearing_fan_blades_label)}: ${state.bladeCount}",
            style = MaterialTheme.typography.bodyMedium,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = { viewModel.updateBladeCount(state.bladeCount - 1) },
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("btn_blades_minus"),
            ) { Text("-") }
            OutlinedButton(
                onClick = { viewModel.updateBladeCount(state.bladeCount + 1) },
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("btn_blades_plus"),
            ) { Text("+") }
        }
    }

    // Custom Bearing Editor
    var codeText by rememberSaveable(state.activeBearing.code) { mutableStateOf(state.activeBearing.code) }
    var ballsText by rememberSaveable(state.activeBearing.code) {
        mutableStateOf(state.activeBearing.ballCount.toString())
    }
    var ballDiaText by rememberSaveable(state.activeBearing.code) {
        mutableStateOf(state.activeBearing.ballDiameterMm.toString())
    }
    var pitchDiaText by rememberSaveable(state.activeBearing.code) {
        mutableStateOf(state.activeBearing.pitchDiameterMm.toString())
    }
    var angleText by rememberSaveable(state.activeBearing.code) {
        mutableStateOf(state.activeBearing.contactAngleDeg.toString())
    }

    OutlinedTextField(
        value = codeText,
        onValueChange = { codeText = it },
        label = { Text(stringResource(R.string.bearing_preset_label)) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
    )
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = ballsText,
            onValueChange = { ballsText = it },
            label = { Text(stringResource(R.string.bearing_balls_label)) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.weight(1f),
        )
        OutlinedTextField(
            value = angleText,
            onValueChange = { angleText = it },
            label = { Text(stringResource(R.string.bearing_angle_label)) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.weight(1f),
        )
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = ballDiaText,
            onValueChange = { ballDiaText = it },
            label = { Text(stringResource(R.string.bearing_ball_dia_label)) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.weight(1f),
        )
        OutlinedTextField(
            value = pitchDiaText,
            onValueChange = { pitchDiaText = it },
            label = { Text(stringResource(R.string.bearing_pitch_dia_label)) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.weight(1f),
        )
    }
    Button(
        onClick = {
            viewModel.saveCustomBearing(
                code = codeText,
                ballCount = ballsText.toIntOrNull() ?: 9,
                ballDiaMm = ballDiaText.toDoubleOrNull() ?: 7.938,
                pitchDiaMm = pitchDiaText.toDoubleOrNull() ?: 38.5,
                contactAngleDeg = angleText.toDoubleOrNull() ?: 0.0,
            )
        },
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .testTag("btn_save_custom_bearing"),
    ) {
        Text(stringResource(R.string.btn_save_custom_bearing))
    }
}

@Composable
private fun FaultRow(name: String, value: String, tag: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(text = name, style = MaterialTheme.typography.labelLarge)
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.testTag(tag),
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AssetsTabContent(
    state: WorkbenchUiState,
    viewModel: WorkbenchViewModel,
    onImportJson: () -> Unit,
    onShareIntent: (android.content.Intent) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(R.string.assets_active_machine),
            style = MaterialTheme.typography.titleSmall,
        )
        FilledTonalButton(
            onClick = { viewModel.setShowAddMachineDialog(true) },
            modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("btn_add_machine"),
        ) {
            Icon(imageVector = Icons.Default.Add, contentDescription = null)
            Spacer(modifier = Modifier.width(4.dp))
            Text(stringResource(R.string.btn_add_machine))
        }
    }

    state.machines.forEach { machine ->
        val selected = machine.id == state.activeMachineId
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { viewModel.selectMachine(machine) },
            colors = CardDefaults.cardColors(
                containerColor = if (selected) {
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.2f)
                } else {
                    MaterialTheme.colorScheme.surfaceContainer
                },
            ),
            border = BorderStroke(
                1.dp,
                if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
            ),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${machine.name} (${machine.assetTag})",
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        text = "${machine.nominalRpm.toInt()} RPM · ${machine.bearingCode} · ISO ${machine.isoClassCode}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (state.machines.size > 1) {
                    IconButton(
                        onClick = { viewModel.deleteMachine(machine.id) },
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = stringResource(R.string.btn_delete),
                        )
                    }
                }
            }
        }
    }

    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        OutlinedButton(
            onClick = { viewModel.exportFleetJson(onShareIntent) },
            modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("btn_export_json"),
        ) {
            Text(stringResource(R.string.btn_export_json))
        }
        OutlinedButton(
            onClick = onImportJson,
            modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("btn_import_json"),
        ) {
            Text(stringResource(R.string.btn_import_json))
        }
    }

    HorizontalDivider()

    Text(
        text = stringResource(R.string.label_inspection_history),
        style = MaterialTheme.typography.titleSmall,
    )

    if (state.inspections.isEmpty()) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text(
                    text = stringResource(R.string.empty_inspections_title),
                    style = MaterialTheme.typography.titleSmall,
                )
                Text(
                    text = stringResource(R.string.empty_inspections_body),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    } else {
        state.inspections.take(15).forEach { ins ->
            val timeStr = SimpleDateFormat("MM-dd HH:mm", Locale.US).format(Date(ins.capturedAtMillis))
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("card_inspection_${ins.id}"),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${ins.machineName} · Zone ${ins.isoZoneCode}",
                            style = MaterialTheme.typography.titleSmall,
                        )
                        Text(
                            text = "${viewModel.formatDouble(ins.rmsVelocityMmS)} mm/s · ${ins.shaftRpm.toInt()} RPM · ${ins.dominantFaultLabel} · $timeStr",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(
                        onClick = { viewModel.deleteInspection(ins.id) },
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = stringResource(R.string.btn_delete),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AiSyncTabContent(
    state: WorkbenchUiState,
    viewModel: WorkbenchViewModel,
    onPickNameplate: () -> Unit,
    onSignInGoogle: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = stringResource(R.string.ai_nameplate_title),
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                text = stringResource(R.string.ai_nameplate_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(
                    onClick = onPickNameplate,
                    enabled = !state.isAiRunning,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("btn_scan_nameplate"),
                ) {
                    Icon(imageVector = Icons.Default.CameraAlt, contentDescription = null)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = stringResource(R.string.btn_pick_nameplate),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                FilledTonalButton(
                    onClick = { viewModel.runAiNameplateAnalysis(null) },
                    enabled = !state.isAiRunning,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("btn_run_ai_triage"),
                ) {
                    Icon(imageVector = Icons.Default.AutoAwesome, contentDescription = null)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = stringResource(R.string.btn_run_ai_triage),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (state.isAiRunning) {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.CenterHorizontally))
            }
            state.aiResult?.let { ai ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            MaterialTheme.colorScheme.surfaceContainerLow,
                            RoundedCornerShape(8.dp),
                        )
                        .padding(10.dp)
                        .testTag("card_ai_result"),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = "${ai.motorModel} · ${ai.poles}P · ${ai.ratedRpm.toInt()} RPM · ${ai.bearingCode}",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(text = ai.triageSummary, style = MaterialTheme.typography.bodySmall)
                    Text(
                        text = ai.priorityAction,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.secondary,
                    )
                }
            }
        }
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = stringResource(R.string.sync_cloud_title),
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                text = stringResource(R.string.sync_cloud_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (state.cloudSyncState.isSignedIn) {
                Text(
                    text = state.cloudSyncState.userEmail ?: state.cloudSyncState.userUid.orEmpty(),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = viewModel::syncCloudNow,
                        enabled = !state.cloudSyncState.isSyncing,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("btn_sync_now"),
                    ) {
                        Icon(imageVector = Icons.Default.CloudUpload, contentDescription = null)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(stringResource(R.string.btn_sync_now))
                    }
                    TextButton(
                        onClick = viewModel::signOutGoogle,
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) {
                        Text(stringResource(R.string.btn_sign_out))
                    }
                }
            } else {
                OutlinedButton(
                    onClick = onSignInGoogle,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("btn_google_signin"),
                ) {
                    Text(stringResource(R.string.btn_google_signin))
                }
            }
            if (!state.cloudSyncState.statusMessage.isNullOrBlank()) {
                Text(
                    text = state.cloudSyncState.statusMessage.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
