package com.aicallagent.app;
import android.content.*;
import android.os.*;
import app.hitel.speakeronly.RecordingSttService;
import com.aicallagent.app.model.RecordingModeGate;
public final class RecordingSttBridge {
 private final Context context;private final RecordingModeGate gate=new RecordingModeGate();
 private Session current;
 public static volatile String status="대기",caption="";
 public static volatile boolean busy;
 public RecordingSttBridge(Context c){context=c.getApplicationContext();}
 private final class Session implements ServiceConnection {
  Messenger remote;boolean stopping;
  final Messenger reply=new Messenger(new Handler(Looper.getMainLooper(),m->{
   if(current!=this)return true;
   String v=m.getData().getString("text","");
   if(m.what==RecordingSttService.STATUS)status=v;
   if(m.what==RecordingSttService.CAPTION&&!stopping)caption=v;
   if(m.what==RecordingSttService.DONE){status=v;disconnect(this);}
   return true;
  }));
  public void onServiceConnected(ComponentName n,IBinder b){
   if(current!=this||stopping)return;
   remote=new Messenger(b);Message m=Message.obtain(null,RecordingSttService.START);
   Bundle d=new Bundle();d.putString("uri",prefs().getString("folder",""));m.setData(d);m.replyTo=reply;
   try{remote.send(m);}catch(RemoteException e){disconnect(this);}
  }
  public void onServiceDisconnected(ComponentName n){if(current==this){status="IXIO 서비스 종료";disconnect(this);}}
  public void onBindingDied(ComponentName n){onServiceDisconnected(n);}
  public void onNullBinding(ComponentName n){onServiceDisconnected(n);}
 }
 private SharedPreferences prefs(){return context.getSharedPreferences("recording_stt_settings",0);}
 private void disconnect(Session s){
  if(current!=s)return;current=null;busy=false;caption="";
  try{context.unbindService(s);}catch(IllegalArgumentException ignored){}
 }
 private void stop(boolean abort){
  Session s=current;if(s==null)return;s.stopping=true;caption="";
  if(abort){status="IXIO 중지 요청";disconnect(s);return;}
  if(s.remote==null){disconnect(s);return;}
  try{s.remote.send(Message.obtain(null,RecordingSttService.FINISH));}
  catch(RemoteException e){disconnect(s);}
 }
 public void reset(){gate.reset();stop(true);}
 public void observe(Boolean active,Boolean ringing,boolean idle,boolean ai,RecordingModeGate.Mode mode){
  if(!prefs().getBoolean("enabled",false)){reset();return;}
  RecordingModeGate.Action a=gate.observe(active,ringing,idle,ai,mode);
  if(current!=null&&(ai||mode==RecordingModeGate.Mode.TEXT))stop(true);
  if(a==RecordingModeGate.Action.ABORT){stop(true);return;}
  if(a==RecordingModeGate.Action.FINISH){stop(false);return;}
  if(a!=RecordingModeGate.Action.START)return;
  if(current!=null){stop(true);status="이전 IXIO 정리 중: 이번 통화 생략";return;}
  if(prefs().getString("folder","").isEmpty()){status="녹음 폴더 선택 필요";return;}
  Session s=new Session();current=s;busy=true;caption="";status="IXIO 준비";
  try{if(!context.bindService(new Intent(context,RecordingSttService.class),s,Context.BIND_AUTO_CREATE))disconnect(s);}
  catch(RuntimeException e){status="IXIO 서비스 연결 실패";disconnect(s);}
 }
}