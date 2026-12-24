# 내 링크 서버

`hitel-relay`(Railway 함수 하나)에 SSAI 부분을 더한 것입니다. 원래 있던 `/s/`, `/__hitel/` 동작은 그대로입니다.

- `ssai.ts` 링크, 전화 울리기(FCM), 연결 신호, 기록 · `link.html`, `link.js` 손님 화면 · `build.py`가 기존 서버(`face/test/hitel-relay.tsx`)와 묶어 `index.tsx`를 만듭니다.
- `loader.ts` Railway에 올리는 짧은 코드. 정해진 커밋의 `index.tsx`를 받아 SHA-256이 맞을 때만 실행합니다.
- 변수: `FIREBASE_SERVICE_ACCOUNT`(푸시), `SSAI_DATABASE_URL`(Postgres). 값은 Railway에만 둡니다. 표는 `ssai_owners`, `ssai_links`, `ssai_calls`이며 다른 표는 건드리지 않습니다.
- 영상과 소리는 손님과 폰 사이에서만 오갑니다. 직접 닿지 않을 때만 Cloudflare TURN이 암호화된 채로 전달합니다.
- 시험: `./db.sh /tmp/ssaidb 5544 && node test.mjs`(손님 크롬 ↔ 가짜 폰), `emulator.sh`(손님 크롬 ↔ 에뮬레이터의 SSAI, 커밋 메시지에 `[link]`).
- 앱의 `google-services.json`은 공개 저장소에 넣지 않습니다. 주인의 APK를 서명하기 직전에 `assets/`에 넣습니다.
