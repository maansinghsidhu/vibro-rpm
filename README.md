# VibroRpm — Bearing FFT & RPM Vibration Analyzer

**VibroRpm** (`com.northfield.vibrorpm`) is a commercial Android field diagnostics workbench engineered by **Northfield Software LTD** for predictive maintenance technicians, millwrights, and HVAC engineers.

## Core Capabilities
- **Split-Pane Dual-Sensor FFT Waterfall**: Simultaneously fuses tri-axis MEMS accelerometer velocity spectra (`mm/s` RMS, `10–400+ Hz`) with acoustic microphone spectra (`dBFS`) and a scrolling thermal waterfall.
- **Cepstrum 1X Shaft-RPM Lock & Harmonic Comb**: Auto-locks synchronous 1X shaft RPM from real-cepstrum + harmonic comb scoring, or drag the 1X–5X comb directly on the canvas with haptic detents.
- **Bearing Kinematic Fault Cursors**: Built-in SKF/NSK/FAG/Timken presets and custom geometry calculators overlaying **BPFO**, **BPFI**, **BSF**, **FTF**, and **HVAC Blade-Pass Frequency (BPF)** cursors.
- **ISO 10816 / 20816 Severity Metering**: Instant Zone A/B/C/D velocity-RMS classification across Machine Classes I–IV.
- **Offline-First & Pro Extensions**: Works 100% offline with zero login wall and zero ads; optional Pro unlocks **Gemini 2.5 Flash** nameplate OCR-to-bearing extraction, branded PDF fault certificates, unlimited fleet profiles, and multi-tenant Cloud Firestore sync.
- **Native Android Superpowers**: Field Quick-Check Quick Settings Tile (`FieldQuickCheckTileService`), Jetpack Glance Home Screen Widget (`VibroRpmWidget`), and App Shortcuts.

## Privacy & Security
- Zero ads, zero third-party analytics SDKs.
- Microphone (`RECORD_AUDIO`) is strictly optional and used only during live acoustic FFT capture.
- See [PRIVACY_POLICY.md](PRIVACY_POLICY.md) and [Northfield Software Privacy Policy](https://maansinghsidhu.github.io/northfield-software-ltd/privacy-policy.html#vibro-rpm).

## Build
```bash
./gradlew assembleDebug testDebugUnitTest
```
