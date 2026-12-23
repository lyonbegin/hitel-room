package com.aicallagent.app.policy;

import java.util.Locale;

/**
 * Tells the Samsung phone's record button from its "recording" sign. Since One UI 7 both can read "녹음",
 * so the resource ID decides first and the label second.
 */
public final class RecordControl {
    private RecordControl() { }
    private static final String PREFIX = "com.samsung.android.incallui:id/";
    /** Shown only while a recording runs, in the full, popup and cover call screens. */
    public static final String[] ACTIVE_IDS = {"record_info_container", "record_info_container_below", "record_state",
            "record_text", "record_text_below", "record_time", "record_time_below"};

    public static boolean isActiveId(String id) {
        if (id == null || !id.startsWith(PREFIX)) return false;
        String name = id.substring(PREFIX.length());
        for (String active : ACTIVE_IDS) if (active.equals(name)) return true;
        return false;
    }
    private static String clean(CharSequence label) {
        if (label == null) return "";
        return label.toString().trim().toLowerCase(Locale.ROOT).replaceAll("\\s+", " ").replaceFirst(", ?(버튼|button)$", "");
    }
    public static boolean isActiveLabel(CharSequence label) {
        String s = clean(label);
        if (s.length() > 40) return false;
        return s.contains("녹음 중지") || s.contains("녹음중지") || s.contains("녹음 중") || s.contains("녹음 일시중지")
                || s.contains("recording in progress") || s.contains("stop recording") || s.equals("recording")
                || s.equals("pause recording");
    }
    public static boolean isStart(String id, CharSequence label) {
        if (id != null && id.toLowerCase(Locale.ROOT).matches(".*/(display_voice_)?record_(text|state|icon|time|info).*")) return false;
        String s = clean(label);
        return s.equals("녹음") || s.equals("통화 녹음") || s.equals("녹음 시작") || s.equals("통화 녹음 시작")
                || s.equals("record") || s.equals("record call") || s.equals("start recording") || s.equals("start call recording");
    }
    public static boolean isMore(CharSequence label) {
        String s = clean(label);
        return s.equals("더보기") || s.equals("더 보기") || s.equals("추가 옵션") || s.equals("more options") || s.equals("more")
                || s.equals("메뉴");
    }
}
