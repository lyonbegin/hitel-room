package com.aicallagent.app.model;
import org.junit.Test;
import static org.junit.Assert.*;
public class OutgoingCallGateTest {
    @Test public void offhookIsNotConnection() {
        OutgoingCallGate g = new OutgoingCallGate();
        assertTrue(g.begin(0)); assertFalse(g.begin(1)); g.submitted(2);
        assertFalse(g.observe(true,false,-1,1000));
        assertFalse(g.observe(true,false,0,2000));
        assertFalse(g.observe(true,false,0,2500));
        assertTrue(g.observe(true,false,1,3100));
        assertEquals(OutgoingCallGate.Phase.CONNECTED,g.phase());
        assertTrue(g.ended(true));
    }
    @Test public void incomingAndTimeoutNeverClaimOutgoing() {
        OutgoingCallGate g = new OutgoingCallGate(); g.begin(0); g.submitted(1);
        assertFalse(g.observe(true,true,3,1000));
        assertEquals(OutgoingCallGate.Phase.BLOCKED,g.phase());
        g.reset(); g.begin(0); g.submitted(1);
        assertFalse(g.observe(true,false,10,90002));
        assertEquals(OutgoingCallGate.Phase.BLOCKED,g.phase());
    }
    @Test public void timerParsingAndNoCall() {
        assertEquals(-1,OutgoingCallGate.parseTimer("Calling..."));
        assertEquals(-1,OutgoingCallGate.parseTimer("01012345678"));
        assertEquals(61,OutgoingCallGate.parseTimer("01:01"));
        assertEquals(3661,OutgoingCallGate.parseTimer("1:01:01"));
        OutgoingCallGate g=new OutgoingCallGate();g.begin(0);g.submitted(1);
        assertFalse(g.neverStarted(15000));assertTrue(g.neverStarted(15002));
    }
}
