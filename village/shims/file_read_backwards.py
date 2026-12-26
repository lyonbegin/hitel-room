"""글 파일을 뒤에서부터 한 줄씩 읽는다 (원본이 쓰는 같은 이름의 라이브러리 대신)."""
class FileReadBackwards:
    def __init__(self, path, encoding="utf-8"):
        self.path, self.enc = path, encoding

    def __enter__(self):
        self.f = open(self.path, "rb")
        return self

    def __exit__(self, *a):
        self.f.close()

    def __iter__(self):
        f = self.f
        f.seek(0, 2)
        at, tail = f.tell(), b""
        while at > 0:
            n = min(65536, at)
            at -= n
            f.seek(at)
            parts = (f.read(n) + tail).split(b"\n")
            tail = parts[0]
            for b in reversed(parts[1:]):
                yield b.rstrip(b"\r").decode(self.enc)
        yield tail.rstrip(b"\r").decode(self.enc)
