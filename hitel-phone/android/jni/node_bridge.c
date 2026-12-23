/* 앱 안에서 Node 를 시작하는 최소 연결부. 표준 라이브러리 없이 빌드한다. */
#include <jni.h>
extern int _ZN4node5StartEiPPc(int argc, char **argv); /* node::Start */

static char buf[8192];
static char *argv_[32];

JNIEXPORT jint JNICALL Java_kr_hitel_phone_NodeBridge_start(JNIEnv *env, jclass cls, jobjectArray args) {
  int n = (*env)->GetArrayLength(env, args), pos = 0;
  if (n > 31) return -1;
  /* libuv 는 인자들이 한 덩어리 메모리에 이어져 있기를 요구한다 */
  for (int i = 0; i < n; i++) {
    jstring s = (jstring)(*env)->GetObjectArrayElement(env, args, i);
    const char *c = (*env)->GetStringUTFChars(env, s, 0);
    argv_[i] = &buf[pos];
    for (int k = 0; ; k++) {
      if (pos >= (int)sizeof buf) return -2;
      buf[pos++] = c[k];
      if (!c[k]) break;
    }
    (*env)->ReleaseStringUTFChars(env, s, c);
  }
  argv_[n] = 0;
  return _ZN4node5StartEiPPc(n, argv_);
}
