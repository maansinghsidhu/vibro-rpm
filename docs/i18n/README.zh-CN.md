# VibroRpm — 轴承 FFT 与转速振动分析器

**VibroRpm** (`com.commercial.vibrorpm` / `com.northfield.vibrorpm`) 是由 **Northfield Software LTD** 为预测性维护技术人员、机械师和 HVAC 工程师打造的商业级 Android 现场诊断工作台。

## 核心功能
- **双传感器 FFT 瀑布图**: 同时将三轴 MEMS 加速度计速度谱（`mm/s` RMS, `10–400+ Hz`）与声学麦克风谱（`dBFS`）及滚动热力瀑布图进行融合。
- **倒谱 1X 轴转速锁定与谐波梳齿**: 通过实倒谱和谐波梳齿评分自动锁定同步 1X 轴转速，或在画布上带触觉卡点直接拖动 1X–5X 梳齿。
- **轴承运动学故障光标**: 内置 SKF/NSK/FAG/Timken 预设及自定义几何计算器，可叠加 **BPFO**、**BPFI**、**BSF**、**FTF** 和 **HVAC 叶片通过频率 (BPF)** 光标。
- **ISO 10816 / 20816 严重度计量**: 即时完成机组类别 I–IV 的 A/B/C/D 区速度 RMS 分类。
- **离线优先与 Pro 扩展**: 100% 离线运行，无登录墙且零广告；Pro 扩展解锁 **Gemini 2.5 Flash** 铭牌 OCR 轴承提取、品牌化 PDF 故障证书、无限设备群档案以及多租户 Cloud Firestore 同步。
- **原生 Android 超能力**: 现场快速检查快捷设置磁贴（`FieldQuickCheckTileService`）、Jetpack Glance 主屏幕小组件（`VibroRpmWidget`）及应用快捷方式。

## 隐私与安全
- 零广告，零第三方分析 SDK。
- 麦克风（`RECORD_AUDIO`）严格按需启用，仅在实时声学 FFT 采集期间使用。
- 请参阅 [PRIVACY_POLICY.md](../PRIVACY_POLICY.md)。

## 构建
```bash
./gradlew assembleDebug testDebugUnitTest
```
