# SSAI 1차 화면

기준은 쌤 배포 브랜치의 `6bfd677d5e8ffdbde6e69936e84e4f5148182d5a`입니다. 같은 home-review 안에서 기존 쌤은 기본 진입을 유지합니다. `home-review/index.html?ssai=1` 또는 `home-review/ssai/index.html`로 SSAI를 엽니다. 쌤용 Pages 워크플로는 변경하지 않습니다.

## 실행과 검사

저장소 루트에서 `python3 -m http.server 8080 --directory tools/education-ssam-a2ui/home-review` 실행 후 [SSAI](http://localhost:8080/ssai/)를 엽니다. 동작 검사는 `node tools/education-ssam-a2ui/home-review/ssai/smoke.cjs`로 실행합니다. Node 검사는 폼 처리와 경로 전환을 검사하며 기기 렌더링을 검증하지 않습니다.

## 기존 화면 대응표

| 쌤 원본 | 1차 화면 | 연결 방식 |
|---|---|---|
| index.html의 추천 띠, 배너, 바로가기 | 홈 | 같은 DOM 클래스와 mobile-store.css, 분야별 업무 24개 |
| learning.js의 이어서 학습과 나의 수업 | 맡긴 일, 승인 대기 | learning.css의 learn-home과 업무 기록 |
| 하단 1:1 쌤 | SSAI | 기존 마스코트 SVG, 1:1 쌤으로 바로 이동 |
| weekly/app.js의 함께 목록, 선택 탭 | 나의 ARS | weekly/main-theme.css, 채널과 번호별 첫 응답 |
| weekly/mission.js의 현황, 승인, 기록 | 나의 AI 상담 | 상담사, 방문자 미리보기, 참여 모드와 기록 |
| together-qr.js | 상담사 전용 주소 예시 | 같은 StudyQR 생성기 |
| 전체 메뉴와 프로필 | 설정 | 13개 분류와 역할별 앱 통제 체험 |

## 검토 순서

1. 홈의 추천 배너, 인기 요청, 업무 목록과 맡긴 일에서 대화를 선택해 1:1 쌤이 열리는지 확인합니다.
2. 나의 AI 상담에서 상담사를 만들고 나의 ARS의 보이는 ARS에서 표시합니다.
3. 나의 ARS에서 수신 시험을 열고 2번, 초대 링크 열기, 상담사 선택 순서로 이동합니다.
4. 방문자 화면의 상담 시작은 1:1 쌤으로 이동합니다. 별도로 본인 연결을 요청할 수 있습니다. 시험을 종료하고 현황에서 직접 응대, 공동 참여, AI 복귀를 확인합니다.
5. 설정에서 나의 앱으로 이동해 복수 차단을 적용합니다. 역할을 바꾸면 각 역할의 권한만 보입니다.

## 범위

한 브라우저 안에서 처리하는 체험판입니다. 교육용 ssam 저장 키를 읽거나 쓰지 않습니다. ssai.review.v1에 가상 자료와 입력한 예시를 저장합니다. 민감한 정보는 입력하지 마세요. 설정 하단에서 초기화할 수 있습니다.

대화는 쌤에서 쓰는 [기존 대화창](https://lyonbegin.github.io/hitel-room/education/intelligent-ui/?ssam=1)으로 바로 연결합니다. 사진 첨부는 같은 화면의 `&photo=1`을 사용합니다. SSAI에서 대화를 생성하거나 내용·검색어·자료를 자동 전송하지 않습니다. 업무 검색은 일치 항목을 표시하고, 일치 항목이 없거나 직접 부탁하기를 선택하면 대화창을 엽니다. 기존 `#chat`과 `#job/0` 링크도 지원합니다.

인기 요청은 예시입니다. 실제 통화·SNS, 기기 앱 제어, 승인 실행, 링크 인증과 WebRTC는 연결 전입니다. 방문자 전환은 같은 브라우저의 운영자 미리보기이며 외부 고객용 접근 제어를 제공하지 않습니다. 전용 URL과 QR은 테스트 전용입니다. 새 서버를 연결하기 전 운영용 링크로 공유하지 마세요.
