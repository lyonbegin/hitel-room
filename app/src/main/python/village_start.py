"""앱이 처음 부르는 곳. 풀어 둔 프로그램 폴더로 넘어간다."""
import sys


def start(folder, think, token, new):
    if folder not in sys.path:
        sys.path.insert(0, folder)
    from space import phone
    return phone.start(think, token, new)
