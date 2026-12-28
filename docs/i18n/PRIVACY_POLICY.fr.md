# Politique de Confidentialité — VibroRpm

**Date d'entrée en vigueur :** 28 décembre 2026
**Développeur :** Northfield Software LTD (Maani Singh), 89 Queens Head Road, Birmingham, Royaume-Uni
**Contact Support & Confidentialité :** maanindersinghsidhu@gmail.com
**URL Web Officielle :** https://maaninsinghsidhu.github.io/northfield-software-ltd/privacy-policy.html#vibro-rpm

## 1. Architecture 100 % hors-ligne et absence de suivi
VibroRpm est conçu pour effectuer des analyses FFT de vibrations, des calculs de défauts cinématiques de roulements, une évaluation de la vitesse RMS ISO 10816 et un stockage local d'instantanés **100 % hors-ligne sur votre appareil**. VibroRpm ne contient **aucun SDK publicitaire** ni **aucun traqueur d'analyse comportementale tiers**.

## 2. Permissions des capteurs et du microphone
- **Accéléromètre (`SensorManager`)** : traité exclusivement en mémoire sur votre appareil pour calculer les spectres FFT de vitesse RMS. Les formes d'onde brutes ne sont pas téléchargées.
- **Microphone (`android.permission.RECORD_AUDIO`)** : strictement optionnel. Accessible uniquement lorsque vous passez explicitement du simulateur d'banc à la fusion double en direct et accordez l'autorisation. Les trames audio sont transformées en mémoire en spectres de fréquence et immédiatement supprimées.

## 3. Fonctionnalités Pro optionnelles (Google Play Billing, Firebase AI Logic et Cloud Sync)
- **Google Play Billing** : les abonnements et les achats intégrés sont traités directement par Google Play. Northfield Software LTD ne collecte ni ne stocke les informations de carte bancaire.
- **Scanner de plaque moteur IA (Pro)** : lorsque vous sélectionnez volontairement la photo d'une plaque moteur et appuyez sur Scanner la plaque, cette image et le résumé des pics spectraux actuels sont envoyés via TLS chiffré à Google Firebase AI Logic (`gemini-2.5-flash`) exclusivement pour renvoyer des métadonnées structurées et des notes de triage.
- **Connexion Google optionnelle et synchronisation Cloud (Pro)** : strictement optionnel dans l'onglet IA & Synchro. Les profils de machines, instantanés FFT et roulements personnalisés des utilisateurs authentifiés sont stockés dans une base de données Cloud Firestore isolée par tenant (`vibro-rpm` sous `fleet-04-maani`) accessible uniquement par votre compte authentifié (`request.auth.uid`).

## 4. Exportation et suppression des données
Vous pouvez exporter votre JSON de parc, vos rapports CSV ou PDF à tout moment ou supprimer des machines et inspections individuellement dans l'application. Pour demander la suppression des enregistrements cloud synchronisés, contactez `maanindersinghsidhu@gmail.com`.
