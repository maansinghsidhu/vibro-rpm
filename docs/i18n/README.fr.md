# VibroRpm — Analyseur FFT &amp; RPM de roulements

**VibroRpm** (`com.northfield.vibrorpm`) est un établi de diagnostic de terrain commercial développé par **Northfield Software LTD** pour les techniciens de maintenance prédictive, les mécaniciens industriels et les ingénieurs CVC (HVAC).

## Capacités Principales
- **Cascade FFT à double capteur et panneau divisé** : fusionne simultanément les spectres de vitesse d'accéléromètres MEMS triaxiaux (`mm/s` RMS, `10–400+ Hz`) avec les spectres de microphone acoustique (`dBFS`) et une cascade thermique défilante.
- **Verrouillage RPM d'arbre 1X par Cepstrum et peigne d'harmoniques** : se verrouille automatiquement sur la vitesse synchrone 1X via estimation cepstrum réelle + score de peigne, ou glissez le peigne 1X–5X directement sur l'écran avec crans haptiques.
- **Curseurs de défauts cinématiques de roulements** : préréglages intégrés SKF, NSK, FAG, Timken et calculateurs de géométrie personnalisée superposant les curseurs **BPFO**, **BPFI**, **BSF**, **FTF** et **Fréquence de passage d'aubes HVAC (BPF)**.
- **Mesure de sévérité ISO 10816 / 20816** : classification instantanée de la vitesse RMS en Zones A/B/C/D pour les classes de machines I–IV.
- **Fonctionnement 100% hors-ligne et extensions Pro** : fonctionne entièrement sans connexion internet et sans publicité ; les fonctionnalités optionnelles Pro débloquent l'OCR de plaques moteur par **Gemini 2.5 Flash**, les certificats de défauts PDF personnalisés, les parcs de machines illimités et la synchronisation multi-tenant Cloud Firestore.
- **Superpouvoirs natifs Android** : tuile de vérification rapide dans les paramètres rapides (`FieldQuickCheckTileService`), widget d'écran d'accueil Jetpack Glance (`VibroRpmWidget`) et raccourcis d'application.

## Confidentialité et Sécurité
- Zéro publicité, zéro SDK d'analyse tiers.
- Le microphone (`RECORD_AUDIO`) est strictement optionnel et utilisé uniquement lors de la capture FFT acoustique en direct.
- Consultez [PRIVACY_POLICY.md](../PRIVACY_POLICY.md) et la [Politique de confidentialité de Northfield Software](https://maaninsinghsidhu.github.io/northfield-software-ltd/privacy-policy.html#vibro-rpm).

## Compilation
```bash
./gradlew assembleDebug testDebugUnitTest
```
