# 隐私政策 — VibroRpm

**生效日期:** 2026年12月28日
**开发者:** Northfield Software LTD (Maani Singh), 89 Queens Head Road, Birmingham, UK
**支持与隐私联系人:** maanindersinghsidhu@gmail.com
**官方网址:** https://maansinghsidhu.github.io/northfield-software-ltd/privacy-policy.html#vibro-rpm

## 1. 离线优先架构与零追踪
VibroRpm 旨在**在您的设备上 100% 离线**执行振动 FFT、轴承运动学故障计算、ISO 10816 速度 RMS 评估以及本地快照存储。VibroRpm 不包含**任何广告 SDK**，也没有**任何第三方行为分析追踪器**。

## 2. 传感器与麦克风权限
- **加速度计 (`SensorManager`)**: 仅在设备内存中独占处理，用于计算速度 RMS FFT 频谱。不上传原始波形数据。
- **麦克风 (`android.permission.RECORD_AUDIO`)**: 严格按需启用。仅当您明确从台架模拟器切换到实时双路融合并授予权限时访问。音频帧在内存中转换为频谱并立即丢弃。

## 3. 可选 Pro 功能（Google Play 计费、Firebase AI 逻辑与云同步）
- **Google Play 计费**: 订阅和一次性购买权益由 Google Play 直接处理。Northfield Software LTD 不收集或存储支付卡详细信息。
- **AI 铭牌扫描仪 (Pro)**: 当您主动选择电机铭牌照片并点击扫描铭牌时，该 图像和当前的谱峰摘要将通过加密 TLS 发送至 Google Firebase AI Logic（`gemini-2.5-flash`），专用于返回结构化的电机/轴承元数据和分诊说明。
- **可选 Google 登录与云同步 (Pro)**: 严格遵循“AI 与同步”选项卡中的用户意愿。已认证用户的设备档案、保存的 FFT 快照和自定义轴承存储在隔离的租户级 Cloud Firestore 数据库（`fleet-04-maani` 下的 `vibro-rpm`）中，仅限您认证的账号（`request.auth.uid`）访问。

## 4. 数据导出与删除
您可以随时导出设备群 JSON、CSV 或 PDF 巡检报告，或在应用内删除单条巡检和设备。如需请求删除云同步账号记录，请联系 `maanindersinghsidhu@gmail.com`。
