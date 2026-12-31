# 마을과 화면의 그림을 만드는 도구

몬마을의 게임 화면은 `../craft.js`와 `../screen.js`에서 시설과 배경을 실시간 3D로 그린다. 아래의 블렌더 도구와 `bake/list.json`은 원본 형태를 확인하는 자료다. 몬은 `mons.webp`에 8열 × 12행으로 담는다. 각 4행은 차례대로 대기, 이동, 작업이다. `node build.mjs`는 Android에서 쓸 텍스처와 화면을 묶는다.

게임의 시설 97가지, 바닥, 계단, 탑, 지붕과 앱 화면의 그림을 블렌더(`pip install bpy`)로 구워 낸다.

| 폴더 | 하는 일 |
|---|---|
| `bl` | 재질과 부품 (종이, 나무, 양철, 천, 불빛). `tex.py`, `tex2.py`를 돌리면 `bl/t`에 결 그림이 생긴다 |
| `paper` | 구버전 종이공예 조각과 배경. `bakeall.sh "1 2 3 4 5 6 7 8"`(색 여덟 가지로 굽기) → `mkback.py 번호`(뒤 배경) → `pack2.py ../app/src/main/assets/village`(공통 `art.js`와 마을마다의 `art0~7.js`) |
| `bake` | 예전 나무 조각 (`paper`가 시설 모양을 여기서 가져다 쓴다): `bake.py`(시설), `pieces.py`(바닥과 지붕), `back.py 번호`(마을 배경) → `pack.py ../app/src/main/assets/village/art.js` |
| `scn` | 앱 화면 그림: `hi.sh` → `webp.py` |

스크립트는 `/tmp/w/bl`, `/tmp/w/bake`, `/tmp/w/diy`(`paper`), `/tmp/w/scn`에 있다고 보고 쓴다. 다른 곳에 두면 `ln -s`로 이어 준다.
`bake/list.json`은 새 그림으로 바꾸기 전 `screen.js`의 도형 목록이다. 캐릭터 다섯의 원본 그림은 저장소에 넣지 않았다.
