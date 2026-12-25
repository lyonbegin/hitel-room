# 내 링크 서버

| 서버 | 프로젝트 | 하는 일 |
|---|---|---|
| `ssai` (`server.tsx`) | thriving-education | 링크, 손님 화면, 전화 신호, 기록. DB는 같은 프로젝트의 `pgvector` |
| `hitel-relay` (`relay.tsx`) | HITEL-ROOM | 원래 하던 방 연결과 TURN 그대로 + Firebase 푸시 보내기 |

- `ssai.ts`, `server.template.ts`, `link.html`, `link.js` → `server.tsx`. `push.ts` + `face/test/hitel-relay.tsx` → `relay.tsx`. `python3 build.py`가 만든다.
- `loader.ts`: Railway에 올리는 짧은 코드. 정해진 커밋의 파일을 받아 SHA-256이 맞을 때만 실행한다.
- `ssai`의 변수: `SSAI_DATABASE_URL=${{pgvector.DATABASE_URL}}`(같은 프로젝트 안의 참조). `hitel-relay`의 변수: `FIREBASE_SERVICE_ACCOUNT`, Cloudflare TURN.
- 두 서버는 비밀을 나눠 갖지 않는다. `ssai`가 처음 켜질 때 Ed25519 열쇠를 만들어 DB에 두고 푸시 부탁에 서명한다. `hitel-relay`는 `/ssai/key`의 공개 열쇠로 확인한다.
- 홈: `home.ts`. `GET /ssai/home`은 `ssai_home`(칸, 순서, 기간, 내용), `ssai_skills`(할 일, 앱, 공유 여부), `ssai_apps`를 합쳐 준다. 첫 내용은 `app/src/main/assets/home.json`이고 표가 비어 있을 때만 들어간다. 그 뒤에는 DB가 기준이다. `GET /ssai/skills/{id}`는 `shared='shared'`인 스킬의 SKILL.md.
- 표: `ssai_owners`, `ssai_links`, `ssai_calls`, `ssai_server`, `ssai_apps`, `ssai_skills`, `ssai_home`. 다른 표는 건드리지 않는다.
- 영상과 소리는 손님과 폰 사이에서만 오간다. 직접 닿지 않을 때만 Cloudflare TURN이 암호화된 채로 전달한다.
- 시험: `./db.sh /tmp/ssaidb 5544 && node test.mjs`, 에뮬레이터는 커밋 메시지에 `[link]`.
- 앱의 `google-services.json`은 공개 저장소에 넣지 않는다. 주인의 APK를 서명하기 직전에 `assets/`에 넣는다.

## 관리 화면

서버 주소의 `/admin`. 코드는 `manage.ts`(API)와 `admin/`(화면), 시험은 `manage-test.mjs`.

- 고객: 계정, 기기, 문의 / 앱: 홈 화면, 스킬, 스킬 심사, 추천 크루 / 운영: 앱 버전과 기능, 공지사항, 앱 오류 / 시스템: 관리자(보기·편집·소유자), 작업 이력
- 아이디와 비밀번호가 없다. 들어와 있는 관리자가 없으면 서버가 켜질 때 로그에 여는 주소(`/admin#in=...`, 하루, 다섯 번)를 적는다. 한 번 열면 그 브라우저에서 1년 동안 바로 열린다.
- 관리자는 앱 계정으로 정하고, 그 사람의 앱 메뉴 › 관리 서버가 한 번짜리 주소로 연다.
- 폰의 비밀값이 기기 번호다. 로그인하면 그 기기가 계정에 붙고, 정지·로그아웃하면 떨어진다. 앱에는 서버 열쇠가 없다. 구글 로그인은 구글의 공개 열쇠로 확인하고, 우리 Firebase 프로젝트의 앱이 그 폰에서 받은 것만 받는다.
- 공유 신청한 스킬은 기계 검사(전화번호·이메일, 은행·결제 앱)와 관리자 확인을 거쳐야 내려간다.
