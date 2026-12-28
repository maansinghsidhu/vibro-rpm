# VibroRpm — Analisador FFT e RPM de Rolamentos

O **VibroRpm** (`com.northfield.vibrorpm`) é uma bancada de diagnóstico de campo comercial desenvolvida pela **Northfield Software LTD** para técnicos de manutenção preditiva, mecânicos industriais e engenheiros de HVAC.

## Principais Recursos
- **Cascata FFT de Sensor Dual em Painel Dividido**: Funde simultaneamente espectros de velocidade de acelerômetros MEMS triaxiais (`mm/s` RMS, `10–400+ Hz`) com espectros de microfone acústico (`dBFS`) e cascata térmica deslizante.
- **Bloqueio de RPM de Eixo 1X por Cepstrum e Pente de Harmônicos**: Trava automaticamente na RPM síncrona do 1X via estimativa de cepstrum real + pontuação de pente de harmônicos, ou arraste o pente 1X–5X diretamente no painel com detents hápticos.
- **Cursores de Falha Cinemática em Rolamentos**: Presets integrados SKF/NSK/FAG/Timken e calculadoras de geometria personalizada sobrepondo cursores **BPFO**, **BPFI**, **BSF**, **FTF** e **Frequência de Passagem de Palhetas HVAC (BPF)**.
- **Medição de Severidad ISO 10816 / 20816**: Classificação instantânea de velocidade RMS em Zonas A/B/C/D nas Classes de Máquina I–IV.
- **Funcionamento 100% Offline e Extensões Pro**: Opera totalmente sem conexão com a internet e sem anúncios; os recursos opcionais Pro desbloqueiam OCR de placas de motor com **Gemini 2.5 Flash**, certificados PDF de falhas com marca, perfis de frota ilimitados e sincronização multi-tenant no Cloud Firestore.
- **Superpoderes Nativos do Android**: Tile de Verificação Rápida em Configurações Rápidas (`FieldQuickCheckTileService`), Widget de Tela Inicial Jetpack Glance (`VibroRpmWidget`) e Atalhos de Aplicativo.

## Privacidade e Segurança
- Zero anúncios, zero SDKs de análise de terceiros.
- O microfone (`RECORD_AUDIO`) é estritamente opcional e usado apenas durante a captura FFT acústica ao vivo.
- Consulte [PRIVACY_POLICY.md](../PRIVACY_POLICY.md) e a [Política de Privacidade da Northfield Software](https://maaninsinghsidhu.github.io/northfield-software-ltd/privacy-policy.html#vibro-rpm).

## Compilação
```bash
./gradlew assembleDebug testDebugUnitTest
```
