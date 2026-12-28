# VibroRpm — 베어링 FFT & RPM 진동 분석기

**VibroRpm**(`com.commercial.vibrorpm` / `com.northfield.vibrorpm`)은 예측 유지보수 기술자, 현장 정비사 및 HVAC 엔지니어를 위해 Northfield Software LTD가 구축한 상용 Android 현장 진단 워크벤치입니다.

## 핵심 기능
- **분할창 듀얼 센서 FFT 폭포수 차트**: 3축 MEMS 가속도계 속도 스펙트럼(`mm/s` RMS, `10–400+ Hz`)과 오디오 마이크 스펙트럼(`dBFS`), 스크롤링 열화 폭포수 기록을 동시에 융합합니다.
- **셉스트럼 1X 샤프트 RPM 잠금 & 하모닉 빗살**: 리얼 셉스트럼 + 하모닉 빗살 스코어링에서 동기식 1X 샤프트 RPM을 자동 잠금하거나, 햅틱 디텐트를 사용하여 캔버스에서 1X–5X 빗살을 직접 드래그합니다.
- **베어링 동역학적 결함 커서**: 내장된 SKF/NSK/FAG/Timken 프리셋 및 사용자 정의 형상 계산기를 통해 **BPFO**, **BPFI**, **BSF**, **FTF** 및 **HVAC 블레이드 통과 주파수(BPF)** 커서를 오버레이합니다.
- **ISO 10816 / 20816 심각도 측정**: 기계 등급 I–IV 전반의 구역 A/B/C/D 속도 RMS 분류를 즉시 수행합니다.
- **오프라인 우선 & Pro 확장**: 로그인 벽 없이 100% 오프라인으로 작동하며 광고가 없습니다. 선택적 Pro 기능으로 **Gemini 2.5 Flash** 명판 OCR 베어링 추출, 브랜드 PDF 결함 인증서, 무제한 설비 프로필, 멀티 테넌트 Cloud Firestore 동기화가 제공됩니다.
- **네이티브 안드로이드 슈퍼파워**: 현장 빠른 점검퀵 설정 타일(`FieldQuickCheckTileService`), Jetpack Glance 홈 화면 위젯(`VibroRpmWidget`) 및 앱 바로 가기.

## 개인정보 보호 및 보안
- 광고 없음, 타사 분석 SDK 없음.
- 마이크(`RECORD_AUDIO`)는 엄격히 선택 사항이며 라이브 오디오 FFT 캡처 중에만 사용됩니다.
- [PRIVACY_POLICY.md](../PRIVACY_POLICY.md)를 참조하세요.

## 빌드
```bash
./gradlew assembleDebug testDebugUnitTest
```
