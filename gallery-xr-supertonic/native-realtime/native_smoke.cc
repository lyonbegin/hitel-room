#include <chrono>
#include <cmath>
#include <cstdio>
#include <string>
#include <vector>
#include "sherpa-onnx/c-api/c-api.h"
using Clock = std::chrono::steady_clock;
struct State { int calls=0; int64_t samples=0; double energy=0; bool stop=false; double first=0; Clock::time_point start; };
int32_t cb(const float *s,int32_t n,float p,void *arg) {
  auto &v=*static_cast<State*>(arg);
  if (!v.calls) v.first=std::chrono::duration<double,std::milli>(Clock::now()-v.start).count();
  ++v.calls; v.samples+=n;
  for(int i=0;i<n;++i) { if(!std::isfinite(s[i])) return 0; v.energy+=double(s[i])*s[i]; }
  std::printf("CALLBACK calls=%d samples=%d progress=%f first_ms=%.3f\n",v.calls,n,p,v.first);
  return v.stop?0:1;
}
int main(int argc,char **argv) {
  if(argc!=2) return 2;
  std::string dir=argv[1];
  std::vector<std::string> p;
  for(auto f:{"duration_predictor.int8.onnx","text_encoder.int8.onnx","vector_estimator.int8.onnx","vocoder.int8.onnx","tts.json","unicode_indexer.bin","voice.bin"}) p.push_back(dir+"/"+f);
  SherpaOnnxOfflineTtsConfig c{};
  c.model.num_threads=2; c.model.provider="cpu"; c.max_num_sentences=1; c.silence_scale=0.2f;
  c.model.supertonic={p[0].c_str(),p[1].c_str(),p[2].c_str(),p[3].c_str(),p[4].c_str(),p[5].c_str(),p[6].c_str()};
  auto *tts=SherpaOnnxCreateOfflineTts(&c); if(!tts) return 3;
  SherpaOnnxGenerationConfig g{}; g.speed=1; g.num_steps=8; g.silence_scale=0.2f;
  const char *word="안녕하세요";
  const char *long_text="안녕하세요. 오늘은 날씨가 좋습니다. 지금부터 한국어 음성 합성의 실시간 동작을 확인하겠습니다. 여러 문장을 순서대로 생성하며 첫 번째 음성이 준비되면 바로 전달합니다. 다음 구간도 계속 합성합니다. 감사합니다.";
  auto run=[&](const char *txt,const char *extra,bool stop,int min_calls) {
    g.extra=extra; State s; s.stop=stop; s.start=Clock::now();
    auto *a=SherpaOnnxOfflineTtsGenerateWithConfig(tts,txt,&g,cb,&s);
    bool ok=a && s.calls>=min_calls && s.samples>0 && s.energy>0 && (!stop || s.calls==1) && a->n>=s.samples;
    std::printf("RESULT stop=%d calls=%d first_ms=%.3f returned=%d callback_samples=%lld rms=%f ok=%d\n",stop,s.calls,s.first,a?a->n:0,(long long)s.samples,s.samples?std::sqrt(s.energy/s.samples):0,ok);
    if(a) SherpaOnnxDestroyOfflineTtsGeneratedAudio(a);
    return ok;
  };
  bool ok=run(word,R"({"lang":"na","seed":42,"realtime":0})",false,1);
  ok=run(word,R"({"lang":"na","seed":42})",false,1)&&ok;
  ok=run(long_text,R"({"lang":"na","seed":42,"max_len":24})",false,2)&&ok;
  ok=run(long_text,R"({"lang":"na","seed":42,"max_len":24})",true,1)&&ok;
  SherpaOnnxDestroyOfflineTts(tts); if(ok) puts("HITEL_NATIVE_RT_SMOKE_PASS"); return ok?0:4;
}
