package com.aicallagent.app;

import android.view.accessibility.AccessibilityNodeInfo;
import com.aicallagent.app.policy.RecordControl;
import java.util.ArrayList;
import java.util.List;

/**
 * Presses the Samsung phone's record button once a call of the owner's own is connected.
 * From SamsungRecordAccessibility in the owner's IXIO app, run here by the one accessibility service.
 * It never presses anything that stops a recording or ends the call.
 */
final class RecordButton {
    interface Listener { void changed(String code); }
    private static final long RETRY = 5000;
    private static final int MAX_TAPS = 2;
    private final Listener listener;
    private boolean armed, menuOpened;
    private int taps;
    private long lastAction;
    RecordButton(Listener listener) { this.listener = listener; }

    void arm() { armed = true; menuOpened = false; taps = 0; lastAction = 0; }
    /** Also called when a growing recording file has been found: a second tap could stop it. */
    void cancel() { armed = false; }
    boolean isArmed() { return armed; }

    void step(List<AccessibilityNodeInfo> roots, boolean connected, long now) {
        if (!armed) return;
        List<AccessibilityNodeInfo> nodes = new ArrayList<>();
        for (AccessibilityNodeInfo root : roots) collect(root, nodes, 0);
        for (AccessibilityNodeInfo node : nodes) {
            if (RecordControl.isActiveId(node.getViewIdResourceName()) || RecordControl.isActiveLabel(node.getText())
                    || RecordControl.isActiveLabel(node.getContentDescription())) {
                armed = false;
                listener.changed("RECORDING");
                return;
            }
        }
        // The button exists while the phone is still ringing the other side, but cannot record yet.
        if (!connected || (lastAction != 0 && now - lastAction < (taps > 0 ? RETRY : 700))) return;
        for (AccessibilityNodeInfo node : nodes) {
            if ((RecordControl.isStart(node.getViewIdResourceName(), node.getText())
                    || RecordControl.isStart(node.getViewIdResourceName(), node.getContentDescription())) && taps < MAX_TAPS && click(node)) {
                taps++;
                lastAction = now;
                listener.changed("TAPPED");
                return;
            }
        }
        if (taps > 0) { if (taps >= MAX_TAPS) { armed = false; listener.changed("UNCONFIRMED"); } return; }
        if (menuOpened) {
            if (now - lastAction > RETRY) { armed = false; listener.changed("NOT_FOUND"); }
            return;
        }
        for (AccessibilityNodeInfo node : nodes) {
            if ((RecordControl.isMore(node.getText()) || RecordControl.isMore(node.getContentDescription())) && click(node)) {
                menuOpened = true;
                lastAction = now;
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
        for (int i = 0; current != null && i < 4; i++, current = current.getParent()) {
            if (current.isVisibleToUser() && current.isEnabled() && current.isClickable())
                return current.performAction(AccessibilityNodeInfo.ACTION_CLICK);
        }
        return false;
    }
}
