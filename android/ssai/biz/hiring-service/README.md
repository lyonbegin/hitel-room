# SSAI 자체 채용 게시·접수 서비스
고용24/민간 채용 사이트 대행이 아니라 사업주별 자체 공개 공고 및 지원 접수 경로입니다.
한 배포 인스턴스는 한 사업주 전용입니다. 공유 다중 테넌트 서비스로 배포하지 않습니다.

## 로컬 검증
`python -m pip install -r requirements.txt`
`python -m unittest -v`

## 배포
Dockerfile 빌드, HTTPS 프록시, 지속 볼륨을 설정하십시오.
- DB_PATH: 서비스 계정만 읽고 쓸 수 있는 지속 볼륨의 SQLite 경로
- PUBLIC_BASE_URL: 공개 HTTPS Origin (경로 없음)
- ADMIN_TOKEN: 충분한 무작위성의 32자 이상 비밀값
- DATA_KEY: Fernet.generate_key()로 생성한 키. 서비스 비밀 설정에서 관리.
- PORT: 플랫폼 제공 HTTP 포트

키는 앱/코드/로그에 내장하지 않습니다. Android의 전용 입력에서 해당 사업주의 서버 주소와 관리자 토큰을 넣습니다.
공개 페이지는 이름·이메일·직무 경험만 받아 동의 버전 및 접수 시각과 함께 저장합니다. 지원자 입력은 Fernet 암호화, 사업주 API만 복호화 제공합니다. 30일 만료 후 삭제, 사업주 즉시 삭제 지원. SQLite/볼륨 백업 및 키 보존, 개인정보 문의·처리 정책은 실제 운영자가 검토해야 합니다. 공개 악용 대응용 추가 네트워크 제한/모니터링, 장애 복구, 접근 권한 운영 검증 없이는 다중 사업주 상용 서비스로 사용하지 마십시오.

## API
- GET /health
- POST /v1/jobs: case_ref별 동일 본문 멱등 게시; 변경은 409
- GET /v1/jobs?case_ref=...: 실제 게시 상태 조회
- GET /jobs/{id}: 공개 공고와 지원 양식
- POST /jobs/{id}/apply: 동의, 일회성 서명 양식 및 중복 대사
- GET /v1/jobs/{id}/applications?case_ref=...&offset=0: 관리자만 50건씩 조회
- POST /v1/jobs/{id}/close?case_ref=...: 신규 접수 마감
- PUT /v1/jobs/{id}/applications/{app_id}/review?case_ref=...: 사업주가 직접 선택한 진행 상태와 면접 일시(KST) 저장, 버전 충돌 검사. 평가·선발 자동화 및 지원자 연락 없음.
- DELETE /v1/jobs/{id}/applications/{app_id}?case_ref=...: 개인정보와 진행 상태 삭제

관리자 API는 Bearer token 필수. 실제 외부 배포·운영 계정 등록은 처리하지 않았습니다. 앱 화면의 실제 게시/마감/삭제는 명시적 사용자 확인을 요구합니다. AI 도구가 지원자를 평가·선발하거나 개인정보를 읽지 않습니다.

진행 상태는 별도의 암호화 레코드로 저장하고 최초 버전 0부터 변경 시 증가합니다. 삭제·만료 시 연결된 상태도 삭제합니다. 서버와 Android를 같은 버전으로 업데이트하십시오. 면접 상태 저장은 지원자에게 통지한 것으로 표시하지 않습니다.

## 면접 안내 SMTP (선택 설정)
서버 환경 변수 SMTP_HOST, SMTP_USER, SMTP_PASSWORD, SMTP_FROM 및 선택 SMTP_PORT(기본 465)를 설정합니다. TLS 인증서를 검증하는 SMTP_SSL만 지원합니다. 설정하지 않으면 이메일 기능은 차단됩니다.
- POST /v1/jobs/{id}/applications/{app_id}/interview-notice?case_ref=...: 현재 저장된 면접 일정·수신 주소·리뷰 버전과 요청값이 일치할 때만 승인된 안내 메일을 보냅니다.
- 면접 상태 저장 자체는 발송하지 않습니다. 지원자별 별도 사용자 확인이 필요합니다.
- 발송 전 DB에 해당 리뷰 버전의 pending 예약을 커밋합니다. 중복 요청은 기존 결과를 반환하며 SMTP 응답 모호·서버 중단 후 자동 재발송하지 않습니다.
- accepted는 SMTP 서버가 접수한 상태로, 수신함 도달·읽음 확인은 아닙니다. 기존 지원서 삭제·만료 시 발송 상태도 삭제됩니다. 이미 발송된 이메일은 회수할 수 없습니다.
- 테스트는 가짜 SMTP 송신기를 사용하며 실제 SMTP 계정이나 실제 이메일 전달은 시험하지 않았습니다.
