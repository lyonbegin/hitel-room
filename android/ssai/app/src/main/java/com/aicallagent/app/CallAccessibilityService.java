package com.aicallagent.app;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.AccessibilityServiceInfo;
import android.accessibilityservice.GestureDescription;
import android.graphics.Path;
import android.graphics.Rect;
import android.content.Intent;
import android.Manifest;
import android.content.Context;
import android.content.pm.PackageManager;
import android.telecom.TelecomManager;
import android.telephony.TelephonyManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.util.Log;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;
import android.view.accessibility.AccessibilityWindowInfo;

import com.aicallagent.app.model.CallStateModel;
import com.aicallagent.app.model.AutoReplyFlow;
import com.aicallagent.app.model.CallLifecycle;
import com.aicallagent.app.model.ReplyDiagnostics;
import com.aicallagent.app.model.IncomingCallGate;
import com.aicallagent.app.model.ReplySendController;
import com.aicallagent.app.model.CallMenuController;
import com.aicallagent.app.model.SendEventDiagnostics;
import com.aicallagent.app.model.InputTrace;
import com.aicallagent.app.policy.CallPackagePolicy;
import com.aicallagent.app.policy.SpeechBusyNotice;

import com.aicallagent.app.local.ReplyEngine;
import com.aicallagent.app.local.ReplyRequest;
import com.aicallagent.app.local.CallReplyGate;
import java.util.HashSet;
import java.util.Set;

/**
 * 삼성 통화 UI의 상태 변화를 안전하게 관찰하는 접근성 서비스.
 * 사용자가 전화 응대를 켰거나 전화를 맡긴 동안만 수신·발신·텍스트 통화 전환·답변을 실행합니다.
 * 통화 내용은 로그에 남기지 않으며, 저장 여부와 답변 내용은 CallHost가 정합니다.
 *
 * MKtalk/AICallAgent(Apache-2.0)에서 가져와 SSAI에 맞게 수정했습니다. third_party/AICallAgent를 보세요.
 */
public class CallAccessibilityService extends AccessibilityService {

    private static final String TAG = "CallAccessibility";
    public static final String PKG_INCALLUI = CallPackagePolicy.PKG_INCALLUI;
    public static final String PKG_TELEPHONYUI = CallPackagePolicy.PKG_TELEPHONYUI;

    private static volatile boolean serviceConnected = false;
    private static volatile CallStateModel.CallState lastObservedCallState = CallStateModel.CallState.IDLE;
    private static volatile CallAccessibilityService liveService;
    private static volatile boolean autoReplyEnabled;
    private static volatile AutoReplyFlow.Stage replyStage = AutoReplyFlow.Stage.OFF;
    private static volatile AutoReplyFlow.Failure replyFailure = AutoReplyFlow.Failure.NONE;
    public enum WindowObservation { UNOBSERVED, NO_WINDOW, OTHER_APP, PHONE_NO_CONTROLS, CALL_VISIBLE, SYSTEM_IDLE }
    private static volatile WindowObservation windowObservation = WindowObservation.UNOBSERVED;
    private static volatile int observedSpeechCount, generationRequestCount, generationResponseCount, sentReplyCount;
    private static volatile boolean generationRunning;
    private static volatile String lastFailure = "";
    private static volatile boolean modelPreparing;
    private static volatile Boolean systemCallActive;
    private static volatile boolean diagnosticInputReady, diagnosticInputMatches, diagnosticSubmitReady;
    public static boolean isDiagnosticInputReady() { return diagnosticInputReady; }
    public static boolean isDiagnosticInputMatches() { return diagnosticInputMatches; }
    public static boolean isDiagnosticSubmitReady() { return diagnosticSubmitReady; }
    public static Boolean getSystemCallActive() { return systemCallActive; }
    public static boolean hasPhoneStatePermission(Context context) {
        return context.checkSelfPermission(Manifest.permission.READ_PHONE_STATE) == PackageManager.PERMISSION_GRANTED;
    }
    public static WindowObservation getWindowObservation() { return windowObservation; }
    public static int getObservedSpeechCount() { return observedSpeechCount; }
    public static int getGenerationRequestCount() { return generationRequestCount; }
    public static int getGenerationResponseCount() { return generationResponseCount; }
    public static int getSentReplyCount() { return sentReplyCount; }
    public static boolean isGenerationRunning() { return generationRunning; }
    public static String getLastFailure() { return lastFailure; }
    public static boolean isModelPreparing() { return modelPreparing; }
    private static void clearDiagnostics() {
        observedSpeechCount = generationRequestCount = generationResponseCount = sentReplyCount = 0;
        generationRunning = false;
        lastFailure = "";
    }
    private CallHost host;
    private boolean incomingClaimed;
    private long ringingSince;
    /** The owner is on a call of their own: a second call must not be answered over it. */
    private boolean ownerOnCall;
    private long ownerCallSince;
    private boolean ringSeen, ownRecording;
    private final com.aicallagent.app.model.RecordingModeGate recordingGate = new com.aicallagent.app.model.RecordingModeGate();
    /** The owner took this call over from the AI. */
    private boolean handedOver;
    private final VoiceSwitch voiceSwitch = new VoiceSwitch(code -> { if ("DONE".equals(code)) voiceBack = true; host(this).voice(code); });
    private boolean voiceBack;
    private final RecordButton recordButton = new RecordButton(code -> host(this).recordButton(code));

    /** A growing recording file is proof enough: leave the button alone from now on. */
    public static void recordingFound() {
        CallAccessibilityService s = liveService;
        if (s != null) s.recordButton.cancel();
    }
    private java.util.List<AccessibilityNodeInfo> phoneRoots() {
        java.util.List<AccessibilityNodeInfo> roots = new java.util.ArrayList<>();
        AccessibilityNodeInfo active = getRootInActiveWindow();
        if (SamsungCallUi.trusted(active)) roots.add(active);
        for (AccessibilityWindowInfo window : getWindows()) {
            AccessibilityNodeInfo root = window.getRoot();
            if (SamsungCallUi.trusted(root) && !roots.contains(root)) roots.add(root);
        }
        return roots;
    }
    private boolean textCallVisible(AccessibilityNodeInfo root) {
        return SamsungCallUi.visible(root, SamsungCallUi.inputId())
                || SamsungCallUi.visible(root, SamsungUiProfile.PREFIX + "screen_call_message_edit_text")
                || SamsungCallUi.visible(root, SamsungUiProfile.PREFIX + "text_call_message_edit_text")
                || SamsungCallUi.visible(root, SamsungUiProfile.PREFIX + "screen_call_submit_button")
                || SamsungCallUi.visible(root, SamsungUiProfile.PREFIX + "text_call_submit_button");
    }
    /** Only the owner's own voice calls reach this: calls the AI holds never set ownerOnCall. */
    private void driveOwnRecording(Boolean active, Boolean ringing, boolean idle) {
        try {
            if (idle) { handedOver = voiceBack = false; voiceSwitch.cancel(); }
            boolean mine = (ownerOnCall || handedOver) && Boolean.TRUE.equals(active);
            java.util.List<AccessibilityNodeInfo> roots = mine ? phoneRoots() : java.util.Collections.emptyList();
            boolean text = false;
            for (AccessibilityNodeInfo root : roots) if (textCallVisible(root)) { text = true; break; }
            if (handedOver && voiceSwitch.isArmed()) {
                boolean timer = false;
                for (AccessibilityNodeInfo root : roots) if (SamsungCallUi.connectedTimer(root) >= 0) { timer = true; break; }
                if (roots.isEmpty()) bringCallScreen("VOICE_SWITCH");
                voiceSwitch.step(roots, text, timer, SystemClock.uptimeMillis());
            }
            // From here on it is a voice call like the owner's own, and may be recorded like one.
            if (voiceBack) { voiceBack = false; recordingGate.reset(); text = false; }
            switch (recordingGate.observe(mine, ringing, idle, text)) {
                case START -> { ownRecording = host(this).ownCallStarted(); if (ownRecording) recordButton.arm(); }
                case ABORT -> { recordButton.cancel(); if (ownRecording) host(this).ownCallBecameText(); ownRecording = false; }
                case FINISH -> { recordButton.cancel(); if (ownRecording) host(this).ownCallEnded(); ownRecording = false; }
                default -> { }
            }
            if (ownRecording && recordButton.isArmed()) {
                boolean connected = false;
                for (AccessibilityNodeInfo root : roots) if (SamsungCallUi.connectedTimer(root) >= 0) { connected = true; break; }
                recordButton.step(roots, connected, SystemClock.uptimeMillis());
            }
        } catch (RuntimeException unavailable) {
            Log.w(TAG, "OWN_RECORDING " + unavailable.getClass().getSimpleName());
        }
    }

    /** The one accessibility service, for work the owner asked for in another app. Null while it is off. */
    public static CallAccessibilityService live() { return liveService; }
    private boolean workingInApps;
    /**
     * Listens to other apps only while a job runs in one. Without their events the system would hand out
     * stale screens. Outside a job the service sees nothing but the phone app.
     */
    public static boolean workInApps(boolean on) {
        CallAccessibilityService s = liveService;
        if (s == null) return false;
        s.workingInApps = on;
        if (s.diagnosticEventsExpanded) return true;
        AccessibilityServiceInfo info = s.getServiceInfo();
        if (info == null) return false;
        info.packageNames = on ? null : new String[]{PKG_INCALLUI, PKG_TELEPHONYUI};
        // Typing key by key, for pages that do not notice text that is put in all at once.
        if (android.os.Build.VERSION.SDK_INT >= 33) {
            if (on) info.flags |= AccessibilityServiceInfo.FLAG_INPUT_METHOD_EDITOR;
            else info.flags &= ~AccessibilityServiceInfo.FLAG_INPUT_METHOD_EDITOR;
        }
        shortNotice = "";
        try { s.setServiceInfo(info); return true; }
        catch (IllegalStateException | SecurityException e) { return false; }
    }
    private static volatile String shortNotice = "";
    private static volatile long shortNoticeAt;
    /** What an app said in a message that goes away by itself, if it was after [since] (elapsedRealtime). */
    public static String shortNotice(long since) { return shortNoticeAt >= since ? shortNotice : ""; }
    private static volatile long screenChangedAt;
    /** When something last changed on the screen of the app being worked in (elapsedRealtime). Kept only while a job runs. */
    public static long screenChangedAt() { return screenChangedAt; }
    /** Hears the notifications of other apps while the owner is being led through one of them. */
    public interface NoticeSink { void heard(String app, android.app.Notification notice); }
    public static volatile NoticeSink noticeSink;
    /** A call is ringing, connected or being placed: other work has to step aside. */
    public static boolean phoneBusy() {
        CallAccessibilityService s = liveService;
        return s != null && (s.outgoing.busy() || s.incomingClaimed || Boolean.TRUE.equals(s.readSystemCallActive())
                || Boolean.TRUE.equals(s.readSystemRinging()));
    }
    /** Presses the record button now, for captions the owner asked for during a call. False when no voice call of theirs runs. */
    public static boolean startRecording() {
        CallAccessibilityService s = liveService;
        if (s == null || !(s.ownerOnCall || s.handedOver) || s.voiceSwitch.isArmed() || !Boolean.TRUE.equals(s.readSystemCallActive())) return false;
        if (s.ownRecording) return true;
        s.ownRecording = host(s).ownCallStarted();
        if (s.ownRecording) s.recordButton.arm();
        return s.ownRecording;
    }
    /** The AI is on this call, or is about to take it. */
    public static boolean holdsCall() {
        CallAccessibilityService s = liveService;
        return s != null && (s.outgoing.busy() || s.incomingClaimed);
    }
    private static CallHost host(CallAccessibilityService service) {
        if (service.host == null) service.host = com.hitel.ssai.CallCenter.host(service);
        return service.host;
    }
    /** Applies the owner's switches: starts or stops waiting for calls. */
    public static void sync() {
        CallAccessibilityService s = liveService;
        if (s == null || s.outgoing.busy() || s.incomingClaimed) return;
        boolean wanted = host(s).answersCalls();
        boolean running = s.flow.isEnabled() || modelPreparing;
        if (wanted && running && s.replyEngine == host(s).engine()) return;
        if (running || wanted) setAutoReplyEnabled(wanted);
    }
    /** The AI stops and the owner carries on in the phone app. */
    public static void takeOver() {
        CallAccessibilityService s = liveService;
        if (s == null) return;
        s.generation++;
        s.cancelLlm();
        boolean taken = s.incomingClaimed || s.outgoing.busy();
        s.flow.handOver();
        s.stepBack();
        s.publish();
        if (taken) { s.handedOver = true; s.voiceBack = false; s.voiceSwitch.arm(SystemClock.uptimeMillis()); }
        s.bringAttempts = 0; s.lastBringToFront = 0;
        s.bringCallScreen("OWNER_TAKES_OVER");
    }
    public static void hangUp() {
        CallAccessibilityService s = liveService;
        if (s == null) return;
        s.generation++;
        s.cancelLlm();
        s.flow.handOver();
        s.stepBack();
        s.endCall();
        s.publish();
    }
    /** An outgoing call that is not connected yet must not be picked up by the AI later. */
    private void stepBack() {
        if (outgoing.phase() == com.aicallagent.app.model.OutgoingCallGate.Phase.PREPARING)
            clearOutgoing("OUTGOING_PREPARATION_ABORTED");
        else outgoing.block();
    }
    public static void showCall() {
        CallAccessibilityService s = liveService;
        if (s == null) return;
        s.bringAttempts = 0; s.lastBringToFront = 0;
        s.bringCallScreen("OWNER_ASKED");
    }
    @SuppressWarnings("deprecation")
    private boolean endCall() {
        TelecomManager tm = getSystemService(TelecomManager.class);
        if (tm == null || checkSelfPermission(Manifest.permission.ANSWER_PHONE_CALLS)
                != PackageManager.PERMISSION_GRANTED) return false;
        try {
            boolean accepted = tm.endCall();
            Log.i(TAG, "END_CALL accepted=" + accepted);
            return accepted;
        } catch (RuntimeException e) {
            Log.w(TAG, "END_CALL_FAILED " + e.getClass().getSimpleName());
            return false;
        }
    }
    /** The last line is still being spoken when it leaves the input box. */
    private void endAfterSpeech(String line) {
        final long call = generation;
        handler.postDelayed(() -> {
            if (liveService == this && generation == call && flow.isClosed()) endCall();
        }, Math.min(30_000, 2500 + line.length() * 190L));
    }
    private String lastSentLine() {
        java.util.List<com.aicallagent.app.model.CallConversation.Message> lines = flow.getConversation();
        return lines.isEmpty() ? "" : lines.get(lines.size() - 1).content;
    }
    private void finishIncoming() {
        if (!incomingClaimed) return;
        incomingClaimed = false;
        host(this).incomingEnded();
    }
    public static boolean isSamsungPhone(Context context) {
        TelecomManager tm = context.getSystemService(TelecomManager.class);
        try { return tm != null && "com.samsung.android.dialer".equals(tm.getDefaultDialerPackage()); }
        catch (RuntimeException e) { return false; }
    }
    private final AutoReplyFlow flow = new AutoReplyFlow();
    private CallLifecycle callLifecycle = new CallLifecycle();
    private AutoReplyFlow.Snapshot diagnosticScreen = new AutoReplyFlow.Snapshot();
    private String lastDiagnostic = "";
    private String lastSpeechIdentityDiagnostic = "";
    private boolean diagnosticEventsExpanded;
    private final SendEventDiagnostics sendEventDiagnostics = new SendEventDiagnostics();
    private final IncomingCallGate incomingCallGate = new IncomingCallGate();
    private final InputTrace inputTrace = new InputTrace(SystemClock::uptimeMillis,
            line -> Log.i(TAG, "InputTrace " + line));
    private final Handler handler = new Handler(Looper.getMainLooper());
    private long generation;
    private boolean driving;
    private final com.aicallagent.app.model.OutgoingCallGate outgoing = new com.aicallagent.app.model.OutgoingCallGate();
    private String outgoingNumber;
    private boolean outgoingOnly;
    private static volatile String outgoingStatus = "";
    public static String getOutgoingStatus() { return outgoingStatus; }
    public static boolean isOutgoingBusy() {
        CallAccessibilityService s = liveService;
        return s != null && s.outgoing.busy();
    }
    public static boolean requestOutgoing(String number) {
        CallAccessibilityService s = liveService;
        if (s == null || Looper.myLooper() != Looper.getMainLooper() || s.outgoing.busy()
                || modelPreparing || !s.samsungDefaultPhone() || !SamsungCallUi.outgoingSupported()
                || !hasPhoneStatePermission(s)
                || s.checkSelfPermission(Manifest.permission.CALL_PHONE) != PackageManager.PERMISSION_GRANTED
                || !Boolean.FALSE.equals(s.readSystemCallActive())
                || !Boolean.FALSE.equals(s.readSystemRinging())) return false;
        if (number == null || !number.matches("[+]?[0-9]{7,15}")) return false;
        TelecomManager tm = s.getSystemService(TelecomManager.class);
        if (tm == null) return false;
        try { TelephonyManager tel = s.getSystemService(TelephonyManager.class); if (tel == null || tel.isEmergencyNumber(number)) return false; }
        catch (RuntimeException e) { return false; }
        if (s.flow.isEnabled() && s.flow.getStage() != AutoReplyFlow.Stage.WAIT_INCOMING) return false;
        boolean alreadyEnabled = s.flow.isEnabled();
        if (!alreadyEnabled) setAutoReplyEnabled(true);
        if (!s.outgoing.begin(SystemClock.uptimeMillis())) return false;
        s.outgoingOnly = !alreadyEnabled;
        s.outgoingNumber = number;
        s.outgoingStatus("OUTGOING_PREPARING");
        s.handler.removeCallbacks(s.tick); s.handler.post(s.tick);
        return true;
    }
    private void outgoingStatus(String status) {
        if (status.equals(outgoingStatus)) return;
        Log.i(TAG, status);
        outgoingStatus = status;
        host(this).outgoingStatus(status);
    }
    private void clearOutgoing(String status) {
        boolean stop = outgoingOnly;
        outgoing.reset(); outgoingNumber = null; outgoingOnly = false;
        outgoingStatus(status);
        outgoingStatus = "";
        if (stop) {
            generation++; incomingCallGate.reset(); cancelLlm(); flow.disable(); releaseModel();
        }
    }
    private boolean driveOutgoing(Boolean active, Boolean ringing, boolean idle, long now) {
        com.aicallagent.app.model.OutgoingCallGate.Phase phase = outgoing.phase();
        if (phase == com.aicallagent.app.model.OutgoingCallGate.Phase.IDLE) return false;
        if (phase == com.aicallagent.app.model.OutgoingCallGate.Phase.PREPARING) {
            if (outgoing.preparationExpired(now) || Boolean.TRUE.equals(active) || Boolean.TRUE.equals(ringing)
                    || (!modelPreparing && !flow.isEnabled())) {
                clearOutgoing("OUTGOING_PREPARATION_ABORTED"); return true;
            }
            if (Boolean.FALSE.equals(active) && Boolean.FALSE.equals(ringing)
                    && flow.isEnabled() && flow.getStage() == AutoReplyFlow.Stage.WAIT_INCOMING
                    && replyEngine != null && replyEngine.isReady(this)) {
                String number = outgoingNumber;
                outgoingNumber = null;
                TelecomManager tm = getSystemService(TelecomManager.class);
                try {
                    TelephonyManager tel = getSystemService(TelephonyManager.class);
                    if (tm == null || tel == null || !samsungDefaultPhone() || tel.isEmergencyNumber(number)) {
                        clearOutgoing("OUTGOING_REJECTED"); return true;
                    }
                    outgoing.submitted(now);
                    callLifecycle = new CallLifecycle();
                    bringAttempts = 0; lastBringToFront = 0;
                    clearDiagnostics();
                    tm.placeCall(android.net.Uri.fromParts("tel", number, null), new Bundle());
                    outgoingStatus("OUTGOING_DIALING");
                } catch (RuntimeException e) { clearOutgoing("OUTGOING_DIAL_FAILED"); }
            }
            return true;
        }
        if (outgoing.ended(idle) || outgoing.neverStarted(now)) {
            flow.confirmCallEnded();
            clearOutgoing("OUTGOING_ENDED"); return true;
        }
        if (phase == com.aicallagent.app.model.OutgoingCallGate.Phase.CONNECTED) return flow.getStage() == AutoReplyFlow.Stage.WAIT_INCOMING;
        if (phase == com.aicallagent.app.model.OutgoingCallGate.Phase.BLOCKED) return true;
        AccessibilityNodeInfo root = selectCallRoot();
        int timer = SamsungCallUi.connectedTimer(root);
        if (outgoing.observe(active, ringing, timer, now)) {
            if (!flow.beginConnectedOutgoing(now)) {
                clearOutgoing("OUTGOING_FLOW_REJECTED"); return true;
            }
            outgoingStatus("OUTGOING_CONNECTED");
            CallHost.Line line = host(this).begin(false);
            flow.setOpening(line.text, line.close);
            return false;
        }
        if (outgoing.phase() == com.aicallagent.app.model.OutgoingCallGate.Phase.BLOCKED) {
            outgoingStatus("OUTGOING_CONNECTION_UNCONFIRMED");
            // Nobody answered in time. Do not leave the line ringing.
            if (!Boolean.TRUE.equals(ringing)) endCall();
        }
        else if (Boolean.TRUE.equals(active) && timer < 0) bringCallScreen("OUTGOING_WAIT_TIMER");
        return true;
    }
    private long lastBringToFront;
    private int bringAttempts;
    private boolean lastSystemRinging;
    private long lastLegacyOpen;
    private void prepareLegacyIncoming(AccessibilityNodeInfo root) {
        AccessibilityNodeInfo target = SamsungCallUi.legacyFloatingTarget(root);
        if (target == null) {
            bringCallScreen("LEGACY_RINGING_POPUP");
            return;
        }
        long now = SystemClock.uptimeMillis();
        if (lastLegacyOpen != 0 && now - lastLegacyOpen < 2000) return;
        if (!Boolean.TRUE.equals(readSystemRinging())) return;
        lastLegacyOpen = now;
        if (SamsungCallUi.supports(target, AccessibilityNodeInfo.ACTION_CLICK)) {
            boolean ok = target.performAction(AccessibilityNodeInfo.ACTION_CLICK);
            Log.i(TAG, "LEGACY_TEXT_OPEN method=CLICK accepted=" + ok);
            if (ok) return;
        }
        AccessibilityNodeInfo active = getRootInActiveWindow();
        AccessibilityNodeInfo fresh = SamsungCallUi.legacyFloatingTarget(active);
        if (fresh == null) { bringCallScreen("LEGACY_FLOATING_NOT_FOREGROUND"); return; }
        Rect r = SamsungCallUi.bounds(fresh);
        Path path = new Path();
        path.moveTo(r.exactCenterX(), r.exactCenterY());
        boolean queued = dispatchGesture(new GestureDescription.Builder()
            .addStroke(new GestureDescription.StrokeDescription(path, 0, 80)).build(), null, handler);
        Log.i(TAG, "LEGACY_TEXT_OPEN method=TAP queued=" + queued);
    }
    private boolean answerLegacyText() {
        if (!samsungDefaultPhone() || !Boolean.TRUE.equals(readSystemRinging())) return false;
        AccessibilityNodeInfo root = getRootInActiveWindow();
        AccessibilityNodeInfo target = SamsungCallUi.legacyIncomingTextTarget(root);
        if (target == null) return false;
        Rect button = SamsungCallUi.bounds(target);
        Rect window = SamsungCallUi.bounds(root);
        float margin = 12f * getResources().getDisplayMetrics().density;
        float distance = Math.max(button.height() * 1.8f, 128f * getResources().getDisplayMetrics().density);
        float x = button.exactCenterX(), y = button.exactCenterY();
        float end = Math.max(window.top + margin, y - distance);
        if (y - end < button.height() * 0.7f || !window.contains((int)x, (int)end)) return false;
        Path swipe = new Path();
        swipe.moveTo(x, y); swipe.lineTo(x, end);
        return dispatchGesture(new GestureDescription.Builder()
            .addStroke(new GestureDescription.StrokeDescription(swipe, 0, 350)).build(),
            new GestureResultCallback() {
                @Override public void onCompleted(GestureDescription g) { Log.i(TAG, "LEGACY_ANSWER_SWIPE_COMPLETED"); }
                @Override public void onCancelled(GestureDescription g) { Log.w(TAG, "LEGACY_ANSWER_SWIPE_CANCELLED"); }
            }, handler);
    }

    private boolean samsungDefaultPhone() { return isSamsungPhone(this); }
    private AccessibilityNodeInfo selectCallRoot() {
        AccessibilityNodeInfo best = getRootInActiveWindow();
        int bestScore = rootScore(best);
        for (AccessibilityWindowInfo window : getWindows()) {
            AccessibilityNodeInfo root = window.getRoot();
            int score = rootScore(root);
            if (score > bestScore) { best = root; bestScore = score; }
        }
        return bestScore < 0 ? null : best;
    }
    private int rootScore(AccessibilityNodeInfo root) {
        if (!SamsungCallUi.trusted(root)) return -1;
        int score = 1;
        if (SamsungCallUi.visible(root, SamsungCallUi.inputId())) score += 100;
        if (SamsungCallUi.buttonTarget(root, AutoReplyFlow.Action.OPEN_TEXT) != null) score += 50;
        if (SamsungCallUi.buttonTarget(root, AutoReplyFlow.Action.OPEN_ASSIST) != null) score += 30;
        if (SamsungCallUi.legacyIncomingTextTarget(root) != null) score += 80;
        if (SamsungCallUi.legacyFloatingTarget(root) != null) score += 20;
        if (SamsungCallUi.visible(root, CallStateModel.ID_ANSWER_CONTAINER)) score += 10;
        if (SamsungCallUi.visible(root, CallStateModel.ID_CALL_TIME)) score += 5;
        if (SamsungCallUi.visible(root, SamsungUiProfile.PREFIX + "accept_btn")) score += 8;
        return score;
    }
    private void bringCallScreen(String reason) {
        long now = SystemClock.uptimeMillis();
        if (bringAttempts >= 4 || (lastBringToFront != 0 && now - lastBringToFront < 1500)) return;
        lastBringToFront = now;
        bringAttempts++;
        try {
            TelecomManager tm = getSystemService(TelecomManager.class);
            if (tm != null && samsungDefaultPhone()) {
                tm.showInCallScreen(false);
                Log.i(TAG, "CALL_SCREEN_REQUEST reason=" + reason + " attempt=" + bringAttempts);
            }
        } catch (RuntimeException e) { Log.w(TAG, "CALL_SCREEN_REQUEST_FAILED " + e.getClass().getSimpleName()); }
    }
    private AutoReplyFlow.Snapshot systemIncomingSnapshot() {
        AutoReplyFlow.Snapshot s = new AutoReplyFlow.Snapshot();
        s.allowedWindow = true;
        s.incoming = true;
        return s;
    }
    private boolean answerSystemCall() {
        if (!samsungDefaultPhone() || !Boolean.TRUE.equals(readSystemRinging())) return false;
        TelecomManager tm = getSystemService(TelecomManager.class);
        if (tm == null || checkSelfPermission(Manifest.permission.ANSWER_PHONE_CALLS)
                != PackageManager.PERMISSION_GRANTED) {
            Log.w(TAG, "ANSWER_PHONE_CALLS_PERMISSION_MISSING");
            return false;
        }
        try {
            tm.acceptRingingCall(android.telecom.VideoProfile.STATE_AUDIO_ONLY);
            Log.i(TAG, "ANSWER_REQUEST_SUBMITTED method=TELECOM");
            return true;
        } catch (RuntimeException e) {
            Log.w(TAG, "ANSWER_REQUEST_FAILED " + e.getClass().getSimpleName());
            return false;
        }
    }
    private ReplyEngine replyEngine;
    private final CallReplyGate replyGate = new CallReplyGate();
    private CallReplyGate.Ticket activeReply;
    private Runnable pendingReplyStart;

    private void cancelLlm() {
        boolean pending = activeReply != null;
        replyGate.cancel(); activeReply = null;
        if (pendingReplyStart != null) handler.removeCallbacks(pendingReplyStart);
        pendingReplyStart = null;
        if (pending && replyEngine != null) replyEngine.cancel(this);
        generationRunning = false;
    }
    private void releaseModel() {
        modelPreparing = false;
        if (replyEngine != null) replyEngine.release(this);
    }
    private final Runnable tick = new Runnable() {
        @Override public void run() {
            drive();
            if (liveService == CallAccessibilityService.this) {
                handler.postDelayed(this, flow.isEnabled() ? 100 : Boolean.TRUE.equals(systemCallActive) ? 250 : 1000);
            }
        }
    };

    public static boolean isAutoReplyEnabled() { return autoReplyEnabled; }
    public static AutoReplyFlow.Stage getReplyStage() { return replyStage; }
    public static AutoReplyFlow.Failure getReplyFailure() { return replyFailure; }

    /** Called only from the Activity on the main thread. No persistent opt-in. */
    public static void setAutoReplyEnabled(boolean enabled) {
        CallAccessibilityService service = liveService;
        if (service == null || Looper.myLooper() != Looper.getMainLooper()) return;
        service.outgoing.reset();
        service.outgoingNumber = null;
        service.outgoingOnly = false;
        service.generation++;
        service.incomingCallGate.reset();
        service.cancelLlm();
        service.flow.disable();
        service.releaseModel();
        if (enabled && hasPhoneStatePermission(service)) {
            clearDiagnostics();
            service.replyEngine = host(service).engine();
            final long preparation = service.generation;
            modelPreparing = true;
            boolean started = service.replyEngine.prepareForCalls(service, (unused, error) -> service.handler.post(() -> {
                if (liveService != service || preparation != service.generation || !modelPreparing) return;
                modelPreparing = false;
                if (error.isEmpty() && service.replyEngine.isReady(service)) {
                    service.flow.enable(SamsungCallUi.read(service.selectCallRoot(), false), SystemClock.uptimeMillis());
                } else {
                    lastFailure = error.isEmpty() ? "LOAD_FAILED" : error;
                    service.releaseModel();
                    host(service).engineUnavailable(lastFailure);
                }
                service.publish();
                service.drive();
            }));
            if (!started) {
                modelPreparing = false;
                lastFailure = service.replyEngine.preparationError();
                host(service).engineUnavailable(lastFailure);
            }
        }
        service.publish();
        service.handler.removeCallbacks(service.tick);
        service.handler.post(service.tick);
    }

    public static boolean isServiceConnected() {
        return serviceConnected;
    }

    public static CallStateModel.CallState getLastObservedCallState() {
        return lastObservedCallState;
    }

    @Override
    protected void onServiceConnected() {
        super.onServiceConnected();
        AccessibilityServiceInfo cfg = getServiceInfo();
        if (cfg != null) {
            cfg.flags |= AccessibilityServiceInfo.FLAG_RETRIEVE_INTERACTIVE_WINDOWS | AccessibilityServiceInfo.FLAG_REPORT_VIEW_IDS;
            cfg.eventTypes |= AccessibilityEvent.TYPE_WINDOWS_CHANGED;
            setServiceInfo(cfg);
        }
        reset();
        liveService = this;
        SamsungCallUi.configure(this);
        serviceConnected = true;
        handler.post(tick);
        Log.i(TAG, "AccessibilityService connected.");
        sync();
    }

    @Override
    public boolean onUnbind(Intent intent) {
        reset();
        Log.i(TAG, "AccessibilityService unbound.");
        return super.onUnbind(intent);
    }

    @Override
    public void onDestroy() {
        reset();
        Log.i(TAG, "AccessibilityService destroyed.");
        super.onDestroy();
    }

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {
        if (event == null) {
            return;
        }

        CharSequence eventPkg = event.getPackageName();
        int kind = event.getEventType();
        if (workingInApps && eventPkg != null && (kind == AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED || kind == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED)) {
            String from = eventPkg.toString();
            if (!from.equals(getPackageName()) && !from.equals("com.android.systemui") && !from.contains("honeyboard")) screenChangedAt = SystemClock.elapsedRealtime();
        }
        if (workingInApps && kind == AccessibilityEvent.TYPE_NOTIFICATION_STATE_CHANGED && eventPkg != null && !eventPkg.toString().equals(getPackageName())
                && !(event.getParcelableData() instanceof android.app.Notification) && !event.getText().isEmpty()) {
            shortNotice = android.text.TextUtils.join(" ", event.getText()); shortNoticeAt = SystemClock.elapsedRealtime();
        }
        NoticeSink sink = noticeSink;
        if (sink != null && eventPkg != null && event.getEventType() == AccessibilityEvent.TYPE_NOTIFICATION_STATE_CHANGED
                && event.getParcelableData() instanceof android.app.Notification) {
            try { sink.heard(eventPkg.toString(), (android.app.Notification) event.getParcelableData()); }
            catch (RuntimeException e) { Log.w(TAG, "NOTICE_SINK", e); }
        }
        if (diagnosticEventsExpanded && SendEventDiagnostics.shouldExpand(flow.isEnabled(), flow.getStage())) {
            boolean knownSource = CallPackagePolicy.isAllowedPackage(eventPkg)
                    || "com.android.systemui".contentEquals(eventPkg == null ? "" : eventPkg);
            boolean toast = knownSource && "android.widget.Toast".contentEquals(
                    event.getClassName() == null ? "" : event.getClassName());
            Log.i(TAG, "SendEventTrace " + sendEventDiagnostics.record(eventPkg, event.getEventType(), toast, () -> {
                for (CharSequence text : event.getText()) {
                    if (SpeechBusyNotice.matchesText(text)) return true;
                }
                return false;
            }));
        }
        if (event.getEventType() == AccessibilityEvent.TYPE_WINDOWS_CHANGED) {
            drive(); return;
        }
        if (eventPkg == null || !isAllowedPackage(eventPkg.toString())) {
            return;
        }

        boolean notificationEvent = event.getEventType() == AccessibilityEvent.TYPE_NOTIFICATION_STATE_CHANGED;
        boolean windowStateEvent = event.getEventType() == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED;
        boolean toastClass = "android.widget.Toast".contentEquals(
                event.getClassName() == null ? "" : event.getClassName());
        boolean notificationData = event.getParcelableData() != null;
        boolean transientNotice = SpeechBusyNotice.isTransientNotice(notificationEvent, windowStateEvent,
                event.getClassName(), notificationData);
        boolean matched = false;
        if (transientNotice && flow.isEnabled()) {
            for (CharSequence text : event.getText()) {
                if (SpeechBusyNotice.matches(eventPkg, true, text)) {
                    matched = true;
                    boolean accepted = Boolean.TRUE.equals(readSystemCallActive())
                            && flow.speechRejected(SamsungCallUi.read(selectCallRoot(), true,
                            flow.getReplyText()), event.getEventTime(), SystemClock.uptimeMillis());
                    Log.i(TAG, "SpeechBusyNotice accepted=" + accepted);
                    publish();
                    break;
                }
            }
        }
        if (flow.isEnabled() && (notificationEvent || windowStateEvent)
                && (flow.getStage() == AutoReplyFlow.Stage.VERIFY_SENT
                || flow.getStage() == AutoReplyFlow.Stage.WAIT_SPEECH)) {
            long age = SystemClock.uptimeMillis() - event.getEventTime();
            Log.i(TAG, "SpeechNoticeEvent kind=" + (notificationEvent ? "NOTIFICATION" : "WINDOW_STATE")
                    + " toast_class=" + toastClass + " notification_data=" + notificationData
                    + " eligible=" + transientNotice + " matched=" + matched
                    + " age_ms=" + Math.min(60_001, Math.max(-1, age)));
        }
        drive();
    }

    @Override
    public void onInterrupt() {
        outgoing.reset(); outgoingNumber = null; outgoingOnly = false;
        outgoingStatus("OUTGOING_INTERRUPTED");
        outgoingStatus = "";
        finishIncoming();
        generation++;
        incomingCallGate.reset();
        cancelLlm();
        releaseModel();
        flow.disable();
        publish();
        Log.i(TAG, "AccessibilityService interrupted.");
        sync();
    }

    private void reset() {
        if (outgoing.busy()) outgoingStatus("OUTGOING_INTERRUPTED");
        finishIncoming();
        if (ownRecording) host(this).ownCallEnded();
        ownRecording = ownerOnCall = ringSeen = handedOver = voiceBack = false; ringingSince = 0;
        voiceSwitch.cancel();
        recordingGate.reset(); recordButton.cancel();
        outgoing.reset(); outgoingNumber = null; outgoingOnly = false;
        outgoingStatus = "";
        generation++;
        incomingCallGate.reset();
        cancelLlm();
        releaseModel();
        flow.disable();
        handler.removeCallbacks(tick);
        if (liveService == this) liveService = null;
        serviceConnected = false;
        lastObservedCallState = CallStateModel.CallState.IDLE;
        systemCallActive = null;
        callLifecycle = new CallLifecycle();
        diagnosticScreen = new AutoReplyFlow.Snapshot();
        windowObservation = WindowObservation.UNOBSERVED;
        clearDiagnostics();
        publish();
    }

    private void publish() {
        updateDiagnosticEventScope();
        autoReplyEnabled = flow.isEnabled();
        replyStage = flow.getStage();
        replyFailure = flow.getFailure();
        if (incomingClaimed || outgoing.busy()) host(this).progress(replyStage, replyFailure, flow.getConversation());
        diagnosticInputReady = diagnosticScreen.inputReady;
        diagnosticInputMatches = diagnosticScreen.inputMatchesReply;
        diagnosticSubmitReady = diagnosticScreen.submitReady;
        String diagnostic = ReplyDiagnostics.describe(replyStage, replyFailure, diagnosticScreen,
                generationRequestCount, generationResponseCount, sentReplyCount);
        if (!diagnostic.equals(lastDiagnostic)) {
            lastDiagnostic = diagnostic;
            Log.i(TAG, "FlowDiagnostic " + diagnostic);
        }
    }

    private void updateDiagnosticEventScope() {
        boolean expand = Boolean.TRUE.equals(systemCallActive)
                && SendEventDiagnostics.shouldExpand(flow.isEnabled(), flow.getStage());
        if (expand == diagnosticEventsExpanded) return;
        AccessibilityServiceInfo info = getServiceInfo();
        if (info == null) {
            diagnosticEventsExpanded = false;
            sendEventDiagnostics.clear();
            return;
        }
        info.eventTypes = expand ? AccessibilityEvent.TYPES_ALL_MASK
                : AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED | AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED
                | AccessibilityEvent.TYPE_VIEW_FOCUSED | AccessibilityEvent.TYPE_NOTIFICATION_STATE_CHANGED
                | AccessibilityEvent.TYPE_WINDOWS_CHANGED;
        info.packageNames = expand || workingInApps ? null : new String[]{PKG_INCALLUI, PKG_TELEPHONYUI};
        try {
            setServiceInfo(info);
            diagnosticEventsExpanded = expand;
            sendEventDiagnostics.clear();
            Log.i(TAG, "SendEventScope expanded=" + expand);
        } catch (IllegalStateException | SecurityException exception) {
            Log.i(TAG, "SendEventScope update_failed=true");
            // On a failed scope change stop automation and let the next publish restore the filter.
            flow.disable();
        }
    }

    private void observeDiagnostic(AutoReplyFlow.Snapshot screen) {
        String identityDiagnostic = "available=" + AutoReplyFlow.hasRemoteIdentities(screen)
                + " observed=" + screen.remoteCount;
        if (!identityDiagnostic.equals(lastSpeechIdentityDiagnostic)) {
            lastSpeechIdentityDiagnostic = identityDiagnostic;
            Log.i(TAG, "SpeechIdentity " + identityDiagnostic);
        }
        // Retain only flags/counts. No node, bounds, greeting, caller or reply strings.
        diagnosticScreen = new AutoReplyFlow.Snapshot();
        diagnosticScreen.allowedWindow = screen.allowedWindow;
        diagnosticScreen.textCall = screen.textCall;
        diagnosticScreen.inputReady = screen.inputReady;
        diagnosticScreen.inputFocused = screen.inputFocused;
        diagnosticScreen.inputEmpty = screen.inputEmpty;
        diagnosticScreen.inputMatchesReply = screen.inputMatchesReply;
        diagnosticScreen.submitReady = screen.submitReady;
        diagnosticScreen.remoteCount = screen.remoteCount;
    }

    private Boolean readSystemCallActive() {
        if (!hasPhoneStatePermission(this)) return null;
        try {
            TelecomManager telecom = getSystemService(TelecomManager.class);
            return telecom == null ? null : telecom.isInCall();
        } catch (SecurityException | IllegalStateException exception) {
            return null;
        }
    }

    private Boolean readSystemRinging() {
        if (!hasPhoneStatePermission(this)) return null;
        try {
            TelephonyManager telephony = getSystemService(TelephonyManager.class);
            if (telephony == null) return null;
            android.telephony.SubscriptionManager subscriptions = getSystemService(android.telephony.SubscriptionManager.class);
            if (subscriptions != null) {
                java.util.List<android.telephony.SubscriptionInfo> active = subscriptions.getActiveSubscriptionInfoList();
                if (active != null && !active.isEmpty()) {
                    for (android.telephony.SubscriptionInfo sim : active) {
                        if (telephony.createForSubscriptionId(sim.getSubscriptionId()).getCallStateForSubscription()
                                == TelephonyManager.CALL_STATE_RINGING) return true;
                    }
                    return false;
                }
            }
            return telephony.getCallStateForSubscription() == TelephonyManager.CALL_STATE_RINGING;
        } catch (SecurityException | IllegalStateException | UnsupportedOperationException exception) {
            return null;
        }
    }

    private void drive() {
        if (driving || liveService != this) return;
        driving = true;
        try {
            systemCallActive = readSystemCallActive();
            Boolean ringing = readSystemRinging();
            if (Boolean.TRUE.equals(ringing) && !lastSystemRinging) {
                bringAttempts = 0; lastBringToFront = 0; lastLegacyOpen = 0;
                Log.i(TAG, "SYSTEM_RINGING");
                ringingSince = SystemClock.uptimeMillis();
                host(this).ringing();
            }
            if (ringing != null) lastSystemRinging = ringing;
            boolean idle = callLifecycle.observe(systemCallActive, SystemClock.uptimeMillis());
            inputTrace.systemState(systemCallActive, idle);
            if (Boolean.TRUE.equals(ringing)) ringSeen = true;
            if (idle) { ownerOnCall = ringSeen = false; ownerCallSince = 0; finishIncoming(); }
            else if (Boolean.TRUE.equals(systemCallActive) && Boolean.FALSE.equals(ringing)
                    && !incomingClaimed && !outgoing.busy()) {
                // Two system services report this; let them agree before calling it the owner's call.
                if (ownerCallSince == 0) ownerCallSince = SystemClock.uptimeMillis();
                else if (ringSeen || SystemClock.uptimeMillis() - ownerCallSince > 1500) ownerOnCall = true;
            } else ownerCallSince = 0;
            driveOwnRecording(systemCallActive, ringing, idle);
            if (driveOutgoing(systemCallActive, ringing, idle, SystemClock.uptimeMillis())) {
                publish(); return;
            }
            if (systemCallActive == null) {
                incomingCallGate.reset();
                // No effects while the system state is unknown; do not discard the loaded model.
                publish();
                return;
            }
            if (idle) {
                bringAttempts = 0; lastBringToFront = 0;
                incomingCallGate.reset();
                observeDiagnostic(new AutoReplyFlow.Snapshot());
                if (flow.confirmCallEnded()) generation++;
                cancelLlm();
                if (lastObservedCallState != CallStateModel.CallState.IDLE) {
                    lastObservedCallState = CallStateModel.CallState.ENDED;
                }
                // A retained text-call hierarchy cannot revive a call the system ended.
                windowObservation = WindowObservation.SYSTEM_IDLE;
                publish();
                return;
            }
            if (Boolean.FALSE.equals(systemCallActive)) {
                incomingCallGate.reset();
                // Await stable idle without acting on a hierarchy retained after hangup.
                publish();
                return;
            }
            AccessibilityNodeInfo root = selectCallRoot();
            if (SamsungCallUi.trusted(root)) {
                Set<String> ids = extractVisibleKnownViewIds(root);
                windowObservation = CallStateModel.determineState(ids) == CallStateModel.CallState.IDLE
                        ? WindowObservation.PHONE_NO_CONTROLS : WindowObservation.CALL_VISIBLE;
                lastObservedCallState = CallStateModel.lastObserved(lastObservedCallState, ids);
            } else {
                windowObservation = root == null ? WindowObservation.NO_WINDOW : WindowObservation.OTHER_APP;
            }
            AutoReplyFlow.Snapshot screen = SamsungCallUi.read(root, flow.isEnabled(), flow.getReplyText(),
                    flow.getOwnedDraft());
            inputTrace.observe(flow.isEnabled(), flow.getStage(), screen);
            if (flow.isEnabled() && flow.getStage() == AutoReplyFlow.Stage.WAIT_INCOMING) {
                if (Boolean.TRUE.equals(ringing) && (ownerOnCall
                        || !host(this).wantsCall(SystemClock.uptimeMillis() - ringingSince))) {
                    // Not ours, or not yet: the phone keeps ringing for the owner.
                    screen = new AutoReplyFlow.Snapshot();
                } else if (Boolean.TRUE.equals(ringing) && samsungDefaultPhone()) {
                    if (!SamsungCallUi.legacyIncoming()) screen = systemIncomingSnapshot();
                    else if (SamsungCallUi.legacyIncomingTextTarget(getRootInActiveWindow()) != null)
                        screen = systemIncomingSnapshot();
                    else {
                        prepareLegacyIncoming(root);
                        screen = new AutoReplyFlow.Snapshot();
                    }
                }
                screen.incoming = incomingCallGate.observe(true, ringing, screen, SystemClock.uptimeMillis());
                if (Boolean.TRUE.equals(ringing) && !screen.incoming) {
                    screen.connected = false; screen.textCall = false; screen.remoteCount = 0; screen.ended = false;
                }
            } else {
                incomingCallGate.reset();
            }
            if (Boolean.TRUE.equals(ringing) && flow.getStage() != AutoReplyFlow.Stage.WAIT_INCOMING) {
                screen.connected = false; screen.textCall = false; screen.ended = false;
                screen.assistReady = false; screen.textOptionReady = false;
            }
            if (flow.isEnabled() && Boolean.FALSE.equals(ringing) && Boolean.TRUE.equals(systemCallActive)) {
                AutoReplyFlow.Stage stage = flow.getStage();
                if ((stage == AutoReplyFlow.Stage.WAIT_CONNECTED || stage == AutoReplyFlow.Stage.WAIT_ASSIST || stage == AutoReplyFlow.Stage.WAIT_TEXT)
                        && !screen.textCall && !screen.assistReady && !screen.textOptionReady)
                    bringCallScreen("POST_ANSWER_CONTROLS_MISSING");
            }
            observeDiagnostic(screen);
            if (screen.allowedWindow && screen.textCall) observedSpeechCount = screen.remoteCount;
            AutoReplyFlow.Stage before = flow.getStage();
            if (flow.llmExpired(SystemClock.uptimeMillis())) {
                lastFailure = "TIMEOUT";
                cancelLlm();
                CallHost.Line line = host(this).trouble(lastFailure);
                flow.troubleReply(line.text, line.close, SystemClock.uptimeMillis());
            }
            AutoReplyFlow.Action action = flow.step(screen, SystemClock.uptimeMillis());
            if (before != AutoReplyFlow.Stage.WAIT_INCOMING
                    && flow.getStage() == AutoReplyFlow.Stage.WAIT_INCOMING) generation++;
            if ((before == AutoReplyFlow.Stage.VERIFY_SENT || before == AutoReplyFlow.Stage.WAIT_SPEECH)
                    && (flow.getStage() == AutoReplyFlow.Stage.WAIT_REMOTE
                    || flow.getStage() == AutoReplyFlow.Stage.WAIT_END)) {
                sentReplyCount++;
                if (flow.isClosed()) endAfterSpeech(lastSentLine());
            }
            if (flow.getStage() != AutoReplyFlow.Stage.WAIT_LLM) cancelLlm();
            publish();
            if (action != AutoReplyFlow.Action.NONE) execute(action, screen);
            publish();
        } finally {
            driving = false;
        }
    }

    private void execute(AutoReplyFlow.Action action, AutoReplyFlow.Snapshot observed) {
        if (!Boolean.TRUE.equals(readSystemCallActive())) {
            flow.actionResult(false, SystemClock.uptimeMillis());
            return;
        }
        if (action == AutoReplyFlow.Action.REQUEST_REPLY) {
            requestReply();
            return;
        }
        if (action == AutoReplyFlow.Action.ANSWER) {
            clearDiagnostics();
            boolean legacy = SamsungCallUi.legacyIncoming();
            boolean accepted = incomingCallGate.dispatch(readSystemRinging(), systemIncomingSnapshot(),
                    SystemClock.uptimeMillis(), () -> inputTrace.dispatch(action,
                            () -> legacy ? answerLegacyText() : answerSystemCall()));
            Log.i(TAG, "AnswerAction method=" + (legacy ? "LEGACY_TEXT_SWIPE" : "TELECOM") + " accepted=" + accepted);
            bringAttempts = 0; lastBringToFront = 0;
            flow.actionResult(accepted, SystemClock.uptimeMillis());
            if (accepted) {
                incomingClaimed = true;
                CallHost.Line line = host(this).begin(true);
                flow.setOpening(line.text, line.close);
            }
            return;
        }
        // Re-read immediately before an effect. Never act on a stored AccessibilityNodeInfo.
        AccessibilityNodeInfo root = selectCallRoot();
        AutoReplyFlow.Snapshot fresh = SamsungCallUi.read(root, true, flow.getReplyText(), flow.getOwnedDraft());
        if (!fresh.allowedWindow || fresh.ended || !flow.isEnabled()) {
            flow.actionResult(false, SystemClock.uptimeMillis());
            return;
        }
        boolean accepted = false;
        if (action == AutoReplyFlow.Action.CLEAR_DRAFT) {
            AccessibilityNodeInfo input = SamsungCallUi.unique(root, SamsungCallUi.inputId());
            if (input != null && flow.canClearDraft(fresh)) {
                Bundle args = new Bundle();
                args.putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, "");
                accepted = inputTrace.dispatch(action,
                        () -> input.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, args));
            }
        } else if (action == AutoReplyFlow.Action.SET_REPLY || action == AutoReplyFlow.Action.FOCUS_INPUT) {
            AccessibilityNodeInfo input = SamsungCallUi.unique(root, SamsungCallUi.inputId());
            if (fresh.textCall && fresh.inputReady && fresh.inputEmpty && input != null) {
                if (action == AutoReplyFlow.Action.FOCUS_INPUT) {
                    accepted = SamsungCallUi.supports(input, AccessibilityNodeInfo.ACTION_FOCUS)
                            && inputTrace.dispatch(action, () -> input.performAction(AccessibilityNodeInfo.ACTION_FOCUS));
                } else if (fresh.inputFocused) {
                    Bundle args = new Bundle();
                    args.putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE,
                            flow.getReplyText());
                    accepted = inputTrace.dispatch(action,
                            () -> input.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, args));
                }
            }
        } else if (action == AutoReplyFlow.Action.SEND_REPLY) {
            AccessibilityNodeInfo target = SamsungCallUi.buttonTarget(root, action);
            if (target != null) {
                try {
                    accepted = ReplySendController.dispatch(fresh, observed.replyCount,
                            () -> inputTrace.dispatch(action, () -> target.performAction(AccessibilityNodeInfo.ACTION_CLICK)));
                } catch (IllegalStateException exception) {
                    accepted = false;
                }
            }
            Log.i(TAG, "SendAction method=ACCESSIBILITY_CLICK accepted=" + accepted);
        } else if (action == AutoReplyFlow.Action.OPEN_ASSIST || action == AutoReplyFlow.Action.OPEN_TEXT) {
            dispatchMenuTouch(action, fresh, SamsungCallUi.buttonTarget(root, action));
            return;
        }
        flow.actionResult(accepted, SystemClock.uptimeMillis());
    }

    private void dispatchMenuTouch(AutoReplyFlow.Action action, AutoReplyFlow.Snapshot fresh,
                                   AccessibilityNodeInfo target) {
        final CallMenuController.GestureCompletion completion =
                new CallMenuController.GestureCompletion(action, generation);
        boolean scheduled = false;
        // buttonTarget already checks unique ID/label, visibility, clickability and root bounds.
        if (target != null) {
            Rect bounds = SamsungCallUi.bounds(target);
            scheduled = CallMenuController.dispatchTouch(action, fresh,
                    bounds.left, bounds.top, bounds.right, bounds.bottom, () -> {
                        Path path = new Path();
                        path.moveTo(bounds.exactCenterX(), bounds.exactCenterY());
                        GestureDescription gesture = new GestureDescription.Builder()
                                .addStroke(new GestureDescription.StrokeDescription(path, 0, 80)).build();
                        return inputTrace.dispatch(action, () -> dispatchGesture(gesture,
                                new GestureResultCallback() {
                                    @Override public void onCompleted(GestureDescription description) {
                                        finishMenuTouch(action, completion, true);
                                    }
                                    @Override public void onCancelled(GestureDescription description) {
                                        finishMenuTouch(action, completion, false);
                                    }
                                }, handler));
                    });
        }
        Log.i(TAG, "MenuTouch action=" + action.name() + " phase=SCHEDULED accepted=" + scheduled
                + " target=" + (target == null ? "NONE" : target.getViewIdResourceName()));
        // A queued gesture is not completion. Keep the flow pending until its callback.
        if (!scheduled) flow.actionResult(false, SystemClock.uptimeMillis());
    }

    private void finishMenuTouch(AutoReplyFlow.Action action,
                                 CallMenuController.GestureCompletion completion, boolean completed) {
        boolean applied = completion.accept(generation, liveService == this && flow.isEnabled(),
                flow.getStage(), readSystemCallActive());
        Log.i(TAG, "MenuTouch action=" + action.name() + " phase=" + (completed ? "COMPLETED" : "CANCELLED")
                + " applied=" + applied);
        if (applied) {
            flow.actionResult(completed, SystemClock.uptimeMillis());
            publish();
            drive();
        }
    }

    private void requestReply() {
        AccessibilityNodeInfo root = selectCallRoot();
        AutoReplyFlow.Snapshot fresh = SamsungCallUi.read(root, false);
        if (!Boolean.TRUE.equals(readSystemCallActive()) || !flow.isEnabled()
                || !fresh.allowedWindow || fresh.ended || !fresh.textCall
                || !fresh.inputReady || !fresh.inputEmpty) {
            flow.replyResult(null, SystemClock.uptimeMillis());
            return;
        }
        final ReplyRequest request;
        try { request = host(this).request(flow.getConversation()); }
        catch (IllegalArgumentException failure) {
            lastFailure = "CONTEXT_LIMIT".equals(failure.getMessage()) ? "CONTEXT_LIMIT" : "INVALID_RESPONSE";
            Log.w(TAG, "GenerationError " + ReplyDiagnostics.generationError(lastFailure, false));
            CallHost.Line line = host(this).trouble(lastFailure);
            flow.troubleReply(line.text, line.close, SystemClock.uptimeMillis());
            return;
        }
        final CallReplyGate.Ticket ticket = replyGate.start(generation, SystemClock.uptimeMillis());
        activeReply = ticket;
        generationRunning = true;
        lastFailure = "";
        pendingReplyStart = new Runnable() {
            private boolean deferredLogged;
            @Override public void run() {
                if (!replyGate.accepts(ticket, generation, SystemClock.uptimeMillis()) || liveService != CallAccessibilityService.this
                        || flow.getStage() != AutoReplyFlow.Stage.WAIT_LLM) return;
                drive();
                if (!replyGate.accepts(ticket, generation, SystemClock.uptimeMillis()) || flow.getStage() != AutoReplyFlow.Stage.WAIT_LLM) return;
                boolean started = replyEngine != null && replyEngine.generate(CallAccessibilityService.this, request,
                        (result, diagnostic) -> handler.post(() -> {
                    if (!replyGate.accepts(ticket, generation, SystemClock.uptimeMillis()) || liveService != CallAccessibilityService.this) {
                        Log.i(TAG, "GenerationDiscard id=" + request.diagnosticId + " reason=STALE_TICKET");
                        return;
                    }
                    drive();
                    if (!replyGate.accepts(ticket, generation, SystemClock.uptimeMillis())
                            || flow.getStage() != AutoReplyFlow.Stage.WAIT_LLM || !Boolean.TRUE.equals(readSystemCallActive())) {
                        Log.i(TAG, "GenerationDiscard id=" + request.diagnosticId + " reason=STATE_CHANGED stage=" + flow.getStage().name());
                        return;
                    }
                    lastFailure = diagnostic;
                    if (diagnostic.isEmpty()) {
                        Log.i(TAG, "GenerationResult id=" + request.diagnosticId + " disposition=MODEL_REPLY");
                        generationResponseCount++;
                        CallHost.Line line = host(CallAccessibilityService.this).interpret(result);
                        flow.replyResult(line.text, line.close, SystemClock.uptimeMillis());
                    } else {
                        // The caller always hears something, and the engine stays for the next turn or call.
                        Log.w(TAG, "GenerationError " + ReplyDiagnostics.generationError(diagnostic, true));
                        CallHost.Line line = host(CallAccessibilityService.this).trouble(diagnostic);
                        flow.troubleReply(line.text, line.close, SystemClock.uptimeMillis());
                    }
                    cancelLlm();
                    publish();
                    drive();
                }));
                if (started) {
                    generationRequestCount++;
                    Log.i(TAG, "GenerationRequest id=" + request.diagnosticId + " requests=" + generationRequestCount);
                    pendingReplyStart = null;
                } else {
                    // A cancelled native call may still be draining. The flow's 30s deadline still applies.
                    if (!deferredLogged) {
                        deferredLogged = true;
                        Log.i(TAG, "GenerationDeferred id=" + request.diagnosticId + " reason=ENGINE_NOT_READY");
                    }
                    handler.postDelayed(this, 100);
                }
            }
        };
        handler.post(pendingReplyStart);
    }

    public static boolean isAllowedPackage(String packageName) {
        return CallPackagePolicy.isAllowedPackage(packageName);
    }

    private Set<String> extractVisibleKnownViewIds(AccessibilityNodeInfo root) {
        Set<String> foundIds = new HashSet<>();
        checkAndAddVisible(root, CallStateModel.ID_ANSWER_CONTAINER, foundIds);
        checkAndAddVisible(root, CallStateModel.ID_CALL_TIME, foundIds);
        checkAndAddVisible(root, CallStateModel.ID_AI_BUTTON, foundIds);
        if (SamsungCallUi.visible(root, SamsungCallUi.textButtonId())) foundIds.add(CallStateModel.ID_TEXT_CALL_BUTTON);
        if (SamsungCallUi.visible(root, SamsungCallUi.inputId())) foundIds.add(CallStateModel.ID_TEXT_MESSAGE_EDIT);
        checkAndAddVisible(root, CallStateModel.ID_CALL_ENDED, foundIds);
        return foundIds;
    }

    private void checkAndAddVisible(AccessibilityNodeInfo root, String viewId, Set<String> target) {
        if (SamsungCallUi.visible(root, viewId)) target.add(viewId);
    }
}
