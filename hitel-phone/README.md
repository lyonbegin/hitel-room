# 하이텔 방: 안드로이드 폰 서버

| 폴더 | 내용 |
|---|---|
| `server/` | 기존 Fly 서버. `src/mediasoup/pion.ts`가 mediasoup 자리를 대신하고 나머지는 거의 그대로 |
| `web/` | 기존 hitel-room 웹. `lib/localRooms.ts`가 외부 SDK 자리를 대신함 |
| `engine/` | Pion 영상 엔진과 직접 연결 통로(Go) |
| `relay/` | Railway에 올리는 최초 연결 서버 |
| `relay-function/` | 지금 Railway HITEL-ROOM 의 hitel-relay 에 올라가 있는 코드(index.tsx). relay/public 을 고친 뒤 build.py 로 만든다 |
| `android/` | 앱. 기존 서버는 앱 안의 Node 18로, 엔진은 자식 프로세스로 실행 |
| `test/` | 크롬으로 하는 기능 시험(`full.mjs`)과 가상 공유기 시험(`nat.sh`) |

## 빌드 (우분투 24.04)
    apt install aapt apksigner zipalign dalvik-exchange libandroid-23-java clang lld openjdk-21-jdk golang zip
    (cd server && npm install --ignore-scripts && npm run bundle)
    (cd web && npm install)
    ./build-engine.sh
    android/build.sh        # build/HitelRoomServer.apk

`android/hitel.keystore`는 앱 서명 키입니다. 같은 키로 서명해야 덮어쓰기 업데이트가 되니 보관하고, 공개 저장소에 올리지 마세요.

## 알아둘 점
- 방 목록은 폰 메모리에 있어 앱을 끄면 사라집니다.
- 사용자 ID는 처음 쓴 브라우저에 묶입니다. 비밀번호 로그인은 아닙니다.
- libnode가 4KB 페이지용이라 16KB 페이지로 동작하는 기기에서는 실행되지 않을 수 있습니다.
- 가면 영상은 기존처럼 외부 CDN(unpkg, jsdelivr)에서 얼굴 추적 파일을 받습니다.

## 어디서 가져왔나
- `server/`: lyonbegin/hitel-fly-webrtc-new-server-backup, main, fc2548d 의 source/
- `web/`: lyonbegin/hitel-room, feature/hitel-room-public-production-20261103, 3a805c3
- `web/public/sdk/`: lyonbegin/video-town-front, d67601e 를 빌드한 것

## 이 저장소에 없는 것
- 앱 서명 키 `android/hitel.keystore`는 공개 저장소라 넣지 않았습니다. 보관해 둔 `hitel-phone-source-1.6.zip`에서 꺼내 같은 자리에 두세요. 없으면 `android/build.sh`가 새 키를 만드는데, 그 APK는 기존 앱 위에 덮어 설치되지 않습니다.
- 설치용 APK는 `releases/`에 있습니다.
