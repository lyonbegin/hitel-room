# 이어지는 공간 AI (안드로이드)
몬들이 무엇을 할지를 전부 폰 안의 Gemma 4가 생각하는 마을. 인터넷은 Gemma 4를 처음 받을 때만 쓴다.
- `village/` 파이썬 프로그램 전체. 컴퓨터에서도 `python server.py`로 똑같이 돈다. 앱은 이것을 그대로 품는다.
  - `village/agentopia/` 두뇌. github.com/Neph0s/Agentopia (MIT) 원본 그대로
  - `village/civsim/` 몸. Cameron Parker의 civsim (MIT)을 땅까지 지을 수 있게 고친 것
- `Gemma.java` Gemma 4 받기와 깨우기, `Think.kt` 묻기, `Village.kt` 앱을 내려도 도는 서비스, `MainActivity.java` 화면
- `ci/try.sh` 가상 폰에서 진짜 Gemma 4로 시험
