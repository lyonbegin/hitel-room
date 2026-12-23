package com.aicallagent.app.policy;

import java.util.Locale;

/** Samsung's own "switch to voice call" button on the text call screen. The label decides; ending or redialling must never match. */
public final class VoiceSwitchControl {
    private VoiceSwitchControl() { }
    private static String clean(CharSequence label) {
        if (label == null) return "";
        return label.toString().trim().toLowerCase(Locale.ROOT).replaceAll("\\s+", " ").replaceFirst(", ?(버튼|button)$", "");
    }
    public static boolean isSwitch(String id, CharSequence label) {
        String i = id == null ? "" : id.toLowerCase(Locale.ROOT);
        if (i.contains("again") || i.contains("end_call") || i.contains("video")) return false;
        String s = clean(label);
        if (s.length() > 40 || s.contains("종료") || s.contains("영상") || s.contains("다시") || s.contains("end") || s.contains("video") || s.contains("again")) return false;
        String packed = s.replace(" ", "");
        if (packed.contains("음성통화로전환") || packed.contains("음성통화로변경") || packed.equals("음성통화전환") || packed.equals("음성통화")
                || s.contains("switch to voice call") || s.equals("voice call") || s.contains("switch to a voice call")) return true;
        return i.matches(".*/(.*switch_to_voice.*|.*voice_call_(button|btn|icon)|.*to_voice_call.*)");
    }
    /** Only looked for right after the button was pressed. */
    public static boolean isConfirm(CharSequence label) {
        String s = clean(label);
        return s.equals("전환") || s.equals("switch") || s.equals("음성 통화로 전환") || s.equals("switch to voice call");
    }
}
