package com.aicallagent.app;
import org.junit.Test;
import static org.junit.Assert.*;

public class SamsungUiProfileTest {
    @Test public void exactVersions() {
        for (String v : new String[]{"14.0.00.70","14.1.00.45","14.1.01.62"}) {
            SamsungUiProfile p = SamsungUiProfile.select(v);
            assertTrue(p.inspected);
            assertEquals(SamsungUiProfile.Mode.LEGACY_INCOMING, p.mode);
            assertTrue(p.inputId.endsWith("/screen_call_message_edit_text"));
            assertTrue(p.incomingId.endsWith("/accept_as_screen_call"));
        }
        assertEquals(SamsungUiProfile.Mode.DIRECT_UPGRADE, SamsungUiProfile.select("15.0.00.86").mode);
        assertEquals(SamsungUiProfile.Mode.ASSIST_UPGRADE, SamsungUiProfile.select("15.2.00.568").mode);
        SamsungUiProfile seven = SamsungUiProfile.select("16.1.00.118");
        assertTrue(seven.textButtonId.endsWith("/upgrade_to_bixby_text_call_button"));
        assertTrue(seven.inputId.endsWith("/text_call_message_edit_text"));
        for (String v : new String[]{"17.1.00.97","17.5.00.110","17.5.00.142","17.5.00.154"}) {
            SamsungUiProfile p = SamsungUiProfile.select(v);
            assertTrue(p.inspected);
            assertEquals(SamsungUiProfile.Mode.ASSIST_TEXT,p.mode);
            assertTrue(p.textButtonId.endsWith("/text_call_button"));
        }
        assertFalse(SamsungUiProfile.select("16.1.00.999").inspected);
        assertEquals(SamsungUiProfile.Mode.ASSIST_TEXT, SamsungUiProfile.select(null).mode);
        assertFalse(SamsungUiProfile.textLabel("통화 종료"));
    }
}
