# プライバシーポリシー — VibroRpm

**発効日:** 2026年12月28日
**開発者:** Northfield Software LTD (Maani Singh), 89 Queens Head Road, Birmingham, UK
**サポート & プライバシー連絡先:** maanindersinghsidhu@gmail.com
**公式ウェブURL:** https://maansinghsidhu.github.io/northfield-software-ltd/privacy-policy.html#vibro-rpm

## 1. オフラインファーストアーキテクチャ & トラッキングなし
VibroRpmは、振動FFT、ベアリング運動学的故障計算、ISO 10816速度RMS評価、およびローカルスナップショット保存を**デバイス上で100%オフライン**で実行するように設計されています。VibroRpmには**広告SDK**や**サードパーティ製行動分析トラッカー**は含まれていません。

## 2. センサーとマイクの権限
- **加速度計（`SensorManager`）**: 速度RMS FFTスペクトルを計算するために、デバイス上のメモリ内で排他的に処理されます。生の波形はアップロードされません。
- **マイク（`android.permission.RECORD_AUDIO`）**: 厳密にオプションです。ベンチシミュレーターからライブデュアル融合に明示的に切り替え、権限を付与した場合にのみアクセスされます。音声フレームはメモリ内で周波数スペクトルに変換され、即座に破棄されます。

## 3. オプションのPro機能（Google Play Billing、Firebase AI Logic、クラウド同期）
- **Google Play Billing**: サブスクリプションおよび買い切りの購入権利は、Google Playによって直接処理されます。Northfield Software LTDは決済カードの詳細を収集または保存しません。
- **AI銘板スキャナー（Pro）**: モーター銘板の写真を自発的に選択して[銘板をスキャン]をタップすると、その画像と現在のスペクトルピークサマリーが、構造化されたモーター/ベアリングメタデータとトリアージノートを返すためだけに、暗号化されたTLS経由でGoogle Firebase AI Logic（`gemini-2.5-flash`）に送信されます。
- **オプションのGoogleログイン & クラウド同期（Pro）**: [AI & 同期]タブから厳密にオプトインで行われます。認証されたユーザーのマシンプロファイル、保存されたFFTスナップショット、およびカスタムベアリングは、認証されたアカウント（`request.auth.uid`）のみがアクセスできる分離されたテナントスコープのCloud Firestoreデータベース（`fleet-04-maani`下の`vibro-rpm`）に保存されます。

## 4. データのエクスポートと削除
いつでもフリートJSON、CSV、またはPDF検査レポートをエクスポートしたり、アプリ内で個々の検査やマシンを削除したりできます。クラウド同期されたアカウントレコードの削除をリクエストするには、`maanindersinghsidhu@gmail.com`までご連絡ください。
