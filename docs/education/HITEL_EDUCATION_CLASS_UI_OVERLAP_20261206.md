# HITEL 학습반 관련 앱 — 화면군 중복 1차 비교 (2026-12-06)
범위: 기존 개발 검토 대상 중 학급/스터디/수업 세션에 직접 관련된 9개와 인접 2개. 전자책 계열은 제외. 공식 도움말에서 공개된 화면 경로와 운영 목적을 조사한 결과이며 로컬 설치/직접 조작·XML 추출 결과가 아니다. 현재 확정 UI 및 배포 변경 없음. 이 문서는 선정안이며 기존 후보의 최종 삭제/채택을 확정하지 않는다.

| 앱 | 운영 유형 | 공식 자료에서 확인한 UI 흐름 | 차별화 작업 | 잠정 선정 기준 |
|---|---|---|---|---|
| Google Classroom | 교사형 상설 학급 | 학급 카드 → 개설 → 코드/링크/메일 가입 → Stream·Classwork·People → 제출·채점 | 공지/권한/일반 과제/학생 명단 | 학급 기본 관리 기준 후보 |
| 열품타 | 학생 자율 스터디 | 그룹 탐색·생성 → 그룹 참여 → 멤버 공부/휴식 상태 → 타이머·캠·통계 | 실시간 순공·그룹 랭킹·캠 스터디 | 자율 스터디 작업공간 기준 후보. 교사형 학급 관리와 별개 |
| 콴다 | 학생 자율 스터디 | 스터디 그룹 → 새 그룹(이름/소개) → 링크 초대 → 친구 상태·콕 찌르기 → 내 공부방·기록 | 학교/학년 자동 그룹, 친구 학습 응원 | 열품타와 직접 중복. 콴다의 AI 과외는 그대로 유지, 스터디 독립 진입점 제외 후보 |
| Wayground | 교사형 학급/평가 세션 | Classes → Create class → 링크/코드 → 학생 목록 → 실시간/숙제 세션 → 보고서 | 게임형·실시간 평가, 응시 로비 및 보고서 | 학급 개설/명단은 Classroom과 중복. 평가 세션 전체 작업공간 유지 후보 |
| 클래스카드 | 교사형 어휘 클래스 | 클래스 → 초대코드 → 학생 등록 → 카드 세트·학습 및 시험 → 결과 | 교사 지정 어휘/학습·시험 흐름 | 학급 개설/가입은 Classroom, 카드 학급은 Quizlet과 중복. 어휘 수업 흐름만 우선 비교 |
| Quizlet | 교사형 카드 클래스 | Create → Class → 멤버 초대 → 카드 세트 추가 → Learn/Test·진도 | 범용 카드 암기 | 클래스카드와 직접 중복. 개별 암기 UI 유지, 교사용 클래스 단독 화면 제외 후보 |
| Khan Academy | 교사형 과정 학급 | Dashboard → Add class → 학생 초대/등록 → 과정·Unit Mission 배정 → 학습 진도 | 교육과정 숙달·단원 미션 | 학급 관리 중복 제외 후보, 과정별 숙달 수업 유지. 교사 UI 웹 중심 |
| GeoGebra Lessons | 활동별 수업 세션 | 활동 선택 → Lesson 코드/링크 → 학생 활동 → 실시간 진행/응답 → 교사 확인 | 동적 수학 활동과 학생별 실시간 조작/응답 | 상설 학급 생성과 구분. 수학 활동 세션 전체 보존 후보 |
| Kahoot | 퀴즈 중심 그룹/게임 세션 | Library → Study Groups → 생성/초대 → 게임 추가 → 경쟁/메달; 호스트 게임 입장 | 게임형 그룹 복습·경쟁 | Wayground 퀴즈와 중복. 기존 제외 후보 유지, 고유 필수 게임 흐름만 재검증 |
| Knowunity | 친구 및 1:1 스터디 | AI chat → Study Timer → 시간 설정 → 파트너 매칭 → 동시 학습·반응 | 랜덤 1:1 집중 파트너, 친구 관계 | 상설 학급 개설 확인되지 않음. 열품타와 집중 기능 일부 중복, 독립 그룹 생성 앱으로 분류하지 않음 |
| Brainly | 공개 질문 커뮤니티 | 질문 검색/게시 → 학생·전문가 답변 → 확인 | 공개 학습 질문·답변 | 상설 학급 개설 확인되지 않음. Classroom 게시판과 일부 기능 유사하나 목적 다름. |

## 중복 판단
- 상설 학급 개설/초대/명단/과제: Classroom, Wayground, 클래스카드, Quizlet, Khan Academy. 기본 학급 관리 화면은 Classroom을 우선 후보로 하고 4개 학급 관리 UI를 중복 도입하지 않는다. 실제 실행 비교로 대체 여부 확정. 교사용 Khan Academy 경로는 공식 웹 UI이며 Android 교사 도구 지원은 별도 검증.
- 학생 자율 스터디: 열품타와 콴다 스터디 직접 중복. 열품타 전체 집중 스터디 화면을 우선 후보, 콴다 일반 AI 과외는 별도 유지. Knowunity는 랜덤 파트너 동시 학습이므로 동일 그룹 개설이라고 단정하지 않음.
- 클래스카드와 Quizlet: 교사 카드 세트 배부/초대/학습·시험 중복. 클래스카드 수업용 어휘 평가 화면 우선 후보, 개인 암기용 Quizlet 유지 후보. 실제 기능 비교로 선택.
- Wayground/Kahoot: 게임형 퀴즈 및 참여 세션 중복. Wayground 우선, Kahoot의 독립 Study Groups도 확인했으나 제외 후보 유지.
- GeoGebra Lessons: 수학 활동 세션의 참여 코드와 학생 실시간 작업 추적은 상설 학급의 회원 관리와 다름. 기존 Google Classroom 연동 지원 자체가 별도 학급 개설을 줄일 수 있는 근거. Wayground도 Classroom 연동 지원.
- Brainly는 공개 Q&A, Knowunity는 학습 프로젝트/친구·파트너 기능; 일반 학급 개설과 구별. 풀다/EBSi는 공식 자료에서 일반 교사용 학급 생성 흐름 확인되지 않아 이 표 핵심 대상에 포함하지 않음.
- 중앙 연결 원칙: 하나의 학급/그룹 소유 정보에서 과제·평가 세션·수학 활동으로 진입. 기존 화면군의 필수 하위 화면은 분해하지 않으며, 완결 흐름을 충족하지 못하면 중복 제외를 재검토한다. 타사 UI 복제 아닌 허용 연동 또는 구별되는 독자 UI.
- 학급 가입 코드와 실시간 시험/수업 참여 코드는 다른 생명주기의 별도 화면으로 유지한다.

## 증거 및 실행 상태
- 기존 기준 소스 cc875042ee94976c07a277282357f465e90d2150 의 analysis/ypt-evidence-key-summary.json: 기존 요약 보고서상 65 화면, 그룹 세부 13 화면. 현재 원본 런타임 캡처와 동일하다고 간주하지 않음.
- 저장소에 기존 .github/workflows/education-original-xapk-capture.yml 스크립트가 있고 YPT 및 콴다 수집 대상이 명시되어 있으나, 이번 조사에서 실행하지 않았고 실제 산출물 검증하지 않았음.
- 현재 작업 환경에 adb, emulator, sdkmanager, /dev/kvm 없음. 신규 APK 다운로드·설치·UI 조작 미실시. 최종 비교 단계에서 공식 배포 경로 및 허가된 테스트 계정, 실제 기기 또는 에뮬레이터로 교사/학생 흐름별 캡처·성공 조건 확인 필요. 공식 자료 화면 설명과 실제 재현 증거는 구별한다.

## 공식 출처
- Classroom Android: https://support.google.com/edu/classroom/answer/6020273?co=GENIE.Platform%3DAndroid ; https://support.google.com/edu/classroom/answer/9582854?co=GENIE.Platform%3DAndroid
- YPT: https://play.google.com/store/apps/details?id=com.pallo.passiontimerscoped
- QANDA: https://qandahelp.qanda.ai/hc/ko/articles/51954924106905 ; https://qandahelp.qanda.ai/hc/ko/articles/51953560456089
- Wayground: https://help.wayground.com/support/solutions/articles/158000404841-classes-on-wayground ; https://waygroundorg.freshdesk.com/support/solutions/articles/158000404846-create-a-class-add-remove-students-and-assign-sessions-to-classes
- Classcard: https://www.classcard.net/Home/support?g=faq
- Quizlet: https://help.quizlet.com/hc/en-us/articles/360030513392-Creating-a-class ; https://help.quizlet.com/hc/en-us/articles/360031160932-Guide-Managing-classes
- Khan: https://support.khanacademy.org/hc/en-us/articles/360031129271-How-do-I-add-additional-classes-to-my-Khan-Academy-teacher-account ; https://support.khanacademy.org/hc/en-us/articles/38554589793293-How-do-I-make-assignments-for-my-students-in-Khan-Academy-Reimagined
- GeoGebra: https://help.geogebra.org/hc/en-us/articles/8828154551965-Assign-GeoGebra-Resources
- Kahoot: https://support.kahoot.com/hc/en-us/articles/360053615654-Intro-to-Study-Groups
- Knowunity: https://knowunity.com/help/ai-and-study-tools/how-do-i-use-lock-in-together
- Brainly: https://brainly.com/for-students

## 추가: Google Play 시장 지표 비교 (2026-12-06 확인)
스토어 한국어 표시값 기준. 설치 수는 누적 하한 구간이며 활성 사용자/정확한 총설치수 아님. 별점/리뷰는 전체 앱으로, 개별 화면군 만족도와 동일하지 않음. GeoGebra Lessons는 별도 Android 앱의 동일 지표 미확인.

| 앱 | 다운로드 표시 | 별점 | 리뷰수 | 공식 링크 |
|---|---:|---:|---:|---|
| Google Classroom | 1억+ | 2.5 | 210만 | https://play.google.com/store/apps/details?id=com.google.android.apps.classroom&hl=ko |
| Kahoot | 1억+ | 4.7 | 86만 | https://play.google.com/store/apps/details?id=no.mobitroll.kahoot.android&hl=ko |
| Brainly | 1억+ | 4.5 | 447만 | https://play.google.com/store/apps/details?id=co.brainly&hl=ko |
| Quizlet | 5,000만+ | 4.7 | 92.9만 | https://play.google.com/store/apps/details?id=com.quizlet.quizletandroid&hl=ko |
| 콴다 | 5,000만+ | 3.8 | 78.1만 | https://play.google.com/store/apps/details?id=com.mathpresso.qanda&hl=ko |
| Knowunity | 1,000만+ | 4.8 | 27.4만 | https://play.google.com/store/apps/details?id=de.knowunity.app&hl=ko |
| Wayground | 1,000만+ | 4.7 | 22.1만 | https://play.google.com/store/apps/details?id=com.quizizz_mobile&hl=ko |
| Khan Academy | 1,000만+ | 4.5 | 17.4만 | https://play.google.com/store/apps/details?id=org.khanacademy.android&hl=ko |
| 열품타 | 500만+ | 4.6 | 8.43만 | https://play.google.com/store/apps/details?id=com.pallo.passiontimerscoped&hl=ko |
| 클래스카드 | 100만+ | 4.4 | 3.95만 | https://play.google.com/store/apps/details?id=classcard.net&hl=ko |

시장 지표 반영: 열품타는 10개 중 다운로드 표시 구간 9번째이며 별점은 4.6으로 낮지 않다. 스터디 그룹의 단일 기준을 확정하지 않고 콴다/Knowunity와 재비교한다. Kahoot은 Wayground와 동점 별점에 더 높은 설치 구간이므로 종전 제외 후보에서 재검토 우선 후보로 변경한다. Quizlet은 클래스카드보다 높은 설치·별점 지표로 교사 카드 클래스 비교의 우선 후보. Classroom은 큰 설치 구간이나 별점 2.5로 학급 관리 기준을 무조건 확정하지 않고 Wayground 등의 실제 화면/교사 업무 완결성을 검증한다. 수치는 앱 전체이며 UI 선정은 독립 작업의 실제 실행으로 확정한다.
