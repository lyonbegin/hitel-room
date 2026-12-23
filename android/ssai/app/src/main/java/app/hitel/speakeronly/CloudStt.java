package app.hitel.speakeronly;

import android.content.Context;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

/** The recording in any language, for calls with a foreign customer. Same place in the pipeline as the Korean engine. */
final class CloudStt implements PcmRecognizer {
  private static final byte[] END=new byte[0];
  private final Listener listener;private final TraceJournal journal;private final CloudTranscriber cloud;
  private final SpeechCutter cutter=new SpeechCutter();
  private final LinkedBlockingQueue<byte[]> pieces=new LinkedBlockingQueue<>();
  private final StringBuilder said=new StringBuilder();
  private Thread worker;private volatile boolean aborted,completed;private volatile Throwable failure;
  private long samples,recognised;private long base=-1,since;private int errors;

  CloudStt(Context context,TraceJournal journal,Listener listener,String hint){
    this.journal=journal;this.listener=listener;
    cloud=new CloudTranscriber(CloudTranscriber.ENDPOINT,com.hitel.ssai.CallAi.INSTANCE.key(context),hint);
  }
  public void start(){worker=new Thread(this::run,"Recording-Cloud-STT");worker.start();}
  public synchronized void accept(byte[] pcm){
    if(aborted||pcm.length==0)return;
    long now=System.nanoTime()/1_000_000;
    if(base<0){base=now;since=0;}
    since+=pcm.length/32;samples+=pcm.length/2;
    // A live recording cannot run faster than the clock: what does is the part before the captions were turned on.
    if(since-(now-base)>2500){base=now;since=0;cutter.clear();return;}
    for(byte[] p:cutter.add(pcm))pieces.offer(p);
  }
  private void run(){
    try{
      while(!aborted){
        byte[] p=pieces.poll(1,TimeUnit.SECONDS);
        if(p==null)continue;
        if(p==END)break;
        while(pieces.size()>6)pieces.poll(); // far behind: the newest words matter most
        String text="";
        try{text=cloud.transcribe(SpeechCutter.wav(p));errors=0;}
        catch(java.io.IOException e){
          if(++errors==1||errors%5==0)listener.status("HTTP 401".equals(e.getMessage())?"AI 연결 키를 확인해 주세요.":"인터넷 음성 인식이 늦어지고 있습니다.");
          if(errors==1){try{text=cloud.transcribe(SpeechCutter.wav(p));errors=0;}catch(java.io.IOException again){text="";}}
        }
        recognised+=p.length/2;
        if(aborted||text.isEmpty())continue;
        if(said.length()>0)said.append('\n');
        said.append(text.replace('\n',' '));
        listener.caption(said.toString(),true);
      }
      completed=true;
    }catch(InterruptedException e){Thread.currentThread().interrupt();}
    catch(Throwable t){failure=t;}
  }
  public void finishAndWait(){
    synchronized(this){byte[] last=cutter.flush();if(last!=null)pieces.offer(last);}
    pieces.offer(END);
    try{if(worker!=null)worker.join(15000);}catch(InterruptedException e){Thread.currentThread().interrupt();}
    completed=true;
  }
  public void abortForModeSwitch(){aborted=true;if(worker!=null)worker.interrupt();}
  public boolean isReady(){return worker!=null;}
  public boolean completed(){return completed;}
  public Throwable failure(){return failure;}
  public long queuedBytes(){long n=0;for(byte[] p:pieces)n+=p.length;return n;}
  public long recognizedSamples(){return recognised;}
}
