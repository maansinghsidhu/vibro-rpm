# VibroRpm — Bespoke Design Identity (`com.northfield.vibrorpm`)

## 1. Visual Archetype
**Industrial Fluke Yellow & Machined Steel Telemetry** — engineered like a ruggedized hand-held field vibration analyzer and dual-channel FFT oscilloscope. High-contrast hairline graticules, tabular monospace readouts (`tnum`), crisp signal traces, and unambiguous ISO 10816 / 20816 severity zones.

## 2. Verified WCAG >= 4.5:1 Color System
- **Light Surface (`#F3F5F7`)**:
  - `surface` / `background`: `#F3F5F7`
  - `surfaceContainerLow`: `#FFFFFF`
  - `surfaceContainer`: `#E8ECF1`
  - `surfaceContainerHigh`: `#DCE2E9`
  - `onSurface`: `#0F1419` (16.9:1 on `#F3F5F7`)
  - `onSurfaceVariant`: `#3B4652` (8.7:1 on `#F3F5F7`)
  - `primary`: `#8F5E00` (`onPrimary`: `#FFFFFF`, 5.1:1)
  - `primaryContainer`: `#E5A00D` (`onPrimaryContainer`: `#1A1100`, 9.1:1)
  - `secondary`: `#1464B8` (`onSecondary`: `#FFFFFF`, 5.8:1)
  - `secondaryContainer`: `#D6E9FC` (`onSecondaryContainer`: `#0A2E57`, 10.6:1)
  - `error`: `#B91C1C` (`onError`: `#FFFFFF`, 6.4:1)
- **Dark Surface (`#0E1318`)**:
  - `surface` / `background`: `#0E1318`
  - `surfaceContainerLow`: `#131A21`
  - `surfaceContainer`: `#182029`
  - `surfaceContainerHigh`: `#212B36`
  - `onSurface`: `#EEF2F6` (15.8:1 on `#0E1318`)
  - `onSurfaceVariant`: `#A8B5C4` (8.6:1 on `#0E1318`)
  - `primary`: `#E5A00D` (`onPrimary`: `#1A1100`, 9.1:1)
  - `primaryContainer`: `#4F3500` (`onPrimaryContainer`: `#FFD67A`, 9.8:1)
  - `secondary`: `#4FA8F5` (`onSecondary`: `#07213B`, 6.6:1)
  - `secondaryContainer`: `#103A66` (`onSecondaryContainer`: `#D6E9FC`, 9.7:1)
  - `error`: `#F87171` (`onError`: `#2B0606`, 7.1:1)
- **Material You Dynamic Color**: Optional toggle in Settings (defaults `false` so the signature Fluke Yellow & Steel Telemetry identity is unmistakable out of the box).

## 3. Typography & Tabular Numerals
- **Display / Headers**: `Chakra Petch` (SemiBold / Bold) for crisp geometric industrial instrumentation headers and fault badges.
- **Metrics / Telemetry / Frequency Readouts**: `Roboto Mono` with `fontFeatureSettings = "tnum"` on every RPM, Hz, `mm/s` RMS, `g`-RMS, and bearing multiplier figure so live telemetry never jitters horizontally.
- **150% Font Scale Resilience**: Scrollable workbench containers, `heightIn(min = 48.dp)`, and adaptive `FlowRow` / wrapping labels prevent clipping at `fontScale = 1.5f`.

## 4. Navigation Paradigm & Signature `Canvas`
- **Split-Pane Tri-Axis FFT Waterfall & Fault-Marker Workbench**:
  - Upper Pane: Live ISO 10816 Velocity-RMS & 1X RPM Telemetry Strip + interactive `DualFftWaterfallCanvas` (stacked tri-axis accelerometer velocity spectrum + scrolling waterfall heatmap + acoustic mic FFT trace, draggable 1X RPM harmonic comb `1X–5X` with haptic detents, and toggleable color+label BPFO/BPFI/BSF/FTF/BPF fault cursors).
  - Lower Pane: Workbench Inspector Deck (`Spectrum & RPM`, `Bearings & BPF`, `Assets & History`, `AI Nameplate & Sync`) — stacked vertically on compact phones and side-by-side on expanded/landscape screens.

## 5. Native Android Superpowers
1. **Simultaneous SensorManager Accelerometer + AudioRecord DSP Fusion** with zero-permission deterministic Bench Signal Simulator fallback so cold start delivers immediate live FFT telemetry.
2. **Field Quick-Check Quick Settings Tile** (`FieldQuickCheckTileService`) to jump straight into a 10-second ISO severity snapshot.
3. **Jetpack Glance Home Widget** (`VibroRpmWidget`) + `shortcuts.xml` for Live FFT Workbench and Bearing Calculator.
