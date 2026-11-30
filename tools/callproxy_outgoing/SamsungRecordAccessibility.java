package com.hitel.callproxy;

import android.accessibilityservice.AccessibilityService;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Explicitly opt-in Samsung in-call UI automation.
 *
 * Android has no public API for starting the Samsung Phone recorder.
 * Only the user's enabled AccessibilityService can attempt to press a
 * labelled RECORD-START control on the *visible* system in-call screen.
 * Never click stop-recording or end-call controls. A click is not proof
 * of recording; the growing M4A verifier supplies that proof.
 */
public final class SamsungRecordAccessibility extends AccessibilityService {
  interface Feedback {void onRecordUiEvent(String event);}
  private static volatile SamsungRecordAccessibility connected;
  private static final Handler MAIN=new Handler(Looper.getMainLooper());
  private boolean requested;
  private boolean startTapped;
  private boolean menuTapped;
  private long lastUiActionAt;
  private Feedback feedback;
  private long expiresAt;
  private String sessionId, goal;
  private boolean recordReady, activeSeen, speakerTapped, speakerWasOn, txStarted, txFinished, offhookSeen;
  private long speakerTapAt, lastTimerAt;
  private int lastTimer=-1;
  private boolean inspecting;
  private boolean timerMissingLogged, speakerMissingLogged;
  private final Runnable scan=new Runnable(){ public void run(){ if(!requested)return; if(SystemClock.elapsedRealtime()>=expiresAt){emit("EXTERNAL_SESSION_TIMEOUT record="+recordReady+" active="+activeSeen+" speaker="+speakerTapped+" tx="+txStarted);reset();return;} inspectCurrentWindow(); if(requested)MAIN.postDelayed(this,350); }};

  static boolean isAvailable(){return connected!=null;}

  static boolean requestRecording(String goal,Feedback listener){
    SamsungRecordAccessibility service=connected;
    if(service==null)return false;
    MAIN.post(()->{
      if(connected==service)service.arm(goal,listener);
    });
    return true;
  }

  static void cancelRequest(){
    SamsungRecordAccessibility service=connected;
    if(service!=null)MAIN.post(service::reset);
  }

  private void arm(String text,Feedback listener){
    if(requested)reset();
    requested=true;startTapped=false;menuTapped=false;
    recordReady=false;activeSeen=false;speakerTapped=false;speakerWasOn=false;txStarted=false;txFinished=false;offhookSeen=false;
    timerMissingLogged=false;speakerMissingLogged=false;
    lastUiActionAt=0;lastTimer=-1;lastTimerAt=0;speakerTapAt=0;
    sessionId="samsung-"+SystemClock.elapsedRealtime();goal=text;
    feedback=listener;
    expiresAt=SystemClock.elapsedRealtime()+45000;
    MAIN.removeCallbacks(scan); MAIN.post(scan);
  }

  private void reset(){
    MAIN.removeCallbacks(scan);
    String old=sessionId;
    if(old!=null)OutgoingAi.stopExternalTx(old);
    requested=false;sessionId=null;goal=null;startTapped=false;menuTapped=false;feedback=null;
  }

  @Override protected void onServiceConnected(){
    super.onServiceConnected();
    connected=this;
  }

  @Override public void onDestroy(){
    if(connected==this)connected=null;
    reset();
    super.onDestroy();
  }

  @Override public void onInterrupt(){}

  @Override public void onAccessibilityEvent(AccessibilityEvent event){
    if(!requested||event==null)return;
    int type=event.getEventType();
    if(type!=AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED &&
       type!=AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED &&
       type!=AccessibilityEvent.TYPE_WINDOWS_CHANGED)return;
    inspectCurrentWindow();
  }

  private static boolean phonePackage(CharSequence name){
    if(name==null)return false;
    String value=name.toString();
    return value.equals("com.samsung.android.incallui");
  }

  private void emit(String event){
    Feedback listener=feedback;
    if(listener!=null)listener.onRecordUiEvent(event);
  }

  static boolean isExternalLive(String id){
    SamsungRecordAccessibility s=connected;
    if(s==null||!s.requested||!id.equals(s.sessionId)||!s.activeSeen)return false;
    try{return s.getSystemService(android.telephony.TelephonyManager.class).getCallState()==android.telephony.TelephonyManager.CALL_STATE_OFFHOOK;}catch(Exception e){return false;}
  }
  private static boolean selected(AccessibilityNodeInfo n){
    for(int i=0;n!=null&&i<3;i++,n=n.getParent())if(n.isChecked()||n.isSelected())return true;
    return false;
  }
  private boolean speakerOn(){
    android.media.AudioManager a=getSystemService(android.media.AudioManager.class);
    if(a!=null&&a.isSpeakerphoneOn())return true;
    AccessibilityNodeInfo root=getRootInActiveWindow();
    if(root==null||!phonePackage(root.getPackageName()))return false;
    List<AccessibilityNodeInfo> nodes=new ArrayList<>();collect(root,nodes,0);
    for(AccessibilityNodeInfo n:nodes){
      String l=label(n);
      if(isSpeakerLabel(l)&&(selected(n)||l.contains("끄기")||l.contains("켜짐")||l.contains("turn off")))return true;
    }
    return false;
  }
  static boolean isSpeakerReady(String id){
    SamsungRecordAccessibility s=connected;
    if(!isExternalLive(id)||s==null||!s.speakerOn())return false;
    android.media.AudioManager a=s.getSystemService(android.media.AudioManager.class);
    return a!=null&&!a.isMicrophoneMute();
  }
  static void externalTxFinished(String id){
    SamsungRecordAccessibility s=connected;
    if(s==null||!id.equals(s.sessionId))return;
    s.txFinished=true;
    s.emit("EXTERNAL_TX_FINISHED");
    if(s.speakerTapped&&!s.speakerWasOn&&isExternalLive(id)&&s.speakerOn()){
      AccessibilityNodeInfo root=s.getRootInActiveWindow();
      if(root!=null&&phonePackage(root.getPackageName())){
        List<AccessibilityNodeInfo> nodes=new ArrayList<>();collect(root,nodes,0);
        for(AccessibilityNodeInfo n:nodes)if(isSpeakerLabel(label(n))&&clickClickable(n)){s.emit("EXTERNAL_SPEAKER_RESTORE_CLICK");break;}
      }
    }
  }
  private static boolean isSpeakerLabel(String s){
    return s.equals("스피커")||s.equals("스피커폰")||s.equals("speaker")||s.equals("speakerphone")||
      s.equals("스피커 켜기")||s.equals("스피커 끄기")||s.equals("스피커 켜짐")||s.equals("스피커 꺼짐")||
      s.equals("turn on speaker")||s.equals("turn off speaker");
  }
  private static int duration(AccessibilityNodeInfo n){
    String t=n.getText()==null?"":n.getText().toString().trim();
    if(!t.matches("[0-9]{1,3}:[0-5][0-9](:[0-5][0-9])?"))return -1;
    String rid=n.getViewIdResourceName()==null?"":n.getViewIdResourceName().toLowerCase(Locale.ROOT);
    String cls=n.getClassName()==null?"":n.getClassName().toString().toLowerCase(Locale.ROOT);
    if(!cls.contains("chronometer")&&!rid.contains("duration")&&!rid.contains("call_time")&&!rid.contains("calltime")&&!rid.contains("elapsed")&&!rid.contains("chronometer")&&!rid.contains("timer"))return -1;
    int v=0;for(String part:t.split(":"))v=v*60+Integer.parseInt(part);
    return v;
  }
  private void inspectCurrentWindow(){
    if(inspecting)return;
    inspecting=true;
    try{inspect();}finally{inspecting=false;}
  }
  private void inspect(){
    if(!requested)return;
    android.telephony.TelephonyManager tm=getSystemService(android.telephony.TelephonyManager.class);
    try{
      if(tm==null)return;
      int state=tm.getCallState();
      if(state!=android.telephony.TelephonyManager.CALL_STATE_OFFHOOK){
        if(offhookSeen){emit("EXTERNAL_CALL_ENDED");OutgoingAi.externalStatus("통화 종료");reset();}
        return;
      }
      offhookSeen=true;
    }catch(SecurityException e){emit("RECORD_PHONE_STATE_PERMISSION_MISSING");reset();return;}
    AccessibilityNodeInfo root=getRootInActiveWindow();
    if(root==null||!phonePackage(root.getPackageName()))return;
    List<AccessibilityNodeInfo> nodes=new ArrayList<>();
    collect(root,nodes,0);
    // Observe UI state, but never claim recording until M4A growth is proved.
    for(AccessibilityNodeInfo n:nodes){
      String label=label(n);
      if(isStopRecordingLabel(label)){
        if(!recordReady){recordReady=true;emit("RECORDING_UI_INDICATES_ACTIVE");}
        break;
      }
    }
    if(recordReady){
      if(txFinished||txStarted)return;
      long now=SystemClock.elapsedRealtime();
      if(!activeSeen){
        boolean found=false;
        for(AccessibilityNodeInfo n:nodes){
          int seconds=duration(n);
          if(seconds<0)continue;
          found=true;
          if(lastTimer<0||seconds<lastTimer){lastTimer=seconds;lastTimerAt=now;emit("EXTERNAL_CALL_TIMER_SEEN seconds="+seconds);}
          else if(seconds>lastTimer&&now-lastTimerAt>=500){
            activeSeen=true;emit("EXTERNAL_ACTIVE_TIMER_ADVANCING seconds="+seconds);
            OutgoingAi.externalStatus("통화 연결 감지");
            expiresAt=now+35000;
          }
          break;
        }
        if(!found&&!timerMissingLogged){timerMissingLogged=true;emit("EXTERNAL_CALL_TIMER_WAIT");}
        if(!activeSeen)return;
      }
      if(speakerOn()){
        if(!speakerTapped)speakerWasOn=true;
        if(!isSpeakerReady(sessionId)){emit("EXTERNAL_MIC_MUTED");txFinished=true;return;}
        txStarted=true;emit("EXTERNAL_SPEAKER_CONFIRMED");
        OutgoingAi.startExternalTx(this,sessionId,goal);
        return;
      }
      if(speakerTapped){
        if(now-speakerTapAt>5000){emit("EXTERNAL_SPEAKER_CONFIRM_TIMEOUT");txFinished=true;OutgoingAi.externalStatus("스피커 확인 실패");}
        return;
      }
      for(AccessibilityNodeInfo n:nodes){
        if(isSpeakerLabel(label(n))&&clickClickable(n)){
          speakerTapped=true;speakerTapAt=now;emit("EXTERNAL_SPEAKER_CLICK");return;
        }
      }
      if(!speakerMissingLogged){speakerMissingLogged=true;emit("EXTERNAL_SPEAKER_BUTTON_WAIT");}
      return;
    }
    if(startTapped)return;
    long now=SystemClock.elapsedRealtime();
    if(now-lastUiActionAt<700)return;
    for(AccessibilityNodeInfo n:nodes){
      if(isStartRecordingLabel(label(n)) && clickClickable(n)){
        startTapped=true;
        lastUiActionAt=now;
        emit("RECORD_START_BUTTON_TAPPED_NOT_YET_VERIFIED");
        return;
      }
    }
    if(!menuTapped){
      for(AccessibilityNodeInfo n:nodes){
        if(isMoreMenuLabel(label(n)) && clickClickable(n)){
          menuTapped=true;lastUiActionAt=now;
          emit("PHONE_RECORD_MENU_OPENED");
          return;
        }
      }
    }
  }

  private static void collect(AccessibilityNodeInfo node,
                              List<AccessibilityNodeInfo> out,int depth){
    if(node==null||depth>24||out.size()>=500)return;
    if(node.isVisibleToUser())out.add(node);
    for(int i=0;i<node.getChildCount();i++)
      collect(node.getChild(i),out,depth+1);
  }

  private static String label(AccessibilityNodeInfo n){
    String text=n.getText()==null?"":n.getText().toString();
    String desc=n.getContentDescription()==null?"":n.getContentDescription().toString();
    String s=(text.isEmpty()?desc:text).trim().toLowerCase(Locale.ROOT);
    return s.replaceAll("\\s+"," ");
  }

  private static boolean isStopRecordingLabel(String s){
    return s.contains("녹음 중지")||s.contains("녹음중지")||
      s.contains("통화 녹음 중")||s.contains("녹음 중")||
      s.contains("recording in progress")||s.contains("stop recording")||
      s.equals("recording")||s.equals("pause recording");
  }

  private static boolean isStartRecordingLabel(String s){
    return s.equals("녹음")||s.equals("통화 녹음")||
      s.equals("녹음 시작")||s.equals("통화 녹음 시작")||
      s.equals("record")||s.equals("record call")||
      s.equals("start recording")||s.equals("start call recording");
  }

  private static boolean isMoreMenuLabel(String s){
    return s.equals("더보기")||s.equals("더 보기")||
      s.equals("추가 옵션")||s.equals("more options")||
      s.equals("more")||s.equals("메뉴");
  }

  private static boolean clickClickable(AccessibilityNodeInfo node){
    for(AccessibilityNodeInfo current=node;current!=null;current=current.getParent()){
      if(current.isVisibleToUser()&&current.isEnabled()&&current.isClickable())
        return current.performAction(AccessibilityNodeInfo.ACTION_CLICK);
    }
    return false;
  }
}
