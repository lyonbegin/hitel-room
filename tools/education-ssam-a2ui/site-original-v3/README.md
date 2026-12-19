# SSAM · 함께 공부방과 용돈미션 원본 (v3)

- 원본 배포: https://ssam-together-weekly-h2.sproutingcoin33.chatgpt.site
- 검증된 배포 버전: 3
- 원본 커밋: `c59f27930393d51d13701ced1d62a3d203ebd6fd`
- `.openai/hosting.json` 및 `dist/` 안의 7개 원본 파일은 해당 커밋에서 그대로 추출함.

## 실행

이 디렉터리에서 `python3 -m http.server 8080 --directory dist` 실행 후 `http://localhost:8080`에 접속합니다. 함께 공부방은 `http://localhost:8080/#together` 경로로 열 수 있습니다.

별도 npm 설치, React/TypeScript 빌드, API 키가 필요하지 않은 정적 HTML/CSS/JavaScript 목업입니다. 원본의 그림과 아이콘은 코드 내 SVG로 구현되어 있으며, 외부 이미지·웹폰트 의존성은 발견되지 않았습니다.

현재 실제 결제, 서버 인증, 보호자 기기 간 동기화 및 실시간 메시지는 연결되어 있지 않습니다. 브라우저 저장소에 기록합니다. `.openai/hosting.json`은 원본 Sites용 설정이며 GitHub Pages에 배포할 때 필요하지 않습니다. 새 배포 사이트에 원본 프로젝트 ID를 재사용하지 마세요.

기존 SSAM의 `home-review` 및 1:1 쌤 통합 작업은 이 원본 보관 디렉터리와 독립적입니다.
