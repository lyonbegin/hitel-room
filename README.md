# 이어지는 공간 (안드로이드)
몬들이 폰 안의 Gemma 4로 스스로 판단하며 마을을 키우는 게임. 게임 화면은 앱 안의 웹 화면이고, 인터넷은 Gemma를 처음 받을 때만 쓴다.
- `app/src/main/assets/index.html` 게임. `App.ask`로 묻고 `window.gemma`로 답을 받는다.
- `Gemma.java` LiteRT-LM으로 Gemma 4 E2B를 받고, 깨우고, 묻는다.
