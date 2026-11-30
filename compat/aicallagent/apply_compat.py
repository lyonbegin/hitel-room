#!/usr/bin/env python3
"""Apply narrowly scoped compatibility changes to pinned AICallAgent source."""
from pathlib import Path
import sys, shutil

root = Path(sys.argv[1])
base = root / "app/src/main/java/com/aicallagent/app"
def edit(file, pairs):
    path = base / file
    s = path.read_text(encoding="utf-8")
    for old, new, count in pairs:
        if s.count(old) != count:
            raise SystemExit(f"PATCH_MISMATCH {file}: {old[:100]!r} count={s.count(old)} expected={count}")
        s = s.replace(old, new)
    path.write_text(s, encoding="utf-8")
    print("PATCHED", file)

shutil.copyfile(Path(__file__).with_name("SamsungUiProfile.java"), base / "SamsungUiProfile.java")

edit("SamsungCallUi.java", [
    ("private SamsungCallUi() { }", """private SamsungCallUi() { }

    private static volatile SamsungUiProfile profile = SamsungUiProfile.select(null);
    static void configure(android.content.Context context) {
        String version = "";
        try {
            version = context.getPackageManager()
                .getPackageInfo("com.samsung.android.incallui", 0).versionName;
        } catch (android.content.pm.PackageManager.NameNotFoundException ignored) { }
        profile = SamsungUiProfile.select(version);
        android.util.Log.i("AICallAgent", "UI_PROFILE version=" + version
            + " mode=" + profile.mode + " inspected=" + profile.inspected);
    }
    static String inputId() { return profile.inputId; }
    static String textButtonId() { return profile.textButtonId; }
    static boolean legacyIncoming() { return profile.mode == SamsungUiProfile.Mode.LEGACY_INCOMING; }
    static AccessibilityNodeInfo legacyIncomingTextTarget(AccessibilityNodeInfo root) {
        if (!legacyIncoming()) return null;
        AccessibilityNodeInfo target = unique(root, profile.incomingId);
        if (!clickable(target)) return null;
        AccessibilityNodeInfo title = unique(root, SamsungUiProfile.PREFIX + "accept_as_screen_call_text");
        if (!SamsungUiProfile.textLabel(label(target))
                && (title == null || !title.isVisibleToUser()
                    || !SamsungUiProfile.textLabel(label(title)))) return null;
        return bounds(root).contains(bounds(target)) ? target : null;
    }""", 1),
    ("if (!trusted(root)) return false;", "if (!trusted(root) || id == null || id.isEmpty()) return false;", 1),
    ("if (!trusted(root)) return null;", "if (!trusted(root) || id == null || id.isEmpty()) return null;", 1),
    ("node = unique(root, CallStateModel.ID_TEXT_CALL_BUTTON);", "node = unique(root, profile.textButtonId);", 1),
    ("!AiTargetPolicy.matchesTextCall(node.getViewIdResourceName(), label(node))",
     "!(profile.mode == SamsungUiProfile.Mode.ASSIST_TEXT ? AiTargetPolicy.matchesTextCall(node.getViewIdResourceName(), label(node)) : SamsungUiProfile.textLabel(label(node)))", 1),
    ("unique(root, SUBMIT_ID)", "unique(root, profile.submitId)", 1),
    ("CallStateModel.ID_TEXT_MESSAGE_EDIT", "profile.inputId", 2),
    ("screen.allowedWindow = true;", "screen.allowedWindow = true;\n        screen.directTextEntry = profile.mode == SamsungUiProfile.Mode.DIRECT_UPGRADE;", 1),
    ("screen.incoming = screen.isRinging();", "screen.incoming = screen.isRinging();\n        if (legacyIncoming() && screen.incoming) screen.incoming = legacyIncomingTextTarget(root) != null;", 1),
])
edit("model/AutoReplyFlow.java", [
    ("public boolean assistReady, textOptionReady, inputReady, inputFocused;", "public boolean assistReady, textOptionReady, inputReady, inputFocused;\n        public boolean directTextEntry;", 1),
    ("enter(Stage.WAIT_ASSIST, now);", "enter(screen.directTextEntry ? Stage.WAIT_TEXT : Stage.WAIT_ASSIST, now);", 1),
])
edit("CallAccessibilityService.java", [
    ("liveService = this;\n        serviceConnected = true;", "liveService = this;\n        SamsungCallUi.configure(this);\n        serviceConnected = true;", 1),
    ("SamsungCallUi.unique(root, CallStateModel.ID_TEXT_MESSAGE_EDIT)", "SamsungCallUi.unique(root, SamsungCallUi.inputId())", 2),
    ("checkAndAddVisible(root, CallStateModel.ID_TEXT_CALL_BUTTON, foundIds);", "if (SamsungCallUi.visible(root, SamsungCallUi.textButtonId())) foundIds.add(CallStateModel.ID_TEXT_CALL_BUTTON);", 1),
    ("checkAndAddVisible(root, CallStateModel.ID_TEXT_MESSAGE_EDIT, foundIds);", "if (SamsungCallUi.visible(root, SamsungCallUi.inputId())) foundIds.add(CallStateModel.ID_TEXT_MESSAGE_EDIT);", 1),
    ("() -> inputTrace.dispatch(action, () -> performGlobalAction(GLOBAL_ACTION_KEYCODE_HEADSETHOOK)));", """() -> inputTrace.dispatch(action, () -> {
                        if (!SamsungCallUi.legacyIncoming()) return performGlobalAction(GLOBAL_ACTION_KEYCODE_HEADSETHOOK);
                        AccessibilityNodeInfo target = SamsungCallUi.legacyIncomingTextTarget(root);
                        return target != null && target.performAction(AccessibilityNodeInfo.ACTION_CLICK);
                    }));""", 1),
    ('"AnswerAction method=HEADSETHOOK accepted=" + accepted', '"AnswerAction method=" + (SamsungCallUi.legacyIncoming() ? "LEGACY_TEXT_CLICK" : "HEADSETHOOK") + " accepted=" + accepted', 1),
])
manifest = root / "app/src/main/AndroidManifest.xml"
s = manifest.read_text(encoding="utf-8")
if "android:name=\"com.samsung.android.incallui\"" not in s:
    if "<queries>" in s:
        s = s.replace("<queries>", '<queries>\n        <package android:name="com.samsung.android.incallui" />', 1)
    else:
        i = s.index("<application")
        s = s[:i] + '<queries><package android:name="com.samsung.android.incallui" /></queries>\n    ' + s[i:]
    manifest.write_text(s, encoding="utf-8")
test = root / "app/src/test/java/com/aicallagent/app/SamsungUiProfileTest.java"
test.parent.mkdir(parents=True, exist_ok=True)
shutil.copyfile(Path(__file__).with_name("SamsungUiProfileTest.java"), test)
print("STATIC_COMPAT_PATCH_OK")

edit("SamsungCallUi.java", [["if (nodes.size() != 1) return null;\n        AccessibilityNodeInfo node = nodes.get(0);\n        return node != null && node.isVisibleToUser()\n                && CallPackagePolicy.isAllowedPackage(node.getPackageName()) ? node : null;","AccessibilityNodeInfo result = null;\n        for (AccessibilityNodeInfo node : nodes) {\n            if (node == null || !node.isVisibleToUser() || !CallPackagePolicy.isAllowedPackage(node.getPackageName())) continue;\n            if (result != null) return null;\n            result = node;\n        }\n        return result;",1],["if (value == null) value = node.getText();","if (value == null || value.length() == 0) value = node.getText();",1],["    static AccessibilityNodeInfo buttonTarget(","    private static boolean hasTextLabel(AccessibilityNodeInfo node, int depth) {\n        if (node == null || depth > 3 || !node.isVisibleToUser()\n                || !CallPackagePolicy.isAllowedPackage(node.getPackageName())) return false;\n        if (SamsungUiProfile.textLabel(label(node))) return true;\n        for (int i = 0; i < Math.min(node.getChildCount(), 16); i++)\n            if (hasTextLabel(node.getChild(i), depth + 1)) return true;\n        return false;\n    }\n    static AccessibilityNodeInfo buttonTarget(",1],["node = unique(root, profile.textButtonId);\n            if (node == null || !(profile.mode == SamsungUiProfile.Mode.ASSIST_TEXT ? AiTargetPolicy.matchesTextCall(node.getViewIdResourceName(), label(node)) : SamsungUiProfile.textLabel(label(node)))) return null;","node = unique(root, profile.textButtonId);\n            if (node == null && profile.mode == SamsungUiProfile.Mode.ASSIST_UPGRADE)\n                node = unique(root, CallStateModel.ID_TEXT_CALL_BUTTON);\n            if (node == null || !hasTextLabel(node, 0)) return null;",1],["if (!clickable(node)) return null;\n        Rect rootRect","if (action == AutoReplyFlow.Action.OPEN_TEXT) {\n            if (!node.isEnabled() || !node.isVisibleToUser() || bounds(node).isEmpty()) return null;\n        } else if (!clickable(node)) return null;\n        Rect rootRect",1]])

edit("model/AutoReplyFlow.java", [["enter(screen.directTextEntry ? Stage.WAIT_TEXT : Stage.WAIT_ASSIST, now);","enter(screen.directTextEntry || screen.textOptionReady ? Stage.WAIT_TEXT : Stage.WAIT_ASSIST, now);",1],["if (stage == Stage.WAIT_ASSIST && screen.assistReady) {","if (stage == Stage.WAIT_ASSIST && screen.textOptionReady) enter(Stage.WAIT_TEXT, now);\n        if (stage == Stage.WAIT_ASSIST && screen.assistReady) {",1]])

edit("CallAccessibilityService.java", [["import android.view.accessibility.AccessibilityNodeInfo;","import android.view.accessibility.AccessibilityNodeInfo;\nimport android.view.accessibility.AccessibilityWindowInfo;",1],["private boolean driving;","private boolean driving;\n    private long lastBringToFront;\n    private int bringAttempts;\n    private boolean lastSystemRinging;\n\n    private boolean samsungDefaultPhone() {\n        TelecomManager tm = getSystemService(TelecomManager.class);\n        try { return tm != null && \"com.samsung.android.dialer\".equals(tm.getDefaultDialerPackage()); }\n        catch (RuntimeException e) { return false; }\n    }\n    private AccessibilityNodeInfo selectCallRoot() {\n        AccessibilityNodeInfo best = getRootInActiveWindow();\n        int bestScore = rootScore(best);\n        for (AccessibilityWindowInfo window : getWindows()) {\n            AccessibilityNodeInfo root = window.getRoot();\n            int score = rootScore(root);\n            if (score > bestScore) { best = root; bestScore = score; }\n        }\n        return bestScore < 0 ? null : best;\n    }\n    private int rootScore(AccessibilityNodeInfo root) {\n        if (!SamsungCallUi.trusted(root)) return -1;\n        int score = 1;\n        if (SamsungCallUi.visible(root, SamsungCallUi.inputId())) score += 100;\n        if (SamsungCallUi.buttonTarget(root, AutoReplyFlow.Action.OPEN_TEXT) != null) score += 50;\n        if (SamsungCallUi.buttonTarget(root, AutoReplyFlow.Action.OPEN_ASSIST) != null) score += 30;\n        if (SamsungCallUi.legacyIncomingTextTarget(root) != null) score += 80;\n        if (SamsungCallUi.visible(root, CallStateModel.ID_ANSWER_CONTAINER)) score += 10;\n        if (SamsungCallUi.visible(root, CallStateModel.ID_CALL_TIME)) score += 5;\n        if (SamsungCallUi.visible(root, SamsungUiProfile.PREFIX + \"accept_btn\")) score += 8;\n        return score;\n    }\n    private void bringCallScreen(String reason) {\n        long now = SystemClock.uptimeMillis();\n        if (bringAttempts >= 4 || (lastBringToFront != 0 && now - lastBringToFront < 1500)) return;\n        lastBringToFront = now;\n        bringAttempts++;\n        try {\n            TelecomManager tm = getSystemService(TelecomManager.class);\n            if (tm != null && samsungDefaultPhone()) {\n                tm.showInCallScreen(false);\n                Log.i(TAG, \"CALL_SCREEN_REQUEST reason=\" + reason + \" attempt=\" + bringAttempts);\n            }\n        } catch (RuntimeException e) { Log.w(TAG, \"CALL_SCREEN_REQUEST_FAILED \" + e.getClass().getSimpleName()); }\n    }\n    private AutoReplyFlow.Snapshot systemIncomingSnapshot() {\n        AutoReplyFlow.Snapshot s = new AutoReplyFlow.Snapshot();\n        s.allowedWindow = true;\n        s.incoming = true;\n        return s;\n    }\n    private boolean answerSystemCall() {\n        if (!samsungDefaultPhone() || !Boolean.TRUE.equals(readSystemRinging())) return false;\n        TelecomManager tm = getSystemService(TelecomManager.class);\n        if (tm == null || checkSelfPermission(Manifest.permission.ANSWER_PHONE_CALLS)\n                != PackageManager.PERMISSION_GRANTED) {\n            Log.w(TAG, \"ANSWER_PHONE_CALLS_PERMISSION_MISSING\");\n            return false;\n        }\n        try {\n            tm.acceptRingingCall(android.telecom.VideoProfile.STATE_AUDIO_ONLY);\n            Log.i(TAG, \"ANSWER_REQUEST_SUBMITTED method=TELECOM\");\n            return true;\n        } catch (RuntimeException e) {\n            Log.w(TAG, \"ANSWER_REQUEST_FAILED \" + e.getClass().getSimpleName());\n            return false;\n        }\n    }",1],["service.getRootInActiveWindow()","service.selectCallRoot()",1],["SamsungCallUi.read(getRootInActiveWindow(), true,","SamsungCallUi.read(selectCallRoot(), true,",1],["AccessibilityNodeInfo root = getRootInActiveWindow();","AccessibilityNodeInfo root = selectCallRoot();",3],["super.onServiceConnected();\n        reset();","super.onServiceConnected();\n        AccessibilityServiceInfo cfg = getServiceInfo();\n        if (cfg != null) {\n            cfg.flags |= AccessibilityServiceInfo.FLAG_RETRIEVE_INTERACTIVE_WINDOWS | AccessibilityServiceInfo.FLAG_REPORT_VIEW_IDS;\n            cfg.eventTypes |= AccessibilityEvent.TYPE_WINDOWS_CHANGED;\n            setServiceInfo(cfg);\n        }\n        reset();",1],["if (eventPkg == null || !isAllowedPackage(eventPkg.toString())) {","if (event.getEventType() == AccessibilityEvent.TYPE_WINDOWS_CHANGED) {\n            drive(); return;\n        }\n        if (eventPkg == null || !isAllowedPackage(eventPkg.toString())) {",1],["| AccessibilityEvent.TYPE_VIEW_FOCUSED | AccessibilityEvent.TYPE_NOTIFICATION_STATE_CHANGED;","| AccessibilityEvent.TYPE_VIEW_FOCUSED | AccessibilityEvent.TYPE_NOTIFICATION_STATE_CHANGED\n                | AccessibilityEvent.TYPE_WINDOWS_CHANGED;",1],["TelephonyManager telephony = getSystemService(TelephonyManager.class);\n            return telephony == null ? null\n                    : telephony.getCallStateForSubscription() == TelephonyManager.CALL_STATE_RINGING;","TelecomManager telecom = getSystemService(TelecomManager.class);\n            return telecom == null ? null : telecom.isRinging();",1],["systemCallActive = readSystemCallActive();\n            boolean idle","systemCallActive = readSystemCallActive();\n            Boolean ringing = readSystemRinging();\n            if (Boolean.TRUE.equals(ringing) && !lastSystemRinging) {\n                bringAttempts = 0; lastBringToFront = 0;\n                Log.i(TAG, \"SYSTEM_RINGING\");\n            }\n            if (ringing != null) lastSystemRinging = ringing;\n            boolean idle",1],["if (idle) {\n                incomingCallGate.reset();","if (idle) {\n                bringAttempts = 0; lastBringToFront = 0;\n                incomingCallGate.reset();",1],["if (flow.isEnabled() && flow.getStage() == AutoReplyFlow.Stage.WAIT_INCOMING) {\n                // Hide the incoming trigger until fresh UI and system proof survive the delay.\n                screen.incoming = incomingCallGate.observe(true, readSystemRinging(), screen,\n                         SystemClock.uptimeMillis());","if (flow.isEnabled() && flow.getStage() == AutoReplyFlow.Stage.WAIT_INCOMING) {\n                if (Boolean.TRUE.equals(ringing) && samsungDefaultPhone()) {\n                    if (!SamsungCallUi.legacyIncoming()) screen = systemIncomingSnapshot();\n                    else if (SamsungCallUi.legacyIncomingTextTarget(root) == null)\n                        bringCallScreen(\"LEGACY_RINGING_POPUP\");\n                }\n                screen.incoming = incomingCallGate.observe(true, ringing, screen, SystemClock.uptimeMillis());\n                if (Boolean.TRUE.equals(ringing) && !screen.incoming) {\n                    screen.connected = false; screen.textCall = false; screen.remoteCount = 0; screen.ended = false;\n                }",1],["observeDiagnostic(screen);\n            if (screen.allowedWindow","if (flow.isEnabled() && Boolean.FALSE.equals(ringing) && Boolean.TRUE.equals(systemCallActive)) {\n                AutoReplyFlow.Stage stage = flow.getStage();\n                if ((stage == AutoReplyFlow.Stage.WAIT_CONNECTED || stage == AutoReplyFlow.Stage.WAIT_ASSIST || stage == AutoReplyFlow.Stage.WAIT_TEXT)\n                        && !screen.textCall && !screen.assistReady && !screen.textOptionReady)\n                    bringCallScreen(\"POST_ANSWER_CONTROLS_MISSING\");\n            }\n            observeDiagnostic(screen);\n            if (screen.allowedWindow",1],["// Re-read immediately before an effect. Never act on a stored AccessibilityNodeInfo.","if (action == AutoReplyFlow.Action.ANSWER && !SamsungCallUi.legacyIncoming()) {\n            clearDiagnostics();\n            boolean accepted = incomingCallGate.dispatch(readSystemRinging(), systemIncomingSnapshot(),\n                    SystemClock.uptimeMillis(), () -> inputTrace.dispatch(action, this::answerSystemCall));\n            Log.i(TAG, \"AnswerAction method=TELECOM accepted=\" + accepted);\n            bringAttempts = 0; lastBringToFront = 0;\n            flow.actionResult(accepted, SystemClock.uptimeMillis());\n            return;\n        }\n        // Re-read immediately before an effect. Never act on a stored AccessibilityNodeInfo.",1],["Log.i(TAG, \"MenuTouch action=\" + action.name() + \" phase=SCHEDULED accepted=\" + scheduled);","Log.i(TAG, \"MenuTouch action=\" + action.name() + \" phase=SCHEDULED accepted=\" + scheduled\n                + \" target=\" + (target == null ? \"NONE\" : target.getViewIdResourceName()));",1]])

edit("MainActivity.java", [["requestPermissions(new String[]{Manifest.permission.READ_PHONE_STATE}, 15)","requestPermissions(new String[]{Manifest.permission.READ_PHONE_STATE, Manifest.permission.ANSWER_PHONE_CALLS}, 15)",1],["} else if (!hasLocalModel()) {","} else if (checkSelfPermission(Manifest.permission.ANSWER_PHONE_CALLS) != android.content.pm.PackageManager.PERMISSION_GRANTED) {\n                requestPermissions(new String[]{Manifest.permission.ANSWER_PHONE_CALLS}, 15);\n            } else if (!hasLocalModel()) {",1]])

manifest.write_text(manifest.read_text(encoding="utf-8").replace(
    '<uses-permission android:name="android.permission.READ_PHONE_STATE" />',
    '<uses-permission android:name="android.permission.READ_PHONE_STATE" />\n    <uses-permission android:name="android.permission.ANSWER_PHONE_CALLS" />'), encoding="utf-8")
config = root / "app/src/main/res/xml/accessibility_service_config.xml"
config.write_text(config.read_text(encoding="utf-8")
    .replace('typeWindowStateChanged|', 'typeWindowsChanged|typeWindowStateChanged|')
    .replace('flagReportViewIds"', 'flagReportViewIds|flagRetrieveInteractiveWindows"'), encoding="utf-8")
print("STATIC_COMPAT_AND_SYSTEM_ANSWER_PATCH_OK")
