# VibroRpm — Analizador FFT y RPM de Rodamientos

**VibroRpm** (`com.northfield.vibrorpm`) es una mesa de trabajo comercial de diagnóstico de campo desarrollada por **Northfield Software LTD** para técnicos de mantenimiento predictivo, mecánicos de planta e ingenieros de HVAC.

## Capacidades Principales
- **Cascada FFT de Sensor Dual de Panel Dividido**: Fusiona simultáneamente espectros de velocidad de acelerómetros MEMS triaxiales (`mm/s` RMS, `10–400+ Hz`) con espectros de micrófono acústico (`dBFS`) y una cascada térmica deslizante.
- **Bloqueo de RPM de Eje 1X por Cepstrum y Peine de Armónicos**: Se bloquea automáticamente en la RPM sincrónica del 1X mediante estimación de cepstrum real + puntuación de peine de armónicos, o arrastre el peine 1X–5X directamente en el lienzo con topes hápticos.
- **Cursores de Falla Cinemática de Rodamientos**: Presets integrados de SKF/NSK/FAG/Timken y calculadoras de geometría personalizada que superponen cursores **BPFO**, **BPFI**, **BSF**, **FTF** y **Frecuencia de Paso de Álabes HVAC (BPF)**.
- **Medición de Severidad ISO 10816 / 20816**: Clasificación instantánea de velocidad RMS en Zonas A/B/C/D a través de Clases de Máquina I–IV.
- **Funcionamiento 100% Offline y Extensiones Pro**: Funciona completamente sin conexión a internet y sin anuncios; las funciones opcionales Pro desbloquean OCR de placas de motor con **Gemini 2.5 Flash**, certificados PDF de fallas con marca, perfiles de flota ilimitados y sincronización multi-tenant en Cloud Firestore.
- **Superpoderes Nativos de Android**: Tile de verificación rápida en Ajustes Rápidos (`FieldQuickCheckTileService`), Widget de Pantalla de Inicio Jetpack Glance (`VibroRpmWidget`) y Accesos Directos de Aplicación.

## Privacidad y Seguridad
- Cero anuncios, cero SDKs de análisis de terceros.
- El micrófono (`RECORD_AUDIO`) es estrictamente opcional y se utiliza únicamente durante la captura FFT acústica en vivo.
- Consulte [PRIVACY_POLICY.md](../PRIVACY_POLICY.md) y la [Política de Privacidad de Northfield Software](https://maaninsinghsidhu.github.io/northfield-software-ltd/privacy-policy.html#vibro-rpm).

## Compilación
```bash
./gradlew assembleDebug testDebugUnitTest
```
