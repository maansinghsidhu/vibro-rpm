# 개인정보 처리방침 — VibroRpm

**시행일:** 2026년 12월 28일
**개발자:** Northfield Software LTD (Maani Singh), 89 Queens Head Road, Birmingham, UK
**지원 및 개인정보 문의:** maanindersinghsidhu@gmail.com
**공식 웹 URL:** https://maansinghsidhu.github.io/northfield-software-ltd/privacy-policy.html#vibro-rpm

## 1. 오프라인 우선 아키텍처 및 추적 안 함
VibroRpm은 진동 FFT, 베어링 동역학적 결함 계산, ISO 10816 속도 RMS 평가, 로컬 스냅샷 저장을 **기기에서 100% 오프라인**으로 수행하도록 설계되었습니다. VibroRpm에는 **광고 SDK** 및 **타사 행동 분석 추적기**가 포함되어 있지 않습니다.

## 2. 센서 및 마이크 권한
- **가속도계 (`SensorManager`)**: 속도 RMS FFT 스펙트럼을 계산하기 위해 기기 내 메모리에서 독점적으로 처리됩니다. 원시 파형은 업로드되지 않습니다.
- **마이크 (`android.permission.RECORD_AUDIO`)**: 엄격한 선택 사항입니다. 벤치 시뮬레이터에서 라이브 듀얼 퓨전으로 명시적으로 전환하고 권한을 부여한 경우에만 액세스됩니다. 오디오 프레임은 메모리 내에서 주파수 스펙트럼으로 변환되고 즉시 폐기됩니다.

## 3. 선택적 Pro 기능 (Google Play 결제, Firebase AI 로직 및 클라우드 동기화)
- **Google Play 결제**: 구독 및 일회성 구매 권한은 Google Play에서 직접 처리합니다. Northfield Software LTD는 결제 카드 세부 정보를 수집하거나 저장하지 않습니다.
- **AI 명판 스캐너 (Pro)**: 모터 명판 사진을 자발적으로 선택하고 명판 스캔을 탭하면, 해당 이미지와 현재 스펙트럼 peak 요약이 구조화된 모터/베어링 메타데이터 및 진단 노트를 반환하기 위한 목적으로만 암호화된 TLS를 통해 Google Firebase AI Logic(`gemini-2.5-flash`)으로 전송됩니다.
- **선택적 Google 로그인 및 클라우드 동기화 (Pro)**: AI 및 동기화 탭에서 엄격한 동의(opt-in) 하에 진행됩니다. 인증된 사용자의 기기 프로필, 저장된 FFT 스냅샷 및 사용자 정의 베어링은 인증된 계정(`request.auth.uid`)만 액세스할 수 있는 격리된 테넌트 범위의 Cloud Firestore 데이터베이스(`fleet-04-maani` 아래의 `vibro-rpm`)에 저장됩니다.

## 4. 데이터 내보내기 및 삭제
언제든지 설비 JSON, CSV 또는 PDF 점검 보고서를 내보내거나 앱 내에서 개별 점검 및 기기를 삭제할 수 있습니다. 클라우드에 동기화된 계정 레코드의 삭제를 요청하려면 `maanindersinghsidhu@gmail.com`으로 문의하세요.
