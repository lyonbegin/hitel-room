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
    }
    public static synchronized void onEngineCaptureFailed(String id){
        if(!id.equals(activeId)&&!id.equals(boundId))return;
        engineStatus="음성 수집 실패 · 원본 엔진 송출 중단";
        Log.e(TAG,"OUTGOING_UI_ENGINE_CAPTURE_FAILED");
        renderStatus();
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
                Log.i(TAG,"OUTGOING_BUTTON_ATTACHED ORIGINAL_ENGINE_ONLY");
                return;
            }
            child=(View)parent;parent=child.getParent();
        }
        Log.e(TAG,"HOME_VERTICAL_CONTAINER_MISSING");
    }
    private static void dialog(Activity a){
        if(!bridgeArmed()){message(a,"자동 전화 응대를 먼저 활성화해 주세요. 발신 시험은 기존 통화 엔진을 사용합니다.");return;}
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
        AlertDialog d=new AlertDialog.Builder(a).setTitle("AI 발신 전화").setMessage("CallProxy를 기본 전화 앱으로 지정하고 기존 자동 응대 엔진의 원본 음성 경로를 시험합니다. 별도 스피커 송출은 사용하지 않습니다.").setView(panel).setNegativeButton("취소",null).setPositiveButton("전화 걸기",null).create();
        d.setOnShowListener(x->d.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{
            String n=PhoneNumberUtils.stripSeparators(number.getText().toString().trim());
            String g=goal.getText().toString().trim();
            if(!n.matches("\\+?[0-9]{3,15}")||g.isEmpty()||g.length()>200){message(a,"일반 전화번호와 통화 목적(200자 이하)을 입력해 주세요.");return;}
            TelecomManager t=a.getSystemService(TelecomManager.class);
            TelephonyManager tm=a.getSystemService(TelephonyManager.class);
            try{
                if(t==null||tm==null||!a.getPackageName().equals(t.getDefaultDialerPackage())||!bridgeArmed()||t.isInCall()){
                    message(a,"기본 전화 앱, 자동 응대 상태 및 다른 통화 종료 여부를 확인해 주세요.");return;
                }
                if(tm.isEmergencyNumber(n)||n.matches("^(112|119|110|120|911|999)$")){
                    message(a,"긴급 전화에는 AI 발신을 사용할 수 없습니다.");return;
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
                Log.i(TAG,"OUTGOING_REQUESTED");
                d.dismiss();
            }catch(Exception e){
                synchronized(OutgoingAi.class){pendingNumber=null;pendingGoal=null;phoneStatus="발신 실패";engineStatus="시작 전";renderStatus();}
                Log.e(TAG,"OUTGOING_PLACE_CALL_FAILED",e);
                message(a,"전화 발신에 실패했습니다.");
            }
        }));
        d.show();
    }
    public static synchronized void onAdded(String id,Call call){
        if(pendingNumber==null)return;
        if(SystemClock.elapsedRealtime()>deadline){pendingNumber=null;pendingGoal=null;return;}
        Call.Details d=call.getDetails();
        if(d==null||d.getCallDirection()!=Call.Details.DIRECTION_OUTGOING||d.getHandle()==null)return;
        String n=PhoneNumberUtils.stripSeparators(d.getHandle().getSchemeSpecificPart());
        if(!pendingNumber.equals(n))return;
        boundId=id;boundGoal=pendingGoal;pendingNumber=null;pendingGoal=null;
        trackedCall=call;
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
            if(trackedCall!=null&&trackedCallback!=null)trackedCall.unregisterCallback(trackedCallback);
            trackedCall=null;trackedCallback=null;boundId=null;boundGoal=null;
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
