"""Agentopia가 부르는 openai 라이브러리 자리. 인터넷 대신 이 컴퓨터의 Gemma 4로 보낸다 (space/llm.py)."""
import json

GEMMA = None                                    # brain.py가 넣어 준다


class _O:
    def __init__(self, **k):
        self.__dict__.update(k)

    def to_dict(self):
        return {k: v for k, v in self.__dict__.items()}


class OpenAI:
    def __init__(self, base_url=None, api_key=None, **k):
        self.chat = _O(completions=_O(create=self._create))

    def with_options(self, **k):
        return self

    def _create(self, model=None, messages=None, max_tokens=2048, temperature=.7, tools=None, tool_choice=None, **k):
        r = GEMMA.chat(messages, tools, temperature, max_tokens)
        calls = [_O(id=t["id"], type="function", function=_O(name=t["name"], arguments=json.dumps(t["arguments"], ensure_ascii=False))) for t in r["tool_calls"]]
        return _O(choices=[_O(finish_reason=r["finish"], message=_O(role="assistant", content=r["content"], tool_calls=calls or None, reasoning=r.get("thinking")))])


class AzureOpenAI(OpenAI):
    pass
