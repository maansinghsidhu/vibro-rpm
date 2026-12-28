# VibroRpm (`vibro-rpm`) — Bespoke Commercial Google Play Specification

- **Global Portfolio Number:** App #78 of 150 (Wave 3 · Position #18/30)
- **Package ID:** `com.northfield.vibrorpm`
- **Google Play Title (`<= 30` chars):** `VibroRpm: Bearing FFT & RPM`
- **Cluster & Pillar:** `B4` — Audio DSP, Acoustic Physics, Timegrapher, Bioacoustics & Signal Labs (Pillar B — Multimodal AI Scanner, Vision, Audio & Document Studios)
- **Research Rubric Score:** **95/100**
- **Firebase Blaze Project:** `fleet-04-maani`
- **Identity Platform Auth Tenant ID (`FIREBASE_TENANT_ID`):** `vibro-rpm-xkvsx`
- **Named Cloud Firestore Database ID (`FIRESTORE_DATABASE_ID`):** `vibro-rpm`
- **Privacy Policy URL:** `https://maansinghsidhu.github.io/northfield-software-ltd/privacy-policy.html#vibro-rpm`

---

## 1. Market Research & Competitor Gap Evidence
- **Value Proposition:** Bearing, motor & HVAC fan FFT vibration, RPM & fault-frequency analyzer
- **Competitor Gap Verified:** Spectroid, Vibration Analyzer, and phyphox output raw unlabelled FFT spikes or accelerometer traces without computing shaft 1X RPM harmonic combs, HVAC fan blade-pass frequencies, ISO 10816 velocity-RMS severity, or bearing BPFO/BPFI/BSF/FTF fault markers.
- **Primary ASO Keyword:** `vibration fft rpm analyzer`
- **Secondary ASO Keywords:** `bearing fault frequency`, `motor shaft rpm meter`, `hvac fan vibration test`

## 2. Strictly Bespoke UX & Visual Identity (ZERO Starter Templates Allowed)
- **UX Navigation Paradigm (Build Ground-Up):** **Split-Pane Tri-Axis FFT Waterfall & Fault-Marker Workbench**
- **Design Archetype:** Industrial Fluke Yellow & Machined Steel Telemetry
- **Verified Light/Dark Brand Palette (`>= 4.5:1` WCAG Contrast):**
  - Light Surface: `#F3F5F7` · Dark Surface: `#0E1318`
  - Primary Accent: `#E5A00D` · Secondary Accent: `#1E88E5`
- **Typography Pairing:** Chakra Petch + Roboto Mono (use `fontFeatureSettings = "tnum"` on all numeric metrics/calculators).
- **Signature Custom Compose `Canvas` / Interactive Control:** Split tri-axis accelerometer + acoustic FFT waterfall with draggable 1X RPM harmonic comb and color-coded BPFO/BPFI/BSF/FTF fault cursors
- **Native Android Superpower:** Simultaneous High-Rate SensorManager Accelerometer + AudioRecord DSP Fusion & Field Quick-Check Settings Tile
- **Permissions Policy:** `android.permission.RECORD_AUDIO`

## 3. Core Pure-Kotlin Domain Engine
Dual-domain Welch-averaged Hann FFT fusing 3-axis MEMS accelerometer (g-RMS integrated to mm/s velocity) and acoustic mic input, with cepstrum 1X shaft-RPM lock, envelope demodulation, and bearing kinematic fault calculators (BPFO, BPFI, BSF, FTF).

## 4. Two-Tier Commercial Value & Monetization (Google Play Billing Library v8)

### Generous Free Tier (100% Offline-Capable, Zero Forced Login, Zero Ads)
- 100% offline live 3-axis accelerometer + acoustic FFT spectrum analyzer with lockable 1X shaft-RPM harmonic comb and zero ads
- Built-in bearing kinematic calculator (BPFO, BPFI, BSF, FTF) and fan blade-pass frequency cursor overlay
- ISO 10816/20816 vibration velocity-RMS severity band readout for a single active machine profile
- Basic CSV spectrum peak table and plain-text inspection readout export

### High-Converting Paid Pro Tier (`com.android.billingclient:billing-ktx:8.0.0`)
- **Play Billing Product IDs & Pricing:**
  - Monthly Subscription (`vibrorpm_pro_monthly`): `$6.99/mo`
  - Annual Subscription (`vibrorpm_pro_yearly`): `$49.99/yr` *(highlighted best-value plan)*
  - Lifetime One-Time Unlock (`vibrorpm_pro_lifetime`): `$79.99`
- **Pro Features:**
- Firebase AI Logic (gemini-2.5-flash) nameplate OCR-to-bearing-geometry parser and automated FFT fault-triage summary
- Team asset registry and inspection sync via Firebase Auth (Google Sign-In) and Named Cloud Firestore DB
- Branded client/maintenance-ready PDF vibration & bearing fault certificate with annotated spectrum plots
- Unlimited machine asset fleet, baseline-vs-current waterfall trend comparison, and custom bearing library presets
- **Firebase AI Logic (`com.google.firebase:firebase-ai` -> `gemini-2.5-flash`):**
  Multimodal motor/bearing nameplate scanner via Firebase AI Logic (gemini-2.5-flash): pick a nameplate photo to auto-extract poles, rated RPM, and SKF/NSK bearing geometry JSON, then triage FFT peak anomalies into actionable maintenance priorities.
  *(Must support deterministic offline/CI preview fallback when `google-services.json` is absent in untrusted PR CI or device is offline, and live `Firebase.ai.generativeModel("gemini-2.5-flash")` when `google-services.json` is present!)*
- **Multi-Device Cloud Sync (Identity Platform Tenant + Named Firestore DB):**
  - Tenant-scoped `FirebaseAuth`: `FirebaseAuth.getInstance().apply { tenantId = BuildConfig.FIREBASE_TENANT_ID }` + Google Credential Manager sign-in (strictly optional in Settings/Sync — never block cold start!).
  - Named `FirebaseFirestore`: `FirebaseFirestore.getInstance(FirebaseApp.getInstance(), BuildConfig.FIRESTORE_DATABASE_ID)` syncing owner-scoped collections (`machines`, `fft_inspections`, `bearing_specs`) under `/users/{uid}/records/<collection>/items/{docId}`, `/users/{uid}/backups/{docId}`, `/users/{uid}/preferences/{docId}`, and `/users/{uid}/ai_history/{docId}`.

## 5. Required Skills for This App's Dedicated Builder Chat
- `android-design-craft`
- `ui-ux-craft`
- `firebase-ai-logic-basics`
- `firebase-auth-basics`
- `firestore-rules-author`
- `backend-resilience`
- `app-security-audit`
- `release-readiness-gate`

## 6. Mandatory Maestro KVM E2E Flows
- `.maestro/01-dual-sensor-fft-rpm-lock.yaml`
- `.maestro/02-bearing-fault-cursor-overlay.yaml`
- `.maestro/03-iso-severity-snapshot-csv.yaml`
