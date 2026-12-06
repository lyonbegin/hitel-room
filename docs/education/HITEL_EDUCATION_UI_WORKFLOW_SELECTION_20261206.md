# HITEL 교육 앱 — 완결형 UI 흐름 단위 재선정 보고서 (2026-12-06)

## 0. 기존 분석의 변경
기존 35개 기능군 문서는 참고 자료이며 개발 단위로 사용하지 않는다. 이번 재선정은 하나의 독립 사용자 목적을 완수하는 화면군(진입→작업→결과→이탈)을 기준으로 한다. 2026-12-06 추가 사용자 지시로 일반 전자책·PDF 뷰어·전자필기·문서 스캔은 별도 교보문고 계열 앱으로 분리한다. 종전 39개 검토 대상 중 4개 이관, 기존 36개 검토 대상에 클래스팅을 추가하여 37개(일반 25개와 GeoGebra 12개)를 검토한다. 학습반 기준은 클래스팅으로 확정하며 비교용 LMS·집중 앱은 별도로 관리한다. 세부 판단은 [클래스팅 중심 선정 보고서](HITEL_EDUCATION_CLASSTING_BASELINE_20261206.md)를 우선한다. GeoGebra는 Suite 하나와 Suite에 없는 4개 작업공간(Math Solver, Math Practice, Notes, Lessons/Resources)을 유지하며, Classic의 고급 저작만 조건부 후보로 둔다. 5개 Suite 내 모드 및 Scientific은 별도 도입하지 않는다. 앱 개수이지 실제 화면 수가 아니다. 기존 HITEL의 학습반/학습/AI 과외/족보 루트 유지. 배포 소스 변경 없음.

후속 사용자 확정: Kahoot·Wayground 및 별도 실시간 퀴즈/게임형 단체평가/교사 시험 출제·배부 모듈은 개발·검증 대상에서 제외한다. 클래스카드의 교사용 시험 모듈도 제외하며 개인 암기(Quizlet), 기존 족보·기출 응시·오답, 개인 학습 진단은 유지한다. 클래스팅은 학급 운영·소통·일반 과제·학습 현황 중심으로 유지하고 별도 시험 출제 화면을 추가하지 않는다.

## 1. 판정 규칙
1. 화면 묶음은 진입화면, 목록/선택, 주요 작업, 결과, 저장/다시 열기 및 필수 하위 화면·상호작용을 통째로 범위 설정한다. 기능을 낱개로 추출해 새 화면에 조립하지 않는다.
2. 동일한 사용자 목적·입출력·작업 단계·완료 조건을 충족하는 독립 화면 묶음이 둘 이상이면 하나의 기준만 채택한다. 다른 앱의 동급 화면 묶음은 제외한다. 서로의 내부 기능으로 빈 부분을 채운다는 가정은 하지 않는다.
3. 기능 명칭이 같아도 작업 맥락과 화면 흐름이 본질적으로 다르면 별개로 채택한다(말해보카/스픽, 학교 시험지/문제집 풀이, 일반 PDF 필기/수학 노트).
4. 채택 화면군 내부에 필수 구성으로 포함된 기능(예: 학습 프로젝트 안의 카드)은 그대로 범위에 포함하고, 중복 제거는 독립 진입점/대체 가능한 모듈 레벨에서만 한다. 기존 화면 의존성을 뜯어내지 않는다.
5. 중앙은 메뉴/라우팅, 세션/계정과 문서·문항 참조, 저장 결과 및 복귀 경로만 연결하는 경계로 계획한다. 해당 앱의 실제 코드가 재사용 가능하다거나 연동이 확인되었다는 뜻이 아니다. 허용된 소스·정식 SDK·공식 임베드 활용; 그 외에는 독자적으로 구별되는 UI를 구현한다. 상용 GeoGebra 사용은 별도 라이선스 확인.
6. 판정은 공개 공식 자료를 바탕으로 한 개발 범위 선정안이다. 실제 설치·런타임 화면·기능 검증 전에는 대체 가능성이 확정되지 않는다. 제외 후보는 삭제/폐기하지 않고, 기준 앱이 독립 작업 전체를 충족하지 못할 경우에만 재심한다.

## 2. 교육 앱 일반 대상 25개
| ID | 앱 | 판정 | 독립 화면·사용 흐름 (기능 자료 기반 후보) | 경쟁 앱 | 선정 이유 및 제외 범위 |
|---|---|---|---|---|---|
| A01 | 풀다 | 채택 | 학교·시험 선택 → 시험지 → 응시 → 결과·오답 | 기출탭탭/EBSi/콴다/클래스팅의 시험 관련 화면 | 개인 기출·내신 문제은행 기준. 학급 배정·제출·교사 평가 관리는 클래스팅. |
| A02 | 콴다 | 채택 | 촬영 → 문항 선택 → 검색결과·풀이 → 첨삭·후속 질문 | Gauth/Brainly/Knowunity/Math Solver/클래스팅 AI·스터디 | 개인 사진 질문·풀이 기준. 학급 운영·교사 평가 제외; 집중 공간 후보는 A03 참조. |
| A03 | 열품타 | 조건부 비교 | 공부 시작 → 과목별 시간 → 그룹 집중 상태 → 통계 | Forest/콴다 스터디/Knowunity | 독립 집중 작업공간이 필요할 때만 전체 흐름 비교 후 하나 선정. 상설 학급·회원 관리는 클래스팅. |
| A04 | Gauth | 채택 | 실시간 음성 과외 입장 → 질문 → 판서/설명 → 종료 | Knowunity 화이트보드·음성 튜터, 콴다 사진 풀이 | 실시간 과외 화면 묶음을 보존. 일반 사진 검색은 콴다. Knowunity의 중복 실시간 판서 제외. |
| A05 | Knowunity | 채택 | 자료/시험 선택 → 시험일 기반 계획 → 단계별 학습·카드/퀴즈·결과; 자료 탐색·공유 | Vaia/StudyFetch 학습 프로젝트, My Study Life 시간표, Quizlet 카드 | 자기 자료 기반 통합 학습 프로젝트 안에서 포함된 카드·퀴즈까지 유지. 외부 카드 덱은 별도 Quizlet. Gauth 과외 중복 제외. |
| A06 | Vaia | 제외 후보 | 자료 가져오기 → 카드·학습계획 → 복습·진도 | Knowunity | Knowunity 프로젝트 전체 흐름이 필요한 시나리오를 충족하면 Vaia 화면 전체 제외. 고유 필수 흐름 발견 시만 재심. |
| A07 | 기출탭탭 | 채택 | 문제집 풀이 진입 → 개념·해설·유사문제 → 채점·회독 | 풀다 시험지 | 시험·문항 풀이 전용 작업공간만 유지. 일반 전자책 서재·독서·PDF 필기 작업공간은 별도 교보문고 앱 범위. 문제 풀이 필수 하위 화면은 유지. |
| A08 | Quizlet | 채택 | 독립 카드 덱 선택/생성 → 암기·연습·시험 → 결과 | AnkiDroid, Knowunity, 클래스카드 | 개인 범용 암기 기준. 교사 지정 시험 모듈은 제외. |
| A09 | AnkiDroid | 제외 후보 | 독립 카드 덱 → 예정된 복습 → 결과 | Quizlet | 독립 암기 앱은 하나. FSRS·장기 복습이 독립 필수 사용 흐름으로 확정되면 Quizlet 대신 AnkiDroid를 선택하거나 재심. 알고리즘 조각 이식 전제 없음. |
| A12 | NotebookLM | 채택 | 출처 묶음 → 근거 질문 → 출처 확인 → 오디오 학습 | Knowunity/StudyFetch 자료 AI | 출처 중심 탐구·오디오 생성과 시험 대비 프로젝트는 별개. 스튜디오 내부 기능을 임의로 분해하지 않음. |
| A13 | Khan Academy | 채택 | 과정 → 단원 → 개념·예제·힌트 → 숙달 | EBSi, 풀다, 클래스팅 | 개인 단원별 숙달 과정. 일반 학급 관리 도입 제외. |
| A14 | Google Classroom | 독립 도입 제외 | 학습반 → 게시/과제 → 제출 → 교사 채점 | 클래스팅 | 상설 학급·과제·평가의 기준을 클래스팅으로 단일화. |
| A15 | Kahoot | 제외 확정 | 실시간 게임형 퀴즈 | Wayground | 사용자 지시로 개발 및 검증 제외. |
| A16 | Wayground | 제외 확정 | 교사 시험 출제·단체 평가 | Kahoot | 사용자 지시로 개발 및 검증 제외. |
| A17 | Brainly | 채택 | 공개 질문 게시 → 학생/전문가 답변 → 검토 | 콴다/Knowunity/클래스팅 | 공개 사람 중심 질문·답변 커뮤니티. 학급 내부 게시판 및 AI 사진 검색 중복 제외. |
| A18 | My Study Life | 제외 후보 | 시간표 → 과제·시험 일정 → 알림 | Knowunity | 별도 일반 플래너는 Knowunity 시간표·계획으로 대체 후보. 과제 마감 등 필수 기능 미충족이면 재심. |
| A19 | 말해보카 | 채택 | 수준 진단 → 어휘·문법·듣기 → 반복 복습 | 스픽, Quizlet, 클래스카드 | 어휘 학습 완결 흐름 전부. 음성 모드 중복만으로 제외 금지. |
| A20 | 스픽 | 채택 | 회화 레슨 → 발화 연습 → AI 대화·피드백 | 말해보카, Gauth | 상황 회화·말하기 과정 전부. 단어 학습과 독립. |
| A21 | 클래스카드 | 제외 확정 | 교사 단어 세트 배부·어휘 시험 | Quizlet, 말해보카 | 교사 시험 모듈 제외; 개인 암기 학습은 기존 앱 유지. |
| A22 | 네이버 사전 | 채택 | 표제어 검색 → 뜻·예문·발음 → 단어장 | 말해보카, Quizlet | 조회·참조 중심. 암기장 부가 기능이 있어도 학습용 앱과 다른 목적. |
| A23 | PhET | 채택 | 실험 선택 → 조건 변경 → 현상 관찰·탐구 | GeoGebra 시각화 | 과학 가상실험의 별도 과정. |
| A25 | EBSi | 채택 | 국내 강좌/강사 선택 → 영상 재생 → 교재·수강 진행 | Khan Academy, 풀다 | 강좌 수강 전체 흐름. 별도 기출 시험지 화면은 제외. |
| A26 | Grammarly | 채택 | 글 입력 → 문장 오류 및 표현 검토 → 수정 | 콴다 첨삭 | 영작 및 글쓰기 편집 전체 흐름. |
| A27 | StudyFetch | 제외 후보 | 자료 업로드 → 퀴즈/카드/계획 → 자료 기반 튜터 | Knowunity | 동일 학습 프로젝트는 Knowunity 우선. 독립 필수 흐름 확인 전 추가 도입하지 않음. |
| A29 | 클래스팅 | 핵심 기준 확정 | 학급 개설/가입 → 구성원·공지·소통 → 일반 과제/제출 → 개인 AI 학습 진단·리포트 | Google Classroom/ClassDojo/Moodle/Canvas/Seesaw/Schoology | 학습반의 단일 상설 운영 기준; 다른 LMS 독립 도입 제외. |

## 3. GeoGebra Suite 기준 차집합 (12개 검토 항목)
| ID | 앱 | 판정 | 독립 화면·사용 흐름 (기능 자료 기반 후보) | 경쟁 앱 | 선정 이유 및 제외 범위 |
|---|---|---|---|---|---|
| G01 | Graphing Calculator | Suite 모드로 포함 | 함수 입력 → 2D 그래프·슬라이더·값표 | Suite Graphing | 독립 패키지 중복 도입 제외; 모드의 전체 도구 보존 |
| G02 | 3D Calculator | Suite 모드로 포함 | 공간 수식 → 입체 그래프/곡면 → 회전·조작 | Suite 3D | 독립 패키지 중복 도입 제외; 3D 화면 별도 진입 |
| G03 | Calculator Suite | 채택 | 계산기 선택 → Graphing/3D/Geometry/CAS/Probability 모드 전환 | G01/G02/G06/G07/G08 | 5종 화면을 제공하는 공식 통합 구조. 다섯 사용 흐름을 화면별로 보존 |
| G04 | Math Solver | 채택(별도 비교) | 사진/수식 → 단계별 풀이 → 결과·시각화 | 콴다 일반 사진 풀이 | 사용자 요구에 따라 수학 전용 풀이 흐름 보존. 콴다와 완전 대체 가능 시 재심; 일반 촬영 기능을 별도로 끼워 넣지 않음. |
| G05 | Scientific | 별도 제외 | 수치·삼각함수·분수·통계·지수·로그 | Suite | 공식 비교표상 수치/함수/분수 계산 중복. 별도 키패드 화면 및 제한 계산기 도입 안 함. 시험 규정에서 필수인 경우에만 재심. |
| G06 | CAS | Suite 모드로 포함 | 수식 입력 → 기호 계산·방정식·미적분 → 결과 | Suite CAS | 독립 패키지 중복 도입 제외; 기호 계산 화면 유지 |
| G07 | Geometry | Suite 모드로 포함 | 점/선/도형 선택 → 작도 → 측정·변환 | Suite Geometry | 독립 패키지 중복 도입 제외; 작도 화면 유지 |
| G08 | Probability | Suite 모드로 포함 | 분포 선택 → 파라미터·구간 → 확률/검정 | Suite Probability | 확률 전용 화면 유지; 공개 자료 기준 독립 앱이라고 단정하지 않음 |
| G09 | Classic | 고급 저작만 조건부 | 사용자 정의 작도 도구 생성 → 도구 관리·내보내기(.ggt) | Suite | 일반 계산, 그래프, 3D, CAS, 스프레드시트까지 중복으로 제외. Classic 5에서만 완전 지원되는 도구 관리 등 별도 고급 교사용 저작 작업만 필요성 검증 후 채택. Classic 전체 추가 금지. |
| G10 | Notes | 채택 | 수학 수업자료 작성 → 여러 페이지·수식·동적 계산기 삽입 → 저장 | Suite 내 계산도구 | 노트 저작·페이지 구성만 별도 목적. 계산기 영역은 Suite의 공식 임베드/허용 연동을 사용하며 별도 복제하지 않음. 일반 독서·PDF 필기는 교보문고 앱 범위. |
| G11 | Lessons/Resources | 채택 | 동적 활동 선택/저작 → 배부 → 학생 조작·응답·진도 확인 | Classroom/Classic | 일반 학급 관리와 달리 동적 수학 활동 단위의 학습 흐름 |
| G12 | Math Practice | 채택 | 수학 문제 선택 → 수식 직접 조작 → 단계별 실시간 검증·힌트 → 유사 문제 연습 | Suite CAS / Math Solver | 학생이 직접 풀이 단계의 등가변형을 수행하고 즉시 검증받는 학습용 독립 작업공간. 일반 계산·자동 정답 해설과 다름. |

Suite는 Graphing, 3D, Geometry, CAS, Probability 다섯 모드를 이미 제공하고, 공식 비교표에서 수치·함수·분수 계산과 스프레드시트도 지원한다. 이를 단일 작업공간으로 채택하고 개별 계산기 앱을 별도로 개발하지 않는다. Scientific은 계산 기능이 겹치므로 제외. Classic은 공식 매뉴얼에서 Classic 5만 완전한 도구 관리가 가능하다고 확인한 고급 저작 작업에 한해 조건부 검토하고, 전체 앱을 추가하지 않는다. Math Solver는 자동 풀이·설명, Math Practice는 학생 직접 풀이·단계별 피드백, Notes는 수학 수업자료 저작, Lessons/Resources는 동적 수업 배부·실시간 학생 응답 관리만 보존한다. Math Solver와 콴다의 일반 문제풀이 중복 판정은 별도 실제 실행 비교 대상. 기존 공식 비교표는 공개 기능 수준이며 버전별 실제 실행 검증 전 완전 동등하다고 단정하지 않음.

## 4. 기존 HITEL 중앙 연결 경계(새 UI 시안이나 화면 구현 아님)
- 학습반: 클래스팅 중심 확정. Brainly(공개 Q&A)/GeoGebra Lessons(동적 수학 활동)는 독립 작업공간. 집중 공간은 열품타/Forest/콴다 중 하나 검증. Kahoot/Wayground/클래스카드 교사 시험 및 게임형 단체평가는 제외. 다른 학급 관리 모듈은 제외.
- 학습: Knowunity/Quizlet/NotebookLM/Khan Academy/EBSi/말해보카/스픽/네이버 사전/PhET/GeoGebra Suite(5개 모드)/Math Practice/Notes (Classic 고급 저작은 교사용 조건부)
- AI 과외: 콴다/Gauth/Grammarly/GeoGebra Math Solver. 필요 시 학습 도구로 이동.
- 족보: 풀다/기출탭탭. 일반 전자책/PDF 뷰어 및 스캔은 제외.
- 개별 화면군은 한 곳에서 소유하되 다른 메뉴에서는 같은 화면군으로 이동할 수 있음. 화면군 내부 기능을 중앙에서 재조합하지 않음.

## 5. 다음 검증의 합격 기준 (실행 검증 미실시)
각 독립 흐름에 대해 버전/플랫폼, 실제 진입 경로, 화면 목록과 전환, 전체 작업 성공 조건, 필수 하위 기능, 입력·출력, 오류·취소·복귀, 재실행·저장 여부, 기존 구현/허용된 연동 여부를 기록한다. 중복 후보는 기준 앱에서 동일 대표 시나리오가 처음부터 끝까지 성공하는지 비교 후 제외 확정한다. GeoGebra Suite의 다섯 모드는 단일 제품에서 실제 도구와 작업을 확인한다. Scientific/개별 계산기 중복 도입 금지. Classic 전체 추가 금지; 고급 저작 작업의 필요성과 독립성만 확인한다. 앱별 실제 작업 성공 여부 확인 전 개발 완료 표시 금지.

## 6. 별도 교보문고 계열 앱으로 이관한 범위 (교육 앱 개발 대상 제외)
- A10 Flexcil: 일반 PDF 뷰어·전자교재 열람·주석·필기.
- A11 Goodnotes: 일반 전자노트·노트북 및 필기·PDF 주석.
- A24 Adobe Scan: 일반 문서 촬영·페이지 보정·OCR·PDF 생성.
- A28 기존 교보문고 작업: 전자책 목록·독서·책갈피·일반 전자교재 뷰어.
- 콴다의 문항 촬영·인식, 기출탭탭의 문제 풀이에 필요한 입력/표시, NotebookLM의 AI 학습자료 분석, GeoGebra의 수학 전용 Notes는 각 학습 목적의 완결된 화면군에 종속되므로 유지. 독립 일반 리더·문서·필기 앱을 교육 앱에 추가하지 않는다.
- 이번 변경은 개발 범위의 분리이며 다른 프로젝트 코드로 실제 이동하거나 기존 배포를 수정하지 않았다.

## 7. 근거
- GeoGebra 최신 제품 목록: https://www.geogebra.org/download
- Math Practice: https://help.geogebra.org/hc/en-us/articles/15089771663645-Introducing-GeoGebra-Math-Practice
- Classic 5 전용 완전한 도구 관리: https://geogebra.github.io/docs/manual/en/Tool_Manager_Dialog/
- Notes: https://help.geogebra.org/hc/en-us/articles/10449195076893-Notes
- Lessons: https://help.geogebra.org/hc/en-us/articles/8828154551965-Assign-GeoGebra-Resources
기존 상세 출처: [기능 중복 분석](HITEL_EDUCATION_FEATURE_OVERLAP_20261206.md).
- 풀다: https://play.google.com/store/apps/details?id=com.filledu.pulda2
- 콴다 문제 검색: https://qandahelp.qanda.ai/hc/ko/articles/51692964153241
- 콴다 시험 대비: https://qandahelp.qanda.ai/hc/ko/articles/52168585802265
- 기출탭탭 체험: https://tabtap.co.kr/web/experienceZone
- Gauth: https://play.google.com/store/apps/details?id=com.education.android.h.intelligence
- Knowunity: https://knowunity.com/help/ai-and-study-tools ; https://knowunity.com/ai/studio
- StudyFetch: https://www.studyfetch.com/tools
- Vaia: https://apps.apple.com/jp/app/vaia-flashcards-study-guide/id1439949520
- 말해보카: https://play.google.com/store/apps/details?id=kr.epopsoft.word
- 스픽: https://www.speak.com/ko
- Wayground: https://help.wayground.com/support/solutions/articles/158000462332-create-an-assessment-quiz
- Kahoot: https://support.kahoot.com/hc/en-us/articles/35636870654867-Kahoot-experiences
- NotebookLM: https://blog.google/innovation-and-ai/products/notebooklm-audio-overviews/
- EBSi: https://play.google.com/store/apps/details?id=com.coden.android.ebs
- GeoGebra Suite: https://help.geogebra.org/hc/en-us/articles/8379325433629-Calculator-Suite
- GeoGebra 비교: https://help.geogebra.org/hc/en-us/articles/10448452419613-Comparison-of-GeoGebra-Math-Apps
- GeoGebra 다운로드: https://www.geogebra.org/download
- GeoGebra 공식 라이선스: https://www.geogebra.org/license
