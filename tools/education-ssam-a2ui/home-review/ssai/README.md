# SSAI 수신 경로와 나의 AI 상담

쌤의 home-review와 하단 네 메뉴를 유지한다. 홈과 하단 SSAI 메뉴는 같은 OpenUI 대화창을 사용한다. 운영자와 방문자 화면은 별도로 유지한다.

## 교육과 운영 검토

1. 나의 AI 상담 → 오늘에서 AI 만들기를 연다. 업무를 입력하고 제안받은 이름, 질문 순서와 권한을 검토한다. 초안에는 운영 주소와 실제 연결이 없다.
2. 강남점 예약 AI로 연습하기 → 금요일 단체석 예시로 시작 → 오후 5시부터 → 교육 초안에 저장을 누른다. 16시 59분과 17시, 5명과 6명의 응답과 다음 행동을 검토한다. 시험에 실패하면 기존 버전은 유지된다.
3. 자료에서 문서를 등록한다. PDF는 페이지 표시와 텍스트를 추출한다. 줄 단위로 내부 판단, 고객용 설명, 인용, 사용 금지를 선택한다. 미공개 문단이 있으면 원본 전달 권한은 저장되지 않는다. 원본 전송은 지원하지 않는다.
4. 전체 시험 실행 → 변경 사항 검토 → 새 상담부터 적용을 누른다. 적용 후 전용 주소와 ARS 연결이 열린다. 이전 버전은 초안으로 가져와 다시 시험할 수 있다.
5. ARS 수신 시험에서 매장 문의와 강남점 예약을 선택한다. 전달 범위를 정하고 상담을 시작한다. 전용 주소는 매번 새 상담으로 시작한다. 모든 상담은 로컬 연습으로 분류된다. 오늘의 연습 현황 보기에서 처리 대상을 확인할 수 있다.
6. 금요일 17시 6명 예약을 입력하고 동의한다. 운영자 기록에서 승인, 등록, 통보 실패, 통보만 재시도를 차례로 시험한다. 답변 교정은 기본적으로 이번 상담에 적용한다. 다시 쓸 답변은 별도로 교육한다.

## 구현 경계

- academy.js가 문장 패턴, 시간과 인원 조건, 공개 범위, 기대 행동과 버전 전환을 계산한다. 한국어 예시를 위한 규칙 기반 체험이며 임의의 자연어를 이해하거나 파일을 학습하는 모델은 포함하지 않는다.
- studio.js가 운영 화면과 교육·방문자 대화 UI를 제공한다. 홈의 일반 대화와 상담사 운영 기록은 구분한다. 전용 주소는 같은 브라우저의 저장소를 사용하는 화면 시험용이다. 운영자와 방문자에 대한 서버 인증이나 기기 간 동기화는 제공하지 않는다. 공개 QR은 이름과 소개만 담은 고정 안내 카드다.
- 운영 중에는 현재 설정을 유지하고 수정본은 draft에 둔다. 기존 상담은 시작한 버전을 참조한다. 만료일은 한국 날짜로 판정한다. 실제 개인정보는 입력하지 않는다.

## 실행

저장소의 이 디렉터리에서 아래 명령을 실행한다. Python, Node, Chrome, Python Playwright가 필요하다.

```sh
node smoke.cjs
out=/tmp/ssai-check/hitel-room/ssai
python3 build.py "$out"
mkdir -p "$out/pdfjs"
npm pack --ignore-scripts --silent pdfjs-dist@5.6.205 --pack-destination /tmp
tar -xzf /tmp/pdfjs-dist-5.6.205.tgz --strip-components=2 -C "$out/pdfjs" package/build/pdf.min.mjs package/build/pdf.worker.min.mjs
tar -xzf /tmp/pdfjs-dist-5.6.205.tgz --strip-components=1 -C "$out/pdfjs" package/LICENSE
node smoke.cjs "$out/index.html"
python3 -m http.server 8765 --bind 127.0.0.1 --directory /tmp/ssai-check
```

다른 터미널에서 같은 소스 디렉터리의 `python3 browser.py`를 실행한다. 테스트용 PDF는 브라우저에서 메모리로 생성한다. 배포는 ssai-pages-release.yml에서 이전 Pages를 내려받아 ssai 하위만 갱신한 뒤 나머지 파일을 해시로 비교한다.

## 데이터와 범위

- switchboard.js에 수신 경로, 2단계 메뉴, 시간과 요일, 키워드 우선순위, 자료 검색, 연결 규칙이 있다. desk.js와 desk.css가 운영자·방문자 화면을 구성한다.
- 현재 브라우저의 ssai.review.v2에 설정과 기록이 저장된다. 이전 v1은 유지하고 새 저장소에 기존 앱 권한, 맡긴 일과 추가한 상담사 프로필을 가져온다. 이전 번호표와 연결은 자동 공개하지 않는다. 실제 고객 정보나 기밀 자료를 등록하지 않는다.
- PDF.js로 텍스트를 추출한다. 스캔본 OCR과 모델 훈련은 수행하지 않는다. 브라우저 저장 한도를 넘으면 저장하지 않는다.
- 체험 환경은 전화·메신저 수신, SMS, 인증된 초대, 모델·예약 실행, 실시간 미디어 중계에 접속하지 않는다. 음성 입력은 브라우저 지원 및 사용자의 별도 동의가 필요하다. 본인 연결, 승인, 응대 담당 변경은 이 브라우저의 업무 기록으로만 처리된다.

## 통합 홈 사용과 검증

홈에서 배너, 통합 검색, 분야, 업무, 연락처, AI 상담사, ARS, 최근 대화를 선택하면 모두 하단 SSAI와 같은 chat/?ssam=1 화면을 연다. URL에는 대화 식별자나 사진·음성 모드만 담는다. 이전 request, job, place 링크도 대화로 연결한다.

- dialogue.js는 선택한 내용을 첫 메시지로 저장하고, 다시 열 때 같은 대화와 진행 상태를 불러온다. 홈으로 돌아올 때 계속 확인 중인 예시 공고를 다시 비교한다.
- services.tsx는 같은 OpenUI 대화 목록에 비교 카드, 공식 안내, 전화 걸기, 상담사와 ARS 선택지를 표시한다. 실제로 전화 앱을 열려면 전화 걸기를 누른다. 외부 검색은 해당 링크를 누를 때만 검색어를 전달한다.
- 공고·호출·주문·예약은 예시다. 공개 상담사와 ARS도 현재 브라우저의 공개 설정을 따른다. 담당자에게 요청을 접수하는 체험은 동의 시에만 이 기기의 상담 기록을 만든다. 기기 앱 자동 설치, 제어, 백그라운드 조회, 외부 대리 통화와 결제는 지원하지 않는다.
- 기존 OpenUI의 사진·일반 대화 전송은 사용자가 직접 보내고 개인 AI 연결이 설정되어 있을 때만 동작한다. 이때 현재 대화가 모델에 전달될 수 있다. 홈에서 이전 대화를 여는 동작은 모델을 호출하지 않는다. 공개 연락처는 [강서구청](https://www.gangseo.seoul.kr/index)과 [이대서울병원](https://seoul.eumc.ac.kr/guide/reservationInfo.do)의 안내를 사용한다.
- 기존 SSAM의 Lesson, TutorComposer, OpenUI 화면과 전송 코드를 배포 작업에서 별도로 빌드한다. 원본 쌤 앱의 대화 내역과 수업 자료는 가져오지 않는다. 개인 대화 저장소는 ssai-chat:v2, 임시 작성 내용은 ssai:draft를 사용한다.

## 대화창 빌드 및 검증

배포와 같은 전체 미리보기를 위해 위 서버를 시작하기 전에 다음 명령을 실행한다. UPSTREAM은 thesysdev/open-intelligent-ui의 068982d3135664386641faab7f2c31feebb1969f 임시 체크아웃이다. 이 경로의 소스 일부가 빌드 중 변경된다. OFFICIAL은 hitel-room 커밋 b8ef95d12ed84d449698a9ade843adabf89a468b의 tools/education-photo-openui/official 경로다. 기존 Pages의 education 디렉터리도 같은 서버에 둔다.

```sh
(cd "$UPSTREAM" && npm ci --ignore-scripts --no-audit --no-fund)
python3 build_chat.py "$UPSTREAM" "$OFFICIAL" "$out/chat"
```

서버를 시작한 뒤 python3 home_browser.py와 python3 browser.py를 실행한다. 전자는 실제 OpenUI에서 배너와 새 대화, 이어서 대화, 승인과 취소, 검색 및 사진 입력을 검사한다. 후자는 기존 ARS와 상담사 관리 기능을 검사한다.
