# HITEL 교육 앱 기능 중복·통합 대응표 (2026-12-06)

## 기준
- 승인된 범위: A01–A28 및 G01–G11 = 39개 항목(기존 교보문고 작업 및 웹 영역 포함; 모두 별도 Android 앱이라는 의미 아님).
- 기존 목업: 학습반·학습·AI 과외·족보. 원본 cc875042ee94976c07a277282357f465e90d2150.
- 아래는 공식 앱 소개, 도움말, 공개 소스를 대조한 기능 수준 초도 분석이다. 실제 설치/런타임 XML/화면 및 내부 구현·성능은 아직 검증하지 않았다. 기존 교보문고는 내부 조사 대기.
- 중복은 기능 목적/공통 데이터 또는 공용 엔진 후보이며, 동일한 구현/상세 기능/품질을 뜻하지 않는다. 미표시는 미확인 또는 비핵심이지 기능 부재 단정이 아니다. 모듈 개수 35개는 통합 설계 제안이며 실제 코드 수가 아니다.
- 모든 앱에서 요구 기능을 보존하되 동일 기능을 앱별로 따로 구현하지 않는다. 공개 라이선스에 따른 소스 재사용 또는 독자 구현, 외부 서비스는 정식 API/허용 연동 검토.

## 1. 기능별 중복 및 책임 모듈 (35개)
| ID | 공통 기능 | 중복/연관 앱 | 주 기준 | 통합 기준 |
|---|---|---|---|---|
| M01 | 교재·기출 탐색/필터 | 풀다, 기출탭탭, EBSi | 풀다 | 학교·학년·과목·학기·시험 회차 등 검색. 자료 탐색과 사진 문제 검색은 별개. |
| M02 | 사진 문제 인식·검색 | 콴다, Gauth, Knowunity, 기출탭탭, Brainly, EBSi, GeoGebra Math Solver | 콴다 | 카메라·영역 지정·문항 인식·검색; 문서 스캔과 입력만 공유. |
| M03 | AI 풀이·질문/단계별 힌트 | 콴다, Gauth, Knowunity, Vaia, Brainly, StudyFetch, GeoGebra Math Solver | 콴다 + Gauth | 공통 문항 문맥·해설·후속 질문; 정답 검산은 수학 엔진 연동. |
| M04 | 풀이·서술형 첨삭 | 콴다, Grammarly | 콴다 | 학생 답안 제출, 오류 위치·개선 피드백; 영작은 Grammarly 특화. |
| M05 | 음성 AI 튜터·대화 | Gauth, Knowunity, 스픽 | Gauth + Knowunity | 음성 입력/출력·대화 기록; 영어 회화는 전용 학습 흐름 유지. |
| M06 | AI 판서·화이트보드 | Gauth, Knowunity, GeoGebra Notes | Gauth + GeoGebra Notes | 판서 이벤트, 수식·도형·그래프와 대화 연결; 필기와는 목적 차이. |
| M07 | 교재 기반 AI 질의·요약 | Knowunity, Vaia, NotebookLM, StudyFetch | NotebookLM | PDF·영상·문서 출처, 문맥 기반 설명 및 요약. |
| M08 | 학습자료→퀴즈·카드·시험 생성 | 풀다, 콴다, Knowunity, Vaia, Quizlet, StudyFetch | Knowunity + StudyFetch | 공통 생성기로 문항, 카드, 출제 범위, 난이도, 답안 검증. |
| M09 | 기출·모의시험·맞춤 문제지 | 풀다, Knowunity, 기출탭탭, Quizlet, Khan Academy, Wayground, 클래스카드, EBSi | 풀다 + 기출탭탭 | 시험지 구성, 과목/범위, 문제 선택, 응시·제출. |
| M10 | 채점·진도·취약점 분석 | 풀다, Knowunity, Vaia, 기출탭탭, Khan Academy, Google Classroom, EBSi | 풀다 + 기출탭탭 | 공통 학습 기록으로 채점, 재추천, 개념 숙달, 성취도. |
| M11 | 오답·북마크·재풀이 | 풀다, 기출탭탭 | 기출탭탭 + 풀다 | 문항 ID 기준 오답·스크랩·복습 이력을 통합. |
| M12 | 카드·간격 반복 복습 | Knowunity, Vaia, Quizlet, AnkiDroid, Kahoot, 말해보카, 클래스카드, 네이버 사전, StudyFetch | AnkiDroid + Quizlet | 카드 덱·복습 예측·텍스트/이미지/음성; FSRS는 AnkiDroid 검토. |
| M13 | 개념·강의·단계형 교육과정 | 풀다, Khan Academy, EBSi | Khan Academy + EBSi | 과목/단원/개념·강의/연습 진행; EBSi 한국 교육과정 참고. |
| M14 | 시험 일정·시간표·플래너 | 풀다, 열품타, Knowunity, Vaia, My Study Life, StudyFetch | My Study Life + Knowunity | 공통 일정/학습 계획·진도; 시험일 기반 일별 추천. |
| M15 | 학습 타이머·실시간 스터디 | 콴다, 열품타 | 열품타 | 과목별 시간 기록과 그룹 상태 공유. |
| M16 | 학습반 운영·과제·제출 | Google Classroom, 클래스카드, GeoGebra Lessons/Resources | Google Classroom | 학습반/권한/공지/과제/채점; GeoGebra 활동 연결. |
| M17 | 단체 퀴즈·실시간 평가 | Kahoot, Wayground | Kahoot + Wayground | 세션·문항·제출·순위/결과; 개인 시험과 동일 문항 모델 사용. |
| M18 | 학생 질문방·자료 공유 | 풀다, Knowunity, Quizlet, Google Classroom, Brainly, GeoGebra Lessons/Resources | Brainly + Knowunity | 질문/답변/게시·자료 공유; 그룹 권한과 신고/관리 분리. |
| M19 | PDF·전자교재 열람 | 기출탭탭, Flexcil, Goodnotes, 기존 교보문고 작업 | Flexcil + 기존 교재뷰어 검토 | 문서 페이지·위치·읽기 기록; 자료 접근 권한 유지. |
| M20 | 전자필기·노트·주석 | Flexcil, Goodnotes, GeoGebra Notes | Flexcil + Goodnotes | 펜·하이라이트·노트·페이지 연결; 수학 객체는 별도 엔진. |
| M21 | 문서 스캔·OCR·PDF | Adobe Scan | Adobe Scan | 다중 페이지, 문서 보정, OCR, PDF 출력; M02 카메라 공통화. |
| M22 | 어휘·문법·듣기 연습 | 말해보카, 클래스카드 | 말해보카 + 클래스카드 | 수준별 어휘, 문장 연습, 듣기/받아쓰기. |
| M23 | 회화·발음 훈련 | 말해보카, 스픽, 클래스카드, 네이버 사전 | 스픽 | 발화·듣기·발음 평가·상황별 회화. |
| M24 | 영작·서술형 피드백 | Grammarly | Grammarly | 철자·문법·표현·문장 첨삭; M04 공통 피드백 모델. |
| M25 | 국어·외국어 사전/단어장 | 네이버 사전 | 네이버 사전 | 국어·한자·다언어 검색·발음·개인 단어장. |
| M26 | 과학 가상실험·교육 활동 | PhET | PhET | 물리/화학/수학 시뮬레이션, 변수·결과의 상호작용. |
| M27 | 수치·공학 계산 | GeoGebra Graphing, GeoGebra 3D, GeoGebra Suite, GeoGebra Scientific, GeoGebra CAS, GeoGebra Classic | GeoGebra Scientific | 공통 식 파서와 계산 엔진, 제한 기능 모드. |
| M28 | 2D 그래프·표·슬라이더 | GeoGebra Graphing, GeoGebra 3D, GeoGebra Suite, GeoGebra Math Solver, GeoGebra Geometry, GeoGebra Classic, GeoGebra Notes | GeoGebra Graphing | 함수/교점/표/슬라이더 및 좌표 그래프. |
| M29 | 3D 그래프·입체도형 | GeoGebra 3D, GeoGebra Suite, GeoGebra Classic, GeoGebra Notes | GeoGebra 3D | 공간좌표, 곡면·회전·측정. |
| M30 | 기하 작도·변환 | GeoGebra 3D, GeoGebra Suite, GeoGebra Geometry, GeoGebra Classic, GeoGebra Notes | GeoGebra Geometry | 동적 점/선/도형·측정·변환. |
| M31 | CAS 기호연산·미적분 | GeoGebra 3D, GeoGebra Suite, GeoGebra CAS, GeoGebra Classic, GeoGebra Notes | GeoGebra CAS | 방정식, 인수분해, 미분·적분, 기호 계산. |
| M32 | 확률·통계·데이터 분석 | GeoGebra Suite, GeoGebra Probability, GeoGebra Classic, GeoGebra Notes | GeoGebra Probability + Classic | 확률분포/통계 검정/자료 분석; 스프레드시트와 통계 그래프. |
| M33 | 수학 저작·활동·공유 | GeoGebra Classic, GeoGebra Notes, GeoGebra Lessons/Resources | GeoGebra Classic + Notes + Lessons | 동적 교재·활동 생성/배포 및 학습기록. 학생용 수학 도구와 분리. |
| M34 | 음성 학습자료 재생 | NotebookLM, EBSi | NotebookLM + EBSi | AI 음성 요약/강의 음원은 공통 재생 및 북마크, 생성과 강의는 별개. |
| M35 | 수학 도구 모드·시험 모드 | GeoGebra Graphing, GeoGebra 3D, GeoGebra Suite, GeoGebra Scientific, GeoGebra CAS, GeoGebra Geometry, GeoGebra Classic | GeoGebra Suite | 모드 전환, 연동된 뷰, 시험에서 허용 기능 제한. 실제 기기 제한 별도 검증. |

## 2. 앱별 전체 쌍 대응표
괄호 안 숫자는 공통 모듈 ID의 숫자 부분이다. 예: A02(08/15)는 A02와 M08, M15가 겹친다는 의미. 모듈 공통점은 일부 기능 또는 공통 데이터 기반의 관련성도 포함한다.

| 앱 ID/명 | 해당 모듈 | 다른 앱과 기능 중복 또는 연관 | 별도 보존 기능·검토 |
|---|---|---|---|
| A01 풀다 | M01, M08, M09, M10, M11, M13, M14, M18 | A02(08), A03(14), A05(08/09/10/14/18), A06(08/10/14), A07(01/09/10/11), A08(08/09/18), A13(09/10/13), A14(10/18), A16(09), A17(18), A18(14), A21(09), A25(01/09/10/13), A27(08/14), G11(18) | 학교별 내신 시험지, 맞춤 학습 플랜, 국내 시험 중심 |
| A02 콴다 | M02, M03, M04, M08, M15 | A01(08), A03(15), A04(02/03), A05(02/03/08), A06(03/08), A07(02), A08(08), A17(02/03), A25(02), A26(04), A27(03/08), G04(02/03) | 사진 풀이 검색, 손글씨 풀이 첨삭, 암기 퀴즈, 공부 타이머 |
| A03 열품타 | M14, M15 | A01(14), A02(15), A05(14), A06(14), A18(14), A27(14) | 과목별 시간, 스터디 실시간 상태·집중 관리 |
| A04 Gauth | M02, M03, M05, M06 | A02(02/03), A05(02/03/05/06), A06(03), A07(02), A17(02/03), A20(05), A25(02), A27(03), G04(02/03), G10(06) | 음성 튜터·실시간 화이트보드, 풀이 설명 |
| A05 Knowunity | M02, M03, M05, M06, M07, M08, M09, M10, M12, M14, M18 | A01(08/09/10/14/18), A02(02/03/08), A03(14), A04(02/03/05/06), A06(03/07/08/10/12/14), A07(02/09/10), A08(08/09/12/18), A09(12), A12(07), A13(09/10), A14(10/18), A15(12), A16(09), A17(02/03/18), A18(14), A19(12), A20(05), A21(09/12), A22(12), A25(02/09/10), A27(03/07/08/12/14), G04(02/03), G10(06), G11(18) | 시험일 기반 적응형 계획, 음성 회상, 학생 자료 공유 |
| A06 Vaia | M03, M07, M08, M10, M12, M14 | A01(08/10/14), A02(03/08), A03(14), A04(03), A05(03/07/08/10/12/14), A07(10), A08(08/12), A09(12), A12(07), A13(10), A14(10), A15(12), A17(03), A18(14), A19(12), A21(12), A22(12), A25(10), A27(03/07/08/12/14), G04(03) | 자료 기반 플래너·학습카드·시험 |
| A07 기출탭탭 | M01, M02, M09, M10, M11, M19 | A01(01/09/10/11), A02(02), A04(02), A05(02/09/10), A06(10), A08(09), A10(19), A11(19), A13(09/10), A14(10), A16(09), A17(02), A21(09), A25(01/02/09/10), A28(19), G04(02) | 유사문제 검색, 교재 eBook, 취약 유형·오답 |
| A08 Quizlet | M08, M09, M12, M18 | A01(08/09/18), A02(08), A05(08/09/12/18), A06(08/12), A07(09), A09(12), A13(09), A14(18), A15(12), A16(09), A17(18), A19(12), A21(09/12), A22(12), A25(09), A27(08/12), G11(18) | 플래시카드 세트 및 공유·연습 시험 |
| A09 AnkiDroid | M12 | A05(12), A06(12), A08(12), A15(12), A19(12), A21(12), A22(12), A27(12) | 간격 반복·FSRS·카드 편집, 공개 소스 |
| A10 Flexcil | M19, M20 | A07(19), A11(19/20), A28(19), G10(20) | PDF 제스처·문서/노트 연결 |
| A11 Goodnotes | M19, M20 | A07(19), A10(19/20), A28(19), G10(20) | 디지털 노트·필기·PDF 주석 |
| A12 NotebookLM | M07, M34 | A05(07), A06(07), A25(34), A27(07) | 자료 근거 질의, 출처 연결, AI 음성 학습 |
| A13 Khan Academy | M09, M10, M13 | A01(09/10/13), A05(09/10), A06(10), A07(09/10), A08(09), A14(10), A16(09), A21(09), A25(09/10/13) | 단원 숙달·단계별 교육, 힌트 및 연습 |
| A14 Google Classroom | M10, M16, M18 | A01(10/18), A05(10/18), A06(10), A07(10), A08(18), A13(10), A17(18), A21(16), A25(10), G11(16/18) | 교사 과제 배부·제출·채점·공지 |
| A15 Kahoot | M12, M17 | A05(12), A06(12), A08(12), A09(12), A16(17), A19(12), A21(12), A22(12), A27(12) | 실시간 퀴즈 경쟁·게임형 복습 |
| A16 Wayground | M09, M17 | A01(09), A05(09), A07(09), A08(09), A13(09), A15(17), A21(09), A25(09) | 교사 주도 평가 및 퀴즈 세션 |
| A17 Brainly | M02, M03, M18 | A01(18), A02(02/03), A04(02/03), A05(02/03/18), A06(03), A07(02), A08(18), A14(18), A25(02), A27(03), G04(02/03), G11(18) | 커뮤니티 질문·튜터 질의 |
| A18 My Study Life | M14 | A01(14), A03(14), A05(14), A06(14), A27(14) | 수업 시간표·과제 마감·시험 일정 |
| A19 말해보카 | M12, M22, M23 | A05(12), A06(12), A08(12), A09(12), A15(12), A20(23), A21(12/22/23), A22(12/23), A27(12) | 수준 맞춤 단어·문법·리스닝·회화 |
| A20 스픽 | M05, M23 | A04(05), A05(05), A19(23), A21(23), A22(23) | 말하기 중심 레슨·AI 발음/회화 |
| A21 클래스카드 | M09, M12, M16, M22, M23 | A01(09), A05(09/12), A06(12), A07(09), A08(09/12), A09(12), A13(09), A14(16), A15(12), A16(09), A19(12/22/23), A20(23), A22(12/23), A25(09), A27(12), G11(16) | 교사 단어장·자동 시험·듣기·받아쓰기·스피킹 |
| A22 네이버 사전 | M12, M23, M25 | A05(12), A06(12), A08(12), A09(12), A15(12), A19(12/23), A20(23), A21(12/23), A27(12) | 국어·한자·외국어 사전·발음·저장 단어장 |
| A23 PhET | M26 | 직접 동일군 없음 | 물리·화학 등 직접 조작하는 가상실험 |
| A24 Adobe Scan | M21 | 직접 동일군 없음 | 다중 페이지 스캔·보정·OCR PDF |
| A25 EBSi | M01, M02, M09, M10, M13, M34 | A01(01/09/10/13), A02(02), A04(02), A05(02/09/10), A06(10), A07(01/02/09/10), A08(09), A12(34), A13(09/10/13), A14(10), A16(09), A17(02), A21(09), G04(02) | 국내 전 과목 강좌·교재 문항 강의·수강 관리 |
| A26 Grammarly | M04, M24 | A02(04) | 영어 문법·표현·문장 수정 |
| A27 StudyFetch | M03, M07, M08, M12, M14 | A01(08/14), A02(03/08), A03(14), A04(03), A05(03/07/08/12/14), A06(03/07/08/12/14), A08(08/12), A09(12), A12(07), A15(12), A17(03), A18(14), A19(12), A21(12), A22(12), G04(03) | 자기 자료 기반 학습계획·퀴즈·카드·AI 튜터 |
| A28 기존 교보문고 작업 | M19 | A07(19), A10(19), A11(19) | 기존 프로젝트 교재뷰어 후보; 실제 소스/기능 확인 전 잠정 매핑 |
| G01 GeoGebra Graphing | M27, M28, M35 | G02(27/28/35), G03(27/28/35), G04(28), G05(27/35), G06(27/35), G07(28/35), G09(27/28/35), G10(28) | 2D 그래프·슬라이더·값표 |
| G02 GeoGebra 3D | M27, M28, M29, M30, M31, M35 | G01(27/28/35), G03(27/28/29/30/31/35), G04(28), G05(27/35), G06(27/31/35), G07(28/30/35), G09(27/28/29/30/31/35), G10(28/29/30/31) | 입체 공간·곡면·3D 작도 |
| G03 GeoGebra Suite | M27, M28, M29, M30, M31, M32, M35 | G01(27/28/35), G02(27/28/29/30/31/35), G04(28), G05(27/35), G06(27/31/35), G07(28/30/35), G08(32), G09(27/28/29/30/31/32/35), G10(28/29/30/31/32) | 5개 모드 통합, 동기화된 뷰 |
| G04 GeoGebra Math Solver | M02, M03, M28 | A02(02/03), A04(02/03), A05(02/03), A06(03), A07(02), A17(02/03), A25(02), A27(03), G01(28), G02(28), G03(28), G07(28), G09(28), G10(28) | 사진 풀이·단계별 설명·함수 시각화 |
| G05 GeoGebra Scientific | M27, M35 | G01(27/35), G02(27/35), G03(27/35), G06(27/35), G07(35), G09(27/35) | 과학용 수치 계산·제한된 시험 환경 |
| G06 GeoGebra CAS | M27, M31, M35 | G01(27/35), G02(27/31/35), G03(27/31/35), G05(27/35), G07(35), G09(27/31/35), G10(31) | 기호 계산·방정식·미적분 |
| G07 GeoGebra Geometry | M28, M30, M35 | G01(28/35), G02(28/30/35), G03(28/30/35), G04(28), G05(35), G06(35), G09(28/30/35), G10(28/30) | 기하 작도·도형 변환 |
| G08 GeoGebra Probability | M32 | G03(32), G09(32), G10(32) | 확률분포·통계검정 |
| G09 GeoGebra Classic | M27, M28, M29, M30, M31, M32, M33, M35 | G01(27/28/35), G02(27/28/29/30/31/35), G03(27/28/29/30/31/32/35), G04(28), G05(27/35), G06(27/31/35), G07(28/30/35), G08(32), G10(28/29/30/31/32/33), G11(33) | 고급 동적 자료 저작·스프레드시트 |
| G10 GeoGebra Notes | M06, M20, M28, M29, M30, M31, M32, M33 | A04(06), A05(06), A10(20), A11(20), G01(28), G02(28/29/30/31), G03(28/29/30/31/32), G04(28), G06(31), G07(28/30), G08(32), G09(28/29/30/31/32/33), G11(33) | 필기·수학 도구 삽입·수업자료; 계산 자체는 삽입 도구 |
| G11 GeoGebra Lessons/Resources | M16, M18, M33 | A01(18), A05(18), A08(18), A14(16/18), A17(18), A21(16), G09(33), G10(33) | 인터랙티브 활동 배부·학생 응답·진도 공유 |

## 3. GeoGebra 11개 영역 통합
- Suite는 공식적으로 Graphing, 3D, Geometry, CAS, Probability 다섯 모드를 제공한다. Scientific의 수치 계산은 공통 엔진이지만 제한된 계산기 UX는 별도 보존. Math Solver의 사진 풀이·AI 설명은 Suite의 모드와 동일하지 않다.
- 공식 비교표상 Scientific/Graphing/3D/Suite/Classic 모두 수치 계산, 함수 연산, 분수 연산을 지원한다. Graphing/3D/Suite/Classic은 그래프/슬라이더/벡터·행렬, 3D/Suite/Classic은 공간 그래프·작도·미적분·방정식·기호 계산, Suite/Classic은 확률 및 스프레드시트 항목을 지원한다. 단독 화면서의 기능과 모드별 제공 범위는 실행 테스트로 재확인.
- Notes는 계산기 자체를 중복 구현하는 것이 아니라 삽입된 계산 도구를 참조한다. Classic은 고급 저작/자료 편집, Lessons는 배부와 학생 응답 관리다.
- GeoGebra Math Solver는 콴다/Gauth/Knowunity/Brainly와 사진 인식·풀이가 겹치고, CAS 계산/검산을 공통 엔진으로 연결한다. AI 판서는 Gauth/Knowunity/Notes, 수학 노트는 Flexcil/Goodnotes와 연동한다.
- 공통 객체: 수학식, 그래프(2D/3D), 작도, 데이터셋, 분석 결과, 판서/문서 첨부, 시험 제한 정책. 하나의 수학 문서 모델을 여러 모드가 공유하도록 설계.
- 공식 비교: https://help.geogebra.org/hc/en-us/articles/10448452419613-Comparison-of-GeoGebra-Math-Apps
- Suite: https://help.geogebra.org/hc/en-us/articles/8379325433629-Calculator-Suite
- Notes: https://help.geogebra.org/hc/en-us/articles/10449195076893-Notes
- Classic: https://help.geogebra.org/hc/en-us/articles/10448838143901-Classic-for-Authors
- 라이선스: https://www.geogebra.org/license (소스와 제품/자산 별도 조건 확인)

## 4. 공통 데이터 및 중복 방지
- 계정/학습반/권한: user, group, membership, assignment.
- 교재/문제: resource_id, document_id, page_id, question_id, subject_id, concept_id, exam_id.
- 학습 상태: attempt, score, error_tag, mastery, bookmark, review_due, study_session.
- AI: tutor_session, source_reference, message, annotation, whiteboard_event.
- 수학: math_document, expression, construction, graph, dataset, calc_result.
- 학습계획/퀴즈/오답/암기는 같은 문제 ID와 시도 이력을 공유한다. 촬영은 공통 입력; 문항 인식과 문서 스캔은 별도 처리. 과외/회화/음성 콘텐츠는 음성 입출력 공통화하되 각 목적·평가를 분리한다.
- 검증 시 각 앱의 기능 목록, 화면 접근 경로, 입력/출력, 에러·오프라인 상태, 중복 여부, 테스트 결과를 모듈 ID에 연결한다. 구현 완료 전 실제 서비스·APK 성공으로 표시하지 않는다.

## 5. 공식 앱/출처
- A01 풀다: https://play.google.com/store/apps/details?id=com.filledu.pulda2
- A02 콴다: https://play.google.com/store/apps/details?id=com.mathpresso.qanda
- A03 열품타: https://play.google.com/store/apps/details?id=com.pallo.passiontimerscoped
- A04 Gauth: https://play.google.com/store/apps/details?id=com.education.android.h.intelligence
- A05 Knowunity: https://play.google.com/store/apps/details?id=de.knowunity.app
- A06 Vaia: https://play.google.com/store/apps/details?id=com.studysmarter
- A07 기출탭탭: https://play.google.com/store/apps/details?id=com.visang.and.tabtap
- A08 Quizlet: https://quizlet.com/
- A09 AnkiDroid: https://github.com/ankidroid/Anki-Android
- A10 Flexcil: https://play.google.com/store/apps/details?id=com.flexcil.flexcilnote
- A11 Goodnotes: https://play.google.com/store/apps/details?id=com.goodnotes.android.app
- A12 NotebookLM: https://play.google.com/store/apps/details?id=com.google.android.apps.labs.language.tailwind
- A13 Khan Academy: https://play.google.com/store/apps/details?id=org.khanacademy.android
- A14 Google Classroom: https://play.google.com/store/apps/details?id=com.google.android.apps.classroom
- A15 Kahoot: https://play.google.com/store/apps/details?id=no.mobitroll.kahoot.android
- A16 Wayground: https://play.google.com/store/apps/details?id=com.quizizz_mobile
- A17 Brainly: https://play.google.com/store/apps/details?id=co.brainly
- A18 My Study Life: https://play.google.com/store/apps/details?id=com.virblue.mystudylife
- A19 말해보카: https://play.google.com/store/apps/details?id=kr.epopsoft.word
- A20 스픽: https://play.google.com/store/apps/details?id=com.selabs.speak
- A21 클래스카드: https://play.google.com/store/apps/details?id=classcard.net
- A22 네이버 사전: https://play.google.com/store/apps/details?id=com.nhn.android.naverdic
- A23 PhET: https://phet.colorado.edu/ko/
- A24 Adobe Scan: https://play.google.com/store/apps/details?id=com.adobe.scan.android
- A25 EBSi: https://play.google.com/store/apps/details?id=com.coden.android.ebs
- A26 Grammarly: https://play.google.com/store/apps/details?id=com.grammarly.android.keyboard
- A27 StudyFetch: https://play.google.com/store/apps/details?id=com.studyfetch.mobile.v2
- A28 기존 교보문고 작업: 기존 HITEL 작업 (미검증)
- G01 GeoGebra Graphing: https://www.geogebra.org/graphing
- G02 GeoGebra 3D: https://www.geogebra.org/3d
- G03 GeoGebra Suite: https://www.geogebra.org/calculator
- G04 GeoGebra Math Solver: https://play.google.com/store/apps/details?id=org.geogebra.math.solver
- G05 GeoGebra Scientific: https://www.geogebra.org/scientific
- G06 GeoGebra CAS: https://www.geogebra.org/cas
- G07 GeoGebra Geometry: https://www.geogebra.org/geometry
- G08 GeoGebra Probability: https://help.geogebra.org/hc/en-us/articles/8379325433629-Calculator-Suite
- G09 GeoGebra Classic: https://www.geogebra.org/classic
- G10 GeoGebra Notes: https://www.geogebra.org/notes
- G11 GeoGebra Lessons/Resources: https://help.geogebra.org/hc/en-us/articles/8828154551965-Assign-GeoGebra-Resources
