# Datenschutzrichtlinie — VibroRpm

**Gültig ab:** 28. Dezember 2026
**Entwickler:** Northfield Software LTD (Maani Singh), 89 Queens Head Road, Birmingham, Vereinigtes Königreich
**Support- &amp; Datenschutz-Kontakt:** maanindersinghsidhu@gmail.com
**Offizielle Web-URL:** https://maaninsinghsidhu.github.io/northfield-software-ltd/privacy-policy.html#vibro-rpm

## 1. 100% Offline-Architektur &amp; Keine Verfolgung
VibroRpm wurde entwickelt, um Schwingungs-FFT-Analysen, kinematische Lagerschadensberechnungen, ISO 10816 RMS-Geschwindigkeitsbewertungen und die lokale Speicherung von Schnappschüssen **zu 100% offline auf Ihrem Gerät** durchzuführen. VibroRpm enthält **keine Werbe-SDKs** und **keine Verhaltensanalyse-Tracker von Drittanbietern**.

## 2. Sensor- &amp; Mikrofonberechtigungen
- **Beschleunigungsmesser (`SensorManager`)**: Wird ausschließlich im Arbeitsspeicher Ihres Geräts verarbeitet, um RMS-Geschwindigkeits-FFT-Spektren zu berechnen. Rohdaten von Zeitreihen-Wellenformen werden nicht hochgeladen.
- **Mikrofon (`android.permission.RECORD_AUDIO`)**: Streng optional. Wird nur aufgerufen, wenn Sie explizit vom Prüfstand-Simulator zur Live-Dualfusion wechseln und die Berechtigung erteilen. Audioframes werden im Speicher in Frequenzspektren umgewandelt und sofort verworfen.

## 3. Optionale Pro-Funktionen (Google Play Billing, Firebase AI Logic &amp; Cloud Sync)
- **Google Play Billing**: Abonnements und einmalige Kaufberechtigungen werden direkt von Google Play abgewickelt. Northfield Software LTD erfasst oder speichert keine Zahlungskartendaten.
- **KI-Motortypenschild-Scanner (Pro)**: Wenn Sie freiwillig ein Motortypenschildfoto auswählen und Typenschild scannen tippen, werden dieses Bild und die aktuellen Spektralspitzen über verschlüsseltes TLS an Google Firebase AI Logic (`gemini-2.5-flash`) gesendet, ausschließlich um strukturierte Motoren-/Lager-Metadaten und Diagnosehinweise zurückzugeben.
- **Optionaler Google-Login &amp; Cloud-Sync (Pro)**: Streng optional über den KI- &amp; Sync-Tab. Maschinenprofile, gespeicherte FFT-Schnappschüsse und benutzerdefinierte Lager authentifizierter Benutzer werden in einer mandantenisolierten Cloud Firestore-Datenbank (`vibro-rpm` unter `fleet-04-maani`) gespeichert, auf die nur Ihr authentifiziertes Konto (`request.auth.uid`) zugreifen kann.

## 4. Datenexport &amp; -löschung
Sie können Ihr Flotten-JSON, CSV- oder PDF-Inspektionsberichte jederzeit exportieren oder einzelne Inspektionen und Maschinen in der App löschen. Um die Löschung von in der Cloud synchronisierten Kontodatensätzen zu beantragen, wenden Sie sich an `maanindersinghsidhu@gmail.com`.
