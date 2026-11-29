#include "ClauseQueue.h"
#include <jni.h>
#include <vector>
#define SESSION(name) Java_com_google_ai_edge_gallery_services_tts_NativeClauseQueue_##name
static ClauseQueue* queue(jlong h) { return reinterpret_cast<ClauseQueue*>(h); }
extern "C" JNIEXPORT jlong JNICALL SESSION(create)(JNIEnv*, jclass) {
  return reinterpret_cast<jlong>(new ClauseQueue());
}
extern "C" JNIEXPORT void JNICALL SESSION(append)(JNIEnv* env, jclass, jlong h, jintArray data) {
  std::vector<jint> chars(env->GetArrayLength(data));
  if (!chars.empty()) env->GetIntArrayRegion(data, 0, chars.size(), chars.data());
  if (!env->ExceptionCheck()) queue(h)->Append({chars.begin(), chars.end()});
}
extern "C" JNIEXPORT jintArray JNICALL SESSION(take)(JNIEnv* env, jclass, jlong h) {
  std::u32string clause;
  if (!queue(h)->Take(&clause)) return nullptr;
  auto result = env->NewIntArray(clause.size());
  if (result) {
    std::vector<jint> chars(clause.begin(), clause.end());
    env->SetIntArrayRegion(result, 0, chars.size(), chars.data());
  }
  return result;
}
extern "C" JNIEXPORT void JNICALL SESSION(finish)(JNIEnv*, jclass, jlong h) { queue(h)->Finish(); }
extern "C" JNIEXPORT void JNICALL SESSION(cancel)(JNIEnv*, jclass, jlong h) { queue(h)->Cancel(); }
extern "C" JNIEXPORT void JNICALL SESSION(release)(JNIEnv*, jclass, jlong h) { delete queue(h); }
