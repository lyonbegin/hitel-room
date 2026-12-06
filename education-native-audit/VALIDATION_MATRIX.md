# 교육 Android 검증 기준
기준: 전자책 VALIDATION_MATRIX.md 및 실제 성공 실행 47258544496. 각 결과는 PASS/FAIL/BLOCKED/NOT_RUN으로 명시한다.
| ID | 검증 | 현재 |
|---|---|---|
| G0-01 | 9개 기본 APK SHA-256 및 매니페스트 식별 | PASS |
| G0-02 | 필수 ABI/density 등 분할 APK 확보 | PASS (9 ZIP / 28 APK, 7개 필수 ABI·density 충족) |
| G0-02a | 28개 APK CRC·서명과 콘텐츠 다이제스트·동일 서명 인증서 검증 | PASS |
| G0-03 | ADB 설치 및 cold launch, 정상 로그인/개인정보 권한 | NOT_RUN |
| G0-04 | GitHub Actions Android emulator/KVM/ADB 환경 구동 및 증거 저장 | PASS |
| G1-01 | 입력 ZIP 안 40 DEX 전체 class_defs와 정의 수 검증 | PASS |
| G1-02 | 모든 코드 메서드의 DEX 명령 해석, invoke/field 집계와 SQLite 합계 검증 | PASS |
| G1-03 | SQLite quick_check | PASS |
| G1-04 | split 및 Flutter AOT/React Native 엔진·JS 번들·네이티브 ABI 구조 식별 | PASS (구성 식별 한정) |
| G1-05 | 전체 리소스 XML 파싱 및 화면 계열 분류 | PASS (11,678 XML, 4,259 view/layout, 실패 0) |
| G1-06 | 각 화면의 런타임 동작 및 실제 기능 상태 분석 | NOT_RUN |
| G2-01 | 9개 참고 앱의 정상 실행에서 화면별 진입/복귀/오류/상태 전환 확인 | BLOCKED |
| G3-01 | 독립 기능 시스템별 공통 계약·라이선스 검토·단위 기능 테스트 | NOT_RUN |
| G4-01 | 자체 Android APK assemble/sign 및 툴체인 재현 | NOT_RUN |
| G5-01 | 최종 APK 해시를 검증하고 에뮬레이터에 실제 설치 | NOT_RUN |
| EDU-01 | 내신/기출 → 문제 → 답안 → 오답 저장·재실행 | NOT_RUN |
| EDU-02 | 촬영 → OCR → AI 풀이 → 후속 질문 (결과 검증) | NOT_RUN |
| EDU-03 | 클래스 참가·자료·진도 공유, 권한 검증 | NOT_RUN |
| EDU-04 | 그래프·2D·3D·CAS·확률 계산, 저장·재열기 | NOT_RUN |
| EDU-05 | 수학 단계별 풀이·검산 | NOT_RUN |
| EDU-06 | 단어/문법 학습·복습 주기 및 진도 유지 | NOT_RUN |
| EDU-07 | 음성 회화·응답·발음 피드백 실제 동작 | NOT_RUN |
| EDU-08 | AI 과외 음성 응답과 판서 이벤트의 순서/동기화 | NOT_RUN |
| EDU-09 | 자료 등록·근거 문서 답변·강의/카드 생성·복습 | NOT_RUN |
| SYS-01 | 뒤로가기·재시작·상태 및 기록 보존, 오류 복구 | NOT_RUN |
| SYS-02 | 각 시나리오 실제 기능 검증 및 전체 회귀시험 | NOT_RUN |

런타임 기준 후보: Ubuntu 24.04, Temurin 17, API 34 이상, KVM, ADB/UIAutomator. 원본 APK ABI와 SDK·서버 요건에 맞춰 기기를 별도 선택. API 34 x86_64가 ARM-only 원본 모두를 실행할 수 있다고 가정하지 않는다.
증거: 최종 commit 및 APK SHA-256, adb 설치 로그, UI hierarchy XML, 화면 캡처, logcat, 기능별 상태/데이터 검증, 결과 JSON. 정적 분석이나 mock 결과만으로 실서비스 기능 PASS 처리 금지. 게임화/Kahoot는 제외.

## 환경 검증 증거 (2026-12-06)
- Actions [47623499862](https://github.com/lyonbegin/hitel-room/actions/runs/47623499862): SUCCESS, emulator job 145999646934 SUCCESS.
- [education-emulator-preflight artifact](https://github.com/lyonbegin/hitel-room/actions/runs/47623499862/artifacts/15976582409), SHA-256 `9d9adfc0503894dfb74ddcef95b4b958c28bf3b76bd69cd24d5acb7519bb73e2`.
- 이 단계는 실행 환경에 한정한다. 참고 앱 설치·런타임 분석이나 자체 앱 APK 제작/기능 검증을 수행하지 않았으므로 관련 단계는 승격하지 않는다.
- GitHub Actions에서 제공받은 APK 파일을 사용하려면 별도 접근 가능한 승인된 전송 경로가 필요하다. 소스 저장소에는 제3자 APK/리소스를 커밋하지 않는다.

## 전체 APK 확보 (2026-12-06)
- 9 ZIP / 28 APK, 1,103,895,572 bytes, base 9개 SHA-256 이전 분석과 일치. 필수 split type 모두 충족. 기존 40 DEX 외 추가 split DEX 없음.
- [SPLIT_AUDIT.md](SPLIT_AUDIT.md), [split_inventory.json](split_inventory.json), [ui_structure.json](ui_structure.json) 참조. XML 수는 화면 수가 아니다.
- Actions 로그에서 ABI `x86_64,arm64-v8a` 확인. 원본 APK 실제 설치 전까지 G0-03/G2-01을 PASS로 승격하지 않는다. 원본 파일은 프로젝트 소스에 확보되었으나 runner에 전달 가능한 비공개 경로가 없어 설치 미실행.
