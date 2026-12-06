# HITEL 교육 Android — 시스템 통합 원칙 (2026-12-06)
## 기존 기준
- 전자책 원칙: https://github.com/lyonbegin/hitel-room/blob/feature/ebook-native-module-smoke-20261130/ebook-shell-integration/ARCHITECTURE.md
- 검증 규칙: https://github.com/lyonbegin/hitel-room/blob/feature/ebook-reader-feature-qa-20261206/ebook-app-shell/VALIDATION_MATRIX.md
- 실제 검증: https://github.com/lyonbegin/hitel-room/actions/runs/47258544496
- 기존 GitHub Pages 교육 목업은 변경하지 않음. 별도 Android 개발 브랜치에서 작업.
- Kahoot/Wayground 제외. 게임화(Last Fortress)는 교육 앱 완료 후 독립 프로젝트.
- 기능 시스템은 관찰을 통해 정의하고, 원본 상용 소스/디자인/리소스를 복제하지 않는다. 권리 확인된 재사용 가능한 라이브러리 또는 독립 구현으로 통합한다.

## 사용자 관점의 시스템 경계 (검증 전 가설)
| 시스템 | 참고 앱 | 하나의 완결된 작업 흐름 | 공통 계약 |
|---|---|---|---|
| 교과 문제 학습 | 풀다 | 학년·과목·학교·단원→문제→답안→오답→학습 통계 | Course, Problem, Attempt |
| 문제 해결 | 콴다 | 촬영/선택→인식→질문→풀이→추가 질문 | Problem, TutorRequest, Solution |
| 클래스 | 클래스팅 | 클래스 참가→학습 자료→학습반 활동·기록 | Class, Member, Lesson |
| 수학 탐구 | GeoGebra Suite | 입력→그래프/CAS/기하/3D/확률 도구→작업 저장 | MathWorkspace, Expression |
| 수학 풀이 | GeoGebra Math Solver | 입력→단계별 풀이→검산·탐구 | Problem, Solution |
| 영어 학습 | 말해보카 | 진단→단어·문법 학습→복습→진도 | Vocabulary, Practice, Progress |
| 영어 회화 | 스픽 | 대화 주제→음성 발화→응답→피드백→복습 | VoiceSession, Feedback |
| 실시간 AI 과외 | Gauth | 문제 선택→음성 질의→시간 순서 판서·답변→추가 질문 | TutorSession, BoardEvent |
| 자료 기반 학습 | NotebookLM | 자료 등록→근거 기반 질문→강의/카드/복습→학습 기록 | Source, Citation, StudyArtifact |

각 행은 아직 실제 화면 흐름을 검증하지 않았으므로 확정된 화면 목록이 아니다. 기능이 겹쳐도 전체 사용 흐름과 내부 의존성을 확인하기 전 임의 삭제하지 않는다.
중앙 허브는 계정, 학생/학년, 과목, 클래스, 학습자료 ID, 문제 ID, 학습 세션, 진행 기록과 접근 권한을 연결한다. 각 시스템은 라이프사이클, 기능의 입력/출력, 결과 저장 및 오류를 계약으로 공유하되 UI와 내부 상태는 시스템 내부에서 관리한다.
AI 서버/모델은 정당하게 사용할 수 있는 API 또는 자체 구현만 사용한다. 상용 앱의 인증·결제·서비스 보호를 우회하지 않는다.

## 단계 및 게이트
- G0 입력 검사: 9개 기본 APK 식별 및 SHA-256, 7개 분할 APK 부족; 원본 APK 설치 검증 미실행.
- G1 정적 분석: 40개 DEX(기본 38 + 내장 2) 전체 정의 및 실제 invoke/field 명령 집계, 로컬 SQLite 관계 DB의 무결성 검증 완료. 별도 split, Flutter AOT/JS/네이티브 전체 분석은 포함하지 않음.
- G2 런타임 관찰: 분할 패키지 확보, Android 에뮬레이터에서 정상 설치·실행, 기능 흐름/UI hierarchy/상태 전환을 기록. 실제 기능 경계 확정.
- G3 모듈별 원천 검토 및 공통 계약 구현: 허가된 독립 SDK/오픈소스/사내 기능 구현; 라이선스 검증. 모듈 단위 테스트.
- G4 통합 APK: 독립 시스템 조립, 허브 및 공통 데이터, 기존 교육 목업의 핵심 기능 연결. 빌드 성공을 기능 성공으로 간주하지 않음.
- G5 동일 SHA-256 APK의 에뮬레이터 기능 검증 및 회귀; 미통과는 수정 및 재검증.
- 배포 게이트: 모든 필수 시나리오 성공, 실제 테스트 결과/증거/커밋 링크가 확보된 경우에만 배포.

## 재현
`python3 education-native-audit/inventory.py /path/to/apks inventory.json --db relations.sqlite`
관계 DB는 원본 APK를 보유한 로컬 작업 환경에 생성하며 원본 APK·디자인 자산·상용 코드·원문 DEX 문자열은 저장소에 업로드하지 않는다.
