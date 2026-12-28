# Privacy Policy — VibroRpm

**Effective Date:** December 28, 2026
**Developer:** Northfield Software LTD (Maani Singh), 89 Queens Head Road, Birmingham, UK
**Support & Privacy Contact:** maanindersinghsidhu@gmail.com
**Official Web URL:** https://maansinghsidhu.github.io/northfield-software-ltd/privacy-policy.html#vibro-rpm

## 1. Offline-First Architecture & Zero Tracking
VibroRpm is designed to perform vibration FFT, bearing kinematic fault calculations, ISO 10816 velocity-RMS evaluation, and local snapshot storage **100% offline on your device**. VibroRpm contains **no advertising SDKs** and **no third-party behavioral analytics trackers**.

## 2. Sensor & Microphone Permissions
- **Accelerometer (`SensorManager`)**: Processed exclusively in-memory on your device to compute velocity-RMS FFT spectra. Raw time-series waveforms are not uploaded.
- **Microphone (`android.permission.RECORD_AUDIO`)**: Strictly optional. Only accessed when you explicitly switch from Bench Simulator to Live Dual Fusion and grant permission. Audio frames are transformed in-memory to frequency spectra and discarded immediately.

## 3. Optional Pro Features (Google Play Billing, Firebase AI Logic & Cloud Sync)
- **Google Play Billing**: Subscription and one-time purchase entitlements are processed directly by Google Play. Northfield Software LTD does not collect or store payment card details.
- **AI Nameplate Scanner (Pro)**: When you voluntarily select a motor nameplate photo and tap Scan Nameplate, that image and current spectral peak summary are sent via encrypted TLS to Google Firebase AI Logic (`gemini-2.5-flash`) solely to return structured motor/bearing metadata and triage notes.
- **Optional Google Sign-In & Cloud Sync (Pro)**: Strictly opt-in from the AI & Sync tab. Authenticated users' machine profiles, saved FFT snapshots, and custom bearings are stored in an isolated tenant-scoped Cloud Firestore database (`vibro-rpm` under `fleet-04-maani`) accessible only to your authenticated account (`request.auth.uid`).

## 4. Data Export & Deletion
You can export your fleet JSON, CSV, or PDF inspection reports anytime or delete individual inspections and machines inside the app. To request deletion of cloud-synced account records, contact `maanindersinghsidhu@gmail.com`.
