# SSAI 수신 경로와 나의 AI 상담

쌤의 home-review와 하단 네 메뉴를 유지한다. 홈과 중앙 SSAI 등 원래 대화 진입점은 쌤 대화창으로 이동한다. 방문자 시험도 이 주소에 상담 내용, 지식, 연락처를 자동 전달하지 않는다.

## 검토

1. 나의 ARS에서 내 휴대전화의 수신 테스트를 연다. 매장 문의, 강남점 예약으로 들어가 문의를 접수한다. 운영자 기록에서 승인 또는 반려한다.
2. 같은 경로로 택배라고 입력하면 별도 상담사 없이 직접 안내한다. 수신 조건 변경에서 부재중을 해제하면 부재 시 대체 처리 설정이 적용된다.
3. 나의 AI 상담에서 상담사를 만든다. 내부 자료와 공개 안내를 구분하고 검색한다. 나의 ARS에 연결에서 여러 경로를 선택한다. 각 경로의 번호를 누르면 이름과 담당 AI를 바꾸거나 하위 그룹을 만들 수 있다.
4. 경로별 공개 범위, 중지, 재개, 보이는 ARS와 공개 메뉴 QR을 점검한다. QR은 이름과 메뉴만 담은 발행 시점의 정적 사본이다. 자료와 이전 기록은 전달하지 않는다. 재발급해도 이전 사본은 변하지 않는다.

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
