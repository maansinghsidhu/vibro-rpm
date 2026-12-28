# VibroRpm — ベアリングFFT & RPM振動アナライザー

**VibroRpm** (`com.commercial.vibrorpm` / `com.northfield.vibrorpm`) は、予測保全技術者、ミリライト、HVACエンジニア向けにNorthfield Software LTDによって開発された商用Android現場診断ワークベンチです。

## 主な機能
- **デュアルセンサーFFTウォーターフォール**: 3軸MEMS加速度計の速度スペクトル（`mm/s` RMS、`10–400+ Hz`）と音響マイクスペクトル（`dBFS`）、スクロールするサーマルウォーターフォールを同時に融合します。
- **ケプストラム1XシャフトRPMロック & 高調波コーム**: リアルケプストラム + 高調波コームスコアリングから同期1XシャフトRPMを自動ロックするか、触覚ディテントを使用してキャンバス上で1X〜5Xコームを直接ドラッグします。
- **ベアリング運動学的故障カーソル**: 内蔵のSKF/NSK/FAG/Timkenプリセットおよびカスタムジオメトリ計算機により、**BPFO**、**BPFI**、**BSF**、**FTF**、および**HVACブレードパス周波数（BPF）**カーソルをオーバーレイします。
- **ISO 10816 / 20816重要度測定**: マシンクラスI〜IVにわたるゾーンA/B/C/D速度RMS分類を即座に行います。
- **オフラインファースト & Pro拡張**: ログインウォールなし、広告なしで100%オフラインで動作します。オプションのPro版では、**Gemini 2.5 Flash**銘板OCRによるベアリング抽出、ブランド付きPDF故障証明書、無制限のフリートプロファイル、マルチテナントCloud Firestore同期がアンロックされます。
- **ネイティブAndroidスーパーパワー**: フィールドクイックチェッククイック設定タイル（`FieldQuickCheckTileService`）、Jetpack Glanceホーム画面ウィジェット（`VibroRpmWidget`）、およびアプリショートカット。

## プライバシーとセキュリティ
- 広告なし、サードパーティ製分析SDKなし。
- マイク（`RECORD_AUDIO`）は厳密にオプションであり、ライブ音響FFTキャプチャ中のみ使用されます。
- [PRIVACY_POLICY.md](../PRIVACY_POLICY.md) を参照してください。

## ビルド
```bash
./gradlew assembleDebug testDebugUnitTest
```
