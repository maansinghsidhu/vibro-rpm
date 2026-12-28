# VibroRpm — Lager-FFT- &amp; Drehzahl-Analysator

**VibroRpm** (`com.northfield.vibrorpm`) ist eine kommerzielle Felddiagnose-Werkbank, entwickelt von **Northfield Software LTD** für Instandhaltungstechniker, Maschinentechniker und HLK-Ingenieure (HVAC).

## Hauptfunktionen
- **Zweiteiliger Dual-Sensor-FFT-Wasserfall**: Führt gleichzeitig triaxiale MEMS-Beschleunigungsmesser-Geschwindigkeitsspektren (`mm/s` RMS, `10–400+ Hz`) mit akustischen Mikrofonspektren (`dBFS`) und einem scrollenden thermischen Wasserfall zusammen.
- **Cepstrum 1X Wellen-RPM-Sperre &amp; Harmonischenkamm**: Automatische Sperrung der synchronen 1X-Wwellendrehzahl über Echtrepstrum + Harmonischenkombewertung oder ziehen Sie den 1X–5X-Kamm direkt mit haptischen Rasten über das Spektrum.
- **Kinematische Lagerschadens-Cursor**: Integrierte SKF-, NSK-, FAG- und Timken-Voreinstellungen sowie kundenspezifische Geometrierechner überlagern **BPFO**-, **BPFI**-, **BSF**-, **FTF**- und **HVAC-Schaufeldurchgangsfrequenz (BPF)**-Cursor.
- **ISO 10816 / 20816 Schweregradmessung**: Sofortige Klassifizierung der RMS-Geschwindigkeit in Zonen A/B/C/D für Maschinenklassen I–IV.
- **100% Offline &amp; Pro-Erweiterungen**: Läuft vollständig offline ohne Internetverbindung und ohne Werbung; optionale Pro-Funktionen schalten Motortypenschild-OCR mit **Gemini 2.5 Flash**, kundenfertige PDF-Zertifikate, unbegrenzte Flottenprofile und Cloud Firestore-Synchronisierung frei.
- **Native Android-Superkräfte**: Schnellcheck-Kachel in den Schnelleinstellungen (`FieldQuickCheckTileService`), Jetpack Glance Startbildschirm-Widget (`VibroRpmWidget`) und App-Verknüpfungen.

## Datenschutz und Sicherheit
- Keine Werbung, keine Analyse-SDKs von Drittanbietern.
- Das Mikrofon (`RECORD_AUDIO`) ist streng optional und wird nur während der akustischen Live-FFT-Erfassung verwendet.
- Siehe [PRIVACY_POLICY.md](../PRIVACY_POLICY.md) und die [Datenschutzrichtlinie von Northfield Software](https://maaninsinghsidhu.github.io/northfield-software-ltd/privacy-policy.html#vibro-rpm).

## Kompilierung
```bash
./gradlew assembleDebug testDebugUnitTest
```
