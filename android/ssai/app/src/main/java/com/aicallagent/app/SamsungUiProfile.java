package com.aicallagent.app;

import java.util.Locale;

/** Exact package-version profiles from inspected, Samsung-signed stock APKs.
 * Static resource evidence does not establish runtime clickability. */
final class SamsungUiProfile {
    enum Mode { LEGACY_INCOMING, DIRECT_UPGRADE, ASSIST_UPGRADE, ASSIST_TEXT }
    static final String PREFIX = "com.samsung.android.incallui:id/";
    final Mode mode;
    final boolean inspected;
    final String inputId, submitId, textButtonId, incomingId;

    private SamsungUiProfile(Mode mode, boolean inspected) {
        this.mode = mode;
        this.inspected = inspected;
        boolean legacy = mode == Mode.LEGACY_INCOMING || mode == Mode.DIRECT_UPGRADE
                || mode == Mode.ASSIST_UPGRADE;
        // 7.0 uses the newer composer; selected below by a separate constructor.
        inputId = PREFIX + (legacy ? "screen_call_message_edit_text" : "text_call_message_edit_text");
        submitId = PREFIX + (legacy ? "screen_call_submit_button" : "text_call_submit_button");
        textButtonId = mode == Mode.LEGACY_INCOMING ? "" : PREFIX
                + (mode == Mode.ASSIST_TEXT ? "text_call_button" : "upgrade_to_bixby_text_call_button");
        incomingId = mode == Mode.LEGACY_INCOMING ? PREFIX + "accept_as_screen_call" : "";
    }

    private SamsungUiProfile() { this(true); }

    private SamsungUiProfile(boolean inspected) {
        mode = Mode.ASSIST_UPGRADE;
        this.inspected = inspected;
        inputId = PREFIX + "text_call_message_edit_text";
        submitId = PREFIX + "text_call_submit_button";
        textButtonId = PREFIX + "upgrade_to_bixby_text_call_button";
        incomingId = "";
    }

    static SamsungUiProfile select(String version) {
        if (version == null) version = "";
        switch (version) {
            case "14.0.00.70":
            case "14.1.00.45":
            case "14.1.01.62":
                return new SamsungUiProfile(Mode.LEGACY_INCOMING, true);
            case "15.0.00.86":
                return new SamsungUiProfile(Mode.DIRECT_UPGRADE, true);
            case "15.2.00.568":
                return new SamsungUiProfile(Mode.ASSIST_UPGRADE, true);
            case "16.1.00.118":
                return new SamsungUiProfile();
            case "17.1.00.97":
            case "17.5.00.110":
            case "17.5.00.142":
            case "17.5.00.154":
                return new SamsungUiProfile(Mode.ASSIST_TEXT, true);
            default:
                // Preserve the original upstream behavior for uninspected builds;
                // do not infer any new target from a version prefix.
                if (version.startsWith("14.")) return new SamsungUiProfile(Mode.LEGACY_INCOMING, false);
                if (version.startsWith("15.")) return new SamsungUiProfile(Mode.ASSIST_UPGRADE, false);
                if (version.startsWith("16.")) return new SamsungUiProfile(false);
                return new SamsungUiProfile(Mode.ASSIST_TEXT, false);
        }
    }

    static boolean textLabel(String label) {
        if (label == null) return false;
        String v = label.trim().toLowerCase(Locale.ROOT);
        return v.equals("텍스트 통화") || v.equals("텍스트 통화, 버튼")
            || v.equals("text call") || v.equals("text call, button")
            || v.equals("빅스비 텍스트 통화") || v.equals("빅스비 텍스트 통화, 버튼")
            || v.equals("bixby text call") || v.equals("bixby text call, button")
            || v.equals("bixby 텍스트 통화") || v.equals("bixby 텍스트 통화, 버튼")
            || v.equals("텍스트로 전화 받기") || v.equals("텍스트로 전화 받기, 버튼");
    }
}
