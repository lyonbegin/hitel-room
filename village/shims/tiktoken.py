"""토큰 수 어림. 원본은 인터넷에서 표를 내려받아 세지만, 여기서는 Gemma가 알려 준 진짜 수를 따로 적는다."""
class _E:
    def encode(self, s, **k):
        n = sum(1 if ord(c) > 0x2E80 else .27 for c in s)
        return range(int(n) + 1)


def get_encoding(name):
    return _E()
