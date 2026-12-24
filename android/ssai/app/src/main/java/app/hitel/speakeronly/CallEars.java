package app.hitel.speakeronly;

import java.util.List;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

/** Hears one person of a video call: sound in, finished sentences out. */
public final class CallEars {
  public interface Listener{void heard(String text);void failed(String why);}
  private final SpeechCutter cutter=new SpeechCutter();
  private final ThreadPoolExecutor worker=new ThreadPoolExecutor(1,1,0,TimeUnit.SECONDS,new ArrayBlockingQueue<>(400),new ThreadPoolExecutor.DiscardOldestPolicy());
  private final CloudTranscriber cloud;private final Listener out;
  private volatile boolean closed;
  public CallEars(String key,String hint,Listener out){this(CloudTranscriber.ENDPOINT,key,hint,out);}
  CallEars(String endpoint,String key,String hint,Listener out){cloud=new CloudTranscriber(endpoint,key,hint);this.out=out;}

  /** Called on the sound thread, which must not wait. {@code pcm} is 16 bit, little endian, and is not kept. */
  public void pcm(byte[] pcm,int rate,int channels){
    if(closed)return;
    byte[] small=shrink(pcm,rate,channels);
    if(small.length==0)return;
    try{worker.execute(()->{if(!closed)for(byte[] piece:cutter.add(small))say(piece);});}catch(RuntimeException stopped){/* closing */}
  }
  /** What was being said when the call ended is still recognised. */
  public void close(){
    if(closed)return;
    try{worker.execute(()->{byte[] rest=cutter.flush();closed=true;if(rest!=null)say(rest);});}catch(RuntimeException stopped){closed=true;}
    worker.shutdown();
  }
  private void say(byte[] piece){
    try{String text=cloud.transcribe(SpeechCutter.wav(piece));if(!text.isEmpty())out.heard(text);}
    catch(java.io.IOException e){out.failed(String.valueOf(e.getMessage()));}
  }
  /** To 16 kHz mono; every output sample is the mean of the input it stands for. */
  static byte[] shrink(byte[] b,int rate,int channels){
    int frames=b.length/2/channels,n=(int)((long)frames*SpeechCutter.RATE/rate);
    byte[] o=new byte[n*2];
    for(int i=0;i<n;i++){
      int from=(int)((long)i*frames/n),to=Math.max(from+1,(int)((long)(i+1)*frames/n));long sum=0;
      for(int f=from;f<to;f++)for(int c=0;c<channels;c++){int at=(f*channels+c)*2;sum+=(short)((b[at]&255)|(b[at+1]<<8));}
      int v=(int)(sum/((long)(to-from)*channels));o[i*2]=(byte)v;o[i*2+1]=(byte)(v>>8);
    }
    return o;
  }
}
