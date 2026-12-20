/* Mobile SSAM course catalogue. Source records remain separate from proposed courses. */
(() => {
  'use strict';
  const SOURCES = [
{"academy":"포도밭국어논술학원","course":"중2 2학기 중간고사 국어 내신","status":"historical_report","date":"2026-11-11","urls":["https://www.gangmom.kr/news/6a7daa6fec85a6f60b609729?utm_source=chatgpt.com"]},
{"academy":"포도밭국어논술학원","course":"중1·중2 기말고사 국어 내신","status":"historical_report","date":"2026-11-11","urls":["https://www.gangmom.kr/institute/65b7af56b8368381372eff5c/news?utm_source=chatgpt.com"]},
{"academy":"포도밭국어논술학원","course":"초등 원데이 글쓰기·갈래별 글쓰기·논리적 글쓰기","status":"historical_report","date":"2026-11-11","urls":["https://www.gangmom.kr/news/6a4656847c37e0ac476aa213?utm_source=chatgpt.com"]},
{"academy":"포도밭국어논술학원","course":"예비 중1 품사 특강","status":"historical_report","date":"2026-11-11","urls":["https://www.gangmom.kr/news/6a4656847c37e0ac476aa213?utm_source=chatgpt.com"]},
{"academy":"목동키국어영어학원 송도점","course":"초3·초4·초5·초6 독서논술","status":"historical_report","date":"2026-11-11","urls":["https://www.gangmom.kr/news/699d09dadacf0124e6b51c07?utm_source=chatgpt.com"]},
{"academy":"엘브라운 반포본관","course":"예비중1 국어 선행","status":"historical_report","date":"2026-11-11","urls":["https://www.gangmom.kr/institute/65b7af57b8368381372f0490/news?utm_source=chatgpt.com"]},
{"academy":"엘브라운 반포본관","course":"고등 국어 준비","status":"historical_report","date":"2026-11-11","urls":["https://www.gangmom.kr/institute/65b7af57b8368381372f0490/news?utm_source=chatgpt.com"]},
{"academy":"포도밭국어논술학원","course":"초등 세계사 역사논술","status":"historical_report","date":"2026-11-11","urls":["https://www.gangmom.kr/institute/65b7af56b8368381372eff5c/news?utm_source=chatgpt.com"]},
{"academy":"포도밭국어논술학원","course":"중등 문법 프레임·논구술·심화논술 특강","status":"historical_report","date":"2026-11-11","urls":["https://www.gangmom.kr/news?tags=%EA%B5%AD%EC%96%B4%EB%8F%85%EC%84%9C%EB%85%BC%EC%88%A0&utm_source=chatgpt.com"]},
{"academy":"한우리","course":"생각하는 나무 독서리더","status":"official_course_list","date":"2026-11-11","urls":["https://www.hanuribook.com/program/level3?utm_source=chatgpt.com"]},
{"academy":"한우리","course":"생각하는 나무 논리리더","status":"official_course_list","date":"2026-11-11","urls":["https://www.hanuribook.com/program/level4?utm_source=chatgpt.com"]},
{"academy":"한우리","course":"소크라테스 더 리더","status":"official_course_list","date":"2026-11-11","urls":["https://www.hanuribook.com/program/level5?utm_source=chatgpt.com"]},
{"academy":"한우리","course":"이지 중학 국어 문법","status":"official_course_list","date":"2026-11-11","urls":["https://www.hanuribook.com/company/history?utm_source=chatgpt.com"]},
{"academy":"한우리","course":"교과 문학 탐독","status":"official_course_list","date":"2026-11-11","urls":["https://www.hanuribook.com/company/history?utm_source=chatgpt.com"]},
{"academy":"한우리","course":"소클 고등 문학","status":"official_course_list","date":"2026-11-11","urls":["https://www.hanuribook.com/company/history?utm_source=chatgpt.com"]},
{"academy":"한우리","course":"똑독해","status":"official_course_list","date":"2026-11-11","urls":["https://www.hanuribook.com/company/history?utm_source=chatgpt.com"]},
{"academy":"한우리","course":"다다어휘","status":"official_course_list","date":"2026-11-11","urls":["https://www.hanuribook.com/company/history?utm_source=chatgpt.com"]},
{"academy":"대교 솔루니","course":"독해논술","status":"official_course_list","date":"2026-11-11","urls":["https://soluny.daekyo.com/study/course/list.do?pageIndex=1&seq=45&utm_source=chatgpt.com"]},
{"academy":"대교 솔루니","course":"교과논술","status":"official_course_list","date":"2026-11-11","urls":["https://soluny.daekyo.com/study/course/view.do?pageIndex=1&seq=31&utm_source=chatgpt.com"]},
{"academy":"대교 솔루니","course":"중등수행논술","status":"official_course_list","date":"2026-11-11","urls":["https://soluny.daekyo.com/study/course/list.do?pageIndex=1&seq=45&utm_source=chatgpt.com"]},
{"academy":"대교 솔루니","course":"역사논술","status":"official_course_list","date":"2026-11-11","urls":["https://soluny.daekyo.com/study/course/view.do?pageIndex=1&seq=46&utm_source=chatgpt.com"]},
{"academy":"대교 솔루니","course":"써밋 수능국어트레이닝","status":"official_course_list","date":"2026-11-11","urls":["https://soluny.daekyo.com/study/course/list.do?pageIndex=1&seq=45&utm_source=chatgpt.com"]},
{"academy":"메디컬수학연구소학원 잠실","course":"중등 중간고사 내신 특강","status":"historical_report","date":"2026-11-11","urls":["https://www.gangmom.kr/news/69d77f5cf0e9997f155f3b7f?utm_source=chatgpt.com"]},
{"academy":"짱솔학원 대치","course":"2027 겨울방학 특강","status":"historical_report","date":"2026-11-11","urls":["https://www.gangmom.kr/news/6aed437377755fdbce2da4d6?utm_source=chatgpt.com"]},
{"academy":"프라이머리수학전문학원 대치","course":"중1-1·중2-1·중3-1 기본·실력·심화반","status":"historical_report","date":"2026-11-11","urls":["https://www.gangmom.kr/news/693a73b625d0669bb2b4e055?utm_source=chatgpt.com"]},
{"academy":"프라이머리수학전문학원","course":"공통수학 1·2, 대수, 미적분 1·2 기본·실력반","status":"historical_report","date":"2026-11-11","urls":["https://www.gangmom.kr/news/693a73b625d0669bb2b4e055?utm_source=chatgpt.com"]},
{"academy":"깊은생각 서초본원","course":"중1-1학기 개념 완성","status":"historical_report","date":"2026-11-11","urls":["https://www.gangmom.kr/news/69436d903e607cf12be19e79?utm_source=chatgpt.com"]},
{"academy":"깊은생각 서초본원","course":"중1-2학기 심화 완성","status":"historical_report","date":"2026-11-11","urls":["https://www.gangmom.kr/news/69436d903e607cf12be19e79?utm_source=chatgpt.com"]},
{"academy":"깊은생각 서초본원","course":"초등 6학년 심화 완성","status":"historical_report","date":"2026-11-11","urls":["https://www.gangmom.kr/news/69436d903e607cf12be19e79?utm_source=chatgpt.com"]},
{"academy":"깊은생각 서초본원","course":"중1-1 일차방정식 활용 완성","status":"historical_report","date":"2026-11-11","urls":["https://www.gangmom.kr/news/69436d903e607cf12be19e79?utm_source=chatgpt.com"]},
{"academy":"CMS 대치경시관","course":"KMO 정수·기하·조합 과목별 특강","status":"historical_report","date":"2026-11-11","urls":["https://www.gangmom.kr/news/693266bb8e906ada402f9581?utm_source=chatgpt.com"]},
{"academy":"CMS 대치경시관","course":"KMO 1차 파이널 실전반","status":"historical_report","date":"2026-11-11","urls":["https://www.gangmom.kr/news/6997bb9ffbed7912897bfc0e?utm_source=chatgpt.com"]},
{"academy":"CMS 대치경시관","course":"KMO 2차 대비반","status":"historical_report","date":"2026-11-11","urls":["https://www.gangmom.kr/news/69ead7b6c8e792fa03c26c25?utm_source=chatgpt.com"]},
{"academy":"CMS 대치경시관","course":"EMS12·EMS1 과정","status":"historical_report","date":"2026-11-11","urls":["https://www.gangmom.kr/news/6aed45139e5b209aeea8c614?utm_source=chatgpt.com"]},
{"academy":"CMS 목동경시관","course":"KMO 겨울방학 특강·파이널","status":"historical_report","date":"2026-11-11","urls":["https://www.gangmom.kr/news/6ac6f68ca7a6b89972ace096?utm_source=chatgpt.com"]},
{"academy":"본엘리트학원 송도","course":"KMO반·영재고반","status":"historical_report","date":"2026-11-11","urls":["https://www.gangmom.kr/news/6ae00b0b21b168860a953ba0?utm_source=chatgpt.com"]},
{"academy":"수이학원 분당","course":"영재학교 대비 실전반·경기형 과학고반·Math LID반","status":"historical_report","date":"2026-11-11","urls":["https://www.gangmom.kr/news/69420aa897fedcc2127a23bd?utm_source=chatgpt.com"]},
{"academy":"CMS 온라인 영재관","course":"영재고 대비·KMO 대비·속진 심화·속진 기본","status":"historical_report","date":"2026-11-11","urls":["https://media.cmsedu.co.kr/genius/list/1000010000?utm_source=chatgpt.com"]},
{"academy":"페리온영어학원 목동","course":"외고·국제고 자소서·면접 대비반","status":"historical_report","date":"2026-11-11","urls":["https://www.gangmom.kr/news/6ad967aacf3fa66b9a06c8ab?utm_source=chatgpt.com"]},
{"academy":"리뉴어학원 목동","course":"2027학년도 특목고 자소서·면접 7월반","status":"historical_report","date":"2026-11-11","urls":["https://www.gangmom.kr/news/6a20d83eb9fb7e21c8c4d370?utm_source=chatgpt.com"]},
{"academy":"리뉴어학원 목동","course":"특목영어 IVY반","status":"historical_report","date":"2026-11-11","urls":["https://www.gangmom.kr/news/6a0e69b1d6c4dbcb0f31285a?utm_source=chatgpt.com"]},
{"academy":"리뉴어학원 목동","course":"IVY2 영재고·과학고 영어반","status":"historical_report","date":"2026-11-11","urls":["https://www.gangmom.kr/news/6a0e69b1d6c4dbcb0f31285a?utm_source=chatgpt.com"]},
{"academy":"함영원입시전문학원 대치","course":"중2·중3 외고 대비반","status":"historical_report","date":"2026-11-11","urls":["https://www.gangmom.kr/news/6a2a17c221022306f8f44aa3?utm_source=chatgpt.com"]},
{"academy":"함영원입시전문학원","course":"자소서 STARTER·MASTER·면접 파이널반","status":"historical_report","date":"2026-11-11","urls":["https://www.gangmom.kr/news/6aec7d3086d3018b07a951de?utm_source=chatgpt.com"]},
{"academy":"리본에듀케이션 송도","course":"포스코고·하늘고·미추홀외고·인천외고·인천국제고 자소서·면접반","status":"historical_report","date":"2026-11-11","urls":["https://www.gangmom.kr/institute/65b7af93b83683813731a100/news?utm_source=chatgpt.com"]},
{"academy":"청담어학원","course":"C1","status":"official_course_list","date":"2026-11-11","urls":["https://www.creverse.com/cdi/gangdong/curriculum/program?utm_source=chatgpt.com"]},
{"academy":"청담어학원","course":"C2","status":"official_course_list","date":"2026-11-11","urls":["https://www.creverse.com/cdi/gangdong/curriculum/program?utm_source=chatgpt.com"]},
{"academy":"청담어학원","course":"Debate Prep","status":"official_course_list","date":"2026-11-11","urls":["https://www.creverse.com/cdi/gangdong/curriculum/program?utm_source=chatgpt.com"]},
{"academy":"청담어학원","course":"ST101 Storyscapes","status":"official_course_list","date":"2026-11-11","urls":["https://www.creverse.com/cdi/gangdong/curriculum/program?utm_source=chatgpt.com"]},
{"academy":"청담어학원","course":"ST102 From Story to Screen","status":"official_course_list","date":"2026-11-11","urls":["https://www.creverse.com/cdi/gangdong/curriculum/program?utm_source=chatgpt.com"]},
{"academy":"청담어학원","course":"ST203 Data Literacy","status":"official_course_list","date":"2026-11-11","urls":["https://www.creverse.com/cdi/gangdong/curriculum/program?utm_source=chatgpt.com"]},
{"academy":"청담어학원","course":"ST204 Journalism","status":"official_course_list","date":"2026-11-11","urls":["https://www.creverse.com/cdi/gangdong/curriculum/program?utm_source=chatgpt.com"]},
{"academy":"청담어학원","course":"D201 MUN 1","status":"official_course_list","date":"2026-11-11","urls":["https://creverse.com/cdi/daechi/curriculum/program?utm_source=chatgpt.com"]},
{"academy":"청담어학원","course":"D202 MUN 2","status":"official_course_list","date":"2026-11-11","urls":["https://creverse.com/cdi/daechi/curriculum/program?utm_source=chatgpt.com"]},
{"academy":"청담어학원","course":"D301 Mock Trial 1","status":"official_course_list","date":"2026-11-11","urls":["https://creverse.com/cdi/daechi/curriculum/program?utm_source=chatgpt.com"]},
{"academy":"청담어학원","course":"D302 Mock Trial 2","status":"official_course_list","date":"2026-11-11","urls":["https://creverse.com/cdi/daechi/curriculum/program?utm_source=chatgpt.com"]},
{"academy":"청담어학원","course":"GT101 TOEFL Reading & Listening","status":"official_course_list","date":"2026-11-11","urls":["https://creverse.com/cdi/daechi/curriculum/program?utm_source=chatgpt.com"]},
{"academy":"청담어학원","course":"GT102 TOEFL Speaking & Writing","status":"official_course_list","date":"2026-11-11","urls":["https://creverse.com/cdi/daechi/curriculum/program?utm_source=chatgpt.com"]},
{"academy":"청담어학원","course":"GL101 Coming of Age Literature","status":"official_course_list","date":"2026-11-11","urls":["https://creverse.com/cdi/daechi/curriculum/program?utm_source=chatgpt.com"]},
{"academy":"청담어학원","course":"GL102 Social Conflict Literature","status":"official_course_list","date":"2026-11-11","urls":["https://creverse.com/cdi/daechi/curriculum/program?utm_source=chatgpt.com"]},
{"academy":"청담어학원","course":"GL301 Advanced Literature & Composition","status":"official_course_list","date":"2026-11-11","urls":["https://creverse.com/cdi/daechi/curriculum/program?utm_source=chatgpt.com"]},
{"academy":"세이지프렙 압구정","course":"IB DP 겨울특강","status":"historical_report","date":"2026-11-11","urls":["https://www.gangmom.kr/news/6aeda7939e5b209aeead7c7a?utm_source=chatgpt.com"]},
{"academy":"세이지프렙 압구정","course":"IGCSE 과정","status":"historical_report","date":"2026-11-11","urls":["https://www.gangmom.kr/news/6aeda7939e5b209aeead7c7a?utm_source=chatgpt.com"]},
{"academy":"세이지프렙 압구정","course":"MYP Language & Literature","status":"historical_report","date":"2026-11-11","urls":["https://www.gangmom.kr/news/6aeda7939e5b209aeead7c7a?utm_source=chatgpt.com"]},
{"academy":"세이지프렙 압구정","course":"Academic Writing","status":"historical_report","date":"2026-11-11","urls":["https://www.gangmom.kr/news/6aeda7939e5b209aeead7c7a?utm_source=chatgpt.com"]},
{"academy":"세이지프렙 압구정","course":"Junior Debate Lab","status":"historical_report","date":"2026-11-11","urls":["https://www.gangmom.kr/news/6aedacea9e5b209aeeadb226?utm_source=chatgpt.com"]},
{"academy":"와이즈만영재교육 목동","course":"중등 과학 내신 1등급 프로젝트","status":"historical_report","date":"2026-11-11","urls":["https://www.gangmom.kr/news/6a335531caa9a4b4d179d096?utm_source=chatgpt.com"]},
{"academy":"와이즈만영재교육 목동","course":"중등 화학·물리 기본","status":"historical_report","date":"2026-11-11","urls":["https://www.gangmom.kr/news/6a335531caa9a4b4d179d096?utm_source=chatgpt.com"]},
{"academy":"와이즈만영재교육 목동","course":"중등 화학·물리 심화","status":"historical_report","date":"2026-11-11","urls":["https://www.gangmom.kr/news/6a335531caa9a4b4d179d096?utm_source=chatgpt.com"]},
{"academy":"와이즈만영재교육 목동","course":"고등 물리학Ⅰ","status":"historical_report","date":"2026-11-11","urls":["https://www.gangmom.kr/news/6a335531caa9a4b4d179d096?utm_source=chatgpt.com"]},
{"academy":"와이즈만영재교육 목동","course":"고등 화학Ⅰ","status":"historical_report","date":"2026-11-11","urls":["https://www.gangmom.kr/news/6a335531caa9a4b4d179d096?utm_source=chatgpt.com"]},
{"academy":"와이즈만영재교육 목동","course":"고등 생명과학Ⅰ","status":"historical_report","date":"2026-11-11","urls":["https://www.gangmom.kr/news/6a335531caa9a4b4d179d096?utm_source=chatgpt.com"]},
{"academy":"와이즈만영재교육 목동","course":"고등 지구과학Ⅰ","status":"historical_report","date":"2026-11-11","urls":["https://www.gangmom.kr/news/6a335531caa9a4b4d179d096?utm_source=chatgpt.com"]},
{"academy":"와이즈만영재교육 분당","course":"고등 통합과학 1·2 선행반","status":"historical_report","date":"2026-11-11","urls":["https://www.gangmom.kr/news/69f15951e5156eb1921a0de6?utm_source=chatgpt.com"]},
{"academy":"와이즈만영재교육 분당","course":"고등 통합과학 1·2 선행반","status":"historical_report","date":"2026-11-11","urls":["https://www.gangmom.kr/news/697810f31faa2c629645d918?utm_source=chatgpt.com"]},
{"academy":"제피로스수학과학학원 일산","course":"물리학Ⅰ 개념A반","status":"historical_report","date":"2026-11-11","urls":["https://www.gangmom.kr/news/692e5a7a25d0669bb22ce5d8?utm_source=chatgpt.com"]},
{"academy":"제피로스수학과학학원","course":"물리학Ⅰ 주말실전반","status":"historical_report","date":"2026-11-11","urls":[]},
{"academy":"제피로스수학과학학원","course":"화학Ⅰ 개념반","status":"historical_report","date":"2026-11-11","urls":[]},
{"academy":"제피로스수학과학학원","course":"화학Ⅰ 주말반","status":"historical_report","date":"2026-11-11","urls":[]},
{"academy":"정현수학학원 목동","course":"영재교육원 대비 논술 과학","status":"historical_report","date":"2026-11-11","urls":["https://www.gangmom.kr/news/6865d7efaa26e35f4cc1c9ad?utm_source=chatgpt.com"]},
{"academy":"한우리","course":"과학탐탐","status":"official_course_list","date":"2026-11-11","urls":["https://www.hanuribook.com/program/advance1?utm_source=chatgpt.com"]},
{"academy":"EBSi","course":"통합과학 20일 기초대작전","status":"historical_report","date":"2026-11-11","urls":["https://cloud.ebsi.co.kr/ebs/pot/potg/retrieveSeriesSubjectList.ebs?seriesGrpId=PKG_0002&seriesId=PRO_1983&utm_source=chatgpt.com"]},
{"academy":"꾼 사회학원 목동","course":"고1 통합사회2·한국사2 학교별 내신반","status":"historical_report","date":"2026-11-11","urls":["https://www.gangmom.kr/news?tags=%ED%95%9C%EA%B5%AD%EC%82%AC&utm_source=chatgpt.com"]},
{"academy":"꾼 사회학원 목동","course":"고1 통합사회·한국사 기말고사 대비","status":"historical_report","date":"2026-11-11","urls":["https://www.gangmom.kr/news?tags=%ED%86%B5%ED%95%A9%EC%82%AC%ED%9A%8C&utm_source=chatgpt.com"]},
{"academy":"엘브라운 반포본관","course":"청담고 한국사2 중간고사 대비","status":"historical_report","date":"2026-11-11","urls":["https://www.gangmom.kr/institute/65b7af57b8368381372f0490/news?utm_source=chatgpt.com"]},
{"academy":"국풍2000 중계","course":"예비고3 수능 통합사회","status":"historical_report","date":"2026-11-11","urls":["https://www.gangmom.kr/news/6af288e7fa831c48aee24986?utm_source=chatgpt.com"]},
{"academy":"대치명인학원 미금","course":"고1 통합사회·한국사 기말대비 3회 특강","status":"historical_report","date":"2026-11-11","urls":["https://www.gangmom.kr/institute/65b7af70b836838137301cca/news?utm_source=chatgpt.com"]},
{"academy":"한우리","course":"똑똑 한국사","status":"official_course_list","date":"2026-11-11","urls":["https://www.hanuribook.com/program/advance2?utm_source=chatgpt.com"]},
{"academy":"한우리","course":"세계 문화·지리","status":"official_course_list","date":"2026-11-11","urls":["https://www.hanuribook.com/program/advance3?utm_source=chatgpt.com"]},
{"academy":"한우리","course":"세계사","status":"official_course_list","date":"2026-11-11","urls":["https://www.hanuribook.com/program/advance4?utm_source=chatgpt.com"]},
{"academy":"대교 솔루니","course":"역사논술","status":"official_course_list","date":"2026-11-11","urls":["https://soluny.daekyo.com/study/course/view.do?pageIndex=1&seq=46&utm_source=chatgpt.com"]},
{"academy":"EBSi","course":"박봄의 사회·문화 표 분석의 패턴","status":"historical_report","date":"2026-11-11","urls":["https://www.ebsi.co.kr/ebs/lms/lmsm/retriveMyClmYear.ebs?utm_source=chatgpt.com"]},
{"academy":"씨큐브코딩 송도국제센터","course":"2027 정보올림피아드 대비반","status":"historical_report","date":"2026-11-11","urls":["https://www.gangmom.kr/news/6aea94dadd02e14993a8ade6?utm_source=chatgpt.com"]},
{"academy":"유닛소프트목동코딩학원","course":"2026 한국정보올림피아드 KOI 대비반","status":"historical_report","date":"2026-11-11","urls":["https://www.gangmom.kr/news?tags=%ED%95%9C%EA%B5%AD%EC%A0%95%EB%B3%B4%EC%98%AC%EB%A6%BC%ED%94%BC%EC%95%84%EB%93%9C&utm_source=chatgpt.com"]},
{"academy":"이찬진 코딩학원","course":"정보올림피아드·한국코드페어 준비반","status":"official_course_list","date":"2026-11-11","urls":["https://www.codingkids.kr/default/menu03/menu03_cont02.php?sub=32&utm_source=chatgpt.com"]},
{"academy":"디랩코딩 수원캠퍼스","course":"예비고1·예비대1 코딩 겨울특강","status":"historical_report","date":"2026-11-11","urls":["https://www.gangmom.kr/news/6937d3c625d0669bb296991e?utm_source=chatgpt.com"]},
{"academy":"이찬진 코딩학원","course":"엔트리·스크래치","status":"official_course_list","date":"2026-11-11","urls":["https://www.codingkids.kr/default/menu03/menu03_cont02.php?sub=32&utm_source=chatgpt.com"]},
{"academy":"이찬진 코딩학원","course":"앱인벤터","status":"official_course_list","date":"2026-11-11","urls":["https://www.codingkids.kr/default/menu03/menu03_cont02.php?sub=32&utm_source=chatgpt.com"]},
{"academy":"이찬진 코딩학원","course":"아두이노·로봇","status":"official_course_list","date":"2026-11-11","urls":["https://www.codingkids.kr/default/menu03/menu03_cont02.php?sub=32&utm_source=chatgpt.com"]},
{"academy":"디랩코딩 순천신대","course":"마인크래프트 블록코딩","status":"historical_report","date":"2026-11-11","urls":["https://www.gangmom.kr/news/6a28c941be417e598a16271b?utm_source=chatgpt.com"]},
{"academy":"디랩코딩 순천신대","course":"로블록스 베이직","status":"historical_report","date":"2026-11-11","urls":["https://www.gangmom.kr/news/6a28c941be417e598a16271b?utm_source=chatgpt.com"]},
{"academy":"디랩코딩 순천신대","course":"파이썬 인텐시브","status":"historical_report","date":"2026-11-11","urls":["https://www.gangmom.kr/news/6a28c941be417e598a16271b?utm_source=chatgpt.com"]},
{"academy":"코드이움 노원","course":"파이썬 pygame 실험실","status":"historical_report","date":"2026-11-11","urls":["https://www.gangmom.kr/news/6a39df86e1cdc0358d6ae602?utm_source=chatgpt.com"]},
{"academy":"코드이움 노원","course":"VR/AR 창의체험 캠프","status":"historical_report","date":"2026-11-11","urls":["https://www.gangmom.kr/news/6a39df86e1cdc0358d6ae602?utm_source=chatgpt.com"]},
{"academy":"코드이움 노원","course":"마이크로비트 게임기 만들기","status":"historical_report","date":"2026-11-11","urls":["https://www.gangmom.kr/news/6a39df86e1cdc0358d6ae602?utm_source=chatgpt.com"]},
{"academy":"코드이움 노원","course":"파워포인트·문서작성 수행평가","status":"historical_report","date":"2026-11-11","urls":["https://www.gangmom.kr/news/6a39df86e1cdc0358d6ae602?utm_source=chatgpt.com"]},
{"academy":"YBM 종로","course":"이윤희 JLPT 합격보장반","status":"official_course_list","date":"2026-11-11","urls":["https://www.ybmedu.com/chongno/japanese","https://www.ybmedu.com/chongno/searchBrand?colorType=01&sCode=1","https://www.ybmedu.com/keondae/tfielts","https://www.ybmedu.com/tfielts"]},
{"academy":"YBM 종로","course":"JLPT 파이널 모의고사·특강","status":"official_course_list","date":"2026-11-11","urls":["https://www.ybmedu.com/chongno/japanese","https://www.ybmedu.com/chongno/searchBrand?colorType=01&sCode=1","https://www.ybmedu.com/keondae/tfielts","https://www.ybmedu.com/tfielts"]},
{"academy":"YBM 종로","course":"황요찬 실전JPT","status":"official_course_list","date":"2026-11-11","urls":["https://www.ybmedu.com/chongno/japanese","https://www.ybmedu.com/chongno/searchBrand?colorType=01&sCode=1","https://www.ybmedu.com/keondae/tfielts","https://www.ybmedu.com/tfielts"]},
{"academy":"YBM 종로","course":"SJPT 레벨별 말하기 시험","status":"official_course_list","date":"2026-11-11","urls":["https://www.ybmedu.com/chongno/japanese","https://www.ybmedu.com/chongno/searchBrand?colorType=01&sCode=1","https://www.ybmedu.com/keondae/tfielts","https://www.ybmedu.com/tfielts"]},
{"academy":"YBM 종로","course":"일본유학시험 EJU","status":"official_course_list","date":"2026-11-11","urls":["https://www.ybmedu.com/chongno/japanese","https://www.ybmedu.com/chongno/searchBrand?colorType=01&sCode=1","https://www.ybmedu.com/keondae/tfielts","https://www.ybmedu.com/tfielts"]},
{"academy":"YBM 종로","course":"기초압축 일본어 4주 완성","status":"official_course_list","date":"2026-11-11","urls":["https://www.ybmedu.com/chongno/japanese","https://www.ybmedu.com/chongno/searchBrand?colorType=01&sCode=1","https://www.ybmedu.com/keondae/tfielts","https://www.ybmedu.com/tfielts"]},
{"academy":"YBM 종로","course":"고쿠고쿠 문법정리","status":"official_course_list","date":"2026-11-11","urls":["https://www.ybmedu.com/chongno/japanese","https://www.ybmedu.com/chongno/searchBrand?colorType=01&sCode=1","https://www.ybmedu.com/keondae/tfielts","https://www.ybmedu.com/tfielts"]},
{"academy":"YBM 종로","course":"리우HSK","status":"official_course_list","date":"2026-11-11","urls":["https://www.ybmedu.com/chongno/japanese","https://www.ybmedu.com/chongno/searchBrand?colorType=01&sCode=1","https://www.ybmedu.com/keondae/tfielts","https://www.ybmedu.com/tfielts"]},
{"academy":"YBM 종로","course":"김자연의 회화로 배우는 HSK","status":"official_course_list","date":"2026-11-11","urls":["https://www.ybmedu.com/chongno/japanese","https://www.ybmedu.com/chongno/searchBrand?colorType=01&sCode=1","https://www.ybmedu.com/keondae/tfielts","https://www.ybmedu.com/tfielts"]},
{"academy":"YBM 종로","course":"원스탑 속성 중국어","status":"official_course_list","date":"2026-11-11","urls":["https://www.ybmedu.com/chongno/japanese","https://www.ybmedu.com/chongno/searchBrand?colorType=01&sCode=1","https://www.ybmedu.com/keondae/tfielts","https://www.ybmedu.com/tfielts"]},
{"academy":"YBM 종로","course":"지니어스 여행중국어","status":"official_course_list","date":"2026-11-11","urls":["https://www.ybmedu.com/chongno/japanese","https://www.ybmedu.com/chongno/searchBrand?colorType=01&sCode=1","https://www.ybmedu.com/keondae/tfielts","https://www.ybmedu.com/tfielts"]},
{"academy":"YBM 건대","course":"Easy토플","status":"official_course_list","date":"2026-11-11","urls":["https://www.ybmedu.com/chongno/japanese","https://www.ybmedu.com/chongno/searchBrand?colorType=01&sCode=1","https://www.ybmedu.com/keondae/tfielts","https://www.ybmedu.com/tfielts"]},
{"academy":"YBM 건대","course":"Easy아이엘츠","status":"official_course_list","date":"2026-11-11","urls":["https://www.ybmedu.com/chongno/japanese","https://www.ybmedu.com/chongno/searchBrand?colorType=01&sCode=1","https://www.ybmedu.com/keondae/tfielts","https://www.ybmedu.com/tfielts"]},
{"academy":"YBM 종로","course":"원펀치토플","status":"official_course_list","date":"2026-11-11","urls":["https://www.ybmedu.com/chongno/japanese","https://www.ybmedu.com/chongno/searchBrand?colorType=01&sCode=1","https://www.ybmedu.com/keondae/tfielts","https://www.ybmedu.com/tfielts"]},
{"academy":"YBM 종로","course":"스타토플","status":"official_course_list","date":"2026-11-11","urls":["https://www.ybmedu.com/chongno/japanese","https://www.ybmedu.com/chongno/searchBrand?colorType=01&sCode=1","https://www.ybmedu.com/keondae/tfielts","https://www.ybmedu.com/tfielts"]},
{"academy":"메가스터디 러셀 대구","course":"고려대 수리논술","status":"historical_report","date":"2026-11-11","urls":["https://mrusseldg.megastudy.net/board/notice_view.asp?code=36971"]},
{"academy":"메가스터디 러셀 대구","course":"성균관대 수리논술","status":"historical_report","date":"2026-11-11","urls":["https://mrusseldg.megastudy.net/board/notice_view.asp?code=36971"]},
{"academy":"메가스터디 러셀 대구","course":"경희대 의학계열","status":"historical_report","date":"2026-11-11","urls":["https://mrusseldg.megastudy.net/board/notice_view.asp?code=36971"]},
{"academy":"메가스터디 러셀 대구","course":"경희대 수리논술","status":"historical_report","date":"2026-11-11","urls":["https://mrusseldg.megastudy.net/board/notice_view.asp?code=36971"]},
{"academy":"메가스터디 러셀 대구","course":"중앙대 수리논술","status":"historical_report","date":"2026-11-11","urls":["https://mrusseldg.megastudy.net/board/notice_view.asp?code=36971"]},
{"academy":"메가스터디 러셀 대구","course":"이화여대 수리논술","status":"historical_report","date":"2026-11-11","urls":["https://mrusseldg.megastudy.net/board/notice_view.asp?code=36971"]},
{"academy":"메가스터디 러셀 대구","course":"한양대 수리논술","status":"historical_report","date":"2026-11-11","urls":["https://mrusseldg.megastudy.net/board/notice_view.asp?code=36971"]},
{"academy":"메가스터디 러셀 대구","course":"아주대 수리논술","status":"historical_report","date":"2026-11-11","urls":["https://mrusseldg.megastudy.net/board/notice_view.asp?code=36971"]},
{"academy":"메가스터디 러셀 대구","course":"인하대 수리논술","status":"historical_report","date":"2026-11-11","urls":["https://mrusseldg.megastudy.net/board/notice_view.asp?code=36971"]},
{"academy":"메가스터디 러셀 대구","course":"가천대 약술형 국어·수학","status":"historical_report","date":"2026-11-11","urls":["https://mrusseldg.megastudy.net/board/notice_view.asp?code=36971"]},
{"academy":"메가스터디 러셀 대구","course":"국민대 자연계열 논술","status":"historical_report","date":"2026-11-11","urls":["https://mrusseldg.megastudy.net/board/notice_view.asp?code=36971"]},
{"academy":"메가스터디 러셀 대구","course":"경북대 의학계열 논술","status":"historical_report","date":"2026-11-11","urls":["https://mrusseldg.megastudy.net/board/notice_view.asp?code=36971"]},
{"academy":"청담어학원 D201·D202","course":"영어 모의유엔(MUN) 준비","status":"supplementary_reference","date":"2026-11-11","urls":["https://creverse.com/cdi/daechi/curriculum/program?utm_source=chatgpt.com"]},
{"academy":"청담어학원 D301·D302","course":"영어 모의재판(Mock Trial)","status":"supplementary_reference","date":"2026-11-11","urls":["https://creverse.com/cdi/daechi/curriculum/program?utm_source=chatgpt.com"]},
{"academy":"청담어학원 ST204 Journalism","course":"영어 저널리즘·기사 작성","status":"supplementary_reference","date":"2026-11-11","urls":["https://www.creverse.com/cdi/gangdong/curriculum/program?utm_source=chatgpt.com"]},
{"academy":"청담어학원 ST203 Data Literacy","course":"영어 데이터 리터러시","status":"supplementary_reference","date":"2026-11-11","urls":["https://www.creverse.com/cdi/gangdong/curriculum/program?utm_source=chatgpt.com"]},
{"academy":"세이지프렙 IB DP·IGCSE 겨울특강","course":"IB 국제학교 과목별 3주 집중","status":"supplementary_reference","date":"2026-11-11","urls":["https://www.gangmom.kr/news/6aeda7939e5b209aeead7c7a?utm_source=chatgpt.com"]},
{"academy":"포도밭국어논술학원 초4 특강","course":"국어 갈래별 글쓰기 완성","status":"supplementary_reference","date":"2026-11-11","urls":["https://www.gangmom.kr/news/6a4656847c37e0ac476aa213?utm_source=chatgpt.com"]},
{"academy":"포도밭국어논술학원","course":"예비중1 품사 4차시 완성","status":"supplementary_reference","date":"2026-11-11","urls":["https://www.gangmom.kr/news/6a4656847c37e0ac476aa213?utm_source=chatgpt.com"]},
{"academy":"와이즈만영재교육","course":"중등 과학 4개 영역 통합 선행","status":"supplementary_reference","date":"2026-11-11","urls":["https://www.gangmom.kr/news/6a335531caa9a4b4d179d096?utm_source=chatgpt.com"]},
{"academy":"제피로스수학과학학원","course":"물리·화학 개념반과 실전반 분리","status":"supplementary_reference","date":"2026-11-11","urls":["https://www.gangmom.kr/news/692e5a7a25d0669bb22ce5d8?utm_source=chatgpt.com"]},
{"academy":"한우리 과학탐탐","course":"초등 과학 독서·탐구","status":"supplementary_reference","date":"2026-11-11","urls":["https://www.hanuribook.com/program/advance1?utm_source=chatgpt.com"]},
{"academy":"한우리 똑똑 한국사","course":"한국사와 독서논술 결합","status":"supplementary_reference","date":"2026-11-11","urls":["https://www.hanuribook.com/program/advance2?utm_source=chatgpt.com"]},
{"academy":"한우리 통합사회 프로그램","course":"세계 문화·지리 독서논술","status":"supplementary_reference","date":"2026-11-11","urls":["https://www.hanuribook.com/program/advance3?utm_source=chatgpt.com"]},
{"academy":"씨큐브코딩 송도국제센터","course":"정보올림피아드 6개월 준비","status":"supplementary_reference","date":"2026-11-11","urls":["https://www.gangmom.kr/news/6aea94dadd02e14993a8ade6?utm_source=chatgpt.com"]},
{"academy":"코드이움 노원 pygame 실험실","course":"파이썬 게임 제작","status":"supplementary_reference","date":"2026-11-11","urls":["https://www.gangmom.kr/news/6a39df86e1cdc0358d6ae602?utm_source=chatgpt.com"]},
{"academy":"코드이움 노원","course":"VR/AR 세계 만들기","status":"supplementary_reference","date":"2026-11-11","urls":["https://www.gangmom.kr/news/6a39df86e1cdc0358d6ae602?utm_source=chatgpt.com"]},
{"academy":"코드이움 노원","course":"마이크로비트 게임기 만들기","status":"supplementary_reference","date":"2026-11-11","urls":["https://www.gangmom.kr/news/6a39df86e1cdc0358d6ae602?utm_source=chatgpt.com"]},
{"academy":"YBM 종로","course":"일본유학시험 EJU 준비","status":"supplementary_reference","date":"2026-11-11","urls":["https://www.ybmedu.com/chongno/Japan12?utm_source=chatgpt.com"]},
{"academy":"YBM 종로","course":"시험 직전 JLPT 파이널 모의고사","status":"supplementary_reference","date":"2026-11-11","urls":["https://www.ybmedu.com/chongno/japanese?utm_source=chatgpt.com"]},
{"academy":"메가스터디 러셀 대구","course":"대학별 약술형 국어·수학 논술","status":"supplementary_reference","date":"2026-11-11","urls":["https://mrusseldg.megastudy.net/board/notice_view.asp?code=36971&utm_source=chatgpt.com"]}
  ];
  const SPECS = `1|국|중2|2|내신|중간고사
2|국|중1,중2|0|내신|기말고사
3|국|초|0|역량|갈래별·논리 글쓰기
4|국|예중1|0|선행|품사
5|국|초|0|논술|독서와 토론
6|국|예중1|0|선행|문학·비문학
7|국|예고1|0|선행|고등 국어 준비
8|국|초|0|논술|세계사 읽기
9|국|중|0|심화,논술|문법·논구술
10|국|초|0|역량|문학·비문학 독서
11|국|초|0|논술|논리적 주장 쓰기
12|국|중|0|심화|융합 독해
13|국|중|0|개념|국어 문법
14|국|공|0|역량|교과 문학 읽기
15|국|고|0|심화|현대·고전 문학
16|국|공|0|역량|독해 전략
17|국|공|0|개념|어휘 확장
18|국|공|0|논술|독해 논술
19|국|공|0|논술|교과 논술
20|국|중|0|논술|수행평가 글쓰기
21|국|공|0|논술|역사 자료 읽고 쓰기
22|국|고|0|수능|수능형 독해 훈련
23|수|중|0|내신|중간고사
24|수|공|0|특강|겨울방학 집중
25|수|중1,중2,중3|1|개념,유형,심화|학기별 문제 해결
26|수|고|0|개념,유형|공통수학·대수·미적분
27|수|중1|1|개념|학기 개념
28|수|중1|2|심화|학기 심화
29|수|초6|0|심화|고난도 문제 해결
30|수|중1|1|응용|일차방정식 활용
31|수|공|0|대회|KMO 정수·기하·조합
32|수|공|0|대회,실전|KMO 1차 파이널
33|수|공|0|대회|KMO 2차
34|수|공|0|심화|경시 수학 단계별 훈련
35|수|공|0|대회,특강|KMO 겨울 파이널
36|수|중|0|입시,대회|영재고·KMO 준비
37|수|중|0|입시,실전|영재학교·과학고 실전
38|수|중|0|선행,심화|영재고·KMO 속진
39|영|중|0|입시|외고·국제고 면접과 자기소개
40|영|중|0|입시|특목고 자기소개·면접
41|영|중|0|심화|특목 영어 심화
42|영|중|0|입시,심화|영재고·과학고 영어
43|영|중2,중3|0|입시|외고 준비
44|영|중|0|입시,실전|자기소개·면접 파이널
45|영|중|0|입시|지원 학교별 면접
46|영|공|0|역량|C1 고급 의사소통
47|영|공|0|역량|C2 심화 의사소통
48|영|공|0|역량|영어 토론 입문
49|영|공|0|역량|이야기 구성
50|영|공|0|프로젝트|이야기의 영상화
51|영|공|0|역량|데이터 리터러시
52|영|공|0|프로젝트|영어 기사 작성
53|영|공|0|역량|모의유엔 입문
54|영|공|0|심화|모의유엔 심화
55|영|공|0|역량|모의재판 입문
56|영|공|0|심화|모의재판 심화
57|영|공|0|자격|TOEFL 읽기·듣기
58|영|공|0|자격|TOEFL 말하기·쓰기
59|영|공|0|역량|성장소설 읽기
60|영|공|0|심화|사회 갈등 문학 읽기
61|영|고|0|심화|영문학·작문
62|영|고|0|특강|IB DP 겨울 집중
63|영|중,고|0|개념|IGCSE 영어
64|영|중|0|역량|MYP 언어·문학
65|영|공|0|역량|학술 영어 작문
66|영|초,중|0|역량|주니어 영어 토론
67|과|중|0|내신|과학 내신 집중
68|과|중|0|개념|물리·화학 기초
69|과|중|0|심화|물리·화학 응용
70|과|고|0|개념|물리학
71|과|고|0|개념|화학
72|과|고|0|개념|생명과학
73|과|고|0|개념|지구과학
74|과|고|0|선행|통합과학 1·2
75|과|고|0|선행|통합과학 개념 연결
76|과|고|0|개념|물리학 개념 정리
77|과|고|0|실전|물리학 실전 문제
78|과|고|0|개념|화학 개념 정리
79|과|고|0|실전|화학 실전 문제
80|과|초,중|0|입시,논술|영재교육원 과학 논술
81|과|공|0|역량|과학 탐구 읽기
82|과|고|0|특강,개념|통합과학 20일 기초
83|사|고1|2|내신|통합사회·한국사 학교별 대비
84|사|고1|0|내신|통합사회·한국사 기말
85|사|고|0|내신|한국사 학교별 중간고사
86|사|예고3|0|수능|통합사회 준비
87|사|고1|0|특강,내신|통합사회·한국사 3회 집중
88|사|공|0|개념|한국사 흐름
89|사|공|0|개념|세계 문화·지리
90|사|공|0|개념|세계사 흐름
91|사|공|0|논술|역사 자료 논술
92|사|고|0|유형|사회·문화 도표 분석
93|정|공|0|대회|정보올림피아드 준비
94|정|공|0|대회,실전|KOI 문제 해결
95|정|공|0|대회|정보올림피아드·코드페어
96|정|예고1,예대1|0|특강|겨울 코딩 집중
97|정|공|0|개념|엔트리·스크래치
98|정|공|0|프로젝트|앱 인벤터 앱 만들기
99|정|공|0|프로젝트|아두이노·로봇
100|정|초,중|0|프로젝트|마인크래프트 블록 코딩
101|정|공|0|프로젝트|로블록스 게임 입문
102|정|공|0|심화|파이썬 집중
103|정|공|0|프로젝트|파이썬 게임 제작
104|정|공|0|프로젝트|VR·AR 세계 만들기
105|정|공|0|프로젝트|마이크로비트 게임기
106|정|공|0|역량|발표 자료·문서 작성
107|일|공|0|자격|JLPT 단계별 대비
108|일|공|0|자격,실전|JLPT 파이널 모의고사
109|일|공|0|자격|JPT 실전
110|일|공|0|자격|SJPT 말하기
111|일|공|0|입시|일본유학시험 EJU
112|일|공|0|특강,개념|일본어 4주 기초
113|일|공|0|개념|일본어 문법
114|중|공|0|자격|HSK 대비
115|중|공|0|자격,역량|회화로 익히는 HSK
116|중|공|0|특강|중국어 속성
117|중|공|0|역량|여행 중국어
118|영|공|0|자격|TOEFL 기초
119|영|공|0|자격|IELTS 기초
120|영|공|0|자격,실전|TOEFL 집중
121|영|공|0|자격,심화|TOEFL 고득점 훈련
122|논|고|0|입시,논술|고려대 수리논술
123|논|고|0|입시,논술|성균관대 수리논술
124|논|고|0|입시,논술|경희대 의학계열 논술
125|논|고|0|입시,논술|경희대 수리논술
126|논|고|0|입시,논술|중앙대 수리논술
127|논|고|0|입시,논술|이화여대 수리논술
128|논|고|0|입시,논술|한양대 수리논술
129|논|고|0|입시,논술|아주대 수리논술
130|논|고|0|입시,논술|인하대 수리논술
131|논|고|0|입시,논술|가천대 국어·수학 약술
132|논|고|0|입시,논술|국민대 자연계열 논술
133|논|고|0|입시,논술|경북대 의학계열 논술
134|영|공|0|역량|영어 모의유엔
135|영|공|0|역량|영어 모의재판
136|영|공|0|프로젝트|영어 저널리즘
137|영|공|0|역량|영어 데이터 리터러시
138|융|고|0|특강|IB 과목별 3주 집중
139|국|초|0|역량|갈래별 글쓰기
140|국|예중1|0|선행|9품사 4차시 완성
141|과|중|0|선행|물리·화학·생명·지구 통합
142|과|중,고|0|개념,실전|물리·화학 개념과 실전
143|과|초|0|역량|과학 독서와 탐구
144|융|공|0|논술|한국사 독서논술
145|사|공|0|논술|세계 문화·지리 독서
146|정|공|0|대회|정보올림피아드 6개월
147|정|공|0|프로젝트|파이썬 게임 만들기
148|정|공|0|프로젝트|VR·AR 세계 설계
149|정|공|0|프로젝트|마이크로비트 게임기 제작
150|일|공|0|입시|일본유학시험 EJU 준비
151|일|공|0|자격,실전|JLPT 시험 직전 모의고사
152|논|고|0|입시,논술|대학별 국어·수학 약술`;
  const subjectNames = {국:'국어',수:'수학',영:'영어',과:'과학',사:'사회',정:'정보',일:'일본어',중:'중국어',논:'논술',융:'융합'};
  const goalText = {내신:'내신 대비',선행:'선행',심화:'심화',대회:'대회 대비',입시:'입시 대비',논술:'논술',자격:'시험 대비',프로젝트:'프로젝트',역량:'역량 강화',개념:'개념 학습',유형:'유형 연습',복습:'복습',실전:'실전 연습',수능:'수능 대비',특강:'특강',응용:'응용',교재완성:'교재 완성'};
  const specialGoals = new Set(['선행','대회','입시','논술','자격','프로젝트','수능','특강','교재완성']);
  const levels = ['초등','중등','고등','대학 준비','공통·미지정'];
  const levelCode = {초:'초등',중:'중등',고:'고등',대:'대학 준비',공:'공통·미지정'};
  const courses = [], byKey = new Map();
  const clean = s => String(s || '').toLocaleLowerCase().replace(/\s+/g,'');
  const esc = s => String(s ?? '').replace(/[&<>"']/g, c => ({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[c]));
  const unique = a => [...new Set(a)];
  function targetOf(s) {
    const m = /^(예)?([초중고대공])(\d)?$/.exec(s);
    if (!m) throw Error('Unknown target '+s);
    return {level:levelCode[m[2]],grade:+m[3]||0,prep:!!m[1]};
  }
  function targetLabel(t) {
    if(t.prep) return '예비 '+({초:'초',중:'중',고:'고',대:'대'}[({초등:'초',중등:'중',고등:'고','대학 준비':'대'}[t.level])]||'')+(t.grade||'');
    if(!t.grade) return t.level;
    return ({초등:'초',중등:'중',고등:'고','대학 준비':'대'}[t.level]||'')+t.grade;
  }
  const termLabel = t => t==='1'?'1학기':t==='2'?'2학기':t==='방학'?'방학':'학기 미지정';
  function add(t, term, subject, goals, focus, sourceIndex=null, tags=[]) {
    if(!subject || !focus || goals.some(g=>!goalText[g])) throw Error('Invalid course '+focus);
    const label=targetLabel(t);
    const prefix=[label,term==='1'||term==='2'||term==='방학'?termLabel(term):'',subject].filter(Boolean);
    const suffix=goals.map(g=>goalText[g]).filter(x=>!clean(focus).includes(clean(x)));
    const title=[...prefix,focus,...suffix].join(' ');
    const key=clean(title);
    if(byKey.has(key)){
      const c=byKey.get(key);
      if(sourceIndex!==null&&!c.sources.includes(sourceIndex))c.sources.push(sourceIndex);
      c.tags=unique([...c.tags,...tags]);return;
    }
    const c={id:'c'+String(courses.length+1).padStart(4,'0'),...t,term,subject,goals,focus,title,
      kind:goals.some(g=>specialGoals.has(g))?'특별강좌':'교과 과정',
      tags:unique([subject,...tags]),sources:sourceIndex===null?[]:[sourceIndex]};
    byKey.set(key,c);courses.push(c);
  }
  for(const line of SPECS.trim().split('\n')){
    const [n,s,targets,term,goals,focus]=line.split('|');
    const index=+n-1;
    if(!SOURCES[index] || !subjectNames[s]) throw Error('Invalid source '+n);
    let subject=subjectNames[s];
    if(s==='사' && /한국사|세계사|역사/.test(focus)) subject='역사';
    const tags=s==='논' ? (/수리|수학|자연|의학/.test(focus)?['수학']: /국어|약술/.test(focus)?['국어','수학']:[]) :
      s==='융'&&/한국사/.test(focus)?['역사','국어']:[];
    for(const target of targets.split(',')){
      const t=targetOf(target);
      const tm=term==='0'&&/겨울|방학/.test(focus)?'방학':term;
      add(t,tm,subject,goals.split(','),focus,index,tags);
    }
  }
  // General course coverage is a proposal. Grade and term describe the target, not an official textbook edition.
  const core = {
    초등:['국어','수학','영어','사회','과학','도덕','실과','체육','음악','미술'],
    중등:['국어','수학','영어','사회','역사','도덕','과학','기술·가정','정보','체육','음악','미술'],
    고등:['국어','수학','영어','사회','역사','도덕','과학','기술·가정','정보','체육','음악','미술','제2외국어']
  };
  for(const [level,subjects] of Object.entries(core)){
    const count=level==='초등'?6:3;
    for(let grade=1;grade<=count;grade++)for(const term of ['1','2'])for(const subject of subjects){
      const focus=level==='초등'?'교과 기초':'교과 핵심';
      const goals=level==='초등'?['개념','유형','복습','선행']:['개념','내신','심화','선행'];
      for(const g of goals)add({level,grade,prep:false},term,subject,[g],focus);
    }
  }
  const electives = {
    국어:['독서','문학','화법과 언어','언어와 매체','작문'],
    수학:['공통수학','대수','미적분','확률과 통계','기하'],
    영어:['영어 독해','영어 작문','영어 토론'],
    사회:['통합사회','사회·문화','경제','정치와 법','세계지리'],
    역사:['한국사','세계사','동아시아사'],
    도덕:['생활과 윤리','윤리와 사상'],
    과학:['통합과학','물리학','화학','생명과학','지구과학','과학탐구실험'],
    정보:['정보','프로그래밍','인공지능 기초'],
    '기술·가정':['기술·가정','생활과 기술'],
    '제2외국어':['일본어','중국어','독일어','프랑스어','스페인어','한문'],
    체육:['운동과 건강'],음악:['음악 감상과 비평'],미술:['미술 창작과 감상']
  };
  for(const [subject,topics] of Object.entries(electives))for(const focus of topics){
    for(const g of ['개념','내신','심화'])add({level:'고등',grade:0,prep:false},'0',subject,[g],focus);
  }
  const extra = [
    ['국어','선행','예비 중학 문법'],['국어','논술','교과 연계 독서'],['국어','역량','비문학 구조 읽기'],
    ['수학','대회','수학올림피아드 정수'],['수학','대회','수학올림피아드 기하'],['수학','대회','수학올림피아드 조합'],
    ['수학','교재완성','개념서 단계별 학습'],['수학','교재완성','유형서 B·C 단계'],['수학','복습','오답 유형 재도전'],
    ['영어','자격','TOEFL 말하기'],['영어','자격','IELTS 쓰기'],['영어','역량','영어 발표와 토론'],
    ['과학','대회','과학 탐구 발표'],['과학','프로젝트','실험 설계와 보고서'],['사회','논술','사회 쟁점 토론'],
    ['역사','논술','역사 사료 읽기'],['정보','대회','정보올림피아드 알고리즘'],
    ['정보','프로젝트','파이썬 데이터 분석'],['정보','프로젝트','로봇 제어'],
    ['일본어','자격','JLPT 단계별 독해'],['중국어','자격','HSK 듣기와 독해'],
    ['논술','입시','대학별 인문논술'],['논술','입시','대학별 수리논술'],
    ['융합','프로젝트','환경 데이터 탐구'],['융합','특강','방학 주제 탐구'],
    ['체육','프로젝트','운동 계획과 기록'],['음악','프로젝트','음악 감상 발표'],
    ['미술','프로젝트','시각 작품 포트폴리오'],['진로','입시','학교별 면접 준비'],
    ['진로','프로젝트','진로 탐구 보고서']
  ];
  for(const [s,g,f] of extra)add({level:'공통·미지정',grade:0,prep:false},'0',s,[g],f);
  const library=window.SSAMLibrary;
  const origin=new Map(courses.map(c=>[c.id,c]));
  courses.length=0;
  for(const [id,title,level,grade,term,subject,goals,kind,focus] of library.c){
    const base=origin.get(id);
    courses.push({id,title,level,grade,term,subject,goals,kind,focus,prep:base?.prep||false,tags:base?.tags||[subject],sources:base?.sources||[]});
  }
  const lookup = new Map(courses.map(c=>[c.id,c]));
  const subjects=unique(courses.flatMap(c=>c.tags)).sort((a,b)=>a.localeCompare(b,'ko'));
  const oldSubjects=unique([...origin.values()].flatMap(c=>c.tags)).sort((a,b)=>a.localeCompare(b,'ko'));
  const preferred=['수학','영어','과학',...[...oldSubjects,...subjects.filter(s=>!oldSubjects.includes(s))].filter(s=>!['수학','영어','과학'].includes(s))]
    .map((subject,i)=>({id:i<3?'a'+(i+1):'subject-'+i,subject}));
  const profileSubject=id=>preferred.find(p=>p.id===id);
  const profileOptions=()=>preferred;
  const goals=Object.keys(goalText);
  const defaults={mode:'all',match:'전체',book:'',docType:'전체',docQuery:'',docLimit:8,level:'전체',grade:'전체',term:'전체',subject:'전체',goal:'전체',kind:'전체',saved:false,q:'',limit:24,selected:''};
  const state={...defaults};
  try{Object.assign(state,JSON.parse(sessionStorage.getItem('ssam-course-filters-v1')||'{}'))}catch{}
  let saved=new Set();
  try{saved=new Set(JSON.parse(localStorage.getItem('ssam-course-saved-v1')||'[]').filter(id=>lookup.has(id)))}catch{}
  const persist=()=>{try{sessionStorage.setItem('ssam-course-filters-v1',JSON.stringify(state))}catch{}};
  // Consume entry links once so filters and progress still survive a reload.
  if(typeof location!=='undefined'){
    const url=new URL(location.href),mode=url.searchParams.get('view'),cid=url.searchParams.get('course');
    if(currentMobileRoute()==='academies'&&['documents','linked','new','all'].includes(mode)){
      Object.assign(state,defaults,{mode,q:url.searchParams.get('q')||''});
      url.searchParams.delete('view');url.searchParams.delete('q');persist();
    }else if(currentMobileRoute()==='academy-detail'&&lookup.has(cid)){
      Object.assign(state,defaults,{selected:cid});url.searchParams.delete('course');persist();
    }
    if(url.href!==location.href)try{history.replaceState(history.state,'',url)}catch{}
  }
  function saveSet(){try{localStorage.setItem('ssam-course-saved-v1',JSON.stringify([...saved]))}catch{}}
  const fmt=n=>n.toLocaleString('ko-KR');
  const docs=library.d, refs=c=>library.p[c.id]||[], doc=k=>docs[Math.floor(k/10)];
  const names=docs.map(d=>clean(d[1].normalize('NFC')));
  const inverse=docs.map(()=>[]);
  for(const c of courses) for(const k of refs(c)) inverse[Math.floor(k/10)].push(c.id);
  const tones=['#5D54B6','#137166','#285FA5','#9B4D3E','#784798','#93601C'];
  const tone=c=>tones[Math.max(0,['수학','과학','영어','국어','사회','전문·진로'].indexOf(c.subject))];
  const num=c=>fmt(refs(c).length);
  const glyph=(v,i=0)=>'<span class="kb-art" style="--tone:'+tones[i%6]+'"><svg viewBox="0 0 48 48" aria-hidden="true"><path d="M10 8h23c3 0 5 2 5 5v26H13a5 5 0 0 1-5-5V10a2 2 0 0 1 2-2Z" fill="currentColor" stroke="none"/><path d="M38 34H13a3 3 0 0 0 0 6h25" fill="white" stroke="currentColor"/><path d="M14 9v24" stroke="#fff" opacity=".4"/><text x="26" y="26" text-anchor="middle" stroke="none" fill="white" font-size="14" font-weight="700">'+esc(v)+'</text></svg></span>';
  const tag=c=>c.id.startsWith('s')?'신규 특강':c.kind;
  const title=c=>c.title.replace(/^공통·미지정 /,'').replace('개념 개념','개념').replace('영어 영어','영어');
  const badge=c=>'<small class="kb-meta">'+esc([c.subject,c.level==='공통·미지정'?'학년 공통':targetLabel(c),tag(c)].join(' · '))+'</small>';
  const shortName=c=>c.focus.replace(/ 분야 탐구$/,'');
  const ask=(c,topic,label='1:1 쌤에게 질문')=>'<a class="sc-btn solid" href="../../intelligent-ui/?'+esc(new URLSearchParams({ssam:'1',course:c.title,unit:topic||c.focus}).toString())+'">'+label+'</a>';
  const shelfKey='ssam-curriculum-shelf-v2';
  let mine=readStore(shelfKey,{});
  if(!mine||typeof mine!=='object'||Array.isArray(mine))mine={};
  const progressOf=c=>mine[c.id]||{done:[],book:''};
  function persistMine(){writeStore(shelfKey,mine)}
  function reloadMine(){mine=readStore(shelfKey,{})}
  addEventListener('pageshow',e=>{if(e.persisted)reloadMine()})
  addEventListener('storage',e=>{if(e.key===shelfKey){reloadMine();window.SSAMHub?.sync()}})
  function route(r){if($('sheet').open)$('sheet').close();if(currentMobileRoute()===r){redraw();scrollTo(0,0)}else goMobileRoute(r)}
  const open=(c,book='',materials=false)=>{
    if(!materials&&!book&&!isPicking()&&window.SSAMFlow?.openMine(c.id))return;
    if(currentMobileRoute()!=='academy-detail'){
      sessionStorage.setItem('ssam-catalog-back',JSON.stringify({hash:location.hash||'#home',scroll:scrollY}));
    }
    if($('sheet').open)$('sheet').close();
    state.selected=c.id;state.book=book;state.match='전체';state.docQuery='';state.docLimit=8;state.docType='전체';persist();route('academy-detail');linkTutor();
  };
  function openById(id,materials=false){
    if(!lookup.has(id))return false;
    if(!['academies','academy-detail'].includes(currentMobileRoute()))Object.assign(state,defaults);
    open(lookup.get(id),'',materials);
    return true;
  }
  function startCourse(id){
    if(!lookup.has(id))return false;
    ensureMine(id);window.SSAMHub?.sync();
    const L=window.SSAMLearning,linked=L?.linked().find(c=>c.ref==='cat-'+id);
    const row=linked&&L.prepare(0).rows.find(t=>t.id===linked.id);
    if(row){location.assign(L.start(0,row,false,row.material,row.thread||''));return true}
    openById(id);return true;
  }
  const enter=patch=>{Object.assign(state,defaults,patch);persist();route('academies')};
  const pickKey='ssam-mission-course-pick-v1';
  const isPicking=()=>{try{return sessionStorage.getItem(pickKey)==='1'}catch{return false}};
  function clearPick(){try{sessionStorage.removeItem(pickKey)}catch{}}
  function startMissionPick(){
    try{sessionStorage.setItem(pickKey,'1')}catch{}
    enter({mode:'all'});
  }
  function courseInfo(id){
    const c=lookup.get(id);if(!c)return null;
    const book=docs.find(d=>d[0]===mine[id]?.book);
    return {id:c.id,title:title(c),subject:c.subject,focus:c.focus,bookId:book?.[0]||'',book:book?displayDocTitle(book):'',weeks:weekly(c),durationWeeks:durationWeeks(c),enrolled:!!mine[id]};
  }
  function myCourses(){return Object.keys(mine).reverse().map(courseInfo).filter(Boolean)}
  function ensureMine(id,bookId){
    if(!lookup.has(id))return false;
    if(!mine[id]){mine[id]={done:[],book:bookId||(state.selected===id?(state.book||''):'')};persistMine()}
    return true;
  }
  function localDate(d){
    return d.getFullYear()+'-'+String(d.getMonth()+1).padStart(2,'0')+'-'+String(d.getDate()).padStart(2,'0');
  }
  function dailyPlan(id,create=true){
    const c=lookup.get(id),m=mine[id];if(!c||!m)return [];
    const weeks=weekly(c);
    if(create&&(!Array.isArray(m.days)||m.planWeeks!==weeks.length)){
      const previous=Array.isArray(m.days)?m.days:[],today=window.SSAMLearning?.day()||localDate(new Date());
      const activities=['개념 살펴보기','예제 확인하기','직접 적용하기','풀이 정리하기','다른 유형 익히기','복습하기','주간 점검하기'];
      m.days=Array.from({length:weeks.length*7},(_,i)=>{
        const d=new Date(Date.parse(today)+i*86400000),old=previous[i];
        return {id:'day-'+(i+1),date:d.toISOString().slice(0,10),topic:weeks[Math.floor(i/7)]+' · '+activities[i%7],
          quantity:old?.quantity||5,done:old?.done??(m.done||[]).includes(Math.floor(i/7))};
      });
      m.planWeeks=weeks.length;persistMine();
    }
    return (m.days||[]).map(d=>({...d})).sort((a,b)=>a.date.localeCompare(b.date));
  }
  function updateDay(id,dayId,patch){
    dailyPlan(id);const m=mine[id],d=m?.days?.find(x=>x.id===dayId);if(!d)return false;
    const date=String(patch.date||''),topic=String(patch.topic||'').trim(),quantity=Number(patch.quantity);
    const parsed=new Date(date+'T12:00:00');
    if(!/^\d{4}-\d{2}-\d{2}$/.test(date)||!Number.isFinite(parsed.getTime())||localDate(parsed)!==date||
      !topic||topic.length>120||!Number.isInteger(quantity)||quantity<1||quantity>1000||
      m.days.some(x=>x.id!==dayId&&x.date===date))return false;
    Object.assign(d,{date,topic,quantity,done:!!patch.done});
    const week=Math.floor((Number(dayId.slice(4))-1)/7),weekDays=m.days.filter(v=>Math.floor((Number(v.id.slice(4))-1)/7)===week);
    m.done=(m.done||[]).filter(n=>n!==week);
    if(weekDays.length&&weekDays.every(v=>v.done))m.done.push(week);
    persistMine();return true;
  }
  const symbol=c=>({수학:'π',국어:'가',영어:'A',과학:'Ω',역사:'史',사회:'社',정보:'{}',일본어:'あ',중국어:'文','전문·진로':'+'}[c.subject]||c.subject[0]);
  const newCount=courses.filter(c=>c.id.startsWith('s')).length;
  const quick=(name,act,id='',cls='')=>'<button class="'+cls+'" data-sc-action="'+act+'" data-sc-id="'+esc(id)+'">'+name+'</button>';
  // Only ISBN-backed covers with an exact title match are used for documents.
  const extraCovers=[
    ['9791175631236','2027 마더텅 수능기출문제집 영어 독해 (2026년)','마더텅','마더텅 수능기출문제집 영어 독해'],
    ['9791175801592','자이스토리 영어 독해 실전 (2027)(2028 수능대비)','수경출판사','자이스토리 영어 독해'],
    ['9791175631137','2027 마더텅 수능기출문제집 국어 독서 (2026년)','마더텅','마더텅 수능기출문제집 국어 독서'],
    ['9791173165450','완자 고등 생명과학 (22개정)','비상교육','완자 생명과학'],
    ['9791175632882','마더텅 수능·전국연합 학력평가 기출문제집 고2 현대사회와 윤리 (2026)','마더텅','현대사회와 윤리'],
    ['9791168597891','2026 마더텅 수능기출문제집 수능 필수 한국사 벼락치기 (2025년)','마더텅','수능 필수 한국사']
  ].map(([isbn,title,publisher,query])=>({isbn,title,publisher,query}));
  const knownCovers=[...Object.values(catalogue).flat().map(b=>({...b,query:b.title})),...extraCovers];
  const coverKey=s=>String(s||'').normalize('NFC').toLowerCase().replace(/[\s·()（）\[\].,\-]/g,'');
  const coverMap=new Map(knownCovers.map(b=>[coverKey(b.title),b]));
  const bookCover=d=>coverMap.get(coverKey(d?.[1]));
  const bookImage=b=>'<img class="kb-real-cover" src="../ssam-assets/'+esc(b.isbn)+'.jpg" alt="">';
  const paperIcon='<svg viewBox="0 0 24 24" aria-hidden="true" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round"><path d="M6 3h9l4 4v14H6zM14 3v5h5M9 12h7M9 16h7"/></svg>';
  const subjectPaths={
    수학:'M3 20 20 3v17zM11 17l6-6v6zM5 17l2 2m1-5 2 2',
    영어:'M3 19 9 5l6 14M5 15h8M16 12c6-4 6 7 0 7-4 0-4-5 1-5h4',
    국어:'M3 5h7a3 3 0 0 1 3 3v12a4 4 0 0 0-4-3H3zM21 5h-5a3 3 0 0 0-3 3v12a4 4 0 0 1 4-3h4z',
    과학:'M9 3h6m-5 0v7l-6 9q-1 2 2 2h12q3 0 2-2l-6-9V3M7 16h10',
    사회:'M3 9 12 3l9 6zM5 11v7m5-7v7m4-7v7m5-7v7M3 21h18',
    역사:'M3 9 12 3l9 6zM5 11v7m5-7v7m4-7v7m5-7v7M3 21h18',
    정보:'M8 7l-5 5 5 5m8-10 5 5-5 5m-3-13-3 16'
  };
  const subjectIcon=s=>'<svg viewBox="0 0 24 24" aria-hidden="true" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round"><path d="'+(subjectPaths[s]||subjectPaths.국어)+'"/></svg>';
  const thumb=b=>'<span class="kb-thumb '+(b?'has-cover':'is-placeholder')+'" aria-hidden="true">'+(b?bookImage(b):paperIcon)+'</span>';
  const courseThumb=c=>courseCover(c)?thumb(courseCover(c)):'<span class="kb-thumb is-placeholder" aria-hidden="true">'+subjectIcon(c.subject)+'</span>';
  const courseCover=c=>refs(c).map(k=>bookCover(doc(k))).find(b=>b&&bookMatchesProfile(b.title,profile));
  const row=c=>quick(courseThumb(c)+'<span class="kb-grow">'+badge(c)+'<b>'+esc(title(c))+'</b><small>'+(refs(c).length?'연결 자료 후보 '+num(c)+'건':durationWeeks(c)+'주 학습 계획')+'</small></span><span class="kb-next">›</span>','open',c.id,'kb-row');
  const heading=(t,action)=>'<div class="kb-heading"><h2>'+esc(t)+'</h2>'+action+'</div>';
  function displayDocTitle(d){
    let value=String(d?.[1]||'').normalize('NFC').replace(/\s+/g,' ').trim();
    value=value.replace(/\s*(?:OK|최종|수정)?\s*\.(?:indd|pdf)\b.*$/i,'');
    value=value.replace(/\s*\((?:\d{4}[-.]\d{1,2}[-.]\d{1,2}|\d{1,2}:\d{2}:\d{2})[^)]*\)\s*$/g,'');
    value=value.replace(/\s+(?:제작|수정|저장)\s*[:：]?\s*\d{4}[-.]\d{1,2}[-.]\d{1,2}.*$/,'');
    return value.trim()||'자료 '+String(d?.[0]||'');
  }
  const publicTitle=d=>esc(displayDocTitle(d));
  const sourceMeta=d=>'<details class="kb-source"><summary>원본 자료 정보</summary><p>원본명 · '+esc(String(d[1]).normalize('NFC'))+'</p><p>문서 번호 · '+esc(d[0])+(d[4]?' · 제작 정보 · '+esc(d[4]):'')+'</p></details>';
  const browseBook=(i,detail=false)=>quick(thumb(bookCover(docs[i]))+'<span class="kb-grow"><b>'+publicTitle(docs[i])+'</b><small>'+esc(docs[i][2])+' · 연결 과정 '+inverse[i].length+'개</small></span><span class="kb-next">›</span>','doc',String(i),detail?'kb-result':'kb-result kb-compact');
  let homeGoal='맞춤',homeSubject='전체';
  const interests=['맞춤','내신','선행','심화','수능','대회','논술'];
  const profileLevel=p=>({초:'초등',중:'중등',고:'고등'}[p?.level]||'');
  // Eligibility is a gate, not a sorting bonus. Cross-grade study requires an explicit goal/scope.
  function eligible(c,p,subject='전체',goal='맞춤'){
    if(!c)return false;
    if(subject&&subject!=='전체'&&!c.tags.includes(subject))return false;
    if(goal&&goal!=='맞춤'&&!c.goals.includes(goal))return false;
    if(!p)return true;
    const level=profileLevel(p),grade=Number(p.grade);
    return c.level===level&&!c.prep&&(c.grade===grade||c.grade===0);
  }
  function durationWeeks(c){
    const written=/(\d)주/.exec(c?.title||'');
    if(written)return Math.max(2,Math.min(4,+written[1]));
    if(c?.goals.includes('복습'))return 2;
    if(c?.goals.length===1&&c.goals[0]==='개념'&&c.grade>0)return 2;
    if(c?.goals.length===1&&c.goals[0]==='내신')return 3;
    return 4;
  }
  function picksFor(p,subject=homeSubject){
    const sub=subject&&subject!=='전체'?subject:profileSubject(p?.academy)?.subject||'전체',grade=Number(p?.grade);
    const priorities=['c0031','c1261','c1273','c0078','c1243','s0029','c0034','c0032'];
    const recent=Object.values(window.SSAMLearning?.get()?.tasks||{}).filter(t=>t.review&&t.at).sort((a,b)=>b.at-a.at)[0]
    const score=c=>(recent?.subject===c.subject?15:0)+(c.subject===sub?20:0)+(c.grade===grade?25:0)+(refs(c).length?14:0)+(c.sources.length?3:0)+(priorities.includes(c.id)?12-priorities.indexOf(c.id):0);
    const all=courses.filter(c=>!mine[c.id]&&eligible(c,p,sub,homeGoal)).sort((a,b)=>score(b)-score(a));
    const pick=[];
    for(const c of all)if(!pick.some(x=>x.subject===c.subject&&x.focus===c.focus)&&pick.length<4)pick.push(c);
    return pick;
  }
  function recommendations(p){
    const picks=picksFor(p);
    return '<p class="kb-profile-rule">'+esc(p?p.school+' · '+p.grade+'학년'+(homeSubject!=='전체'?' · '+homeSubject:''):'학교·학년을 설정하면 추천 범위를 제한해요')+'</p><div class="kb-chips">'+interests.map(x=>quick(x,'goal',x,x===homeGoal?'chosen':'')).join('')+'</div>'+(picks.slice(0,3).map(row).join('')||'<p class="sc-empty">현재 학년·과목·목표에 맞는 과정이 없어요. 다른 목표를 선택해 주세요.</p>');
  }
  const specials=['s0015','s0031','s0022','s0023','s0052','s0071','s0057','s0038'];
  const rail=(p=profile)=>{
    const ids=specials.filter(id=>eligible(lookup.get(id),p,homeSubject,'맞춤'));
    const fallback=courses.filter(c=>c.id.startsWith('s')&&eligible(c,p,homeSubject,'맞춤')&&!ids.includes(c.id)).map(c=>c.id);
    const list=[...ids,...fallback].slice(0,8);
    return '<div class="kb-rail">'+list.map(id=>{
      const c=lookup.get(id);
      return quick('<small>'+esc(c.subject)+' · 특별강좌</small><b>'+esc(shortName(c))+'</b><small>'+durationWeeks(c)+'주 · 연결 자료 후보 '+num(c)+'건</small><span class="kb-next">›</span>','open',id,'kb-tile')
    }).join('')+'</div>'+(list.length?'':'<p class="sc-empty">현재 조건의 특강이 없어요.</p>');
  };
  function home(p,subject='전체'){
    homeSubject=subject||'전체';
    const active=Object.keys(mine).reverse().map(id=>lookup.get(id)).filter(c=>eligible(c,p,'전체','맞춤'));
    const defaultBooks=['9788961335973','9791175631236','9791175631137','9791173165450','9791175632882','9788928349012'].map(id=>knownCovers.find(b=>b.isbn===id)).filter(Boolean);
    const owned=(p?.books||[]).map(i=>(catalogue[data[i]?.[0]]||[])[0]).filter(Boolean);
    const subjectBooks=homeSubject!=='전체'?(catalogue[homeSubject]||[]):[];
    const books=p?[...owned,...subjectBooks].filter(b=>bookMatchesProfile(b.title,p)).filter((b,i,a)=>a.findIndex(x=>x.isbn===b.isbn)===i).slice(0,6):defaultBooks;
    return (exampleMode()&&active.length?heading('내가 선택한 쌤 과정','<button data-nav="my-class">내 수업 ›</button>')+active.slice(0,2).map(row).join(''):'')+
    heading('나에게 맞는 쌤',quick('전체 '+fmt(courses.length)+'개 ›','all','','kb-all'))+
    '<div id="kb-rec">'+recommendations(p)+'</div>'+
    heading('학년을 넘나드는 특강',quick('신규 '+newCount+'개 ›','new'))+rail(p)+
    heading('교재로 찾는 수업',quick('자료 검색 ›','documents'))+
    '<div class="kb-bookrail">'+books.map(b=>quick(bookImage(b)+'<strong>'+esc(b.title)+'</strong><small>'+esc(b.publisher)+'</small>','coverbook',b.isbn,'kb-book')).join('')+'</div>'+(p&&!books.length?'<p class="sc-empty">현재 학년에 연결된 ISBN 표지 교재가 없어요. 자료 검색에서 단원으로 찾아보세요.</p>':'');
  }
  function hub(){
    const items=Object.keys(mine).reverse().map(id=>lookup.get(id)).filter(Boolean);
    return '<section class="kb-hub">'+heading('나의 쌤 과정',quick('과정 찾기 ›','all'))+
      (items.map(c=>{const s=mine[c.id],d=docs.find(d=>d[0]===s.book),weeks=durationWeeks(c);return '<div class="kb-course">'+row(c)+'<div class="kb-progress"><i style="width:'+Math.min(100,s.done.length*100/weeks)+'%"></i></div><p>'+s.done.length+' / '+weeks+'주 완료'+(d?' · '+publicTitle(d):'')+'</p></div>'}).join('')||'<p>과정 상세에서 학습에 추가하고 주차별로 공부해 보세요.</p>')+
      (saved.size?'<details><summary>관심 과정 '+saved.size+'개</summary>'+[...saved].map(id=>row(lookup.get(id))).join('')+'</details>':'')+'</section>';
  }
  function findDocs(q=''){
    const key=clean(String(q||'').normalize('NFC'));
    return docs.map((_,i)=>i).filter(i=>!key||names[i].includes(key)||docs[i][0]===key);
  }
  function bookMatchesProfile(title,p=profile){
    if(!p)return true;
    const key=coverKey(title).replace(/20\d{2}년?/g,'').replace(/22개정/g,'');
    if(p.level==='중'&&/고등|고[123]|수능|대수|미적분|기하|확률과통계/.test(key))return false;
    if(p.level==='고'&&/중등|중[123]|초등|초[123456]/.test(key))return false;
    if(p.level==='초'&&/중등|중[123]|고등|고[123]|수능/.test(key))return false;
    const matches=docs.map((d,i)=>({d,i})).filter(x=>{const other=coverKey(displayDocTitle(x.d)).replace(/20\d{2}년?/g,'').replace(/22개정/g,'');return other===key||other.includes(key)||key.includes(other)});
    if(!matches.length)return (p.books||[]).some(i=>(catalogue[data[i]?.[0]]||[]).some(b=>coverKey(b.title)===coverKey(title)));
    return matches.some(x=>inverse[x.i].some(id=>eligible(lookup.get(id),p,'전체','맞춤')));
  }
  function searchBlock(q,type,p=profile,subject='전체'){
    if(!q.trim())return '';
    const needle=clean(q),cs=courses.filter(c=>eligible(c,p,subject,'맞춤')&&(clean(c.title).includes(needle)||refs(c).some(k=>clean(library.s[k%10]).includes(needle))));
    const ds=findDocs(q).filter(i=>!p||inverse[i].some(id=>eligible(lookup.get(id),p,subject,'맞춤')));
    return (['전체','수업'].includes(type)&&cs.length?heading('쌤 '+fmt(cs.length)+'개',quick('모두 보기 ›','query',q))+cs.slice(0,2).map(row).join(''):'')+
    (['전체','문제집'].includes(type)&&ds.length?heading('연결 자료 '+fmt(ds.length)+'건',quick('모두 보기 ›','documents',q))+ds.slice(0,3).map(i=>browseBook(i)).join(''):'');
  }
  function showDoc(i){
    const d=docs[i],ids=inverse[i];if(!d)return;
    const b=bookCover(d);
    show('교재와 연결된 과정','<div class="kb-doc"><div class="kb-doc-lead">'+thumb(b)+'<div><h3>'+publicTitle(d)+'</h3><p>'+esc([d[2],d[3]].filter(Boolean).join(' · '))+'</p></div></div><a target="_blank" rel="noopener noreferrer" href="https://www.scribd.com/document/'+d[0]+'">Scribd 문서 정보 ↗</a><p>제목과 분류에 따른 연결 후보입니다. 원문과 판본을 확인해 주세요.</p>'+sourceMeta(d)+'<h3>관련 과정 '+ids.length+'개</h3>'+ids.map(id=>quick(esc(title(lookup.get(id)))+'<small>'+esc(library.s[refs(lookup.get(id)).find(k=>Math.floor(k/10)===i)%10])+' ›</small>','fromdoc',id+'|'+i,'kb-result')).join('')+'</div>');
  }
  function chosen(c){const id=state.book||mine[c.id]?.book;return id&&refs(c).find(k=>doc(k)[0]===id)!==undefined?docs.find(d=>d[0]===id):null}
  function resources(c){
    const query=clean(state.docQuery||'');
    const result=refs(c).filter(k=>(!state.match||state.match==='전체'||library.s[k%10]===state.match)&&(!query||names[Math.floor(k/10)].includes(query))&&(!state.docType||state.docType==='전체'||doc(k)[2]===state.docType));
    const selected=chosen(c),isCurrent=!!mine[c.id]&&mine[c.id].book===selected?.[0];
    return (selected?'<div class="kb-selected">'+(isCurrent?'학습에 사용 중인 교재':'살펴보는 자료')+'<b>'+publicTitle(selected)+'</b>'+(isCurrent?btn('선택 해제','unpick'):btn(mine[c.id]?'이 교재로 변경':'이 교재로 학습에 추가','enroll-book',String(docs.indexOf(selected)))+btn('선택 취소','clear-pick'))+'</div>':'')+
    '<small class="kb-meta">검색 결과 '+fmt(result.length)+'건</small>'+
    result.slice(0,state.docLimit||8).map(k=>{const d=doc(k),i=Math.floor(k/10);
      return '<div class="kb-entry"><div class="kb-doc-lead">'+thumb(bookCover(d))+'<div><b>'+publicTitle(d)+'</b><small>'+esc(d[2])+' · '+esc(d[3])+' · '+esc(library.s[k%10])+'</small></div></div><div class="sc-actions">'+btn(d===selected?'선택 중':'교재 선택','pick',String(i))+
      quick('연결 과정 ›','doc',String(i))+'<a target="_blank" rel="noopener noreferrer" href="https://www.scribd.com/document/'+d[0]+'">Scribd ↗</a></div></div>'}).join('')+
      (result.length>(state.docLimit||8)?btn('자료 더 보기','docmore','','wide'):'')+
      (!result.length?'<p>조건에 맞는 자료가 없습니다.</p>':'');
  }
  function sectionBooks(c){
    return '<section class="sc-card kb-materials"><h2>연결 교재와 자료 <span>'+num(c)+'</span></h2>'+
    (refs(c).length?'<p>제목 기준으로 연결한 후보입니다. 판본과 범위를 확인하세요.</p>'+docKinds(c)+'<div class="kb-tools"><input id="kb-book-q" type="search" aria-label="과정 내 자료 검색" placeholder="이 과정에서 교재 찾기" value="'+esc(state.docQuery||'')+'"><select id="kb-type" aria-label="자료 형태">'+['전체',...new Set(refs(c).map(k=>doc(k)[2]))].map(v=>'<option '+(state.docType===v?'selected':'')+'>'+esc(v)+'</option>').join('')+'</select></div><div id="kb-resource">'+resources(c)+'</div>':'<p>현재 연결된 자료가 없습니다. 같은 과목의 다른 과정도 살펴보세요.</p>'+quick('연결 교재가 있는 과정 찾기 ›','linked'))+'</section>';
  }
  function weekDetails(c){
    const selected=chosen(c),available=refs(c);
    return weekly(c).map((objective,i)=>{
      const key=available[i%Math.max(1,available.length)],d=selected||(key===undefined?null:doc(key));
      return {week:i+1,objective,bookIds:d?[d[0]]:[],unitIds:key===undefined?[]:[c.id+':unit-'+(key%10)],
        unit:key===undefined?'':library.s[key%10],bookTitle:d?displayDocTitle(d):'',
        priority:c.goals.includes('내신')&&i===2?'시험 범위와 겹치는 문항을 먼저 확인':''};
    });
  }
  function plan(c){
    const s=progressOf(c),details=weekDetails(c),weeks=durationWeeks(c);
    const assigned=isPicking()&&window.SSAMMissionJourney?.linkedTasks(c.id);
    const linkedPlan=assigned?'<section class="sc-card kb-plan"><h2>이번 주 용돈미션</h2>'+assigned.map(t=>'<p>'+esc(t.date.slice(5)+' · '+t.topic+' · '+t.quantity+t.unit+(t.done?' ✓':''))+'</p>').join('')+btn('학습 계획 보기','schedule',c.id,'solid')+'</section>':'';
    return linkedPlan+'<section class="sc-card kb-plan"><h2>'+weeks+'주 학습 계획</h2><p>과정별 '+weeks+'주 · '+weeks*7+'일 구성입니다. 교재와 단원은 연결 후보이므로 판본과 범위를 확인하세요.</p><ol class="sc-weeks">'+details.map(w=>'<li><button data-sc-action="week" data-sc-id="'+(w.week-1)+'" aria-pressed="'+s.done.includes(w.week-1)+'"><i>'+(s.done.includes(w.week-1)?'✓':w.week)+'</i><span><b>'+w.week+'주</b>'+esc(w.objective)+'<small class="kb-week-meta">'+esc([w.bookTitle&&'교재 후보 · '+w.bookTitle,w.unit&&'단원 · '+w.unit,w.priority].filter(Boolean).join(' / '))+'</small></span></button>'+ask(c,w.objective+(w.bookTitle?' · '+w.bookTitle:''),'질문')+'</li>').join('')+'</ol></section>';
  }
  function menuBar(){
    return '<div class="kb-chips">'+[['과정 전체','all'],['학원별 과정','academy-groups'],['교재로 찾기','documents'],['신규 특강','new'],['교재 연결','linked']].map(([t,a])=>quick(t,a,'',(state.mode||'all')===a?'chosen':'')).join('')+'</div>';
  }
  function handle(b){
    const a=b.dataset.scAction,id=b.dataset.scId,c=lookup.get(state.selected)||courses[0];
    if(a==='together'){window.SSAMFlow.join({...courseInfo(id),bookId:chosen(c)?.[0],book:chosen(c)?displayDocTitle(chosen(c)):''});return true}
    if(a==='first-lesson')return startCourse(id);
    if(a==='schedule'&&!isPicking()){goMobileRoute('learning/0/plan');return true}
    if(a==='mission-cancel'){clearPick();route('missions');return true}
    if(a==='mission-pick'||a==='mission-open'||a==='schedule'){
      if(!ensureMine(id))return true;
      clearPick();
      if(window.SSAMMissionJourney)window.SSAMMissionJourney.openCourse(id,a==='schedule'?'course':'missions');
      return true;
    }
    if(a==='shelf'){const [subject,goal]=id.split('|');enter({mode:'linked',subject,goal});return true}
    if(a==='academy'){enter({mode:'all',q:id});return true}
    if(a==='match'){state.match=id;state.docLimit=8;persist();document.querySelector('.kb-match').outerHTML=docKinds(c);$('kb-resource').innerHTML=resources(c);return true}
    if(a==='goal'){homeGoal=id;$('kb-rec').innerHTML=recommendations(profile);return true}
    if(a==='coverbook'){
      const b=knownCovers.find(x=>x.isbn===id);if(!b)return true;
      show('교재 정보','<div class="kb-doc-lead">'+thumb(b)+'<div><h3>'+esc(b.title)+'</h3><p>'+esc(b.publisher)+'</p></div></div><p>제목으로 연결 자료 후보를 검색합니다.</p>'+btn('교재명으로 자료 찾기','documents',b.query,'solid'));return true;
    }
    if(a==='doc'){showDoc(+id);return true}
    if(a==='fromdoc'){const [key,i]=id.split('|');open(lookup.get(key),docs[+i][0]);return true}
    if(a==='open')return openById(id);
    
    if(a==='query'){enter({q:id});return true}
    if(['all','documents','new','linked','academy-groups'].includes(a)){enter({mode:a,q:id||''});return true}
    if(a==='docmore'){state.docLimit=(state.docLimit||8)+8;persist();$('kb-resource').innerHTML=resources(c);return true}
    if(a==='week'){
      const n=+id,s=progressOf(c),topic=weekly(c)[n],d=chosen(c);
      show((n+1)+'주 학습','<p>'+esc(topic)+'</p><p>'+(s.done.includes(n)?'완료한 주차예요.':'쌤과 하루 목표를 마치면 진도가 반영돼요.')+'</p>'+ask(c,topic+(d?' · '+displayDocTitle(d):''),'자유 질문')+
        (mine[c.id]?btn('학습 계획 보기','schedule',c.id,'solid'):btn('이 쌤과 공부하기','enroll',c.id,'solid')));return true;
    }
    if(['pick','enroll','enroll-book','unpick','clear-pick'].includes(a)){
      const s=progressOf(c),closeSheet=$('sheet').open;
      if(a==='enroll'&&mine[c.id]){
        if(window.SSAMFlow?.bound(c.id)||window.SSAMMissionJourney?.linked(c.id)){
          show('용돈미션에 참여 중이에요','<p>미션 관리에서 과목을 변경하거나 미션을 종료한 뒤 빼주세요.</p><button data-nav="missions">용돈미션 보기</button>');return true
        }
        show('학습에서 빼기','<p>'+esc(title(c))+' 과정의 교재 선택과 주차별 진도가 삭제됩니다.</p>'+btn('취소','cancel')+btn('빼기','drop',c.id));return true;
      }
      if(a==='pick'){if(!docs[+id])return true;state.book=docs[+id][0]}
      if(a==='clear-pick')state.book='';
      if(a==='unpick'){state.book='';if(mine[c.id])mine[c.id].book=''}
      if(a==='enroll-book'){
        if(!docs[+id])return true;state.book=docs[+id][0];
        if(mine[c.id])mine[c.id].book=state.book;else ensureMine(c.id);
      }
      if(a==='enroll'){s.book=state.book||s.book;mine[c.id]=s}
      persistMine();persist();redraw();linkTutor();if(closeSheet)$('sheet').close();
      if(a==='enroll'||a==='enroll-book'){window.SSAMFlow.openMine(c.id);return true}
      if(a==='pick')document.querySelector('.kb-selected')?.scrollIntoView({block:'center'});
      return true;
    }
    if(a==='cancel'||a==='drop'){if(a==='drop'){delete mine[id];state.book='';persistMine();persist();redraw();linkTutor()}$('sheet').close();return true}
    return false;
  }
  document.addEventListener('input',e=>{
    if(e.target.id==='kb-book-q'||e.target.id==='kb-type'){
      state.docQuery=$('kb-book-q').value;state.docType=$('kb-type').value;state.docLimit=8;persist();
      $('kb-resource').innerHTML=resources(lookup.get(state.selected)||courses[0]);
    }
  });
  const fastPaths=[
    'M3 4h4v16H3zM7 4h5v16H7M15 5l4-1 3 15-4 1zM4 8h2m2 8h3',
    'M10 3l2.7 6.3L19 12l-6.3 2.7L10 21l-2.7-6.3L1 12l6.3-2.7zM19 2v6m-3-3h6M19 17v5m-2.5-2.5h5',
    'M20 11a9 9 0 1 1-7-8M16 12a5 5 0 1 1-5-5M11 12L21 2m-4 1v4h4',
    'M5 3h10l4 4v14H5zM9 9l4 4m0-4-4 4m0 4h6',
    'M3 9a2 2 0 0 1 2-2h14a2 2 0 0 1 2 2v11H3zM8 7V4h8v3M3 12h18m-11 0v2h4v-2'
  ];
  document.querySelectorAll('.kb-fast button').forEach((b,i)=>b.insertAdjacentHTML('afterbegin','<svg viewBox="0 0 24 24" aria-hidden="true" stroke="currentColor" fill="none" stroke-linecap="round" stroke-linejoin="round"><path d="'+fastPaths[i]+'"/></svg>'));
  function linkTutor(){
    const link=document.querySelector('nav .tutor');
    const c=currentMobileRoute()==='academy-detail'&&lookup.get(state.selected);
    const d=c&&chosen(c);
    if(link)link.href='../../intelligent-ui/?'+new URLSearchParams(c?{ssam:'1',course:c.title,unit:d?displayDocTitle(d):c.focus}:{ssam:'1'});
  }
  addEventListener('hashchange',linkTutor);
  document.addEventListener('DOMContentLoaded',linkTutor);

  function related(c){
    const bySubject=courses.filter(x=>x.id!==c.id&&refs(x).length&&x.subject===c.subject&&eligible(x,profile,'전체','맞춤'));
    const broader={실과:['기술·가정','정보'],융합:['과학','정보'],진로:['전문·진로']}[c.subject]||[];
    const alternatives=bySubject.length?bySubject:courses.filter(x=>refs(x).length&&broader.includes(x.subject)&&eligible(x,profile,'전체','맞춤'));
    const score=x=>(x.level===c.level?25:0)+(x.grade===c.grade?16:0)+(x.term===c.term?6:0)+(x.focus===c.focus?14:0)+(x.goals.some(g=>c.goals.includes(g))?5:0);
    const selected=alternatives.sort((x,y)=>score(y)-score(x)).slice(0,3);
    if(!selected.length)return '';
    return '<section class="kb-related">'+heading(bySubject.length?'같은 과목에서 더 공부하기':'함께 살펴볼 다른 과목',quick('과정 전체 ›','all'))+selected.map(row).join('')+'</section>';
  }
  function shelf(subject,goal){
    const matched=courses.filter(c=>refs(c).length&&eligible(c,profile,subject,goal==='전체'?'맞춤':goal));
    if(!matched.length)return '';
    return heading('교재가 있는 과정 '+fmt(matched.length)+'개',quick('전체 보기 ›','shelf',subject+'|'+goal))+matched.slice(0,3).map(row).join('');
  }
  function daily(n,p,subject=homeSubject){
    const goal=['내신','선행','개념','심화','특강'][n];
    const list=courses.filter(c=>refs(c).length&&c.goals.includes(goal)&&eligible(c,p,subject,'맞춤'));
    const score=x=>(x.grade===+p?.grade?6:0)+(x.sources.length?3:0)+(x.id[0]==='s'?4:0);
    list.sort((a,b)=>score(b)-score(a));
    const common=['c1261','c1273','c1243','c0078','c1306'];
    const picks=!p&&n===2?(subject&&subject!=='전체'?[common[['수학','영어','국어','과학','사회'].indexOf(subject)]]:common).map(id=>lookup.get(id)).filter(Boolean):subject&&subject!=='전체'?list.slice(0,5):['수학','영어','국어','과학','사회'].map(s=>list.find(c=>c.subject===s)).filter(Boolean);
    return picks.map((c,i)=>'<button class="pick" data-course="'+esc(c.id)+'"><span class="art" style="background:'+['#e1edf7','#e4f1e8','#fcf2dd','#eeeaf9','#f8e6e8'][i%5]+'">'+(n===2?courseThumb(c):'<span class="kb-spine" style="--tone:'+tone(c)+'">'+esc(symbol(c))+'</span>')+'</span><strong>'+esc(title(c))+'</strong><p>자료 후보 '+num(c)+'건 · '+durationWeeks(c)+'주 학습 계획</p></button>').join('')||(p?'<p class="sc-empty">선택한 학년·과목·목표에 맞는 오늘의 쌤이 없어요.</p>':'');
  }
  function docKinds(c){
    const counts=new Map();
    for(const k of refs(c)){const label=library.s[k%10];counts.set(label,(counts.get(label)||0)+1)}
    if(!counts.size)return '';
    return '<div class="kb-chips kb-match" aria-label="연결 근거로 거르기">'+[['전체',refs(c).length],...counts].map(([v,n])=>quick(esc(v)+' '+fmt(n),'match',v,(state.match||'전체')===v?'chosen':'')).join('')+'</div>';
  }

  function filtered(){
    const q=clean(state.q);
    return courses.filter(c=>(state.mode!=='new'||c.id.startsWith('s'))&&(state.mode!=='linked'||refs(c).length)&&(state.level==='전체'||c.level===state.level)
      &&(state.grade==='전체'||c.grade===+state.grade||c.grade===0)
      &&(state.term==='전체'||c.term===state.term)
      &&(state.subject==='전체'||c.tags.includes(state.subject))
      &&(state.goal==='전체'||c.goals.includes(state.goal))
      &&(state.kind==='전체'||c.kind===state.kind)
      &&(!state.saved||saved.has(c.id))
      &&(!q||clean([c.title,...c.tags,...c.goals,...c.sources.flatMap(i=>[SOURCES[i].course,SOURCES[i].academy])].join(' ')).includes(q)||refs(c).some(k=>names[Math.floor(k/10)].includes(q)||clean(library.s[k%10]).includes(q))));
  }
  function select(label,field,options,display=x=>x){
    return '<label class="sc-field">'+esc(label)+'<select data-sc-field="'+field+'">'+options.map(v=>
      '<option value="'+esc(v)+'"'+(state[field]===String(v)?' selected':'')+'>'+esc(display(v))+'</option>').join('')+'</select></label>';
  }
  const btn=(label,action,id='',cls='')=>'<button type="button" class="sc-btn '+cls+'" data-sc-action="'+action+'" data-sc-id="'+esc(id)+'">'+esc(label)+'</button>';
  function card(c){
    const first=refs(c)[0];
    return '<article class="sc-card kb-listing"><div class="kb-doc-lead">'+courseThumb(c)+
      '<div class="kb-grow">'+badge(c)+'<h2><button class="kb-title" data-sc-action="open" data-sc-id="'+esc(c.id)+'" aria-label="과정 보기 · '+esc(title(c))+'">'+esc(title(c))+'</button></h2>'+
      '<p>'+(first!==undefined?'연결 자료 후보 '+num(c)+'건':durationWeeks(c)+'주 학습 계획')+'</p></div></div>'+
      '<div class="sc-actions">'+(isPicking()?btn(mine[c.id]?'이 쌤 선택':'학습에 추가하고 선택','mission-pick',c.id,'solid'):'')+
      btn(saved.has(c.id)?'관심 저장됨':'관심 저장','save',c.id)+'</div></article>';
  }
  function goalComparison(p=profile,subject=homeSubject){
    const groups=['복습','선행'].map(goal=>({goal,list:courses.filter(c=>eligible(c,p,subject,goal)&&refs(c).length).slice(0,2)}));
    return '<div class="kb-goal-compare">'+groups.map(g=>'<section><h3>'+g.goal+' 목표</h3><p>'+esc(p?p.grade+'학년 · '+subject:'학교·학년 설정 후 범위를 좁힐 수 있어요')+'</p>'+(g.list.map(c=>row(c)).join('')||'<p>연결된 과정이 없어요.</p>')+'</section>').join('')+'</div>';
  }
  function academyGroups(){
    const groups=new Map();
    for(const c of courses)for(const sourceIndex of c.sources){
      const source=SOURCES[sourceIndex];if(!source)continue;
      if(!groups.has(source.academy))groups.set(source.academy,{source,courses:[]});
      const group=groups.get(source.academy);if(!group.courses.includes(c))group.courses.push(c);
    }
    if(!groups.size)return '<p class="sc-empty">출처가 확인된 학원 과정이 없어요.</p>';
    return '<p class="sc-count">출처에 학원이 명시된 과정만 묶었어요. 자체 과정은 포함하지 않습니다.</p>'+[...groups].map(([academy,g])=>{
      const ordered=g.courses.sort((a,b)=>a.level.localeCompare(b.level)||a.grade-b.grade||a.term.localeCompare(b.term));
      const refSets=ordered.map(c=>refs(c).map(k=>Math.floor(k/10))).filter(a=>a.length);
      let common=refSets.length?refSets.reduce((a,b)=>a.filter(x=>b.includes(x)),[]):[];
      common=[...new Set(common)];
      const status={historical_report:'과거 공고 · 현재 개설 확인 필요',official_course_list:'공식 과정 목록',supplementary_reference:'보충 참고 · 개설 미확인'}[g.source.status]||'확인 필요';
      const links=g.source.urls.filter(u=>/^https:\/\//.test(u)).map((u,i)=>'<a href="'+esc(u)+'" target="_blank" rel="noopener noreferrer">출처 '+(i+1)+'</a>').join(' · ');
      return '<details class="sc-card kb-academy-group"><summary><b>'+esc(academy)+'</b><span>'+ordered.length+'개 과정</span></summary><p>'+esc(status+' · 조사 '+g.source.date)+'</p><p>'+links+'</p><p>공통 연결 자료 후보 '+common.length+'건</p>'+common.slice(0,3).map(i=>browseBook(i)).join('')+ordered.slice(0,6).map(card).join('')+(ordered.length>6?quick('이 학원 과정 모두 보기 ›','academy',academy,'wide'):'')+'</details>';
    }).join('');
  }
  function resultHtml(){
    if(state.mode==='academy-groups')return academyGroups();
    if(state.mode==='documents'){
      const ids=findDocs(state.q);
      return '<p class="sc-count" aria-live="polite">교재와 자료 후보 <b>'+fmt(ids.length)+'</b>건</p>'+ids.slice(0,state.limit).map(i=>browseBook(i,true)).join('')+(ids.length>state.limit?btn('더 보기','more','','wide'):'')+(!ids.length?'<p>다른 교재명이나 문서 번호를 입력해 보세요.</p>':'');
    }
    const all=filtered(), shown=all.slice(0,state.limit);
    return '<p class="sc-count" aria-live="polite">총 <b>'+all.length.toLocaleString('ko-KR')+'</b>개 · '+shown.length+'개 표시</p>'+
      (shown.map(card).join('')||'<p class="sc-empty">조건에 맞는 과정이 없습니다. 필터를 바꿔 보세요.</p>')+
      (shown.length<all.length?btn('더 보기','more','','wide'):'');
  }
  function list(){
    const max=state.level==='초등'?6:['중등','고등'].includes(state.level)?3:0;
    if(state.grade!=='전체' && (!max || +state.grade>max))state.grade='전체';
    const grades=['전체',...Array.from({length:max},(_,i)=>String(i+1))];
    return '<div class="sc-head">'+(isPicking()?'<button type="button" data-sc-action="mission-cancel">‹ 미션</button>':'<button type="button" data-nav="home" aria-label="홈으로">‹</button>')+
      '<h1>'+(isPicking()?'미션에 연결할 쌤 선택':'쌤 찾기')+'</h1><button type="button" data-nav-menu aria-label="전체 메뉴">☰</button></div>'+
      (isPicking()?'<section class="sc-intro"><b>쌤 선택</b><p>기존 과정을 고르면 내 수업에 연결하고 매일 일정을 확인합니다.</p></section>':'')+
      menuBar()+
      '<div class="sc-filter"><label class="sc-field">'+(state.mode==='documents'?'교재 검색':'강좌 검색')+'<input type="search" id="sc-query" placeholder="'+(state.mode==='documents'?'교재명 또는 문서 번호':'강좌명, 교재명, 단원으로 검색')+'" value="'+esc(state.q)+'"></label>'+
      (state.mode==='documents'?'':(state.mode==='new'?'<details class="kb-extra" '+(['level','grade','term','subject','goal','kind'].some(k=>state[k]!=='전체')?'open':'')+'><summary>학교급 · 과목 · 목표로 좁히기</summary>':'')+'<div class="sc-fields">'+select('학교급','level',['전체',...levels])+select('학년','grade',grades,x=>x==='전체'?x:x+'학년')+
      select('학기','term',['전체','1','2','방학','0'],x=>x==='전체'?x:termLabel(x))+
      select('과목','subject',['전체',...subjects])+select('목표','goal',['전체',...goals],x=>x==='전체'?x:goalText[x])+
      select('과정 구분','kind',['전체','교과 과정','특별강좌'])+'</div>'+(state.mode==='new'?'</details>':''))+
      '<div class="sc-actions">'+(state.mode==='documents'?'':btn(state.saved?'관심 과정만 보는 중':'관심 과정','saved'))+btn('필터 초기화','reset')+'</div></div>'+
      '<div id="sc-results">'+resultHtml()+'</div>';
  }
  function weekly(c){
    const f=c.focus,duration=durationWeeks(c);
    if(duration===2&&c.goals.includes('복습'))return ['직전 오답과 '+f+' 개념 복기','변형 문제 재도전과 당일 문항 복귀'];
    if(duration===2)return ['1주 · '+f+' 핵심 개념과 예제','2주 · 대표 유형, 오답 반영과 다음 문제 선택'];
    if(duration===3)return ['1주 · '+f+' 진단과 학교 시험 범위 대조','2주 · 핵심 개념·유형과 연결 기출','3주 · 겹치는 문항 우선 재도전과 오답 점검'];
    if(c.id.startsWith('s')){
      if(c.subject==='전문·진로')return [f+' 분야와 직업 알아보기','기초 용어를 사례와 연결하기','관련 자료에서 실제 적용 사례 찾기',f+' 탐구 보고서 발표하기'];
      if(/시험|수능|모의고사|SAT|TEPS|TOEIC|능력검정/.test(c.subject+f))return [f+' 출제 범위 파악하기','자주 나오는 유형 분석하기','제한 시간 안에 풀기','오답 원인별로 다시 풀기'];
      return [f+' 핵심 개념 정리','대표 예제와 풀이 비교','비슷한 문제를 직접 풀기','새로운 문제에 적용하기'];
    }
    if(c.goals.includes('프로젝트'))return ['목표와 결과물 정하기','필요한 개념·도구 익히기','결과물 제작과 수정','발표·피드백·회고'];
    if(c.goals.some(g=>['내신','수능','대회','입시','자격'].includes(g)))return [f+' 범위와 진단','핵심 개념과 대표 유형','시간을 정한 문제 연습','오답 정리와 최종 점검'];
    if(c.goals.includes('선행'))return ['선수 개념 확인',f+' 핵심 개념','대표 유형 적용','다음 단원 연결과 점검'];
    return [f+' 기초 확인','핵심 개념과 예제','유형별 연습과 적용','오답 복습과 학습 결과 정리'];
  }
  function detail(){
    const c=lookup.get(state.selected)||filtered()[0]||courses[0];
    state.selected=c.id;persist();
    const refs=c.sources.map(i=>{
      const r=SOURCES[i],status={historical_report:'과거 공고',official_course_list:'공식 과정 목록',supplementary_reference:'보충 참고·개설 미확인'}[r.status]||'확인 필요';
      const links=r.urls.filter(u=>/^https:\/\//i.test(u)).map((u,j)=>'<a href="'+esc(u)+'" target="_blank" rel="noopener noreferrer">출처 '+(j+1)+'</a>').join(' · ');
      return '<div class="sc-ref"><b>'+esc(r.academy)+'</b><p>'+esc(r.course)+'</p><small>'+esc(status)+' · 조사 '+esc(r.date)+'</small><p>'+ (links||'URL 미확보')+'</p></div>';
    }).join('');
    const d=chosen(c);
    return '<div class="sc-head"><button type="button" data-sc-action="back">‹ 목록</button><h1>쌤 상세</h1><button type="button" data-nav-menu aria-label="전체 메뉴">☰</button></div>'+
      '<article class="sc-card kb-detail-lead"><div class="kb-doc-lead">'+courseThumb(c)+'<div class="kb-grow"><div class="sc-tags"><span>'+esc(c.level==='공통·미지정'?'학년 공통':targetLabel(c))+'</span><span>'+esc(c.subject)+'</span></div>'+
      '<h2 class="sc-title">'+esc(title(c))+'</h2><p>'+esc(c.kind+' · '+c.goals.map(g=>goalText[g]).join(' / '))+'</p><p>'+progressOf(c).done.length+'주 완료</p></div></div>'+
      (d?'<p>선택 교재 · '+publicTitle(d)+'</p>':'')+
      '<div class="sc-actions">'+(isPicking()?btn(mine[c.id]?'이 쌤 선택':'학습에 추가하고 선택','mission-pick',c.id,'solid'):
        btn(mine[c.id]?'현재 문항 이어가기':'첫 수업 열기','first-lesson',c.id,'solid')+(mine[c.id]?btn('학습 계획 보기','schedule',c.id):''))+btn(saved.has(c.id)?'관심 저장 해제':'관심 과정 저장','save',c.id)+btn(mine[c.id]?'학습에서 빼기':'이 쌤과 공부하기','enroll',c.id)+ask(c,d?displayDocTitle(d):c.focus)+(isPicking()?'':btn('함께 수강하기','together',c.id))+'</div></article>'+
      plan(c)+sectionBooks(c)+related(c)+
      '<section class="sc-card"><h2>조사 참고 자료</h2>'+(refs||'<p>분류 범위의 빈 영역을 보완하기 위해 추가한 자체 과정입니다.</p>')+'</section>';
  }
  function featured(profile,subject='전체'){
    if(profile)return courses.find(c=>eligible(c,profile,subject,'내신')&&c.sources.length)||
      courses.find(c=>eligible(c,profile,subject,'맞춤')&&c.sources.length)||courses.find(c=>eligible(c,profile,subject,'맞춤'))||null;
    const level='중등',grade=2;
    return courses.find(c=>c.level===level&&c.grade===grade&&!c.prep&&c.sources.length&&c.goals.includes('내신')&&(subject==='전체'||c.tags.includes(subject)))||
      courses.find(c=>c.level===level&&c.grade===grade&&!c.prep&&c.sources.length&&(subject==='전체'||c.tags.includes(subject)))||(!profile?lookup.get(['c1261','c1273','c1243','c0078','c1306'][data.findIndex(x=>x[0]===subject)])||courses[0]:null);
  }
  function homeCard(profile){
    const c=featured(profile);
    if(!c)return '<div class="sc-home"><p>현재 프로필에 맞는 대표 과정이 없어요. 학교·학년을 확인해 주세요.</p></div>';
    return '<div class="sc-home"><div class="sc-tags"><span>'+esc(c.level==='공통·미지정'?'학년 공통':targetLabel(c))+'</span><span>'+esc(c.subject)+'</span></div>'+
      '<b>'+esc(c.title)+'</b><div class="sc-actions">'+btn('과정 보기','open',c.id,'solid')+
      '<button type="button" class="sc-btn" data-nav="academies">전체 쌤 과정</button></div></div>';
  }
  function redraw(){if(typeof window.drawSchoolRoute==='function')window.drawSchoolRoute()}
  function refreshResults(){const el=document.getElementById('sc-results');if(el)el.innerHTML=resultHtml()}
  document.addEventListener('input',e=>{
    if(e.target.id==='sc-query'){state.q=e.target.value;state.limit=24;persist();refreshResults()}
  });
  document.addEventListener('change',e=>{
    const field=e.target.dataset.scField;
    if(!field||!Object.hasOwn(defaults,field))return;
    state[field]=e.target.value;state.limit=24;if(field==='level')state.grade='전체';persist();redraw();
  });
  document.addEventListener('click',e=>{
    const b=e.target.closest('[data-sc-action]');if(!b)return;
    if(handle(b))return;
    const action=b.dataset.scAction,id=b.dataset.scId;
    
    if(action==='back'){
      const back=JSON.parse(sessionStorage.getItem('ssam-catalog-back')||'null');
      location.hash=back?.hash||'#academies';
      setTimeout(()=>scrollTo(0,back?.scroll||0),60);return
    }
    if(action==='save'&&lookup.has(id)){
      saved.has(id)?saved.delete(id):saved.add(id);saveSet();
      if(['academies','academy-detail'].includes(currentMobileRoute()))redraw();
      else if(typeof renderHomeContent==='function')renderHomeContent();
      return;
    }
    if(action==='more'){state.limit+=24;persist();refreshResults();return}
    if(action==='saved'){state.saved=!state.saved;state.limit=24;persist();redraw();return}
    if(action==='reset'){const selected=state.selected;Object.assign(state,defaults,{selected});persist();redraw()}
  });
  const style=document.createElement('style');
  style.textContent=[
    '.sc-head{display:flex;align-items:center;gap:12px;margin-bottom:16px}.sc-head h1{font-size:22px;flex:1}.sc-head button{min-height:42px;color:var(--indigo,#5055B1)}',
    '.sc-intro,.sc-filter,.sc-card,.sc-home{border:1px solid var(--line,#dfe3eb);border-radius:12px;padding:14px;margin:0 0 12px;background:white}',
    '.sc-intro{background:#f3f2fc}.sc-intro p,.sc-card p,.sc-home p,.sc-ref small{color:#586174;font-size:13px;line-height:1.5}',
    '.sc-filter{background:#f8f8fc}.sc-field{display:flex;flex-direction:column;gap:5px;font-size:12px;font-weight:650;color:#444b62;min-width:0}',
    '.sc-field input,.sc-field select{width:100%;min-width:0;min-height:42px;border:1px solid #cdd1de;border-radius:8px;background:white;padding:8px;color:#171b2b;font:inherit;font-size:14px}',
    '.sc-fields{display:grid;grid-template-columns:repeat(2,minmax(0,1fr));gap:10px;margin:12px 0}',
    '.sc-actions,.sc-tags{display:flex;flex-wrap:wrap;gap:7px;align-items:center}.sc-actions{margin-top:12px}.sc-tags{margin-bottom:7px}',
    '.sc-tags span{font-size:11px;color:#45408d;background:#efedff;padding:4px 8px;border-radius:12px;font-weight:650}',
    '.sc-card h2,.sc-home b{font-size:17px;line-height:1.35;overflow-wrap:anywhere}.sc-card p{margin-top:6px}.sc-card .sc-title{font-size:21px}',
    '.sc-btn{display:inline-flex;align-items:center;justify-content:center;min-height:40px;border:1px solid #cccde0;color:#45408d;border-radius:8px;padding:7px 12px;font-size:14px;font-weight:650;background:white;text-decoration:none}',
    '.sc-btn.solid{background:#5055B1;color:white;border-color:#5055B1}.sc-btn.wide{width:100%;margin-bottom:12px}',
    '.sc-count,.sc-empty{font-size:14px;color:#454d61;margin:14px 0}.sc-weeks{padding-left:0;list-style:none}.sc-weeks li,.sc-ref{padding:10px 0;border-bottom:1px solid #e3e5ed}',
    '.sc-weeks b{display:inline-block;margin-right:6px;color:#5055B1}.sc-ref a{color:#5055B1;text-decoration:underline}.sc-ref:last-child{border:0}',
    '.kb-week-meta{display:block;margin-top:6px;color:#586174;font-size:12px;line-height:1.55}.kb-profile-rule{font-size:13px;color:#454d61;margin:0 0 10px}.kb-goal-compare{display:grid;grid-template-columns:repeat(2,minmax(0,1fr));gap:12px}.kb-goal-compare>section{min-width:0;border-top:2px solid #5055B1;padding-top:10px}.kb-goal-compare h3{font-size:17px}.kb-goal-compare p{font-size:13px;color:#586174}.kb-academy-group summary{display:flex;justify-content:space-between;gap:12px;cursor:pointer;min-height:44px;align-items:center}.kb-academy-group summary span{color:#586174;font-size:13px}@media(max-width:370px){.kb-goal-compare{grid-template-columns:1fr}}'
  ].join('');
  document.head.appendChild(style);
  addEventListener('hashchange',()=>{if(!['academies','academy-detail'].includes(currentMobileRoute()))clearPick()});
  window.SSAMCourseCatalog={
    missionPicks:()=>picksFor(profile).map(c=>c.id),
    missionCover:id=>lookup.has(id)?courseThumb(lookup.get(id)):'',
    missionProgress:(id,week,day,done)=>{
      const m=mine[id]; if(!m)return;
      dailyPlan(id);
      const d=m.days.find(x=>x.id==='day-'+(week*7+day+1));
      if(d)updateDay(id,d.id,{...d,done});
    },findSubject:subject=>enter({subject}),openById,startCourse,list,detail,home,hub,rail,daily,shelf,searchBlock,goalComparison,bookMatchesProfile,eligible,durationWeeks,weekly,weekDetails,courseInfo,myCourses,dailyPlan,updateDay,ensureMine,startMissionPick,clearPick,docs:docs.length,homeCard,featuredId:(p,s)=>featured(p,s)?.id||'',profileSubject,profileOptions,count:courses.length,sourceCount:SOURCES.length,
    coveredSources:new Set(courses.flatMap(c=>c.sources)).size};
  if(currentMobileRoute()==='my-class')renderClass();
})();
