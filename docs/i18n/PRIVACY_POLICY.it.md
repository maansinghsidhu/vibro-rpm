# Informativa sulla Privacy — VibroRpm

**Data di entrata in vigore:** 28 dicembre 2026
**Sviluppo:** Northfield Software LTD (Maani Singh), 89 Queens Head Road, Birmingham, UK
**Contatto Supporto e Privacy:** maanindersinghsidhu@gmail.com
**URL Web Ufficiale:** https://maansinghsidhu.github.io/northfield-software-ltd/privacy-policy.html#vibro-rpm

## 1. Architettura Offline-First e Assenza di Tracciamento
VibroRpm è progettato per eseguire analisi FFT delle vibrazioni, calcoli di guasto cinematico dei cuscinetti, valutazione della velocità RMS ISO 10816 e archiviazione locale delle istantanee **al 100% offline sul tuo dispositivo**. VibroRpm non contiene **alcun SDK pubblicitario** né **tracker di analisi comportamentale di terze parti**.

## 2. Autorizzazioni Sensori e Microfono
- **Accelerometro (`SensorManager`)**: Elaborato esclusivamente in memoria sul dispositivo per calcolare gli spettri FFT della velocità RMS. Le forme d'onda grezze non vengono caricate.
- **Microfono (`android.permission.RECORD_AUDIO`)**: Rigorosamente opzionale. Accessibile solo quando si passa esplicitamente dal Simulatore di Banco alla Fusione Doppia Live e si concede l'autorizzazione. I fotogrammi audio vengono trasformati in memoria in spettri di frequenza ed eliminati immediatamente.

## 3. Funzionalità Pro Opzionali (Google Play Billing, Firebase AI Logic e Cloud Sync)
- **Google Play Billing**: Gli abbonamenti e gli acquisti una tantum sono gestiti direttamente da Google Play. Northfield Software LTD non raccoglie né memorizza dati di carte di pagamento.
- **Scanner Targhetta IA (Pro)**: Quando selezioni volontariamente la foto della targhetta di un motore e tocchi Scansiona Targhetta, l'immagine e il riepilogo dei picchi spettrali correnti vengono inviati tramite TLS crittografato a Google Firebase AI Logic (`gemini-2.5-flash`) esclusivamente per estrarre metadati strutturati di motori/cuscinetti e note di triage.
- **Google Sign-In e Cloud Sync Opzionali (Pro)**: Scelta rigorosamente opt-in dalla scheda IA e Sincronizzazione. I profili macchina, le istantanee FFT salvate e i cuscinetti personalizzati degli utenti autenticati sono archiviati in un database Cloud Firestore multi-tenant isolato (`vibro-rpm` sotto `fleet-04-maani`) accessibile solo al tuo account autenticato (`request.auth.uid`).

## 4. Esportazione ed Eliminazione dei Dati
Puoi esportare il JSON della flotta, CSV o report di ispezione PDF in qualsiasi momento o eliminare singole ispezioni e macchine all'interno dell'app. Per richiedere l'eliminazione dei record dell'account sincronizzati sul cloud, contatta `maanindersinghsidhu@gmail.com`.
