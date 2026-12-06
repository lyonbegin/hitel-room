# HITEL 학습반 심층 재조사 — 시장 지표 및 완결 UI 흐름 (2026-12-06)

## 후속 확정
후속 사용자 확정: Kahoot·Wayground 및 별도 실시간 퀴즈/게임형 단체평가/교사 시험 출제·배부 모듈은 개발·검증 대상에서 제외한다. 클래스카드의 교사용 시험 모듈도 제외하며 개인 암기(Quizlet), 기존 족보·기출 응시·오답, 개인 학습 진단은 유지한다. 클래스팅은 학급 운영·소통·일반 과제·학습 현황 중심으로 유지하고 별도 시험 출제 화면을 추가하지 않는다.

사용자 후속 지시로 학습반의 중심은 클래스팅으로 확정했다. 아래 내용은 이전 비교 자료이며 현재 선정 기준은 [클래스팅 중심 선정 보고서](HITEL_EDUCATION_CLASSTING_BASELINE_20261206.md) 및 완결형 UI 흐름 재선정 보고서를 적용한다.

## 이전 조사 결론
기존 Google Classroom/열품타 기준을 확정하지 않는다. 신규 경쟁 후보 ClassDojo, 클래스팅, Moodle, Canvas, Seesaw, Schoology, Forest, Focus To-Do, StudyStream을 조사했다. 특히 국내 중고등 문제은행/AI 과외와 결합할 경우 클래스팅(일반 학급 운영+AI평가)과 ClassDojo(학급 커뮤니티 및 학부모)의 비교를 먼저 진행한다. Forest는 단기 함께 집중하는 방을 만들 수 있으나 상설 스터디/캠/과목별 통계의 대체 여부는 미확인. 열품타는 규모만으로 제거하지 않고 콴다 스터디와 실제 비교한다. Kahoot vs Wayground는 당시 비교 후보였으나 후속 지시로 모두 제외하였다. 후보 선정은 공식 자료 기반이고 실제 앱 설치/실행 검증은 미실시, 신규 APK 확보 안 됨. 기존 배포·코드 변경 없음.

## 1. Google Play 전체 앱 수준 표시 지표
한국어 페이지 상단의 표시값, 누적 설치 구간(실제 설치 총수/활성 사용자 아님), 리뷰 수는 기기별 상세 리뷰 수와 다를 수 있음. 기존 앱은 직전 동일 조사 기준. 신규 후보는 현재 조사.
| 앱 | 다운로드 | 별점 | 리뷰 수 | 영역 | 판단 |
|---|---:|---:|---:|---|---|
| Google Classroom | 1억+ | 2.5 | 210만 | 학급/과제 | 재검토 |
| ClassDojo | 5,000만+ | 4.8 | 136만 | 학급/가정 | 신규 최우선 |
| Moodle | 5,000만+ | 4.5 | 21.6만 | LMS | 기관형 비교 |
| Canvas (학생 앱) | 1,000만+ | 4.5 | 22.6만 | LMS | 기관형 비교; 교사 앱 별도 |
| 클래스팅 | 500만+ | 4.4 | 6.21만 | 국내 학급/AI평가 | 신규 최우선 |
| Seesaw | 500만+ | 4.3 | 2.59만 | 학급/포트폴리오 | ClassDojo 대체 비교 |
| Schoology | 1,000만+ | 1.8 | 4.5만 | LMS | 낮은 우선순위; 스토어 자료 8개월 전 크롤 |
| Forest | 5,000만+ | 4.3 | 81.5만 | 집중 타이머/세션 | 신규 우선 비교 |
| Knowunity | 1,000만+ | 4.8 | 27.4만 | 학습/랜덤 파트너 | 보완 후보 |
| 콴다 | 5,000만+ | 3.8 | 78.1만 | 문제풀이/스터디 | 열품타 직접 비교 |
| 열품타 | 500만+ | 4.6 | 8.43만 | 상설 스터디 | 유지 비교 |
| Focus To-Do | 1,000만+ | 4.6 | 29만 | 개인 시간/할 일 | 상설 그룹 입증 안 됨 |
| StudyStream | 10만+ | 3.9 | 3.21천 | 온라인 집중 | 시장 우선순위 낮음 |
| Kahoot | 1억+ | 4.7 | 86만 | 게임/평가 | 우선 재비교 |
| Wayground | 1,000만+ | 4.7 | 22.1만 | 교사 평가 | 우선 재비교 |
| Quizlet | 5,000만+ | 4.7 | 92.9만 | 암기 클래스 | 우선 재비교 |
| 클래스카드 | 100만+ | 4.4 | 3.95만 | 어휘 시험 | 국내 시험 흐름 비교 |
| Khan Academy | 1,000만+ | 4.5 | 17.4만 | 숙달 수업 | 교사 웹 화면 비교 |
| Brainly | 1억+ | 4.5 | 447만 | 공개 Q&A | 학급 개설 후보 아님 |
| GeoGebra Lessons | — | — | — | 수학 활동 세션 | 별도 앱 동일 지표 없음 |

## 2. 상설 학급 UI (공식 안내에 등장한 작업 흐름)
| 화면/작업 | Classroom | ClassDojo | 클래스팅 | Moodle/Canvas | Seesaw |
|---|---|---|---|---|---|
| 진입/학급 생성 | 수업 카드 → + → 이름/과목/반 | 대시보드 → Add class → 이름/학년/포인트 설정 | 기관 → 클래스 → 이름/연도/학년/관리자 | 과정 목록; 생성 및 역할 권한은 기관/웹 환경 확인 | 교사 계정 → 클래스 생성/학생 |
| 학생 등록 | 코드/링크/메일 | 학생 명단, 공동교사, 학부모 초대 | 클래스 코드/QR, 역할 | 기관 등록/과정 참여 | 학생/가족/공동교사 |
| 소통 | Stream | Class Story + 교사/부모 메시지 | 게시글·공지·읽지 않은 구성원 재알림·클래스톡 | 공지/토론/연락 | Journal/가족 메시지 |
| 과제 | Classwork, 제출/채점 | 포트폴리오 Activity(교사 배부는 웹 안내) | 일반 과제·AI 평가 배부/채점/피드백 | 과제·채점, Canvas SpeedGrader | 활동 배부·학생 작품 승인 |
| 진행 확인 | 과제 제출/성적(전체 Grades 웹) | 학생 포인트/포트폴리오 | 학습/과제/AI진단 리포트 | 성적/활동 완료 | 작품·날짜·학생 필터 |
| 핵심 차이 | 일반 수업/과제 LMS | 가정-학교 소통/행동 포인트 | 국내 K-12 전 과목+교사 평가 | 기관 중심 강좌·성적 | 학습 과정 포트폴리오 |

후보: 클래스팅과 ClassDojo를 첫 번째 비교 대상으로, Classroom을 업무 기준 대조군으로 유지. ClassDojo는 과제 점수표까지 대체한다고 단정하지 않음. 클래스팅은 교사/학생/부모 학급 운영 외에도 AI 평가·맞춤학습; 기존 풀다/콴다/Wayground와 새로 중복 가능. Moodle/Canvas는 기관형 강좌 권한 등록과 학습경로 참고 후보; 두 플랫폼 도입을 권하는 것이 아님. Seesaw는 학생이 만든 학습 작품 기록이 중심으로 일반 학급과 중복, 별도 채택 전 목적 명확화.

## 3. 학생 스터디 공간
| 작업 | 열품타 | 콴다 스터디 | Forest | Knowunity |
|---|---|---|---|---|
| 계속 유지되는 그룹 | 스터디 그룹 | 학교/학년 및 직접 만든 최대 10명 그룹 | 공개 자료에서 확인 안 됨(세션 방) | 확인 안 됨(랜덤 매칭) |
| 생성/가입 | 그룹 생성/가입 | 새 그룹, 이름/소개, 링크 초대 | 카운트다운→함께 심기→방 생성/코드 가입 | AI chat→Study Timer→시간→매칭 |
| 집중 | 과목별 타이머·휴식 상태 | 대기/집중/휴식 | 동시 카운트다운 | 랜덤 1:1 집중 |
| 캠/통계 | 캠·그룹 시간·랭킹 | 학습 기록·응원 | 방 단위 집중·개인 기록 | 즉시 반응 |
| 선정 | 상설 스터디 대조군 | 상설 스터디 직접 경쟁 | 단기 집중 UI 우선 비교 | 전체 학습 앱 내 부가 흐름 |
Forest가 다운로드는 10배 구간이나 열품타의 지속적 그룹·캠·순공 경쟁을 충족한다는 증거 없음. Focus To-Do는 개인 할 일·타이머, StudyStream은 10만+·3.9, Study Hour는 10+로 낮은 개발 우선순위. 열품타 대체는 콴다 그룹/Forest의 실제 작업 검증 후.

## 4. 단체 평가 및 카드 클래스
| 비교 | 공통 UI | 차별화 | 판단 |
|---|---|---|---|
| Kahoot ↔ Wayground | 퀴즈 선택/출제→진행 모드→참여→응시→결과 | Kahoot 실시간 게임/자율 그룹; Wayground 교사 주도·학생 자율·정식 시험·QR Paper Mode | 게임과 정식 평가 요구를 대조; 하나가 모든 필수 시나리오를 충족하면 하나만. 둘 다 전체 구현 금지 |
| Quizlet ↔ 클래스카드 | 클래스/초대→덱/세트 배부→학습/시험→결과 | 범용 카드 vs 국내 어휘 학습/시험 | Quizlet 우선 대조, 교사 어휘 시험 독자 필요성만 클래스카드 검토 |
| Khan ↔ 클래스팅 | 학급/과제·진도 | 단원 숙달 vs 국내 AI 맞춤 진단 | 단원별 교육과정의 완결된 흐름을 검증 |
| GeoGebra Lessons ↔ Wayground | 세션 코드, 학생 진행 | 동적 수학 객체 조작을 실시간 추적 vs 문제 응시 | 수학 전용 활동 세션 보존 |
| Brainly ↔ 학급 게시판 | 질문·댓글 | 공개 Q&A vs 학급 내부 공지 | 학급 관리 앱 대체 아님 |

## 5. 사용자 리뷰 표본(전체 대표성 없음)
- Google Classroom 한국어 공개 리뷰 2020-11-02: 모바일 수업 접근, 사진/동영상 제출 장애. 오래된 사례이므로 현행 재현 필요. https://play.google.com/store/apps/details?id=com.google.android.apps.classroom&hl=ko
- ClassDojo 2026-06-28: 반복 로그아웃/교사에게 코드 재요청 불편, 개발사 6-30 답변. https://play.google.com/store/apps/details?id=com.classdojo.android&hl=ko
- 열품타 2025-05-23: 오류 불만과 과목별 학습 통계 긍정 평가가 함께 존재. https://play.google.com/store/apps/details?id=com.pallo.passiontimerscoped&hl=ko
- 콴다 2026-10-19: 유료 AI 답변 품질 불만/사진 문제 검색 긍정. 스터디 품질 지표로 사용 금지. https://play.google.com/store/apps/details?id=com.mathpresso.qanda&hl=ko
- 클래스팅 2021-04-12: 로그인 장애 주장. 오래된 사례. https://play.google.com/store/apps/details?id=com.Classting&hl=ko

## 6. 실제 UI 검증 대상 및 판정
1. 학급: ClassDojo/클래스팅/Classroom — 교사 학급 생성, 두 번째 계정 가입, 공지 확인, 과제 배부/제출/채점, 역할별 권한, 복귀/재로그인.
2. 스터디: 열품타/콴다/Forest/Knowunity — 상설 그룹 생성/재입장, 두 학생 상태, 공부/휴식 기록, 재접속, 타이머/캠, 결과. 일회성 방과 지속 그룹 구분.
3. 평가: Kahoot/Wayground — 교사 출제, 참여 코드, 정식 평가/게임, 답안 제출 및 점수 확인, 학생별 보고서.
4. 암기: Quizlet/클래스카드 — 카드 세트 등록, 클래스 배정, 학생 응시 결과, 교사 시험 관리.
5. 해당 결과로만 하나의 기준 UI 흐름 선정. 필요한 기능을 다른 앱의 세부 기능 조각으로 충당하는 전제 없이, 중앙은 선택된 완결 작업공간 연결. 공식 허용 연동 또는 구별되는 독자 구현. 기존 전자책 범위 제외 및 GeoGebra 정책 유지.
6. 실제 앱 다운로드·실행 미완료. 공개 UI 안내만으로 화면 구조/등가성 확정 금지. 현재 작업 환경 adb/emulator/KVM 부재(직전 점검).

## 7. 공식 UI 자료
- ClassDojo Android 학급 생성: https://help.classdojo.com/hc/en-us/articles/202027419-Add-or-Create-a-Class
- ClassDojo 과제: https://help.classdojo.com/hc/en-us/articles/360009899492-How-to-Assign-Student-Portfolio-Activities-to-Students
- ClassDojo 부모 연결: https://help.classdojo.com/hc/en-us/articles/202812155-Connecting-to-Your-Child-s-Class-via-Email-Invite
- 클래스팅 생성: https://support.classting.com/hc/ko/articles/17835590114585
- 클래스팅 채점: https://support.classting.com/hc/ko/articles/15143861255833
- 클래스팅 AI/일반 과제: https://support.classting.com/hc/ko/articles/4561905787161
- Seesaw class settings: https://help.seesaw.me/hc/en-us/articles/4403040931981
- Canvas Teacher: https://community.instructure.com/en/instructure/kb/articles/662785-what-is-the-canvas-teacher-app
- Moodle App: https://docs.moodle.org/502/en/Moodle_app_features
- Forest: https://help.forestapp.cc/zh-TW/articles/12760982
- Kahoot: https://kahoot.com/schools/ways-to-play/
- Wayground: https://help.wayground.com/support/solutions/articles/158000404918-live-session-modes-on-wayground
- 기존 앱 지표와 공식 출처: [기존 비교 보고서](HITEL_EDUCATION_CLASS_UI_OVERLAP_20261206.md)
- 신규 Google Play: ClassDojo https://play.google.com/store/apps/details?id=com.classdojo.android&hl=ko ; Classting https://play.google.com/store/apps/details?id=com.Classting&hl=ko ; Seesaw https://play.google.com/store/apps/details?id=seesaw.shadowpuppet.co.classroom&hl=ko ; Canvas https://play.google.com/store/apps/details?id=com.instructure.candroid&hl=ko ; Moodle https://play.google.com/store/apps/details?id=com.moodle.moodlemobile&hl=ko ; Schoology https://play.google.com/store/apps/details?id=com.schoology.app&hl=ko ; Forest https://play.google.com/store/apps/details?id=cc.forestapp&hl=ko ; Focus To-Do https://play.google.com/store/apps/details?id=com.superelement.pomodoro&hl=ko ; StudyStream https://play.google.com/store/apps/details?id=live.studystream.app&hl=ko
