package com.aicallagent.app.model;
import org.junit.Test;
import static org.junit.Assert.*;
import static com.aicallagent.app.model.RecordingModeGate.Action.*;
public class RecordingModeGateTest {
 @Test public void startsWithoutAnyPhoneWindow(){
  RecordingModeGate g=new RecordingModeGate();
  assertEquals(NONE,g.observe(true,true,false,false));
  assertEquals(START,g.observe(true,false,false,false));
  assertEquals(NONE,g.observe(true,false,false,false));
 }
 @Test public void textDetectedAfterStartAbortsOnceAndLatches(){
  RecordingModeGate g=new RecordingModeGate();
  assertEquals(START,g.observe(true,false,false,false));
  assertEquals(ABORT,g.observe(true,false,false,true));
  assertEquals(NONE,g.observe(true,false,false,true));
  assertEquals(NONE,g.observe(true,false,false,false));
  assertEquals(NONE,g.observe(false,false,true,false));
  assertEquals(START,g.observe(true,false,false,false));
 }
 @Test public void textVisibleAtFirstCallObservationPreventsStart(){
  RecordingModeGate g=new RecordingModeGate();
  assertEquals(NONE,g.observe(true,false,false,true));
  assertEquals(NONE,g.observe(true,false,false,false));
  assertEquals(NONE,g.observe(false,false,true,false));
  assertEquals(START,g.observe(true,false,false,false));
 }
 @Test public void transientUnknownOrCallWaitingDoesNotAbort(){
  RecordingModeGate g=new RecordingModeGate();
  assertEquals(START,g.observe(true,false,false,false));
  assertEquals(NONE,g.observe(null,null,false,false));
  assertEquals(NONE,g.observe(true,true,false,false));
  assertEquals(NONE,g.observe(false,false,false,false));
  assertEquals(NONE,g.observe(true,false,false,false));
  assertEquals(FINISH,g.observe(false,false,true,false));
 }
 @Test public void normalEndDrainsExactlyOnce(){
  RecordingModeGate g=new RecordingModeGate();
  assertEquals(START,g.observe(true,false,false,false));
  assertEquals(FINISH,g.observe(false,false,true,false));
  assertEquals(NONE,g.observe(false,false,true,false));
 }
 @Test public void idleCannotLatchStaleTextWindow(){
  RecordingModeGate g=new RecordingModeGate();
  assertEquals(NONE,g.observe(false,false,true,true));
  assertEquals(START,g.observe(true,false,false,false));
 }
}
