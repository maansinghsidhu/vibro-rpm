package com.northfield.vibrorpm.ui

import android.app.Activity
import android.app.Application
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.core.content.FileProvider
import androidx.glance.appwidget.updateAll
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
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
import com.northfield.vibrorpm.domain.IsoMachineClass
import com.northfield.vibrorpm.domain.MachineBackupBundle
import com.northfield.vibrorpm.domain.MachineBackupItem
import com.northfield.vibrorpm.domain.NameplateAiResult
import com.northfield.vibrorpm.domain.SignalSource
import com.northfield.vibrorpm.sensor.DualSensorFusionEngine
import com.northfield.vibrorpm.ui.components.FaultCursorVisibility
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
import java.io.File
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

    private val database = VibroRpmDatabase.getInstance(application)
    private val dao = database.vibroDao()
    private val prefsRepo = UserPreferencesRepository(application)
    private val billingRepo = BillingRepository(application, prefsRepo)
    private val aiRepo = AiNameplateRepository(application)
    private val syncRepo = CloudSyncRepository(application, dao, prefsRepo)
    private val sensorEngine = DualSensorFusionEngine(application)

    private val initialTabName = savedStateHandle.get<String>("active_tab") ?: WorkbenchTab.SPECTRUM.name
    private val activeTabFlow = MutableStateFlow(
        runCatching { WorkbenchTab.valueOf(initialTabName) }.getOrDefault(WorkbenchTab.SPECTRUM),
    )

    private val streamConfigFlow = MutableStateFlow(
        StreamConfig(
            signalSource = SignalSource.BENCH_SIMULATOR,
            scenario = BenchFaultScenario.OUTER_RACE_BPFO,
            manualRpm = 1780.0,
            isRpmLocked = false,
            bearing = BearingKinematics.builtInPresets.first(),
            bladeCount = 5,
            isoClass = IsoMachineClass.CLASS_II_MEDIUM,
            axisMode = AxisMode.VECTOR_SUM,
        ),
    )

    private val waterfallHistory = ArrayDeque<FloatArray>(16)
    private val _transientState = MutableStateFlow(WorkbenchUiState())
    val uiState: StateFlow<WorkbenchUiState> = _transientState.asStateFlow()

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
                    ?: _transientState.value.activeBearing

                val isoClass = IsoMachineClass.entries.firstOrNull { it.code == activeMachine?.isoClassCode }
                    ?: _transientState.value.isoClass

                streamConfigFlow.update { cfg ->
                    cfg.copy(
                        manualRpm = if (prefs.isRpmLocked) prefs.lockedRpm else cfg.manualRpm,
                        isRpmLocked = prefs.isRpmLocked,
                        bearing = activeBearing,
                        bladeCount = activeMachine?.bladeCount ?: cfg.bladeCount,
                        isoClass = isoClass,
                    )
                }

                _transientState.update { state ->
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
            billingRepo.state.collect { billing ->
                _transientState.update { it.copy(billingState = billing) }
            }
        }

        viewModelScope.launch {
            syncRepo.state.collect { sync ->
                _transientState.update { it.copy(cloudSyncState = sync) }
            }
        }

        viewModelScope.launch {
            activeTabFlow.collect { tab ->
                _transientState.update { it.copy(activeTab = tab) }
            }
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
                    _transientState.update {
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
        streamConfigFlow.update { it.copy(signalSource = next) }
        _transientState.update { it.copy(signalSource = next) }
    }

    fun hasMicrophonePermission(): Boolean = sensorEngine.hasMicrophonePermission()

    fun selectScenario(scenario: BenchFaultScenario) {
        val rpm = scenario.defaultRpm
        streamConfigFlow.update {
            it.copy(
                signalSource = SignalSource.BENCH_SIMULATOR,
                scenario = scenario,
                manualRpm = rpm,
            )
        }
        _transientState.update {
            it.copy(
                signalSource = SignalSource.BENCH_SIMULATOR,
                scenario = scenario,
                manualRpm = rpm,
            )
        }
        if (streamConfigFlow.value.isRpmLocked) {
            viewModelScope.launch { prefsRepo.setRpmLock(true, rpm) }
        }
    }

    fun selectAxisMode(axis: AxisMode) {
        streamConfigFlow.update { it.copy(axisMode = axis) }
        _transientState.update { it.copy(axisMode = axis) }
    }

    fun selectIsoClass(isoClass: IsoMachineClass) {
        streamConfigFlow.update { it.copy(isoClass = isoClass) }
        _transientState.update { it.copy(isoClass = isoClass) }
        val activeMachine = _transientState.value.machines.firstOrNull {
            it.id == _transientState.value.activeMachineId
        }
        if (activeMachine != null) {
            viewModelScope.launch(Dispatchers.IO) {
                dao.upsertMachine(
                    activeMachine.copy(
                        isoClassCode = isoClass.code,
                        updatedAtMillis = System.currentTimeMillis(),
                    ),
                )
            }
        }
    }

    fun updateManualRpm(rpm: Double, lock: Boolean = true) {
        val clamped = rpm.coerceIn(300.0, 6000.0)
        streamConfigFlow.update { it.copy(manualRpm = clamped, isRpmLocked = lock) }
        _transientState.update { state ->
            state.copy(
                manualRpm = clamped,
                isRpmLocked = lock,
                cursors = BearingKinematics.calculateFaultFrequencies(
                    rpm = clamped,
                    bearing = state.activeBearing,
                    bladeCount = state.bladeCount,
                ),
            )
        }
        viewModelScope.launch { prefsRepo.setRpmLock(lock, clamped) }
    }

    fun toggleRpmLock() {
        val current = _transientState.value
        val nextLocked = !current.isRpmLocked
        val rpm = if (nextLocked) current.cursors.rpm else current.snapshot.detectedRpm
        updateManualRpm(rpm, lock = nextLocked)
    }

    fun snapToAutoCepstrum() {
        val detected = _transientState.value.snapshot.detectedRpm
        updateManualRpm(detected, lock = false)
    }

    fun toggleCursor(
        bpfo: Boolean = _transientState.value.cursorVisibility.showBpfo,
        bpfi: Boolean = _transientState.value.cursorVisibility.showBpfi,
        bsf: Boolean = _transientState.value.cursorVisibility.showBsf,
        ftf: Boolean = _transientState.value.cursorVisibility.showFtf,
        bpf: Boolean = _transientState.value.cursorVisibility.showBpf,
    ) {
        val next = FaultCursorVisibility(bpfo, bpfi, bsf, ftf, bpf)
        _transientState.update { it.copy(cursorVisibility = next) }
        viewModelScope.launch {
            prefsRepo.setCursorVisibility(bpfo, bpfi, bsf, ftf, bpf)
        }
    }

    fun selectBearing(bearing: BearingGeometry) {
        streamConfigFlow.update { it.copy(bearing = bearing) }
        _transientState.update { state ->
            state.copy(
                activeBearing = bearing,
                cursors = BearingKinematics.calculateFaultFrequencies(
                    rpm = state.cursors.rpm,
                    bearing = bearing,
                    bladeCount = state.bladeCount,
                ),
            )
        }
        val activeMachine = _transientState.value.machines.firstOrNull {
            it.id == _transientState.value.activeMachineId
        }
        if (activeMachine != null) {
            viewModelScope.launch(Dispatchers.IO) {
                dao.upsertMachine(
                    activeMachine.copy(
                        bearingCode = bearing.code,
                        updatedAtMillis = System.currentTimeMillis(),
                    ),
                )
            }
        }
    }

    fun updateBladeCount(blades: Int) {
        val safeBlades = blades.coerceIn(2, 24)
        streamConfigFlow.update { it.copy(bladeCount = safeBlades) }
        _transientState.update { state ->
            state.copy(
                bladeCount = safeBlades,
                cursors = BearingKinematics.calculateFaultFrequencies(
                    rpm = state.cursors.rpm,
                    bearing = state.activeBearing,
                    bladeCount = safeBlades,
                ),
            )
        }
        val activeMachine = _transientState.value.machines.firstOrNull {
            it.id == _transientState.value.activeMachineId
        }
        if (activeMachine != null) {
            viewModelScope.launch(Dispatchers.IO) {
                dao.upsertMachine(
                    activeMachine.copy(
                        bladeCount = safeBlades,
                        updatedAtMillis = System.currentTimeMillis(),
                    ),
                )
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
        if (!billingState.value.isPro && _transientState.value.bearingPresets.count { it.isCustom } >= 1) {
            setShowPaywall(true)
            showMessage(getApplication<Application>().getString(R.string.msg_pro_required))
            return
        }
        val cleanCode = code.trim().ifBlank { "CUSTOM-${ballCount}B" }
        val geom = BearingGeometry(
            code = cleanCode,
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
        val state = _transientState.value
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
        viewModelScope.launch(Dispatchers.IO) {
            dao.deleteInspectionById(id)
        }
    }

    fun selectMachine(machine: MachineProfileEntity) {
        viewModelScope.launch {
            prefsRepo.setSelectedMachineId(machine.id)
        }
    }

    fun addMachine(name: String, assetTag: String, nominalRpm: Double) {
        val state = _transientState.value
        if (!billingState.value.isPro && state.machines.size >= 1) {
            _transientState.update { it.copy(showAddMachineDialog = false, showPaywall = true) }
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
        _transientState.update { it.copy(showAddMachineDialog = false) }
    }

    fun deleteMachine(id: String) {
        if (_transientState.value.machines.size <= 1) return
        viewModelScope.launch(Dispatchers.IO) {
            dao.deleteMachineById(id)
            val remaining = dao.getAllMachines().firstOrNull()
            if (remaining != null) {
                prefsRepo.setSelectedMachineId(remaining.id)
            }
        }
    }

    fun exportCsvAndShare(onShareIntent: (Intent) -> Unit) {
        val state = _transientState.value
        val activeMachine = state.machines.firstOrNull { it.id == state.activeMachineId }
        val csv = ExportFormatter.buildSpectrumCsv(
            machineName = activeMachine?.name ?: "AHU-01 Supply Fan",
            assetTag = activeMachine?.assetTag ?: "AHU-01",
            isoClass = state.isoClass,
            snapshot = state.snapshot,
            cursors = state.cursors,
        )
        _transientState.update { it.copy(lastExportPreview = csv) }
        shareTextFile("vibrorpm_spectrum.csv", "text/csv", csv, onShareIntent)
    }

    fun exportPlainTextAndShare(onShareIntent: (Intent) -> Unit) {
        val state = _transientState.value
        val activeMachine = state.machines.firstOrNull { it.id == state.activeMachineId }
        val summary = ExportFormatter.buildPlainTextSummary(
            machineName = activeMachine?.name ?: "AHU-01 Supply Fan",
            assetTag = activeMachine?.assetTag ?: "AHU-01",
            bearingCode = state.activeBearing.code,
            isoClass = state.isoClass,
            snapshot = state.snapshot,
            cursors = state.cursors,
        )
        _transientState.update { it.copy(lastExportPreview = summary) }
        shareTextFile("vibrorpm_readout.txt", "text/plain", summary, onShareIntent)
    }

    fun exportPdfCertificate(onShareIntent: (Intent) -> Unit) {
        if (!billingState.value.isPro) {
            setShowPaywall(true)
            showMessage(getApplication<Application>().getString(R.string.msg_pro_required))
            return
        }
        val state = _transientState.value
        val activeMachine = state.machines.firstOrNull { it.id == state.activeMachineId }
        viewModelScope.launch(Dispatchers.IO) {
            val dir = File(getApplication<Application>().cacheDir, "exports").apply { mkdirs() }
            val outFile = File(dir, "vibrorpm_certificate_${System.currentTimeMillis()}.pdf")
            outFile.outputStream().use { stream ->
                ExportFormatter.writeInspectionPdf(
                    outputStream = stream,
                    machineName = activeMachine?.name ?: "AHU-01 Supply Fan",
                    assetTag = activeMachine?.assetTag ?: "AHU-01",
                    bearingCode = state.activeBearing.code,
                    isoClass = state.isoClass,
                    snapshot = state.snapshot,
                    cursors = state.cursors,
                    aiSummary = state.aiResult?.triageSummary,
                )
            }
            val uri = FileProvider.getUriForFile(
                getApplication(),
                "${getApplication<Application>().packageName}.fileprovider",
                outFile,
            )
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            withContext(Dispatchers.Main) {
                onShareIntent(Intent.createChooser(intent, "VibroRpm PDF"))
            }
        }
        showMessage(getApplication<Application>().getString(R.string.msg_export_ready))
    }

    fun exportFleetJson(onShareIntent: (Intent) -> Unit) {
        val state = _transientState.value
        val bundle = MachineBackupBundle(
            exportedAtMillis = System.currentTimeMillis(),
            machines = state.machines.map {
                MachineBackupItem(
                    id = it.id,
                    name = it.name,
                    assetTag = it.assetTag,
                    isoClassCode = it.isoClassCode,
                    nominalRpm = it.nominalRpm,
                    bladeCount = it.bladeCount,
                    bearingCode = it.bearingCode,
                    notes = it.notes,
                )
            },
            customBearings = state.bearingPresets.filter { it.isCustom },
        )
        val json = ExportFormatter.encodeBackupBundle(bundle)
        shareTextFile("vibrorpm_fleet_backup.json", "application/json", json, onShareIntent)
    }

    fun importFleetJson(uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            val bytes = runCatching {
                getApplication<Application>().contentResolver.openInputStream(uri)?.use { stream ->
                    stream.readBytes()
                }
            }.getOrNull()
            if (bytes == null) {
                showMessage("Unable to read selected JSON file.")
                return@launch
            }
            ExportFormatter.decodeBackupBundle(bytes)
                .onSuccess { bundle ->
                    val now = System.currentTimeMillis()
                    dao.upsertBearingPresets(
                        bundle.customBearings.map {
                            BearingPresetEntity(
                                code = it.code,
                                manufacturer = it.manufacturer,
                                ballCount = it.ballCount,
                                ballDiameterMm = it.ballDiameterMm,
                                pitchDiameterMm = it.pitchDiameterMm,
                                contactAngleDeg = it.contactAngleDeg,
                                isCustom = true,
                                updatedAtMillis = now,
                            )
                        },
                    )
                    dao.upsertMachines(
                        bundle.machines.map {
                            MachineProfileEntity(
                                id = it.id,
                                name = it.name,
                                assetTag = it.assetTag,
                                isoClassCode = it.isoClassCode,
                                nominalRpm = it.nominalRpm,
                                bladeCount = it.bladeCount,
                                bearingCode = it.bearingCode,
                                notes = it.notes,
                                updatedAtMillis = now,
                            )
                        },
                    )
                    showMessage("Imported ${bundle.machines.size} machines.")
                }
                .onFailure { err ->
                    showMessage(err.message ?: "Invalid backup JSON.")
                }
        }
    }

    fun runAiNameplateAnalysis(imageUri: Uri?) {
        if (!billingState.value.isPro) {
            setShowPaywall(true)
            showMessage(getApplication<Application>().getString(R.string.msg_pro_required))
            return
        }
        val state = _transientState.value
        viewModelScope.launch {
            _transientState.update { it.copy(isAiRunning = true) }
            val bitmap = withContext(Dispatchers.IO) {
                imageUri?.let { decodeBitmapBounded(it) }
            }
            val result = aiRepo.analyzeNameplateAndSpectrum(
                bitmap = bitmap,
                snapshot = state.snapshot,
                cursors = state.cursors,
                currentBearing = state.activeBearing,
            )
            _transientState.update {
                it.copy(
                    isAiRunning = false,
                    aiResult = result,
                )
            }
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

    fun signOutGoogle() {
        syncRepo.signOut()
    }

    fun syncCloudNow() {
        if (!billingState.value.isPro) {
            setShowPaywall(true)
            showMessage(getApplication<Application>().getString(R.string.msg_pro_required))
            return
        }
        viewModelScope.launch {
            syncRepo.syncNow()
                .onSuccess { count -> showMessage("Synced $count records.") }
                .onFailure { err -> showMessage(err.message ?: "Sync failed.") }
        }
    }

    fun launchBillingPlan(activity: Activity, productId: String) {
        billingRepo.launchPurchaseFlow(activity, productId)
    }

    fun restorePurchases() {
        billingRepo.restorePurchases()
    }

    fun setDebugProPreview(enabled: Boolean) {
        billingRepo.setDebugProPreview(enabled)
    }

    fun setDynamicColor(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setDynamicColor(enabled) }
    }

    fun setShowPaywall(visible: Boolean) {
        _transientState.update { it.copy(showPaywall = visible) }
    }

    fun setShowSettings(visible: Boolean) {
        _transientState.update { it.copy(showSettings = visible) }
    }

    fun setShowAddMachineDialog(visible: Boolean) {
        _transientState.update { it.copy(showAddMachineDialog = visible) }
    }

    fun clearMessage() {
        _transientState.update { it.copy(snackbarMessage = null) }
        billingRepo.clearStatusMessage()
    }

    private fun showMessage(msg: String) {
        _transientState.update { it.copy(snackbarMessage = msg) }
    }

    private fun shareTextFile(
        fileName: String,
        mimeType: String,
        content: String,
        onShareIntent: (Intent) -> Unit,
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            val dir = File(getApplication<Application>().cacheDir, "exports").apply { mkdirs() }
            val outFile = File(dir, fileName)
            outFile.writeText(content)
            val uri = FileProvider.getUriForFile(
                getApplication(),
                "${getApplication<Application>().packageName}.fileprovider",
                outFile,
            )
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = mimeType
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_TEXT, content.take(400))
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            withContext(Dispatchers.Main) {
                onShareIntent(Intent.createChooser(intent, fileName))
            }
        }
        showMessage(getApplication<Application>().getString(R.string.msg_export_ready))
    }

    private fun decodeBitmapBounded(uri: Uri): Bitmap? {
        return runCatching {
            val resolver = getApplication<Application>().contentResolver
            val decoded = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val src = ImageDecoder.createSource(resolver, uri)
                ImageDecoder.decodeBitmap(src) { decoder, info, _ ->
                    val maxDim = maxOf(info.size.width, info.size.height)
                    if (maxDim > 1024) {
                        decoder.setTargetSampleSize((maxDim / 1024).coerceAtLeast(2))
                    }
                }
            } else {
                @Suppress("DEPRECATION")
                MediaStore.Images.Media.getBitmap(resolver, uri)
            }
            decoded.copy(Bitmap.Config.ARGB_8888, false)
        }.getOrNull()
    }

    fun formatDouble(value: Double, decimals: Int = 2): String {
        return String.format(Locale.US, "%.${decimals}f", value)
    }
}
