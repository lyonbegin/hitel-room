# 이어지는 공간 (Gemma 4 마을)

몬들이 무엇을 할지를 전부 이 컴퓨터의 Gemma 4가 생각합니다. 정해진 규칙으로 행동을 고르는 코드는 없습니다.
AI가 꺼지면 마을도 멈춥니다.

## 켜는 법

1. 파이썬 3.10 이상을 설치합니다. (python.org, 윈도우는 설치할 때 "Add to PATH"를 켭니다)
2. ollama.com 에서 Ollama를 설치합니다.
3. 터미널(윈도우는 명령 프롬프트)에서 Gemma 4를 받습니다.

       ollama pull gemma4:e2b

4. 이 폴더에서 켭니다. 따로 설치할 파이썬 부품은 없습니다.

       python server.py

   맥은 `python3 server.py` 입니다. 브라우저에 http://localhost:8800 이 열립니다.
5. 아래의 **몬**을 누르고, 몬을 골라 **마을에 보내기**를 누릅니다. 이때 그 몬의 두뇌가 하나 만들어집니다.

처음에는 한두 명만 보내 보세요. 몬이 늘수록 생각할 것이 많아져 느려집니다.

| 하고 싶은 것 | 방법 |
|---|---|
| 끄기 | Ctrl+C |
| 이어서 켜기 | `python server.py` (끈 주의 처음부터 이어집니다) |
| 새 마을 | `python server.py --new` |
| 같은 와이파이의 휴대폰에서 보기 | `python server.py --lan` |
| 더 큰 Gemma 4 | `ollama pull gemma4:e4b` 한 뒤 소식, 설정에서 고르기 |

## 정말 AI로만 도는지 확인하는 법

- 터미널에 Gemma를 부를 때마다 한 줄씩 찍힙니다.
- 몬을 누르고 **이 행동을 정한 AI 원문 보기**: Gemma에게 보낸 글과 받은 글이 그대로 나옵니다.
- **소식, 원본 비교**: Agentopia 파일이 GitHub 원본과 같은지 하나씩 잽니다.
- Ollama를 꺼 보세요. 마을이 그 자리에서 멈춥니다.

## 폴더

- `agentopia/` 두뇌. github.com/Neph0s/Agentopia 원본 그대로
- `space/` 두뇌와 몸을 잇는 부분, Gemma 연결, 웹서버
- `civsim/` 몸(걷기, 캐기, 짓기). Cameron Parker의 civsim을 땅까지 지을 수 있게 고친 것
- `shims/` 원본이 찾는 외부 부품을 대신하는 작은 파일. `openai`라는 이름이지만 이 컴퓨터의 Gemma만 부릅니다
- `web/` 화면
- `runs/` 마을 기록. `calls.jsonl`에 AI와 주고받은 글이 모두 있습니다
