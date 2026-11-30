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
