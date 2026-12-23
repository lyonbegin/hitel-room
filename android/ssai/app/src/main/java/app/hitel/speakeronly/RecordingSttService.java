package app.hitel.speakeronly;
import android.app.Service;
import android.content.Intent;
import android.net.Uri;
import android.os.*;
/** Private process; no phone control, no second accessibility service. */
public final class RecordingSttService extends Service {
 public static final int START=1,FINISH=2,STATUS=3,CAPTION=4,DONE=5,TEXT=6,FILE=7;
 private String committed="",partial="";
 private final Handler main=new Handler(Looper.getMainLooper());
 private SpeakerEngine engine;private TraceJournal journal;private Messenger client;private volatile boolean closing;
 private final Messenger endpoint=new Messenger(new Handler(Looper.getMainLooper(),m->{
  if(m.what==START&&engine==null&&!closing){client=m.replyTo;RecordingStt.cloudHint=m.getData().getString("cloud");start(m.getData().getString("uri",""),m.getData().getBoolean("folder",true));}
  if(m.what==FINISH&&engine!=null)engine.stop();
  return true;
 }));
 public IBinder onBind(Intent intent){return endpoint.getBinder();}
 private void send(int what,String text){
  if(client==null)return;Message m=Message.obtain(null,what);Bundle b=new Bundle();b.putString("text",text);m.setData(b);
  try{client.send(m);}catch(RemoteException ignored){}
 }
 private void start(String uri,boolean folder){
  try{
   if(!RecordingStt.engineBundled(this))throw new IllegalStateException("이 APK에는 녹음 STT 엔진이 없습니다.");
   if(uri.isEmpty()||RecordingStt.cloudHint==null&&!IxioModelImporter.isReady(this))throw new IllegalStateException("녹음 STT 모델과 녹음 폴더를 확인해 주세요.");
   if(!java.util.Arrays.asList(Build.SUPPORTED_ABIS).contains("arm64-v8a"))throw new IllegalStateException("ARM64 전용");
   journal=new TraceJournal(this);
   engine=new SpeakerEngine(this,journal,(message,finished)->main.post(()->{
    if(finished){engine=null;
     // The engine clears a last sentence it did not close; keep what was heard.
     if(!partial.isEmpty())send(TEXT,committed.isEmpty()?partial:committed+"\n"+partial);
     send(DONE,message);}else if(!closing)send(STATUS,message);
   }),0,new SpeakerEngine.RecordingStatusListener(){
    public void noRecordingEvidence(long waitingMs){}
    public void recordingCandidate(String filename,long sizeBytes,int growthEvents){}
    public void confirmedRecording(String filename,long sizeBytes){main.post(()->{if(!closing)send(FILE,filename);});}
   },(value,fin)->{
    if(fin&&value!=null&&!value.isEmpty())journal.rawReplace("transcript_final.txt",value);
    main.post(()->{
     if(closing)return;
     if(fin){
      if(value!=null&&!value.isEmpty()){committed=value;partial="";send(TEXT,value);}
      send(CAPTION,"");
     }else{partial=value;send(CAPTION,value);}
    });
   });
   engine.start(Uri.parse(uri),folder);
  }catch(Throwable e){send(DONE,"녹음 STT를 시작하지 못했습니다: "+e.getMessage());}
 }
 public boolean onUnbind(Intent intent){abort();return false;}
 public void onDestroy(){abort();super.onDestroy();}
 private void abort(){
  if(closing)return;closing=true;
  if(engine!=null)engine.abortForModeSwitch();
  main.postDelayed(()->android.os.Process.killProcess(android.os.Process.myPid()),500);
 }
}