"""윈도우에는 fcntl이 없어서 같은 일을 하는 자물쇠를 대신 쓴다 (맥과 리눅스에서는 쓰지 않는다)."""
import threading
LOCK_EX, LOCK_UN, LOCK_SH, LOCK_NB = 2, 8, 1, 4
_L = threading.RLock()


def flock(fd, how):
    if how & LOCK_UN:
        _L.release()
    else:
        _L.acquire()
