package com.northfield.vibrorpm.ui

import android.app.Activity
import android.app.Application
import android.content.Intent
import android.net.Uri
import androidx.glance.appwidget.updateAll
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.northfield.vibrorpm.MainActivity
import com.northfield.vibrorpm.R
import com.northfield.vibrorpm.data.ai.AiNameplateRepository
import com.northfield.vibrorpm.data.billing.BillingRepository
import com.northfield.vibrorpm.data.billing.BillingState
import com.northfield.vibrorpm.data.local.BearingPresetEntity
import com.northfield.vibrorpm.data.local.FftInspectionEntity
import com.northfield.vibrorpm.data.local.MachineProfileEntity
import com.northfield.vibrorpm.data.local.UserPreferencesRepository
import com.northfield.vibrorpm.data.local.VibroRpmDatabase
import com.northfield.vibrorpm.data.sync.CloudSyncRepository
import com.northfield.vibrorpm.data.sync.CloudSyncState
import com.northfield.vibrorpm.domain.AxisMode
import com.northfield.vibrorpm.domain.BearingGeometry
import com.northfield.vibrorpm.domain.BearingKinematics
import com.northfield.vibrorpm.domain.BenchFaultScenario
import com.northfield.vibrorpm.domain.BenchSignalSimulator
import com.northfield.vibrorpm.domain.DualSpectrumSnapshot
import com.northfield.vibrorpm.domain.ExportFormatter
import com.northfield.vibrorpm.domain.FaultCursorFrequencies
import com.northfield.vibrorpm.domain.FaultCursorVisibility
import com.northfield.vibrorpm.domain.IsoMachineClass
import com.northfield.vibrorpm.domain.MachineBackupBundle
import com.northfield.vibrorpm.domain.MachineBackupItem
import com.northfield.vibrorpm.domain.NameplateAiResult
import com.northfield.vibrorpm.domain.SignalSource
import com.northfield.vibrorpm.sensor.DualSensorFusionEngine
import com.northfield.vibrorpm.widget.VibroRpmWidget
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale
import java.util.UUID

enum class WorkbenchTab {
    SPECTRUM,
    BEARINGS,
    ASSETS,
    AI_SYNC,
}

data class WorkbenchUiState(
    val activeTab: WorkbenchTab = WorkbenchTab.SPECTRUM,
    val signalSource: SignalSource = SignalSource.BENCH_SIMULATOR,
    val scenario: BenchFaultScenario = BenchFaultScenario.OUTER_RACE_BPFO,
    val axisMode: AxisMode = AxisMode.VECTOR_SUM,
    val isoClass: IsoMachineClass = IsoMachineClass.CLASS_II_MEDIUM,
    val manualRpm: Double = 1780.0,
    val isRpmLocked: Boolean = false,
    val bladeCount: Int = 5,
    val activeBearing: BearingGeometry = BearingKinematics.builtInPresets.first(),
    val bearingPresets: List<BearingGeometry> = BearingKinematics.builtInPresets,
    val cursorVisibility: FaultCursorVisibility = FaultCursorVisibility(),
    val snapshot: DualSpectrumSnapshot = BenchSignalSimulator.generateSnapshot(
        scenario = BenchFaultScenario.OUTER_RACE_BPFO,
        rpm = 1780.0,
        bearing = BearingKinematics.builtInPresets.first(),
        bladeCount = 5,
        machineClass = IsoMachineClass.CLASS_II_MEDIUM,
        axisMode = AxisMode.VECTOR_SUM,
    ),
    val waterfallHistory: List<FloatArray> = emptyList(),
    val cursors: FaultCursorFrequencies = BearingKinematics.calculateFaultFrequencies(
        rpm = 1780.0,
        bearing = BearingKinematics.builtInPresets.first(),
        bladeCount = 5,
    ),
    val machines: List<MachineProfileEntity> = emptyList(),
    val activeMachineId: String = "default-hvac-fan",
    val inspections: List<FftInspectionEntity> = emptyList(),
    val dynamicColorEnabled: Boolean = false,
    val billingState: BillingState = BillingState(),
    val cloudSyncState: CloudSyncState = CloudSyncState(),
    val aiResult: NameplateAiResult? = null,
    val isAiRunning: Boolean = false,
    val lastExportPreview: String? = null,
    val snackbarMessage: String? = null,
    val showPaywall: Boolean = false,
    val showSettings: Boolean = false,
    val showAddMachineDialog: Boolean = false,
)

private data class StreamConfig(
    val signalSource: SignalSource,
    val scenario: BenchFaultScenario,
    val manualRpm: Double,
    val isRpmLocked: Boolean,
    val bearing: BearingGeometry,
    val bladeCount: Int,
    val isoClass: IsoMachineClass,
    val axisMode: AxisMode,
)

@OptIn(ExperimentalCoroutinesApi::class)
class WorkbenchViewModel @JvmOverloads constructor(
    application: Application,
    private val savedStateHandle: SavedStateHandle = SavedStateHandle(),
) : AndroidViewModel(application) {

    private val dao = VibroRpmDatabase.getInstance(application).vibroDao()
    private val prefsRepo = UserPreferencesRepository(application)
    private val billingRepo = BillingRepository(application, prefsRepo)
    private val aiRepo = AiNameplateRepository(application)
    private val syncRepo = CloudSyncRepository(application, dao, prefsRepo)
    private val sensorEngine = DualSensorFusionEngine(application)

    private val initialSource = runCatching {
        SignalSource.valueOf(savedStateHandle.get<String>("signal_source") ?: SignalSource.BENCH_SIMULATOR.name)
    }.getOrDefault(SignalSource.BENCH_SIMULATOR)

    private val initialScenario = runCatching {
        BenchFaultScenario.valueOf(
            savedStateHandle.get<String>("bench_scenario") ?: BenchFaultScenario.OUTER_RACE_BPFO.name,
        )
    }.getOrDefault(BenchFaultScenario.OUTER_RACE_BPFO)

    private val initialAxis = runCatching {
        AxisMode.valueOf(savedStateHandle.get<String>("axis_mode") ?: AxisMode.VECTOR_SUM.name)
    }.getOrDefault(AxisMode.VECTOR_SUM)

    private val activeTabFlow = MutableStateFlow(
        runCatching {
            WorkbenchTab.valueOf(savedStateHandle.get<String>("active_tab") ?: WorkbenchTab.SPECTRUM.name)
        }.getOrDefault(WorkbenchTab.SPECTRUM),
    )

    private val streamConfigFlow = MutableStateFlow(
        StreamConfig(
            signalSource = initialSource,
            scenario = initialScenario,
            manualRpm = initialScenario.defaultRpm,
            isRpmLocked = false,
            bearing = BearingKinematics.builtInPresets.first(),
            bladeCount = 5,
            isoClass = IsoMachineClass.CLASS_II_MEDIUM,
            axisMode = initialAxis,
        ),
    )

    private val waterfallHistory = ArrayDeque<FloatArray>(16)
    private val _uiState = MutableStateFlow(
        WorkbenchUiState(
            activeTab = activeTabFlow.value,
            signalSource = initialSource,
            scenario = initialScenario,
            axisMode = initialAxis,
            showPaywall = savedStateHandle.get<Boolean>("show_paywall") ?: false,
            showSettings = savedStateHandle.get<Boolean>("show_settings") ?: false,
            showAddMachineDialog = savedStateHandle.get<Boolean>("show_add_machine") ?: false,
        ),
    )
    val uiState: StateFlow<WorkbenchUiState> = _uiState.asStateFlow()

    val billingState: StateFlow<BillingState> = billingRepo.state.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        BillingState(),
    )

    init {
        seedInitialCatalog()
        observePreferencesAndDb()
        observeSensorStream()
    }

    private fun seedInitialCatalog() {
        viewModelScope.launch(Dispatchers.IO) {
            if (dao.getAllBearingPresets().isEmpty()) {
                val now = System.currentTimeMillis()
                dao.upsertBearingPresets(
                    BearingKinematics.builtInPresets.map { preset ->
                        BearingPresetEntity(
                            code = preset.code,
                            manufacturer = preset.manufacturer,
                            ballCount = preset.ballCount,
                            ballDiameterMm = preset.ballDiameterMm,
                            pitchDiameterMm = preset.pitchDiameterMm,
                            contactAngleDeg = preset.contactAngleDeg,
                            isCustom = false,
                            updatedAtMillis = now,
                        )
                    },
                )
            }
            if (dao.getAllMachines().isEmpty()) {
                dao.upsertMachine(
                    MachineProfileEntity(
                        id = "default-hvac-fan",
                        name = "AHU-01 Supply Fan",
                        assetTag = "AHU-01",
                        isoClassCode = IsoMachineClass.CLASS_II_MEDIUM.code,
                        nominalRpm = 1780.0,
                        bladeCount = 5,
                        bearingCode = BearingKinematics.builtInPresets.first().code,
                        notes = "15 kW VFD belt-driven centrifugal supply fan",
                        updatedAtMillis = System.currentTimeMillis(),
                    ),
                )
            }
        }
    }

    private fun observePreferencesAndDb() {
        viewModelScope.launch {
            combine(
                prefsRepo.preferencesFlow,
                dao.observeMachines(),
                dao.observeInspections(),
                dao.observeBearingPresets(),
            ) { prefs, machines, inspections, bearings ->
                val mappedBearings = if (bearings.isEmpty()) {
                    BearingKinematics.builtInPresets
                } else {
                    bearings.map {
                        BearingGeometry(
                            code = it.code,
                            manufacturer = it.manufacturer,
                            ballCount = it.ballCount,
                            ballDiameterMm = it.ballDiameterMm,
                            pitchDiameterMm = it.pitchDiameterMm,
                            contactAngleDeg = it.contactAngleDeg,
                            isCustom = it.isCustom,
                        )
                    }
                }
                val activeMachine = machines.firstOrNull { it.id == prefs.selectedMachineId }
                    ?: machines.firstOrNull()
                val activeBearing = mappedBearings.firstOrNull { it.code == activeMachine?.bearingCode }
                    ?: _uiState.value.activeBearing
                val isoClass = IsoMachineClass.entries.firstOrNull { it.code == activeMachine?.isoClassCode }
                    ?: _uiState.value.isoClass

                streamConfigFlow.update { cfg ->
                    cfg.copy(
                        manualRpm = if (prefs.isRpmLocked) prefs.lockedRpm else cfg.manualRpm,
                        isRpmLocked = prefs.isRpmLocked,
                        bearing = activeBearing,
                        bladeCount = activeMachine?.bladeCount ?: cfg.bladeCount,
                        isoClass = isoClass,
                    )
                }

                _uiState.update { state ->
                    state.copy(
                        machines = machines,
                        activeMachineId = activeMachine?.id ?: prefs.selectedMachineId,
                        inspections = inspections,
                        bearingPresets = mappedBearings,
                        activeBearing = activeBearing,
                        isoClass = isoClass,
                        bladeCount = activeMachine?.bladeCount ?: state.bladeCount,
                        dynamicColorEnabled = prefs.dynamicColorEnabled,
                        isRpmLocked = prefs.isRpmLocked,
                        manualRpm = if (prefs.isRpmLocked) prefs.lockedRpm else state.manualRpm,
                        cursorVisibility = FaultCursorVisibility(
                            showBpfo = prefs.showBpfo,
                            showBpfi = prefs.showBpfi,
                            showBsf = prefs.showBsf,
                            showFtf = prefs.showFtf,
                            showBpf = prefs.showBpf,
                        ),
                    )
                }
            }.collect { }
        }

        viewModelScope.launch {
            billingRepo.state.collect { billing -> _uiState.update { it.copy(billingState = billing) } }
        }
        viewModelScope.launch {
            syncRepo.state.collect { sync -> _uiState.update { it.copy(cloudSyncState = sync) } }
        }
        viewModelScope.launch {
            activeTabFlow.collect { tab -> _uiState.update { it.copy(activeTab = tab) } }
        }
    }

    private fun observeSensorStream() {
        viewModelScope.launch {
            streamConfigFlow
                .flatMapLatest { cfg ->
                    sensorEngine.observeSpectrum(
                        source = cfg.signalSource,
                        scenario = cfg.scenario,
                        targetRpm = cfg.manualRpm,
                        lockedRpm = if (cfg.isRpmLocked) cfg.manualRpm else null,
                        bearing = cfg.bearing,
                        bladeCount = cfg.bladeCount,
                        isoClass = cfg.isoClass,
                        axisMode = cfg.axisMode,
                    )
                }
                .collect { snap ->
                    val cfg = streamConfigFlow.value
                    val effectiveRpm = if (cfg.isRpmLocked) cfg.manualRpm else snap.detectedRpm
                    val cursors = BearingKinematics.calculateFaultFrequencies(
                        rpm = effectiveRpm,
                        bearing = cfg.bearing,
                        bladeCount = cfg.bladeCount,
                    )
                    waterfallHistory.addFirst(snap.waterfallRowMmS)
                    while (waterfallHistory.size > 14) {
                        waterfallHistory.removeLast()
                    }
                    _uiState.update {
                        it.copy(
                            snapshot = snap,
                            waterfallHistory = waterfallHistory.toList(),
                            cursors = cursors,
                        )
                    }
                }
        }
    }

    fun onResume() {
        billingRepo.reconcilePurchases()
        syncRepo.refreshAuthState()
    }

    fun handleShortcutAction(action: String?) {
        when (action) {
            MainActivity.ACTION_QUICK_CHECK -> {
                selectTab(WorkbenchTab.SPECTRUM)
                captureSnapshot()
            }
            MainActivity.ACTION_BEARINGS -> selectTab(WorkbenchTab.BEARINGS)
        }
    }

    fun selectTab(tab: WorkbenchTab) {
        savedStateHandle["active_tab"] = tab.name
        activeTabFlow.value = tab
    }

    fun toggleSignalSource() {
        val next = if (streamConfigFlow.value.signalSource == SignalSource.BENCH_SIMULATOR) {
            SignalSource.LIVE_DUAL_FUSION
        } else {
            SignalSource.BENCH_SIMULATOR
        }
        savedStateHandle["signal_source"] = next.name
        streamConfigFlow.update { it.copy(signalSource = next) }
        _uiState.update { it.copy(signalSource = next) }
    }

    fun hasMicrophonePermission(): Boolean = sensorEngine.hasMicrophonePermission()

    fun selectScenario(scenario: BenchFaultScenario) {
        val rpm = scenario.defaultRpm
        savedStateHandle["signal_source"] = SignalSource.BENCH_SIMULATOR.name
        savedStateHandle["bench_scenario"] = scenario.name
        streamConfigFlow.update {
            it.copy(signalSource = SignalSource.BENCH_SIMULATOR, scenario = scenario, manualRpm = rpm)
        }
        _uiState.update {
            it.copy(signalSource = SignalSource.BENCH_SIMULATOR, scenario = scenario, manualRpm = rpm)
        }
        if (streamConfigFlow.value.isRpmLocked) {
            viewModelScope.launch { prefsRepo.setRpmLock(true, rpm) }
        }
    }

    fun selectAxisMode(axis: AxisMode) {
        savedStateHandle["axis_mode"] = axis.name
        streamConfigFlow.update { it.copy(axisMode = axis) }
        _uiState.update { it.copy(axisMode = axis) }
    }

    fun selectIsoClass(isoClass: IsoMachineClass) {
        streamConfigFlow.update { it.copy(isoClass = isoClass) }
        _uiState.update { it.copy(isoClass = isoClass) }
        val activeMachine = _uiState.value.machines.firstOrNull { it.id == _uiState.value.activeMachineId }
        if (activeMachine != null) {
            viewModelScope.launch(Dispatchers.IO) {
                dao.upsertMachine(activeMachine.copy(isoClassCode = isoClass.code, updatedAtMillis = System.currentTimeMillis()))
            }
        }
    }

    fun updateManualRpm(rpm: Double, lock: Boolean = true) {
        val clamped = rpm.coerceIn(300.0, 6000.0)
        streamConfigFlow.update { it.copy(manualRpm = clamped, isRpmLocked = lock) }
        _uiState.update { state ->
            state.copy(
                manualRpm = clamped,
                isRpmLocked = lock,
                cursors = BearingKinematics.calculateFaultFrequencies(clamped, state.activeBearing, state.bladeCount),
            )
        }
        viewModelScope.launch { prefsRepo.setRpmLock(lock, clamped) }
    }

    fun toggleRpmLock() {
        val current = _uiState.value
        val nextLocked = !current.isRpmLocked
        val rpm = if (nextLocked) current.cursors.rpm else current.snapshot.detectedRpm
        updateManualRpm(rpm, lock = nextLocked)
    }

    fun snapToAutoCepstrum() {
        updateManualRpm(_uiState.value.snapshot.detectedRpm, lock = false)
    }

    fun toggleCursor(
        bpfo: Boolean = _uiState.value.cursorVisibility.showBpfo,
        bpfi: Boolean = _uiState.value.cursorVisibility.showBpfi,
        bsf: Boolean = _uiState.value.cursorVisibility.showBsf,
        ftf: Boolean = _uiState.value.cursorVisibility.showFtf,
        bpf: Boolean = _uiState.value.cursorVisibility.showBpf,
    ) {
        val next = FaultCursorVisibility(bpfo, bpfi, bsf, ftf, bpf)
        _uiState.update { it.copy(cursorVisibility = next) }
        viewModelScope.launch { prefsRepo.setCursorVisibility(bpfo, bpfi, bsf, ftf, bpf) }
    }

    fun selectBearing(bearing: BearingGeometry) {
        streamConfigFlow.update { it.copy(bearing = bearing) }
        _uiState.update { state ->
            state.copy(
                activeBearing = bearing,
                cursors = BearingKinematics.calculateFaultFrequencies(state.cursors.rpm, bearing, state.bladeCount),
            )
        }
        val activeMachine = _uiState.value.machines.firstOrNull { it.id == _uiState.value.activeMachineId }
        if (activeMachine != null) {
            viewModelScope.launch(Dispatchers.IO) {
                dao.upsertMachine(activeMachine.copy(bearingCode = bearing.code, updatedAtMillis = System.currentTimeMillis()))
            }
        }
    }

    fun updateBladeCount(blades: Int) {
        val safeBlades = blades.coerceIn(2, 24)
        streamConfigFlow.update { it.copy(bladeCount = safeBlades) }
        _uiState.update { state ->
            state.copy(
                bladeCount = safeBlades,
                cursors = BearingKinematics.calculateFaultFrequencies(state.cursors.rpm, state.activeBearing, safeBlades),
            )
        }
        val activeMachine = _uiState.value.machines.firstOrNull { it.id == _uiState.value.activeMachineId }
        if (activeMachine != null) {
            viewModelScope.launch(Dispatchers.IO) {
                dao.upsertMachine(activeMachine.copy(bladeCount = safeBlades, updatedAtMillis = System.currentTimeMillis()))
            }
        }
    }

    fun saveCustomBearing(
        code: String,
        ballCount: Int,
        ballDiaMm: Double,
        pitchDiaMm: Double,
        contactAngleDeg: Double,
    ) {
        if (!billingState.value.isPro && _uiState.value.bearingPresets.count { it.isCustom } >= 1) {
            setShowPaywall(true)
            showMessage(getApplication<Application>().getString(R.string.msg_pro_required))
            return
        }
        val geom = BearingGeometry(
            code = code.trim().ifBlank { "CUSTOM-${ballCount}B" },
            manufacturer = "Custom",
            ballCount = ballCount.coerceIn(4, 32),
            ballDiameterMm = ballDiaMm.coerceIn(2.0, 50.0),
            pitchDiameterMm = pitchDiaMm.coerceIn(10.0, 300.0),
            contactAngleDeg = contactAngleDeg.coerceIn(0.0, 45.0),
            isCustom = true,
        )
        viewModelScope.launch(Dispatchers.IO) {
            dao.upsertBearingPreset(
                BearingPresetEntity(
                    code = geom.code,
                    manufacturer = geom.manufacturer,
                    ballCount = geom.ballCount,
                    ballDiameterMm = geom.ballDiameterMm,
                    pitchDiameterMm = geom.pitchDiameterMm,
                    contactAngleDeg = geom.contactAngleDeg,
                    isCustom = true,
                    updatedAtMillis = System.currentTimeMillis(),
                ),
            )
        }
        selectBearing(geom)
    }

    fun captureSnapshot() {
        val state = _uiState.value
        val activeMachine = state.machines.firstOrNull { it.id == state.activeMachineId }
        val machineId = activeMachine?.id ?: "default-hvac-fan"
        val machineName = activeMachine?.name ?: "AHU-01 Supply Fan"
        val topPeak = state.snapshot.topPeaks.firstOrNull()
        val csv = ExportFormatter.buildSpectrumCsv(
            machineName = machineName,
            assetTag = activeMachine?.assetTag ?: "AHU-01",
            isoClass = state.isoClass,
            snapshot = state.snapshot,
            cursors = state.cursors,
        )
        val entity = FftInspectionEntity(
            id = UUID.randomUUID().toString(),
            machineId = machineId,
            machineName = machineName,
            rmsVelocityMmS = state.snapshot.rmsVelocityMmS,
            peakAccelG = state.snapshot.peakAccelG,
            envelopeRmsG = state.snapshot.envelopeRmsG,
            shaftRpm = state.cursors.rpm,
            isoZoneCode = state.snapshot.isoZone.code,
            dominantPeakHz = topPeak?.frequencyHz ?: state.cursors.shaftHz,
            dominantFaultLabel = topPeak?.matchedLabel ?: "1X",
            waterfallSummaryCsv = csv,
            aiTriageSummary = state.aiResult?.triageSummary,
            capturedAtMillis = System.currentTimeMillis(),
        )
        viewModelScope.launch(Dispatchers.IO) {
            dao.upsertInspection(entity)
            runCatching { VibroRpmWidget().updateAll(getApplication()) }
        }
        showMessage(getApplication<Application>().getString(R.string.msg_snapshot_saved))
    }

    fun deleteInspection(id: String) {
        viewModelScope.launch(Dispatchers.IO) { dao.deleteInspectionById(id) }
    }

    fun selectMachine(machine: MachineProfileEntity) {
        viewModelScope.launch { prefsRepo.setSelectedMachineId(machine.id) }
    }

    fun addMachine(name: String, assetTag: String, nominalRpm: Double) {
        val state = _uiState.value
        if (!billingState.value.isPro && state.machines.size >= 1) {
            _uiState.update { it.copy(showAddMachineDialog = false, showPaywall = true) }
            showMessage(getApplication<Application>().getString(R.string.msg_pro_required))
            return
        }
        val id = UUID.randomUUID().toString()
        val entity = MachineProfileEntity(
            id = id,
            name = name,
            assetTag = assetTag,
            isoClassCode = state.isoClass.code,
            nominalRpm = nominalRpm,
            bladeCount = state.bladeCount,
            bearingCode = state.activeBearing.code,
            notes = "",
            updatedAtMillis = System.currentTimeMillis(),
        )
        viewModelScope.launch(Dispatchers.IO) {
            dao.upsertMachine(entity)
            prefsRepo.setSelectedMachineId(id)
        }
        _uiState.update { it.copy(showAddMachineDialog = false) }
    }

    fun deleteMachine(id: String) {
        if (_uiState.value.machines.size <= 1) return
        viewModelScope.launch(Dispatchers.IO) {
            dao.deleteMachineById(id)
            dao.getAllMachines().firstOrNull()?.let { prefsRepo.setSelectedMachineId(it.id) }
        }
    }

    fun exportCsvAndShare(onShareIntent: (Intent) -> Unit) {
        val state = _uiState.value
        val activeMachine = state.machines.firstOrNull { it.id == state.activeMachineId }
        val csv = ExportFormatter.buildSpectrumCsv(
            machineName = activeMachine?.name ?: "AHU-01 Supply Fan",
            assetTag = activeMachine?.assetTag ?: "AHU-01",
            isoClass = state.isoClass,
            snapshot = state.snapshot,
            cursors = state.cursors,
        )
        _uiState.update { it.copy(lastExportPreview = csv) }
        shareAsync("vibrorpm_spectrum.csv", "text/csv", csv, onShareIntent)
    }

    fun exportPlainTextAndShare(onShareIntent: (Intent) -> Unit) {
        val state = _uiState.value
        val activeMachine = state.machines.firstOrNull { it.id == state.activeMachineId }
        val summary = ExportFormatter.buildPlainTextSummary(
            machineName = activeMachine?.name ?: "AHU-01 Supply Fan",
            assetTag = activeMachine?.assetTag ?: "AHU-01",
            bearingCode = state.activeBearing.code,
            isoClass = state.isoClass,
            snapshot = state.snapshot,
            cursors = state.cursors,
        )
        _uiState.update { it.copy(lastExportPreview = summary) }
        shareAsync("vibrorpm_readout.txt", "text/plain", summary, onShareIntent)
    }

    fun exportPdfCertificate(onShareIntent: (Intent) -> Unit) {
        if (!billingState.value.isPro) {
            setShowPaywall(true)
            showMessage(getApplication<Application>().getString(R.string.msg_pro_required))
            return
        }
        val state = _uiState.value
        val activeMachine = state.machines.firstOrNull { it.id == state.activeMachineId }
        viewModelScope.launch(Dispatchers.IO) {
            val intent = WorkbenchExportHelper.writePdfAndCreateShareIntent(
                app = getApplication(),
                machineName = activeMachine?.name ?: "AHU-01 Supply Fan",
                assetTag = activeMachine?.assetTag ?: "AHU-01",
                bearing = state.activeBearing,
                isoClass = state.isoClass,
                snapshot = state.snapshot,
                cursors = state.cursors,
                aiSummary = state.aiResult?.triageSummary,
            )
            withContext(Dispatchers.Main) { onShareIntent(intent) }
        }
        showMessage(getApplication<Application>().getString(R.string.msg_export_ready))
    }

    fun exportFleetJson(onShareIntent: (Intent) -> Unit) {
        val state = _uiState.value
        val bundle = MachineBackupBundle(
            exportedAtMillis = System.currentTimeMillis(),
            machines = state.machines.map {
                MachineBackupItem(it.id, it.name, it.assetTag, it.isoClassCode, it.nominalRpm, it.bladeCount, it.bearingCode, it.notes)
            },
            customBearings = state.bearingPresets.filter { it.isCustom },
        )
        shareAsync("vibrorpm_fleet_backup.json", "application/json", ExportFormatter.encodeBackupBundle(bundle), onShareIntent)
    }

    fun importFleetJson(uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            val bytes = WorkbenchExportHelper.readBoundedBytes(
                getApplication(),
                uri,
                ExportFormatter.MAX_IMPORT_BYTES,
            ) ?: return@launch showMessage("Unable to read selected JSON file.")
            ExportFormatter.decodeBackupBundle(bytes)
                .onSuccess { bundle ->
                    val isPro = billingState.value.isPro
                    val maxMachines = if (isPro) ExportFormatter.MAX_IMPORT_RECORDS else 1
                    val maxCustomBearings = if (isPro) ExportFormatter.MAX_IMPORT_RECORDS else 1
                    val now = System.currentTimeMillis()
                    dao.upsertBearingPresets(
                        bundle.customBearings.take(maxCustomBearings).map {
                            BearingPresetEntity(
                                code = it.code.trim().ifBlank { "IMPORTED-BRG" },
                                manufacturer = it.manufacturer.trim().ifBlank { "Custom" },
                                ballCount = it.ballCount.coerceIn(4, 32),
                                ballDiameterMm = it.ballDiameterMm.coerceIn(2.0, 50.0),
                                pitchDiameterMm = it.pitchDiameterMm.coerceIn(10.0, 300.0),
                                contactAngleDeg = it.contactAngleDeg.coerceIn(0.0, 45.0),
                                isCustom = true,
                                updatedAtMillis = now,
                            )
                        },
                    )
                    dao.upsertMachines(
                        bundle.machines.take(maxMachines).map {
                            val validIso = IsoMachineClass.entries.firstOrNull { cls -> cls.code == it.isoClassCode }?.code
                                ?: IsoMachineClass.CLASS_II_MEDIUM.code
                            MachineProfileEntity(
                                id = it.id.trim().ifBlank { UUID.randomUUID().toString() },
                                name = it.name.trim().ifBlank { "Imported Machine" },
                                assetTag = it.assetTag.trim().ifBlank { "IMP-01" },
                                isoClassCode = validIso,
                                nominalRpm = it.nominalRpm.coerceIn(300.0, 12000.0),
                                bladeCount = it.bladeCount.coerceIn(2, 24),
                                bearingCode = it.bearingCode.trim().ifBlank { BearingKinematics.builtInPresets.first().code },
                                notes = it.notes.take(500),
                                updatedAtMillis = now,
                            )
                        },
                    )
                    showMessage("Imported ${bundle.machines.take(maxMachines).size} machines.")
                }
                .onFailure { showMessage(it.message ?: "Invalid backup JSON.") }
        }
    }

    fun runAiNameplateAnalysis(imageUri: Uri?) {
        if (!billingState.value.isPro) {
            setShowPaywall(true)
            showMessage(getApplication<Application>().getString(R.string.msg_pro_required))
            return
        }
        val state = _uiState.value
        viewModelScope.launch {
            _uiState.update { it.copy(isAiRunning = true) }
            val bitmap = withContext(Dispatchers.IO) {
                imageUri?.let { WorkbenchExportHelper.decodeBitmapBounded(getApplication(), it) }
            }
            val result = aiRepo.analyzeNameplateAndSpectrum(bitmap, state.snapshot, state.cursors, state.activeBearing)
            _uiState.update { it.copy(isAiRunning = false, aiResult = result) }
            selectBearing(result.bearingGeometry)
            updateManualRpm(result.ratedRpm, lock = true)
        }
    }

    fun signInGoogle(activity: Activity) {
        viewModelScope.launch {
            syncRepo.signInWithGoogle(activity)
                .onSuccess { showMessage("Signed in for Pro Fleet Sync.") }
                .onFailure { showMessage(it.message ?: "Google Sign-In unavailable.") }
        }
    }

    fun signOutGoogle() = syncRepo.signOut()

    fun syncCloudNow() {
        if (!billingState.value.isPro) {
            setShowPaywall(true)
            showMessage(getApplication<Application>().getString(R.string.msg_pro_required))
            return
        }
        viewModelScope.launch {
            syncRepo.syncNow()
                .onSuccess { showMessage("Synced $it records.") }
                .onFailure { showMessage(it.message ?: "Sync failed.") }
        }
    }

    fun launchBillingPlan(activity: Activity, productId: String) = billingRepo.launchPurchaseFlow(activity, productId)
    fun restorePurchases() = billingRepo.restorePurchases()
    fun setDebugProPreview(enabled: Boolean) = billingRepo.setDebugProPreview(enabled)
    fun setDynamicColor(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setDynamicColor(enabled) }
    }
    fun setShowPaywall(visible: Boolean) {
        savedStateHandle["show_paywall"] = visible
        _uiState.update { it.copy(showPaywall = visible) }
    }

    fun setShowSettings(visible: Boolean) {
        savedStateHandle["show_settings"] = visible
        _uiState.update { it.copy(showSettings = visible) }
    }

    fun setShowAddMachineDialog(visible: Boolean) {
        savedStateHandle["show_add_machine"] = visible
        _uiState.update { it.copy(showAddMachineDialog = visible) }
    }

    fun clearMessage() {
        _uiState.update { it.copy(snackbarMessage = null) }
        billingRepo.clearStatusMessage()
    }

    private fun showMessage(msg: String) = _uiState.update { it.copy(snackbarMessage = msg) }

    private fun shareAsync(fileName: String, mimeType: String, content: String, onShareIntent: (Intent) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            val intent = WorkbenchExportHelper.writeAndCreateShareIntent(getApplication(), fileName, mimeType, content)
            withContext(Dispatchers.Main) { onShareIntent(intent) }
        }
        showMessage(getApplication<Application>().getString(R.string.msg_export_ready))
    }

    fun formatDouble(value: Double, decimals: Int = 2): String = String.format(Locale.US, "%.${decimals}f", value)
}
