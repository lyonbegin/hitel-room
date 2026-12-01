"""Apply additive recording integration to already patched AICallAgent checkout."""
from pathlib import Path
import sys, shutil
root, ixio = map(Path, sys.argv[1:3])
here=Path(__file__).resolve().parent
java=root/"app/src/main/java"
dest=java/"app/hitel/speakeronly"
dest.mkdir(parents=True,exist_ok=True)
original=ixio/"speaker-standalone/app/src/main/java/app/hitel/speakeronly"
for name in ("SpeakerEngine","DirectPcmKoreanStt","StreamingAacPcmDecoder","IxioPcmNormalizer","PcmReadyLatestGate","IxioLiveCaptionState","IxioModelImporter","GrowingM4aSelector","TraceJournal","LatencyTrace"):
    shutil.copyfile(original/(name+".java"),dest/(name+".java"))
agent=java/"com/aicallagent/app"
for name,to in [("RecordingModeGate",agent/"model"),("RecordingSttBridge",agent),("RecordingSttActivity",dest),("RecordingSttService",dest),("RecordingModeGateTest",root/"app/src/test/java/com/aicallagent/app/model")]:
    to.mkdir(parents=True,exist_ok=True)
    shutil.copyfile(here/(name+".java"),to/(name+".java"))
def patch(p,old,new):
    s=p.read_text()
    if s.count(old)!=1: raise RuntimeError(f"anchor count {s.count(old)}: {p}: {old[:80]}")
    p.write_text(s.replace(old,new,1))
# ONLY mode-switch cancellation in the copied recognition code. Normal PCM path unchanged.
p=dest/"DirectPcmKoreanStt.java"
patch(p,"private volatile boolean inputFinished,ready,completed;","private volatile boolean inputFinished,ready,completed,modeAborted;")
patch(p,"  void finishAndWait(){","  void abortForModeSwitch(){modeAborted=true;inputFinished=true;queue.clear();}\n  void finishAndWait(){")
patch(p,"  void accept(byte[] pcm)throws IOException {","  void accept(byte[] pcm)throws IOException {\n    if(modeAborted)return;")
patch(p,'      File encoder=model("encoder.ort");','      if(modeAborted)return;\n      File encoder=model("encoder.ort");')
patch(p,"      long sdkReadyAtMs=SystemClock.elapsedRealtime();","      if(modeAborted)return;\n      long sdkReadyAtMs=SystemClock.elapsedRealtime();")
patch(p,"      while(true){","      while(!modeAborted){")
patch(p,"        long inferStarted=SystemClock.elapsedRealtime();","        if(modeAborted)break;\n        long inferStarted=SystemClock.elapsedRealtime();")
patch(p,"      if(recognizedSamples>0){\n        for(int i=0;i<13;i++){","      if(!modeAborted&&recognizedSamples>0){\n        for(int i=0;i<13&&!modeAborted;i++){")
p=dest/"SpeakerEngine.java"
patch(p,"  private volatile boolean stop;","  private volatile boolean stop,modeAborted;")
patch(p,"  void stop(){","  void abortForModeSwitch(){\n    modeAborted=true;\n    DirectPcmKoreanStt target=stt;if(target!=null)target.abortForModeSwitch();\n    stop();\n  }\n  void stop(){")
patch(p,"      stt.start();","      if(modeAborted){stt.abortForModeSwitch();return;}\n      stt.start();")
patch(p,"          if(!folder||pcmBytes>0)","          if(!modeAborted&&(!folder||pcmBytes>0))")
# Existing AICallAgent flow is not replaced. Passive route observation before existing early returns.
p=agent/"CallAccessibilityService.java"
patch(p,"    private boolean driving;","    private boolean driving;\n    private RecordingSttBridge recordingBridge;\n")
patch(p,"            inputTrace.systemState(systemCallActive, idle);",'''            inputTrace.systemState(systemCallActive, idle);
            try {
                if (recordingBridge == null) recordingBridge = new RecordingSttBridge(this);
                AutoReplyFlow.Stage routeStage = flow.getStage();
                boolean aiRoute = modelPreparing || outgoing.busy() || (flow.isEnabled()
                        && routeStage != AutoReplyFlow.Stage.WAIT_INCOMING
                        && routeStage != AutoReplyFlow.Stage.WAIT_END
                        && routeStage != AutoReplyFlow.Stage.FAILED
                        && routeStage != AutoReplyFlow.Stage.OFF);
                com.aicallagent.app.model.RecordingModeGate.Mode mode =
                        com.aicallagent.app.model.RecordingModeGate.Mode.UNKNOWN;
                if (Boolean.TRUE.equals(systemCallActive) && !aiRoute && Boolean.FALSE.equals(ringing)) {
                    AccessibilityNodeInfo modeRoot = selectCallRoot();
                    if (SamsungCallUi.trusted(modeRoot)) {
                        if (SamsungCallUi.visible(modeRoot, SamsungCallUi.inputId())
                            || SamsungCallUi.visible(modeRoot, SamsungUiProfile.PREFIX + "screen_call_message_edit_text")
                            || SamsungCallUi.visible(modeRoot, SamsungUiProfile.PREFIX + "text_call_message_edit_text"))
                            mode = com.aicallagent.app.model.RecordingModeGate.Mode.TEXT;
                        else if (SamsungCallUi.connectedTimer(modeRoot) >= 0)
                            mode = com.aicallagent.app.model.RecordingModeGate.Mode.VOICE;
                    }
                }
                recordingBridge.observe(systemCallActive, ringing, idle, aiRoute, mode);
            } catch (RuntimeException error) {
                Log.w(TAG, "RECORDING_STT_ROUTER_ERROR", error);
                if (recordingBridge != null) recordingBridge.reset();
            }''')
patch(p,"    private void reset() {","    private void reset() {\n        if (recordingBridge != null) recordingBridge.reset();")
patch(p,"    public void onInterrupt() {","    public void onInterrupt() {\n        if (recordingBridge != null) recordingBridge.reset();")
p=agent/"MainActivity.java"
patch(p,"        btnOpenSettings.setOnClickListener(v -> {",'''        findViewById(R.id.btn_recording_stt).setOnClickListener(v ->
                startActivity(new Intent(this, app.hitel.speakeronly.RecordingSttActivity.class)));
        btnOpenSettings.setOnClickListener(v -> {''')
p=root/"app/src/main/res/layout/activity_main.xml"
patch(p,'    <TextView\n        android:id="@+id/text_call_state_title"', '''    <Button android:id="@+id/btn_recording_stt"
        android:layout_width="match_parent" android:layout_height="wrap_content"
        android:text="일반 통화 녹음 STT 설정" />
    <TextView
        android:id="@+id/text_call_state_title"''')
p=root/"app/src/main/AndroidManifest.xml"
patch(p,"    <application\n","    <application\n        android:extractNativeLibs=\"true\"\n")
patch(p,"        <activity android:name=\".local.LocalModelActivity\"","        <activity android:name=\"app.hitel.speakeronly.RecordingSttActivity\" android:exported=\"false\" />\n        <service android:name=\"app.hitel.speakeronly.RecordingSttService\" android:exported=\"false\" android:process=\":recording_stt\" />\n        <activity android:name=\".local.LocalModelActivity\"")
p=root/"app/build.gradle"
patch(p,"        jniLibs {","        jniLibs {\n            useLegacyPackaging = true")
patch(p,"dependencies {","dependencies {\n    implementation 'androidx.documentfile:documentfile:1.0.1'\n    implementation 'org.jetbrains.kotlin:kotlin-stdlib:2.0.21'")
print("EXCLUSIVE_RECORDING_STT_OVERLAY_OK")
