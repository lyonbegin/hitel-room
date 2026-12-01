package app.hitel.speakeronly;
import android.app.Service;
import android.content.Intent;
import android.net.Uri;
import android.os.*;
/** Private process; no phone control, no second accessibility service. */
public final class RecordingSttService extends Service {
 public static final int START=1,FINISH=2,STATUS=3,CAPTION=4,DONE=5;
 private final Handler main=new Handler(Looper.getMainLooper());
 private SpeakerEngine engine;private TraceJournal journal;private Messenger client;private volatile boolean closing;
 private final Messenger endpoint=new Messenger(new Handler(Looper.getMainLooper(),m->{
  if(m.what==START&&engine==null&&!closing){client=m.replyTo;start(m.getData().getString("uri",""));}
  if(m.what==FINISH&&engine!=null)engine.stop();
  return true;
 }));
 public IBinder onBind(Intent intent){return endpoint.getBinder();}
 private void send(int what,String text){
  if(client==null)return;Message m=Message.obtain(null,what);Bundle b=new Bundle();b.putString("text",text);m.setData(b);
  try{client.send(m);}catch(RemoteException ignored){}
 }
 private void start(String uri){
  try{
   if(uri.isEmpty()||!IxioModelImporter.isReady(this))throw new IllegalStateException("IXIO 모델/녹음 폴더 설정 필요");
   if(!java.util.Arrays.asList(Build.SUPPORTED_ABIS).contains("arm64-v8a"))throw new IllegalStateException("ARM64 전용");
   journal=new TraceJournal(this);
   engine=new SpeakerEngine(this,journal,(message,finished)->main.post(()->{
    if(finished){engine=null;send(DONE,message);}else if(!closing)send(STATUS,message);
   }),0,null,(value,fin)->{
    if(fin&&value!=null&&!value.isEmpty())journal.rawReplace("transcript_final.txt",value);
    if(!closing)main.post(()->{if(!closing)send(CAPTION,fin?"":value);});
   });
   engine.start(Uri.parse(uri),true);
  }catch(Throwable e){send(DONE,"IXIO 시작 실패: "+e.getMessage());}
 }
 public boolean onUnbind(Intent intent){abort();return false;}
 public void onDestroy(){abort();super.onDestroy();}
 private void abort(){
  if(closing)return;closing=true;
  if(engine!=null)engine.abortForModeSwitch();
  main.postDelayed(()->android.os.Process.killProcess(android.os.Process.myPid()),500);
 }
}