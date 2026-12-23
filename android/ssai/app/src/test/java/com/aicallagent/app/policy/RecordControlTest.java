package com.aicallagent.app.policy;

import org.junit.Test;
import static org.junit.Assert.*;

public class RecordControlTest {
    private static final String P = "com.samsung.android.incallui:id/";
    @Test public void theSignAndTheButtonShareAWordButNotAnId() {
        assertTrue(RecordControl.isActiveId(P + "record_text"));
        assertFalse(RecordControl.isStart(P + "record_text", "녹음"));
        assertFalse(RecordControl.isStart(P + "record_state", "녹음"));
        assertFalse(RecordControl.isStart(P + "display_voice_record_time", "녹음"));
        assertTrue(RecordControl.isStart(P + "button_label", "녹음"));
        assertTrue(RecordControl.isStart(null, "통화 녹음, 버튼"));
        assertTrue(RecordControl.isStart(null, " Record  call "));
        assertFalse(RecordControl.isActiveId("com.other:id/record_text"));
    }
    @Test public void stoppingIsNeverMistakenForStarting() {
        for (String label : new String[]{"녹음 중지", "통화 녹음 중지", "Stop recording", "녹음 중", "Pause recording"}) {
            assertTrue(label, RecordControl.isActiveLabel(label));
            assertFalse(label, RecordControl.isStart(null, label));
        }
        assertFalse(RecordControl.isActiveLabel("녹음"));
        assertFalse(RecordControl.isActiveLabel("통화 종료"));
        assertTrue(RecordControl.isMore("더보기, 버튼"));
        assertFalse(RecordControl.isMore("메시지"));
    }
}
