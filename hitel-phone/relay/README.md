# 하이텔 연결 서버 (Railway)

폰과 브라우저의 최초 연결 정보만 전달합니다. 영상, API, 방 신호는 지나가지 않습니다.

## 올리기
1. 이 폴더를 GitHub 저장소로 올립니다(또는 이 폴더에서 `railway up`).
2. Railway에서 New Project → Deploy from GitHub repo로 고릅니다. 실행 명령은 자동으로 `npm start`입니다.
3. Settings → Networking → Generate Domain으로 주소를 만듭니다. 이 주소를 폰 앱에 입력합니다.
4. 인스턴스는 1개로 둡니다. 연결된 폰 목록을 메모리에 두기 때문입니다.

## 선택: 직접 연결이 안 되는 망을 위한 TURN
Cloudflare 대시보드의 Realtime에서 TURN 키를 만들고 Railway 변수에 넣습니다.

- `CLOUDFLARE_TURN_KEY_ID`
- `CLOUDFLARE_TURN_API_TOKEN`

다른 TURN 서버는 `TURN_URL`, `TURN_USERNAME`, `TURN_CREDENTIAL`을 씁니다.
