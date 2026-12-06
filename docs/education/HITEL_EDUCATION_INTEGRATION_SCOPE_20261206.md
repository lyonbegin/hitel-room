# HITEL 교육 앱 통합 분석 범위 (2026-12-06)

## 확정 범위
2026-12-06 후속 사용자 지시 반영: 일반 전자책·PDF 열람·전자필기·문서 스캔 4개 항목(A10/A11/A24/A28)은 별도 교보문고 계열 앱으로 이관하여 교육 앱 개발 범위에서 제외한다. 클래스팅 추가 후 37개 검토 항목(일반 25개, GeoGebra 12개)의 최신 채택/중복 제외 판단은 [완결형 UI 흐름 단위 재선정 보고서](HITEL_EDUCATION_UI_WORKFLOW_SELECTION_20261206.md)를 우선 적용한다. 학습반은 후속 확정된 [클래스팅 중심 선정 보고서](HITEL_EDUCATION_CLASSTING_BASELINE_20261206.md)를 적용한다.
사용자 지시: 앞서 제안된 앱의 기능을 모두 통합 분석 대상에 포함하고, GeoGebra의 전체 앱 및 별도 수학 도구를 빠짐없이 포함한다.
기존 GitHub Pages 목업은 확정 기능 기준으로 보존한다. 새 UI를 임의 제작하지 않고 먼저 실제 화면/기능/전환 흐름을 조사하여 대응표를 만든다. 상용 앱의 고유 UI·자산·비공개 코드를 복제하지 않고 기능을 독자 구현하며, 공개 소스는 적용 라이선스를 준수한다.
상태: 범위 확정(분석/실제 구현/검증은 별도 마일스톤). 이 문서 커밋은 UI·배포 환경 변경이 아니다.

- 기준 원본: cc875042ee94976c07a277282357f465e90d2150
- 정적 이관 커밋: 535aab29dd4791e3ba40fe3c55750ce65c916f13
- 현행 목업: https://lyonbegin.github.io/hitel-room/education/?screen=bankExamExplore&group=demo-five&session=session-example
- 기존 기능: 학습반, 학습, AI 과외, 족보

후속 사용자 확정: Kahoot·Wayground 및 별도 실시간 퀴즈/게임형 단체평가/교사 시험 출제·배부 모듈은 개발·검증 대상에서 제외한다. 클래스카드의 교사용 시험 모듈도 제외하며 개인 암기(Quizlet), 기존 족보·기출 응시·오답, 개인 학습 진단은 유지한다. 클래스팅은 학급 운영·소통·일반 과제·학습 현황 중심으로 유지하고 별도 시험 출제 화면을 추가하지 않는다.

## 교육 앱 대상 목록 (일반 25개)

| ID | 앱 | 역할 | Android 패키지 / 공식 링크 |
|---|---|---|---|
| A01 | 풀다 | 메인 구조, 내신, 기출, 플래너 | com.filledu.pulda2 |
| A02 | 콴다 | 메인 구조, AI 질문, 첨삭 | com.mathpresso.qanda |
| A03 | 열품타 | 집중 작업공간 조건부 비교 | com.pallo.passiontimerscoped |
| A04 | Gauth | 음성 AI 과외, 판서 | com.education.android.h.intelligence |
| A05 | Knowunity | 전 과목, 시험계획, 자료 공유 | de.knowunity.app |
| A06 | Vaia | 학습 계획·성취도 | com.studysmarter |
| A07 | 기출탭탭 | 내신·수능, 시험지, 오답 | com.visang.and.tabtap |
| A08 | Quizlet | 암기·복습·시험 | https://quizlet.com/ |
| A09 | AnkiDroid | 간격 반복, FSRS, 카드 | com.ichi2.anki |
| A12 | Gemini Notebook (NotebookLM) | 교재 기반 AI, 출처, 음성 학습 | com.google.android.apps.labs.language.tailwind |
| A13 | Khan Academy | 전 과목 개념, 단계별 숙달 | org.khanacademy.android |
| A14 | Google Classroom | 학급 관리 비교용, 독립 도입 제외 | com.google.android.apps.classroom |
| A15 | Kahoot | 실시간 게임 퀴즈: 제외 확정 | no.mobitroll.kahoot.android |
| A16 | Wayground (Quizizz) | 시험 출제·단체 평가: 제외 확정 | com.quizizz_mobile |
| A17 | Brainly | 질문방·동료 학습 | co.brainly |
| A18 | My Study Life | 시간표·시험 일정 | com.virblue.mystudylife |
| A19 | 말해보카 | 어휘·문법·리스닝 | kr.epopsoft.word |
| A20 | 스픽 | 회화·발음 교정 | com.selabs.speak |
| A21 | 클래스카드 | 교사 지정 어휘 시험: 제외 확정 | classcard.net |
| A22 | 네이버 사전 | 국어·영어·한자·단어장 | com.nhn.android.naverdic |
| A23 | PhET | 물리·화학·수학 가상 실험 | edu.colorado.phet.androidApp |
| A25 | EBSi | 전 과목 강좌·해설 | com.coden.android.ebs |
| A26 | Grammarly | 영작·서술형 첨삭 | com.grammarly.android.keyboard |
| A27 | StudyFetch | 교재→시험·학습자료 생성 | com.studyfetch.mobile.v2 |
| A29 | 클래스팅 | 학습반 중심: 학급·소통·일반 과제·학습 리포트 | https://www.classting.com/ |

이관 목록: Flexcil, Goodnotes, Adobe Scan, 기존 교보문고 작업. 문항 촬영·시험 문제 풀이 및 수학 전용 GeoGebra Notes는 독립 학습 작업으로 유지한다.

## GeoGebra: Suite 기준 차집합 (12개 검토 항목)

공식 개발자 목록: https://play.google.com/store/apps/dev?id=8237791256484396134
공식 앱 안내: https://help.geogebra.org/hc/en-us/articles/10470108053277-GeoGebra-Apps

| ID | 앱/도구 | 통합 기능 | 공식 링크 |
|---|---|---|---|
| G01 | Graphing Calculator (Suite 포함, 별도 제외) | 2D 함수, 방정식, 극좌표, 교점 및 슬라이더 | https://www.geogebra.org/graphing |
| G02 | 3D Calculator (Suite 포함, 별도 제외) | 3D 함수, 곡면, 입체도형, 회전 및 측정 | https://www.geogebra.org/3d |
| G03 | Calculator Suite | 통합 모드 전환 및 동기화된 보기 | https://www.geogebra.org/calculator |
| G04 | Math Solver | 촬영 문제 인식, 단계별 풀이, 그래프 | https://play.google.com/store/apps/details?id=org.geogebra.math.solver |
| G05 | Scientific Calculator (중복 제외) | 과학 계산, 삼각함수, 로그 등 | https://www.geogebra.org/scientific |
| G06 | CAS Calculator (Suite 포함, 별도 제외) | 기호 연산, 방정식, 미적분 | https://www.geogebra.org/cas |
| G07 | Geometry (Suite 포함, 별도 제외) | 작도, 측정, 기하 변환 | https://www.geogebra.org/geometry |
| G08 | Probability Calculator (Suite 포함, 별도 제외) | 확률분포, 통계검정, 표/그래프 | https://help.geogebra.org/hc/en-us/articles/8379325433629-Calculator-Suite |
| G09 | Classic (고급 저작만 조건부) | Classic 5의 완전한 사용자 정의 도구 관리·GGT 내보내기, 일반 계산 및 스프레드시트 제외 | https://geogebra.github.io/docs/manual/en/Tool_Manager_Dialog/ |
| G10 | Notes | 필기, 수식, 도형, 멀티미디어, 수학 도구 삽입 | https://www.geogebra.org/notes |
| G11 | Lessons/Resources | 인터랙티브 활동 배부, 교사 모니터링, 자료 공유 | https://help.geogebra.org/hc/en-us/articles/8828154551965-Assign-GeoGebra-Resources |
| G12 | Math Practice | 학생 직접 수식 조작·풀이 단계 검증·힌트·유사 문제 연습 | https://www.geogebra.org/mathpractice |

최신 결정: Suite 하나를 기준으로 다섯 계산 모드와 수치 계산·스프레드시트를 보존; 개별 Graphing/3D/Geometry/CAS/Probability 및 Scientific은 별도 도입하지 않는다. 추가 작업공간은 Math Solver, Math Practice, Notes, Lessons/Resources만 유지하고 Classic 고급 저작은 필요성 검증 후 조건부 채택. Classic 전체를 추가하지 않는다. 일반 전자책/필기는 제외 정책 유지. 상세 기준은 UI 화면군 재선정 보고서 우선.

## 기술 및 권리 검토
- GeoGebra 공식 소스: https://github.com/geogebra/geogebra
- 공식 라이선스: https://www.geogebra.org/license (소스 EUPL 1.2, 상용 GeoGebra 제품/자산/언어파일의 별도 이용 조건 확인; 상용 사용 협의 연락처 office@geogebra.org)
- AnkiDroid 소스: https://github.com/ankidroid/Anki-Android
- PhET 라이선스: https://phet.colorado.edu/en/licensing (상용 활용 별도 검토)
- 조사 단계에서 실제 화면 계층, 페이지별 기능, 입력/출력, 상태/오류, 필요 권한, 오프라인/온라인 의존성, API/공개 SDK·소스 및 이용 조건을 기록한다.
- 구현 단계에서 기능별 테스트 및 에뮬레이터/실기기 검증 결과를 기록한다. 단순 목업과 실제 동작을 구별한다.
