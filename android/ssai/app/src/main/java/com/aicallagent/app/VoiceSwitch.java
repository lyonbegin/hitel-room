package com.aicallagent.app;

import android.view.accessibility.AccessibilityNodeInfo;
import com.aicallagent.app.policy.VoiceSwitchControl;
import java.util.ArrayList;
import java.util.List;

/** Turns the AI's text call into the owner's voice call when the owner takes over. The call itself goes on. */
final class VoiceSwitch {
    interface Listener { void changed(String code); }
    private static final long LIMIT = 14000, RETRY = 3500;
    private final Listener listener;
    private boolean armed, tapped, menuOpened;
    private int taps;
    private long began, lastAction, clearSince;
    VoiceSwitch(Listener listener) { this.listener = listener; }

    void arm(long now) { armed = true; tapped = menuOpened = false; taps = 0; began = now; lastAction = clearSince = 0; listener.changed("SWITCHING"); }
    void cancel() { armed = false; }
    boolean isArmed() { return armed; }

    /** [text] tells whether the text call's own controls are on the screen, [connected] whether a call screen with its timer is. */
    void step(List<AccessibilityNodeInfo> roots, boolean text, boolean connected, long now) {
        if (!armed) return;
        if (!text && connected) {
            if (clearSince == 0) clearSince = now;
            else if (now - clearSince > 900) { armed = false; listener.changed("DONE"); }
            return;
        }
        clearSince = 0;
        if (now - began > LIMIT) { armed = false; listener.changed("FAILED"); return; }
        if (lastAction != 0 && now - lastAction < (tapped ? 700 : 500)) return;
        List<AccessibilityNodeInfo> nodes = new ArrayList<>();
        for (AccessibilityNodeInfo root : roots) collect(root, nodes, 0);
        if (tapped) {
            for (AccessibilityNodeInfo node : nodes)
                if (VoiceSwitchControl.isConfirm(node.getText()) && node.getViewIdResourceName() != null
                        && node.getViewIdResourceName().endsWith("/button1") && click(node)) { lastAction = now; return; }
            if (now - lastAction < RETRY) return;
        }
        if (taps < 2) for (AccessibilityNodeInfo node : nodes) {
            String id = node.getViewIdResourceName();
            if ((VoiceSwitchControl.isSwitch(id, node.getContentDescription()) || VoiceSwitchControl.isSwitch(id, node.getText())) && click(node)) {
                tapped = true; taps++; lastAction = now;
                return;
            }
        }
        if (!tapped && !menuOpened && now - began > 2500) for (AccessibilityNodeInfo node : nodes) {
            if ((com.aicallagent.app.policy.RecordControl.isMore(node.getText())
                    || com.aicallagent.app.policy.RecordControl.isMore(node.getContentDescription())) && click(node)) {
                menuOpened = true; lastAction = now;
                return;
            }
        }
    }
    private static void collect(AccessibilityNodeInfo node, List<AccessibilityNodeInfo> out, int depth) {
        if (node == null || depth > 24 || out.size() >= 600) return;
        if (node.isVisibleToUser()) out.add(node);
        for (int i = 0; i < node.getChildCount(); i++) collect(node.getChild(i), out, depth + 1);
    }
    private static boolean click(AccessibilityNodeInfo node) {
        AccessibilityNodeInfo current = node;
        for (int i = 0; current != null && i < 4; i++, current = current.getParent())
            if (current.isVisibleToUser() && current.isEnabled() && current.isClickable())
                return current.performAction(AccessibilityNodeInfo.ACTION_CLICK);
        return false;
    }
}
