# VibroRpm — Analizzatore FFT e RPM per Cuscinetti

**VibroRpm** (`com.commercial.vibrorpm` / `com.northfield.vibrorpm`) è un banco di lavoro commerciale per diagnostica di campo Android sviluppato da **Northfield Software LTD** per tecnici di manutenzione predittiva, meccanici e ingegneri HVAC.

## Funzionalità Principali
- **Cascata FFT a Sensori Doppi**: Fonde simultaneamente gli spettri di velocità di accelerometri MEMS triassiali (`mm/s` RMS, `10–400+ Hz`) con gli spettri del microfono acustico (`dBFS`) e una cascata termica a scorrimento.
- **Blocco RPM Albero 1X con Cepstrum & Pettine Armonico**: Blocca automaticamente la velocità sincrona 1X dell'albero tramite stima real-cepstrum, oppure trascina il pettine 1X–5X direttamente sul canvas con scatti tattili.
- **Cursori Guasto Cinematici Cuscinetti**: Preimpostazioni integrate SKF/NSK/FAG/Timken e calcolatori geometrici personalizzati per **BPFO**, **BPFI**, **BSF**, **FTF** e **frequenza di passaggio pale HVAC (BPF)**.
- **Valutazione Severità ISO 10816 / 20816**: Classificazione istantanea della velocità RMS in Zone A/B/C/D per Classi Macchina I–IV.
- **Offline-First ed Estensioni Pro**: Funziona al 100% offline senza login obbligatorio e zero annunci; le estensioni Pro sbloccano l'OCR targhetta motore **Gemini 2.5 Flash**, certificati PDF di guasto firmati, profili flotta illimitati e sincronizzazione Cloud Firestore multi-tenant.
- **Superpoteri Android Nativi**: Tile Quick Settings per controllo rapido di campo (`FieldQuickCheckTileService`), Widget Home Jetpack Glance (`VibroRpmWidget`) e Scorciatoie App.

## Privacy e Sicurezza
- Zero annunci, zero SDK di analisi di terze parti.
- Il microfono (`RECORD_AUDIO`) è rigorosamente opzionale e viene utilizzato solo durante la cattura FFT acustica live.
- Vedi [PRIVACY_POLICY.md](../PRIVACY_POLICY.md).

## Compilazione
```bash
./gradlew assembleDebug testDebugUnitTest
```
