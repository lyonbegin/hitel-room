# HITEL 교육 앱 — 완결형 UI 흐름 단위 재선정 보고서 (2026-12-06)

## 0. 기존 분석의 변경
기존 35개 기능군 문서는 참고 자료이며 개발 단위로 사용하지 않는다. 이번 재선정은 하나의 독립 사용자 목적을 완수하는 화면군(진입→작업→결과→이탈)을 기준으로 한다. 39개 검토 대상(일반 28개와 GeoGebra 11개)을 유지하며, 일반 21개 채택, 6개 중복 제외 후보, 1개 기존 자산 확인; GeoGebra 6개 채택 작업공간(그중 Math Solver는 별도 비교), 5개 Suite 내부 모드로 보존한다. 앱 개수이지 실제 화면 수가 아니다. 기존 HITEL의 학습반/학습/AI 과외/족보 루트 유지. 배포 소스 변경 없음.

## 1. 판정 규칙
1. 화면 묶음은 진입화면, 목록/선택, 주요 작업, 결과, 저장/다시 열기 및 필수 하위 화면·상호작용을 통째로 범위 설정한다. 기능을 낱개로 추출해 새 화면에 조립하지 않는다.
2. 동일한 사용자 목적·입출력·작업 단계·완료 조건을 충족하는 독립 화면 묶음이 둘 이상이면 하나의 기준만 채택한다. 다른 앱의 동급 화면 묶음은 제외한다. 서로의 내부 기능으로 빈 부분을 채운다는 가정은 하지 않는다.
3. 기능 명칭이 같아도 작업 맥락과 화면 흐름이 본질적으로 다르면 별개로 채택한다(말해보카/스픽, 학교 시험지/전자 문제집, 일반 PDF 필기/수학 노트).
4. 채택 화면군 내부에 필수 구성으로 포함된 기능(예: 학습 프로젝트 안의 카드)은 그대로 범위에 포함하고, 중복 제거는 독립 진입점/대체 가능한 모듈 레벨에서만 한다. 기존 화면 의존성을 뜯어내지 않는다.
5. 중앙은 메뉴/라우팅, 세션/계정과 문서·문항 참조, 저장 결과 및 복귀 경로만 연결하는 경계로 계획한다. 해당 앱의 실제 코드가 재사용 가능하다거나 연동이 확인되었다는 뜻이 아니다. 허용된 소스·정식 SDK·공식 임베드 활용; 그 외에는 독자적으로 구별되는 UI를 구현한다. 상용 GeoGebra 사용은 별도 라이선스 확인.
6. 판정은 공개 공식 자료를 바탕으로 한 개발 범위 선정안이다. 실제 설치·런타임 화면·기능 검증 전에는 대체 가능성이 확정되지 않는다. 제외 후보는 삭제/폐기하지 않고, 기준 앱이 독립 작업 전체를 충족하지 못할 경우에만 재심한다.

## 2. 일반 앱 28개
| ID | 앱 | 판정 | 독립 화면·사용 흐름 (기능 자료 기반 후보) | 경쟁 앱 | 선정 이유 및 제외 범위 |
|---|---|---|---|---|---|
| A01 | 풀다 | 채택 | 학교·시험 선택 → 시험지 → 응시 → 결과·오답 | 기출탭탭/EBSi/콴다의 일반 문제은행 | 국내 내신·수능 문제은행 기준. 동일 시험지 흐름은 다른 앱에서 가져오지 않음. |
| A02 | 콴다 | 채택 | 촬영 → 문항 선택 → 검색결과·풀이 → 첨삭·후속 질문 | Gauth/Brainly/Knowunity/Math Solver의 일반 사진 질문 | 일반 사진 검색·풀이의 단일 기준. 시험 대비 화면은 풀다와 비교 후 별도 중복 도입하지 않음. |
| A03 | 열품타 | 채택 | 공부 시작 → 과목별 시간 → 그룹 상태 → 통계 | 콴다/Knowunity의 타이머; My Study Life 일정 | 집중 기록·그룹 스터디 전체 흐름만 담당. 콴다/Knowunity 타이머를 따로 추가하지 않음. |
| A04 | Gauth | 채택 | 실시간 음성 과외 입장 → 질문 → 판서/설명 → 종료 | Knowunity 화이트보드·음성 튜터, 콴다 사진 풀이 | 실시간 과외 화면 묶음을 보존. 일반 사진 검색은 콴다. Knowunity의 중복 실시간 판서 제외. |
| A05 | Knowunity | 채택 | 자료/시험 선택 → 시험일 기반 계획 → 단계별 학습·카드/퀴즈·결과; 자료 탐색·공유 | Vaia/StudyFetch 학습 프로젝트, My Study Life 시간표, Quizlet 카드 | 자기 자료 기반 통합 학습 프로젝트 안에서 포함된 카드·퀴즈까지 유지. 외부 카드 덱은 별도 Quizlet. Gauth 과외 중복 제외. |
| A06 | Vaia | 제외 후보 | 자료 가져오기 → 카드·학습계획 → 복습·진도 | Knowunity | Knowunity 프로젝트 전체 흐름이 필요한 시나리오를 충족하면 Vaia 화면 전체 제외. 고유 필수 흐름 발견 시만 재심. |
| A07 | 기출탭탭 | 채택 | 전자 문제집 열기 → 필기·개념·해설·유사문제 → 채점·회독 | 풀다 시험지, Flexcil PDF | 일반 시험지 탐색은 풀다; 문제집 자체를 반복 풀이하는 교재 학습 화면 묶음 별도 보존. |
| A08 | Quizlet | 채택 | 독립 카드 덱 선택/생성 → 암기·연습·시험 → 결과 | AnkiDroid, Knowunity, 클래스카드 | 범용 독립 암기 화면 선택. Knowunity 프로젝트 자료와 클래스카드 교사 지정 수업은 각각 별도 목적. |
| A09 | AnkiDroid | 제외 후보 | 독립 카드 덱 → 예정된 복습 → 결과 | Quizlet | 독립 암기 앱은 하나. FSRS·장기 복습이 독립 필수 사용 흐름으로 확정되면 Quizlet 대신 AnkiDroid를 선택하거나 재심. 알고리즘 조각 이식 전제 없음. |
| A10 | Flexcil | 채택 | PDF/교재 열기 → 제스처·필기·주석 → 노트·문서 관리 | Goodnotes, 기존 교보문고 | PDF 및 일반 전자노트 기준. 기존 교재 뷰어와 역할 구분. |
| A11 | Goodnotes | 제외 후보 | 노트/문서 생성 → 필기·주석 → 검색·관리 | Flexcil | 일반 필기·PDF 업무는 Flexcil 우선. 독립 빈 노트·노트북 관리가 반드시 필요하고 Flexcil에서 미충족이면 재심. |
| A12 | NotebookLM | 채택 | 출처 묶음 → 근거 질문 → 출처 확인 → 오디오 학습 | Knowunity/StudyFetch 자료 AI | 출처 중심 탐구·오디오 생성과 시험 대비 프로젝트는 별개. 스튜디오 내부 기능을 임의로 분해하지 않음. |
| A13 | Khan Academy | 채택 | 과정 → 단원 → 개념·예제·힌트 → 숙달 | EBSi, 풀다 | 단원별 숙달 과정. 강좌 영상 시청 중심의 EBSi와 구분. |
| A14 | Google Classroom | 채택 | 학습반 → 게시/과제 → 제출 → 교사 채점 | 클래스카드, GeoGebra Lessons | 일반 학급 운영 한 묶음. 특수 어휘·동적 수학 활동은 별도. |
| A15 | Kahoot | 제외 후보 | 방 참여 → 실시간 게임형 퀴즈 → 순위·기록 | Wayground | 기본 실시간 평가 흐름은 Wayground 하나. 자체 고유 게임 경험이 필수인지 실행 시험 전까지 보류. |
| A16 | Wayground | 채택 | 교사 평가 만들기 → 실시간/숙제 → 학생 응시 → 보고서 | Kahoot, 풀다 | 교실용 평가·게임형 퀴즈 기준. 개인 시험은 풀다. |
| A17 | Brainly | 채택 | 질문 게시 → 학생/전문가 답변 → 검토 | 콴다/Knowunity | 사람 중심 질문·답변 커뮤니티. AI 사진 검색·자료 공유는 중복 도입하지 않음. |
| A18 | My Study Life | 제외 후보 | 시간표 → 과제·시험 일정 → 알림 | Knowunity | 별도 일반 플래너는 Knowunity 시간표·계획으로 대체 후보. 과제 마감 등 필수 기능 미충족이면 재심. |
| A19 | 말해보카 | 채택 | 수준 진단 → 어휘·문법·듣기 → 반복 복습 | 스픽, Quizlet, 클래스카드 | 어휘 학습 완결 흐름 전부. 음성 모드 중복만으로 제외 금지. |
| A20 | 스픽 | 채택 | 회화 레슨 → 발화 연습 → AI 대화·피드백 | 말해보카, Gauth | 상황 회화·말하기 과정 전부. 단어 학습과 독립. |
| A21 | 클래스카드 | 채택 | 교사 단어 세트 배부 → 학생 암기·받아쓰기·시험 → 결과 | Quizlet, 말해보카, Classroom | 교사 지정 어휘 수업과 평가의 완결된 흐름. |
| A22 | 네이버 사전 | 채택 | 표제어 검색 → 뜻·예문·발음 → 단어장 | 말해보카, Quizlet | 조회·참조 중심. 암기장 부가 기능이 있어도 학습용 앱과 다른 목적. |
| A23 | PhET | 채택 | 실험 선택 → 조건 변경 → 현상 관찰·탐구 | GeoGebra 시각화 | 과학 가상실험의 별도 과정. |
| A24 | Adobe Scan | 채택 | 문서 촬영 → 페이지 보정·정렬 → OCR/PDF → 저장 | 콴다 카메라, Flexcil | 문서 생성 목적. 문항 촬영·검색과 다름. |
| A25 | EBSi | 채택 | 국내 강좌/강사 선택 → 영상 재생 → 교재·수강 진행 | Khan Academy, 풀다 | 강좌 수강 전체 흐름. 별도 기출 시험지 화면은 제외. |
| A26 | Grammarly | 채택 | 글 입력 → 문장 오류 및 표현 검토 → 수정 | 콴다 첨삭 | 영작 및 글쓰기 편집 전체 흐름. |
| A27 | StudyFetch | 제외 후보 | 자료 업로드 → 퀴즈/카드/계획 → 자료 기반 튜터 | Knowunity | 동일 학습 프로젝트는 Knowunity 우선. 독립 필수 흐름 확인 전 추가 도입하지 않음. |
| A28 | 기존 교보문고 작업 | 기존 자산 확인 | 전자교재 목록 → 열기 → 읽기·탐색 | Flexcil/기출탭탭 | 기존 구현 직접 검토 전 확정 금지. 일반 독서 화면, PDF 필기 화면, 문제집 풀이 화면의 목적 차이 검증. |

## 3. GeoGebra 11개
| ID | 앱 | 판정 | 독립 화면·사용 흐름 (기능 자료 기반 후보) | 경쟁 앱 | 선정 이유 및 제외 범위 |
|---|---|---|---|---|---|
| G01 | Graphing Calculator | Suite 모드로 포함 | 함수 입력 → 2D 그래프·슬라이더·값표 | Suite Graphing | 독립 패키지 중복 도입 제외; 모드의 전체 도구 보존 |
| G02 | 3D Calculator | Suite 모드로 포함 | 공간 수식 → 입체 그래프/곡면 → 회전·조작 | Suite 3D | 독립 패키지 중복 도입 제외; 3D 화면 별도 진입 |
| G03 | Calculator Suite | 채택 | 계산기 선택 → Graphing/3D/Geometry/CAS/Probability 모드 전환 | G01/G02/G06/G07/G08 | 5종 화면을 제공하는 공식 통합 구조. 다섯 사용 흐름을 화면별로 보존 |
| G04 | Math Solver | 채택(별도 비교) | 사진/수식 → 단계별 풀이 → 결과·시각화 | 콴다 일반 사진 풀이 | 사용자 요구에 따라 수학 전용 풀이 흐름 보존. 콴다와 완전 대체 가능 시 재심; 일반 촬영 기능을 별도로 끼워 넣지 않음. |
| G05 | Scientific | 채택 | 공학용 키패드 → 수치식·분수·함수 계산 → 결과 | Suite/CAS | 빠른 수치계산·제한 도구 화면 목적, 별도 유지. 시험 모드는 규정별 확인. |
| G06 | CAS | Suite 모드로 포함 | 수식 입력 → 기호 계산·방정식·미적분 → 결과 | Suite CAS | 독립 패키지 중복 도입 제외; 기호 계산 화면 유지 |
| G07 | Geometry | Suite 모드로 포함 | 점/선/도형 선택 → 작도 → 측정·변환 | Suite Geometry | 독립 패키지 중복 도입 제외; 작도 화면 유지 |
| G08 | Probability | Suite 모드로 포함 | 분포 선택 → 파라미터·구간 → 확률/검정 | Suite Probability | 확률 전용 화면 유지; 공개 자료 기준 독립 앱이라고 단정하지 않음 |
| G09 | Classic | 채택 | 고급 다중 뷰·스프레드시트·동적 수학자료 저작 | Suite | 학생 계산 화면과 저작자 도구가 다름. 일반 계산 중복 진입 제외; 저작 작업공간 자체 보존 |
| G10 | Notes | 채택 | 수학 노트/판서 열기 → 수식·그래프/도형 도구 삽입 → 저장 | Flexcil/Gauth | 수학 도구 삽입 노트 작성이 핵심. 일반 필기/AI 실시간 과외와 별개 |
| G11 | Lessons/Resources | 채택 | 동적 활동 선택/저작 → 배부 → 학생 조작·응답·진도 확인 | Classroom/Classic | 일반 학급 관리와 달리 동적 수학 활동 단위의 학습 흐름 |

Suite는 Graphing, 3D, Geometry, CAS, Probability 5개의 공식 전환 모드를 제공한다. 단일 Suite 작업공간을 도입하고 5개 모드를 독립 진입 대상으로 남기는 것이 우선안이다. 단독 제품에서만 지원하는 필수 도구/시험 환경/입출력이 확인되면 해당 모드의 단독 구현 또는 허용 연동을 재심한다. Scientific, Math Solver, Classic, Notes, Lessons는 Suite의 단순 중복으로 치지 않는다. 각자 다른 행동 목표를 가진 작업공간이다.

## 4. 기존 HITEL 중앙 연결 경계(새 UI 시안이나 화면 구현 아님)
- 학습반: 열품타/Google Classroom/Wayground/Brainly/클래스카드/GeoGebra Lessons
- 학습: Knowunity/Quizlet/NotebookLM/Khan Academy/EBSi/Flexcil/말해보카/스픽/네이버 사전/PhET/GeoGebra Suite(5개 모드)/Scientific/Classic/Notes/기존 교보문고(확인 후)
- AI 과외: 콴다/Gauth/Grammarly/GeoGebra Math Solver. 필요 시 학습 도구로 이동.
- 족보: 풀다/기출탭탭/Adobe Scan. 필요 시 Flexcil·기존 교재 뷰어로 이동.
- 개별 화면군은 한 곳에서 소유하되 다른 메뉴에서는 같은 화면군으로 이동할 수 있음. 화면군 내부 기능을 중앙에서 재조합하지 않음.

## 5. 다음 검증의 합격 기준 (실행 검증 미실시)
각 독립 흐름에 대해 버전/플랫폼, 실제 진입 경로, 화면 목록과 전환, 전체 작업 성공 조건, 필수 하위 기능, 입력·출력, 오류·취소·복귀, 재실행·저장 여부, 기존 구현/허용된 연동 여부를 기록한다. 중복 후보는 기준 앱에서 동일 대표 시나리오가 처음부터 끝까지 성공하는지 비교 후 제외 확정한다. GeoGebra Suite의 다섯 모드는 각각 실제 도구와 작업을 확인한다. 기존 교보문고 자산과 앱별 실제 작업 성공 여부 확인 전 개발 완료 표시 금지.

## 6. 근거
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
- Flexcil: https://support.flexcil.com/hc/en-us/articles/8131456080025-Pen-mode-and-Gesture-mode
- Goodnotes: https://www.goodnotes.com/features/pdf-annotation
- Wayground: https://help.wayground.com/support/solutions/articles/158000462332-create-an-assessment-quiz
- Kahoot: https://support.kahoot.com/hc/en-us/articles/35636870654867-Kahoot-experiences
- NotebookLM: https://blog.google/innovation-and-ai/products/notebooklm-audio-overviews/
- EBSi: https://play.google.com/store/apps/details?id=com.coden.android.ebs
- GeoGebra Suite: https://help.geogebra.org/hc/en-us/articles/8379325433629-Calculator-Suite
- GeoGebra 비교: https://help.geogebra.org/hc/en-us/articles/10448452419613-Comparison-of-GeoGebra-Math-Apps
- GeoGebra 다운로드: https://www.geogebra.org/download
- GeoGebra 공식 라이선스: https://www.geogebra.org/license
