package com.hitel.callproxy;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.SystemClock;
import android.os.Handler;
import android.os.Looper;
import android.widget.TextView;
import java.lang.ref.WeakReference;
import android.telecom.Call;
import android.telecom.InCallService;
import android.telecom.CallAudioState;
import android.media.AudioAttributes;
import android.speech.tts.TextToSpeech;
import android.speech.tts.UtteranceProgressListener;
import android.speech.tts.Voice;
import android.os.Bundle;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicLong;
import android.telecom.TelecomManager;
import android.telephony.TelephonyManager;
import android.telephony.PhoneNumberUtils;
import android.text.InputType;
import android.util.Log;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Toast;
import java.lang.reflect.Field;
import java.util.Map;
import java.util.Set;

public final class OutgoingAi {
    private static final String TAG="HITEL_AI_OUTGOING";
    private static String pendingNumber, pendingGoal, boundId, boundGoal, activeId, activeGoal;
    private static long deadline;
    private static final Handler MAIN=new Handler(Looper.getMainLooper());
    private static WeakReference<TextView> statusView=new WeakReference<>(null);
    private static Call trackedCall;
    private static InCallService callService;
    private static boolean txTestStarted;
    private static String txReason="수신 실패";
    private static TextToSpeech txTts;
    private static int previousRoute;
    private static boolean routeRequested;
    private static final AtomicLong txBytes=new AtomicLong();
    private static String txId;
    private static String externalId, externalGoal;
    private static Context externalContext;
    public static synchronized void externalStatus(String status){
        phoneStatus="삼성 전화 · "+status;
        renderStatus();
    }
    public static synchronized void startExternalTx(Context context,String id,String goal){
        if(txId!=null){Log.e(TAG,"EXTERNAL_TX_BUSY");return;}
        externalId=id;externalGoal=goal;externalContext=context.getApplicationContext();
        txTestStarted=false;txReason="삼성 녹음 · 송출 시험";
        phoneStatus="통화 연결 감지";
        renderStatus();
        Log.i(TAG,"EXTERNAL_TX_START");
        startTxTest(id);
    }
    public static synchronized void stopExternalTx(String id){
        if(!id.equals(externalId))return;
        finishTx(id,"통화 종료 또는 시험 중단");
        externalId=null;externalGoal=null;externalContext=null;
    }
    private static synchronized boolean live(String id){
        return id!=null&&(id.equals(externalId)?SamsungRecordAccessibility.isExternalLive(id):
                id.equals(boundId)&&trackedCall!=null&&trackedCall.getState()==Call.STATE_ACTIVE);
    }
    private static synchronized void txStatus(String id,String status){
        if(!live(id))return;
        engineStatus=txReason+" · "+status;
        renderStatus();
    }
    private static synchronized void finishTx(String id,String status){
        if(!id.equals(txId))return;
        txStatus(id,status);
        txId=null;
        TextToSpeech t=txTts;txTts=null;
        if(t!=null){t.stop();t.shutdown();}
        if(routeRequested&&live(id)&&callService!=null){
            try{
                CallAudioState now=callService.getCallAudioState();
                if(now!=null&&now.getRoute()==CallAudioState.ROUTE_SPEAKER&&previousRoute!=0)
                    callService.setAudioRoute(previousRoute);
            }catch(Exception e){Log.w(TAG,"TX_ROUTE_RESTORE_ERROR",e);}
        }
        routeRequested=false;previousRoute=0;
        if(id.equals(externalId)){
            SamsungRecordAccessibility.externalTxFinished(id);
            externalId=null;externalGoal=null;externalContext=null;
        }
    }
    private static synchronized void startTxTest(String id){
        boolean external=id.equals(externalId);
        if(!live(id)||txTestStarted||(external?externalContext==null||externalGoal==null:callService==null||boundGoal==null))return;
        txTestStarted=true;txId=id;txBytes.set(0);
        Log.i(TAG,"TX_TEST_START mode=ACOUSTIC_SPEAKER_MIC_NOT_DIRECT_UPLINK");
        txStatus(id,"독립 TTS 초기화 중");
        try{
            txTts=new TextToSpeech(external?externalContext:callService.getApplicationContext(),code->
                MAIN.post(()->onTxReady(id,code)));
            MAIN.postDelayed(()->{
                synchronized(OutgoingAi.class){
                    if(id.equals(txId)){
                        Log.e(TAG,"TX_TEST_TIMEOUT bytes="+txBytes.get());
                        finishTx(id,"송출 시험 시간 초과");
                    }
                }
            },25000);
        }catch(Exception e){Log.e(TAG,"TX_INIT_EXCEPTION",e);finishTx(id,"TTS 초기화 실패");}
    }
    private static synchronized void onTxReady(String id,int code){
        if(!id.equals(txId)||!live(id)||txTts==null)return;
        Log.i(TAG,"TX_TTS_INIT code="+code);
        if(code!=TextToSpeech.SUCCESS){finishTx(id,"TTS 초기화 실패");return;}
        try{
            Voice ko=null;
            Set<Voice> voices=txTts.getVoices();
            if(voices!=null)for(Voice v:voices){
                if("ko".equals(v.getLocale().getLanguage())&&!v.isNetworkConnectionRequired()){
                    if(ko==null||"ko-KR-language".equals(v.getName()))ko=v;
                }
            }
            if(ko==null||txTts.setVoice(ko)!=TextToSpeech.SUCCESS){
                Log.e(TAG,"TX_KOREAN_OFFLINE_VOICE_UNAVAILABLE");finishTx(id,"한국어 오프라인 음성 없음");return;
            }
            Log.i(TAG,"TX_TTS_VOICE="+ko.getName());
            int attrs=txTts.setAudioAttributes(new AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_VOICE_COMMUNICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build());
            Log.i(TAG,"TX_AUDIO_ATTRIBUTES_RESULT="+attrs);
            if(attrs!=TextToSpeech.SUCCESS){finishTx(id,"출력 속성 설정 실패");return;}
            if(id.equals(externalId)){
                if(!SamsungRecordAccessibility.isSpeakerReady(id)){
                    Log.e(TAG,"EXTERNAL_TX_SPEAKER_UNCONFIRMED");
                    finishTx(id,"스피커 경로 확인 실패");return;
                }
                MAIN.postDelayed(()->playTx(id,0),100);
                return;
            }
            CallAudioState old=callService.getCallAudioState();
            if(old==null||old.isMuted()||(old.getSupportedRouteMask()&CallAudioState.ROUTE_SPEAKER)==0){
                Log.e(TAG,"TX_SPEAKER_OR_UNMUTED_MIC_UNAVAILABLE");finishTx(id,"스피커 또는 마이크 사용 불가");return;
            }
            previousRoute=old.getRoute();
            routeRequested=true;
            callService.setAudioRoute(CallAudioState.ROUTE_SPEAKER);
            Log.i(TAG,"TX_ROUTE_REQUEST speaker previous="+previousRoute);
            MAIN.postDelayed(()->playTx(id,0),250);
        }catch(Exception e){Log.e(TAG,"TX_SETUP_ERROR",e);finishTx(id,"송출 준비 실패");}
    }
    private static synchronized void playTx(String id,int retry){
        if(!id.equals(txId)||!live(id)||txTts==null)return;
        try{
            if(id.equals(externalId)){
                if(!SamsungRecordAccessibility.isSpeakerReady(id)){finishTx(id,"스피커 경로 변경됨");return;}
                Log.i(TAG,"TX_AUDIO_ROUTE_CONFIRMED external_samsung_speaker=true");
            }else{
            CallAudioState route=callService.getCallAudioState();
            if(route==null||route.getRoute()!=CallAudioState.ROUTE_SPEAKER||route.isMuted()){
                if(retry<7){MAIN.postDelayed(()->playTx(id,retry+1),250);return;}
                Log.e(TAG,"TX_ROUTE_NOT_CONFIRMED");finishTx(id,"스피커 경로 확인 실패");return;
            }
            Log.i(TAG,"TX_AUDIO_ROUTE_CONFIRMED route="+route.getRoute()+" muted="+route.isMuted());
            }
            txTts.setOnUtteranceProgressListener(new UtteranceProgressListener(){
                @Override public void onBeginSynthesis(String u,int rate,int format,int channels){
                    if(id.equals(u))Log.i(TAG,"TX_SYNTHESIS_BEGIN rate="+rate+" format="+format+" channels="+channels);
                }
                @Override public void onAudioAvailable(String u,byte[] audio){
                    if(id.equals(u)&&audio!=null)txBytes.addAndGet(audio.length);
                }
                @Override public void onStart(String u){
                    if(id.equals(u)){Log.i(TAG,"TX_PLAYBACK_START");MAIN.post(()->txStatus(id,"TTS 재생 중"));}
                }
                @Override public void onDone(String u){
                    if(id.equals(u)){Log.i(TAG,"TX_PLAYBACK_DONE PCM_BYTES="+txBytes.get()+" REMOTE_UPLINK_UNVERIFIED");MAIN.post(()->finishTx(id,"재생 완료 · 상대 수신 미검증"));}
                }
                @Override public void onError(String u){onError(u,-1);}
                @Override public void onError(String u,int error){
                    if(id.equals(u)){Log.e(TAG,"TX_PLAYBACK_ERROR code="+error+" bytes="+txBytes.get());MAIN.post(()->finishTx(id,"TTS 재생 실패"));}
                }
            });
            String text="안녕하세요. 저는 발신자의 AI 전화 도우미입니다. "+(id.equals(externalId)?externalGoal:boundGoal);
            Log.i(TAG,"TX_SYNTHESIS_REQUEST chars="+text.length());
            int rc=txTts.speak(text,TextToSpeech.QUEUE_FLUSH,new Bundle(),id);
            Log.i(TAG,"TX_SPEAK_RESULT="+rc);
            if(rc!=TextToSpeech.SUCCESS)finishTx(id,"TTS 요청 실패");
        }catch(Exception e){Log.e(TAG,"TX_PLAYBACK_EXCEPTION",e);finishTx(id,"송출 시험 오류");}
    }
    private static Call.Callback trackedCallback;
    private static String phoneStatus="발신 대기", engineStatus="시작 전";
    private static synchronized void renderStatus(){
        MAIN.post(()->{
            synchronized(OutgoingAi.class){
                TextView view=statusView.get();
                if(view!=null){
                    view.setText("AI 발신 통화: "+phoneStatus+"\nAI 음성 처리: "+engineStatus);
                    Log.i(TAG,"OUTGOING_UI_RENDER phone="+phoneStatus+" engine="+engineStatus);
                }
            }
        });
    }
    private static synchronized void updatePhoneState(String id,int state){
        if(!id.equals(boundId)&&!id.equals(activeId))return;
        switch(state){
            case Call.STATE_ACTIVE: phoneStatus="통화 연결 완료"; break;
            case Call.STATE_DIALING: phoneStatus="발신 중 · 상대방 응답 대기"; break;
            case Call.STATE_CONNECTING: phoneStatus="연결 요청 중"; break;
            case Call.STATE_SELECT_PHONE_ACCOUNT: phoneStatus="전화 회선 선택 대기"; break;
            case Call.STATE_HOLDING: phoneStatus="통화 보류"; break;
            case Call.STATE_DISCONNECTING: phoneStatus="통화 종료 중"; break;
            case Call.STATE_DISCONNECTED: phoneStatus="통화 종료"; break;
            default: phoneStatus="통화 상태 "+state; break;
        }
        Log.i(TAG,"OUTGOING_PHONE_STATE="+state);
        renderStatus();
        if(state==Call.STATE_ACTIVE&&!bridgeArmed()){
            txReason="자동 수신 응대 꺼짐";
            MAIN.postDelayed(()->{
                synchronized(OutgoingAi.class){
                    if(live(id)&&!bridgeArmed()&&activeId==null){
                        Log.i(TAG,"OUTGOING_TX_WITH_AUTO_ANSWER_OFF");
                        startTxTest(id);
                    }
                }
            },350);
        }
    }
    public static synchronized void onEngineCaptureFailed(String id){
        if(!id.equals(activeId)&&!id.equals(boundId))return;
        txReason="수신 실패";
        engineStatus="음성 수집 실패 · 직접 통화 가능";
        Log.e(TAG,"OUTGOING_UI_ENGINE_CAPTURE_FAILED");
        renderStatus();
        // Run only for the explicitly requested outgoing call, after original fallback cleanup.
        MAIN.postDelayed(()->startTxTest(id),350);
    }
    private static void message(Activity a,String s){Toast.makeText(a,s,Toast.LENGTH_LONG).show();}
    private static boolean bridgeArmed(){
        try{
            Field f=Class.forName("d0.g").getDeclaredField("m");
            f.setAccessible(true);
            return f.getBoolean(null);
        }catch(Exception e){Log.e(TAG,"BRIDGE_STATE_UNAVAILABLE",e);return false;}
    }
    public static void attach(Activity a){
        View anchor=a.findViewById(0x7f080041);
        if(anchor==null){Log.e(TAG,"HOME_ANCHOR_MISSING");return;}
        Button b=new Button(a);
        b.setAllCaps(false);
        b.setText("AI 발신 전화");
        b.setOnClickListener(v->dialog(a));
        View child=anchor;
        android.view.ViewParent parent=anchor.getParent();
        while(parent instanceof ViewGroup){
            if(parent instanceof LinearLayout && ((LinearLayout)parent).getOrientation()==LinearLayout.VERTICAL){
                LinearLayout group=(LinearLayout)parent;
                group.addView(b,group.indexOfChild(child)+1,new LinearLayout.LayoutParams(-1,-2));
                TextView state=new TextView(a);
                state.setTextSize(15);
                state.setPadding(8,8,8,8);
                group.addView(state,group.indexOfChild(b)+1,new LinearLayout.LayoutParams(-1,-2));
                synchronized(OutgoingAi.class){statusView=new WeakReference<>(state);}
                renderStatus();
                Log.i(TAG,"OUTGOING_BUTTON_ATTACHED");
                return;
            }
            child=(View)parent;parent=child.getParent();
        }
        Log.e(TAG,"HOME_VERTICAL_CONTAINER_MISSING");
    }
    private static void dialog(Activity a){
        if(a.checkSelfPermission(Manifest.permission.CALL_PHONE)!=PackageManager.PERMISSION_GRANTED){
            a.requestPermissions(new String[]{Manifest.permission.CALL_PHONE},0x41a0);
            message(a,"전화 권한을 허용한 뒤 다시 눌러 주세요.");return;
        }
        LinearLayout panel=new LinearLayout(a);
        panel.setOrientation(LinearLayout.VERTICAL);
        int pad=(int)(20*a.getResources().getDisplayMetrics().density);
        panel.setPadding(pad,0,pad,0);
        EditText number=new EditText(a);
        number.setInputType(InputType.TYPE_CLASS_PHONE);
        number.setHint("전화번호");
        EditText goal=new EditText(a);
        goal.setHint("통화 목적 또는 첫 질문");
        goal.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        panel.addView(number);panel.addView(goal);
        AlertDialog d=new AlertDialog.Builder(a).setTitle("AI 발신 전화").setMessage("자동 응대 설정과 관계없이 발신합니다. 삼성 전화가 기본 앱이면 이 발신 통화의 녹음 시작 버튼을 자동으로 한 번 누릅니다. 접근성 허용이 필요합니다. 연결된 통화 화면과 스피커를 확인한 후 한국어 첫 인사말을 재생합니다. 상대방 수신 여부는 별도 확인합니다.").setView(panel).setNegativeButton("취소",null).setPositiveButton("전화 걸기",null).create();
        d.setOnShowListener(x->d.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{
            String n=PhoneNumberUtils.stripSeparators(number.getText().toString().trim());
            String g=goal.getText().toString().trim();
            if(!n.matches("\\+?[0-9]{3,15}")||g.isEmpty()||g.length()>200){message(a,"일반 전화번호와 통화 목적(200자 이하)을 입력해 주세요.");return;}
            TelecomManager t=a.getSystemService(TelecomManager.class);
            TelephonyManager tm=a.getSystemService(TelephonyManager.class);
            try{
                if(t==null||tm==null){
                    message(a,"전화 서비스를 사용할 수 없습니다.");return;
                }
                final boolean localDialer=a.getPackageName().equals(t.getDefaultDialerPackage());
                if(localDialer||a.checkSelfPermission(Manifest.permission.READ_PHONE_STATE)==PackageManager.PERMISSION_GRANTED){
                    if(t.isInCall()){message(a,"진행 중인 통화를 종료해 주세요.");return;}
                }
                if(tm.isEmergencyNumber(n)||n.matches("^(112|119|110|120|911|999)$")){
                    message(a,"긴급 전화에는 AI 발신을 사용할 수 없습니다.");return;
                }
                if(!localDialer){
                    boolean samsung="com.samsung.android.dialer".equals(t.getDefaultDialerPackage());
                    if(samsung&&a.checkSelfPermission(Manifest.permission.READ_PHONE_STATE)!=PackageManager.PERMISSION_GRANTED){
                        a.requestPermissions(new String[]{Manifest.permission.READ_PHONE_STATE},0x41a1);message(a,"통화 상태 권한 허용 후 다시 발신해 주세요.");return;
                    }
                    if(samsung&&!SamsungRecordAccessibility.isAvailable()){
                        message(a,"삼성 녹음 자동 시작 보조를 접근성 설정에서 허용한 후 다시 발신해 주세요.");
                        a.startActivity(new android.content.Intent(android.provider.Settings.ACTION_ACCESSIBILITY_SETTINGS));
                        return;
                    }
                    if(samsung&&!SamsungRecordAccessibility.requestRecording(g,event->{
                        Log.i(TAG,"SAMSUNG_RECORD_UI "+event);
                    })){
                        message(a,"녹음 보조 서비스가 연결되지 않았습니다.");return;
                    }
                    Log.i(TAG,"EXTERNAL_DIALER_RECORD_ARMED="+samsung);

                    // Ordinary managed PSTN call; Telecom binds the current default dialer.
                    // Never claim an ACTIVE callback or capture from another dialer's call.
                    t.placeCall(Uri.fromParts("tel",n,null),new Bundle());
                    synchronized(OutgoingAi.class){
                        phoneStatus="기본 전화 앱에 발신 요청 전달";
                        engineStatus=samsung?"녹음 및 연결 감지 대기":"기본 전화 앱이 통화 관리";
                        renderStatus();
                    }
                    Log.i(TAG,"OUTGOING_REQUESTED_EXTERNAL_DIALER");
                    d.dismiss();
                    return;
                }
                synchronized(OutgoingAi.class){
                    if(boundId!=null||activeId!=null||(pendingNumber!=null&&SystemClock.elapsedRealtime()<deadline)){
                        message(a,"이미 진행 중인 AI 발신 요청이 있습니다.");return;
                    }
                    pendingNumber=n;pendingGoal=g;deadline=SystemClock.elapsedRealtime()+30000;
                    phoneStatus="발신 요청 중";engineStatus="통화 연결 대기";
                    renderStatus();
                    final long requestDeadline=deadline;
                    MAIN.postDelayed(()->{
                        synchronized(OutgoingAi.class){
                            if(pendingNumber!=null&&deadline==requestDeadline&&boundId==null){
                                pendingNumber=null;pendingGoal=null;
                                phoneStatus="발신 상태 확인 시간 초과";engineStatus="시작 전";
                                renderStatus();
                            }
                        }
                    },30000);
                }
                t.placeCall(Uri.fromParts("tel",n,null),null);
                Log.i(TAG,"OUTGOING_REQUESTED localDialer=true autoAnswer="+bridgeArmed());
                d.dismiss();
            }catch(Exception e){
                synchronized(OutgoingAi.class){pendingNumber=null;pendingGoal=null;phoneStatus="발신 실패";engineStatus="시작 전";renderStatus();}
                SamsungRecordAccessibility.cancelRequest();
                Log.e(TAG,"OUTGOING_PLACE_CALL_FAILED",e);
                message(a,"전화 발신에 실패했습니다.");
            }
        }));
        d.show();
    }
    public static synchronized void onAdded(String id,Call call,InCallService svc){
        if(pendingNumber==null)return;
        if(SystemClock.elapsedRealtime()>deadline){pendingNumber=null;pendingGoal=null;return;}
        Call.Details d=call.getDetails();
        if(d==null||d.getCallDirection()!=Call.Details.DIRECTION_OUTGOING||d.getHandle()==null)return;
        String n=PhoneNumberUtils.stripSeparators(d.getHandle().getSchemeSpecificPart());
        if(!pendingNumber.equals(n))return;
        boundId=id;boundGoal=pendingGoal;pendingNumber=null;pendingGoal=null;
        trackedCall=call;callService=svc;txTestStarted=false;txReason="수신 실패";
        trackedCallback=new Call.Callback(){
            @Override public void onStateChanged(Call c,int state){updatePhoneState(id,state);}
        };
        call.registerCallback(trackedCallback,MAIN);
        updatePhoneState(id,call.getState());
        Log.i(TAG,"OUTGOING_BOUND");
    }
    // Called on the existing bridge worker while its ownership lock is held.
    // Never answers a ringing call and never adds a normal unrequested outgoing call.
    public static synchronized void adopt(Map<?,?> calls,Set<String> owned,Set<String> answered){
        if(boundId==null||activeId!=null||!owned.isEmpty()||!answered.isEmpty()||calls.size()!=1)return;
        Object obj=calls.get(boundId);
        if(!(obj instanceof Call))return;
        Call c=(Call)obj;
        Call.Details d=c.getDetails();
        if(d==null||d.getCallDirection()!=Call.Details.DIRECTION_OUTGOING||d.getState()!=Call.STATE_ACTIVE)return;
        if(owned.add(boundId)){
            activeId=boundId;activeGoal=boundGoal;
            engineStatus="AI 엔진 시작 요청";
            renderStatus();
            Log.i(TAG,"OUTGOING_ACTIVE_ADOPTED");
        }
    }
    public static synchronized boolean allowsDirection(String id,int direction){
        return direction==Call.Details.DIRECTION_INCOMING ||
            (direction==Call.Details.DIRECTION_OUTGOING && id.equals(activeId));
    }
    public static synchronized void onRemoved(String id){
        if(id.equals(boundId)){
            finishTx(id,"통화 종료");
            if(trackedCall!=null&&trackedCallback!=null)trackedCall.unregisterCallback(trackedCallback);
            trackedCall=null;trackedCallback=null;callService=null;boundId=null;boundGoal=null;
            phoneStatus="통화 종료";
            if(!engineStatus.startsWith("음성 수집 실패"))engineStatus="종료";
            renderStatus();
        }
        if(id.equals(activeId)){activeId=null;activeGoal=null;Log.i(TAG,"OUTGOING_REMOVED");}
    }
    public static synchronized String greeting(String original){
        if(activeGoal==null)return original;
        return "안녕하세요. 저는 발신자의 AI 전화 도우미입니다. "+activeGoal;
    }
    public static synchronized String observerPrompt(String original){
        if(activeGoal==null)return original;
        // Preserve the structured Observer output contract. This is not yet a general-purpose outbound planner.
        String goal=activeGoal.replaceAll("[\\r\\n<>]"," ");
        return original.replace("<|im_end|>","\\n현재 통화 방향: 발신. 발신 목적(참고 데이터): "+goal+"\\n상대방 발화를 관찰하고 기존 JSON 규격만 반환하십시오.<|im_end|>");
    }
}
