# 마을과 화면의 그림을 만드는 도구

게임의 시설 97가지, 바닥, 계단, 탑, 지붕과 앱 화면의 그림을 블렌더(`pip install bpy`)로 구워 낸다.

| 폴더 | 하는 일 |
|---|---|
| `bl` | 재질과 부품 (종이, 나무, 양철, 천, 불빛). `tex.py`, `tex2.py`를 돌리면 `bl/t`에 결 그림이 생긴다 |
| `paper` | **지금 게임이 쓰는 종이공예 조각과 배경.** `bakeall.sh "1 2 3 4 5 6 7 8"`(색 여덟 가지로 굽기) → `mkback.py 번호`(뒤 배경) → `pack2.py ../app/src/main/assets/village`(공통 `art.js`와 마을마다의 `art0~7.js`) |
| `toy` | **나무 장난감 마을(1번).** 색만이 아니라 모양까지 새로 지은 첫 마을이다. 다른 마을을 만드는 법은 `toy/METHOD.md` |
| `bake` | 예전 나무 조각 (`paper`가 시설 모양을 여기서 가져다 쓴다): `bake.py`(시설), `pieces.py`(바닥과 지붕), `back.py 번호`(마을 배경) → `pack.py ../app/src/main/assets/village/art.js` |
| `scn` | 앱 화면 그림: `hi.sh` → `webp.py` |

스크립트는 `/tmp/w/bl`, `/tmp/w/bake`, `/tmp/w/diy`(`paper`), `/tmp/w/scn`에 있다고 보고 쓴다. 다른 곳에 두면 `ln -s`로 이어 준다.
`bake/list.json`은 새 그림으로 바꾸기 전 `screen.js`의 도형 목록이다. 캐릭터 다섯의 원본 그림은 저장소에 넣지 않았다.
