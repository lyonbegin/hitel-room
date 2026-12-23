package com.aicallagent.app.policy;

import static org.junit.Assert.*;
import org.junit.Test;

public class VoiceSwitchControlTest {
    private static final String P = "com.samsung.android.incallui:id/";
    @Test public void findsSamsungsButton() {
        for (String s : new String[]{"음성 통화로 전환", "음성통화로 전환, 버튼", "음성 통화", "Switch to voice call", "Switch to voice call, button", "Voice call"})
            assertTrue(s, VoiceSwitchControl.isSwitch(P + "any", s));
        assertTrue(VoiceSwitchControl.isSwitch(P + "switch_to_voice_call_button", ""));
    }
    @Test public void neverEndsRedialsOrTurnsOnVideo() {
        for (String s : new String[]{"통화 종료", "음성 통화 종료", "End call", "End voice call", "영상 통화로 전환", "Switch to video call", "음성 통화 다시 걸기", "텍스트 통화", "", null})
            assertFalse("" + s, VoiceSwitchControl.isSwitch(P + "any", s));
        assertFalse(VoiceSwitchControl.isSwitch(P + "primary_voice_call_again_button", "음성 통화"));
    }
}
