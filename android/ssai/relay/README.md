# 내 링크 서버

| 서버 | 프로젝트 | 하는 일 |
|---|---|---|
| `ssai` (`server.tsx`) | thriving-education | 링크, 손님 화면, 전화 신호, 기록. DB는 같은 프로젝트의 `pgvector` |
| `hitel-relay` (`relay.tsx`) | HITEL-ROOM | 원래 하던 방 연결과 TURN 그대로 + Firebase 푸시 보내기 |

- `ssai.ts`, `server.template.ts`, `link.html`, `link.js` → `server.tsx`. `push.ts` + `face/test/hitel-relay.tsx` → `relay.tsx`. `python3 build.py`가 만든다.
- `loader.ts`: Railway에 올리는 짧은 코드. 정해진 커밋의 파일을 받아 SHA-256이 맞을 때만 실행한다.
- `ssai`의 변수: `SSAI_DATABASE_URL=${{pgvector.DATABASE_URL}}`(같은 프로젝트 안의 참조). `hitel-relay`의 변수: `FIREBASE_SERVICE_ACCOUNT`, Cloudflare TURN.
- 두 서버는 비밀을 나눠 갖지 않는다. `ssai`가 처음 켜질 때 Ed25519 열쇠를 만들어 DB에 두고 푸시 부탁에 서명한다. `hitel-relay`는 `/ssai/key`의 공개 열쇠로 확인한다.
- 표: `ssai_owners`, `ssai_links`, `ssai_calls`, `ssai_server`. 다른 표는 건드리지 않는다.
- 영상과 소리는 손님과 폰 사이에서만 오간다. 직접 닿지 않을 때만 Cloudflare TURN이 암호화된 채로 전달한다.
- 시험: `./db.sh /tmp/ssaidb 5544 && node test.mjs`, 에뮬레이터는 커밋 메시지에 `[link]`.
- 앱의 `google-services.json`은 공개 저장소에 넣지 않는다. 주인의 APK를 서명하기 직전에 `assets/`에 넣는다.
