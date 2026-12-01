package app.hitel.speakeronly;
import android.app.*;
import android.content.*;
import android.net.Uri;
import android.os.*;
import android.telecom.TelecomManager;
import android.widget.*;
import com.aicallagent.app.RecordingSttBridge;
public final class RecordingSttActivity extends Activity {
 private final Handler main=new Handler(Looper.getMainLooper());
 private TextView status;private Button folder,model;private Switch enabled;private boolean importing;
 private SharedPreferences prefs;
 private final Runnable update=new Runnable(){public void run(){
  status.setText("모델: "+(IxioModelImporter.isReady(RecordingSttActivity.this)?"준비":"필요")+"\n폴더: "+(prefs.getString("folder","").isEmpty()?"미선택":"선택됨")+"\n"+RecordingSttBridge.status+"\n"+RecordingSttBridge.caption);
  boolean safe=!importing&&!RecordingSttBridge.busy&&!inCall();
  folder.setEnabled(safe);model.setEnabled(safe);enabled.setEnabled(safe);main.postDelayed(this,500);
 }};
 private boolean inCall(){try{TelecomManager t=getSystemService(TelecomManager.class);return t==null||t.isInCall();}catch(RuntimeException e){return true;}}
 protected void onCreate(Bundle b){super.onCreate(b);prefs=getSharedPreferences("recording_stt_settings",0);
  LinearLayout l=new LinearLayout(this);l.setOrientation(1);l.setPadding(24,24,24,24);
  enabled=new Switch(this);enabled.setText("일반 통화 자동 IXIO STT");enabled.setChecked(prefs.getBoolean("enabled",false));l.addView(enabled);
  enabled.setOnCheckedChangeListener((v,on)->prefs.edit().putBoolean("enabled",on).apply());
  folder=new Button(this);folder.setText("삼성 통화녹음 폴더 선택");l.addView(folder);
  folder.setOnClickListener(v->startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION),41));
  model=new Button(this);model.setText("IXIO 원본 STT 모델 ZIP 가져오기");l.addView(model);
  model.setOnClickListener(v->startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("application/zip").addCategory(Intent.CATEGORY_OPENABLE),42));
  status=new TextView(this);l.addView(status);
  TextView notice=new TextView(this);notice.setText("삼성 전화 자동 통화녹음을 먼저 켜십시오. AI/텍스트 통화에는 IXIO를 사용하지 않습니다. 녹음 및 인식에 필요한 동의와 법령을 준수하십시오.");l.addView(notice);
  ScrollView scroll=new ScrollView(this);scroll.addView(l);setContentView(scroll);
 }
 protected void onResume(){super.onResume();main.removeCallbacks(update);main.post(update);}
 protected void onPause(){main.removeCallbacks(update);super.onPause();}
 protected void onActivityResult(int r,int c,Intent data){super.onActivityResult(r,c,data);
  if(c!=RESULT_OK||data==null||data.getData()==null||inCall()||RecordingSttBridge.busy)return;
  Uri uri=data.getData();
  if(r==41){try{getContentResolver().takePersistableUriPermission(uri,Intent.FLAG_GRANT_READ_URI_PERMISSION);prefs.edit().putString("folder",uri.toString()).apply();}
   catch(RuntimeException e){Toast.makeText(this,"폴더 권한 저장 실패",Toast.LENGTH_LONG).show();}}
  if(r==42){importing=true;new Thread(()->{String message;try{message=IxioModelImporter.importZip(this,uri);}catch(Exception e){message="모델 가져오기 실패: "+e.getMessage();}final String result=message;runOnUiThread(()->{importing=false;Toast.makeText(this,result,Toast.LENGTH_LONG).show();});},"IXIO-model-import").start();}
 }
}