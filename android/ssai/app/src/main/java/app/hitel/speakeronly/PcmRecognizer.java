package app.hitel.speakeronly;

import android.content.Context;
import java.io.IOException;

/**
 * Turns 16 kHz mono PCM16 into text. Everything before this point (finding, following and decoding the
 * recording) does not depend on the engine: to change the engine, write another implementation and return it here.
 */
interface PcmRecognizer {
  interface Listener {
    void status(String message);
    void caption(String committedAndPartial, boolean finalSegment);
  }
  static PcmRecognizer create(Context context,TraceJournal journal,Listener listener){
    if(RecordingStt.cloudHint!=null)return new CloudStt(context,journal,listener,RecordingStt.cloudHint);
    return new DirectPcmKoreanStt(context,journal,listener);
  }
  void start();
  void accept(byte[] pcm)throws IOException;
  /** No more input: recognise what is queued, then return. */
  void finishAndWait();
  void abortForModeSwitch();
  boolean isReady();
  boolean completed();
  Throwable failure();
  long queuedBytes();
  long recognizedSamples();
}
