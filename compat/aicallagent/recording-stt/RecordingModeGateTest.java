package com.aicallagent.app.model;
import org.junit.Test;
import static org.junit.Assert.*;
import static com.aicallagent.app.model.RecordingModeGate.Action.*;
import static com.aicallagent.app.model.RecordingModeGate.Mode.*;
public class RecordingModeGateTest {
 @Test public void manualVoiceThenText(){
  RecordingModeGate g=new RecordingModeGate();
  assertEquals(NONE,g.observe(true,true,false,false,UNKNOWN));
  assertEquals(START,g.observe(true,false,false,false,VOICE));
  assertEquals(ABORT,g.observe(true,false,false,false,TEXT));
  assertEquals(NONE,g.observe(true,false,false,false,VOICE));
  g.observe(false,false,true,false,UNKNOWN);
  assertEquals(START,g.observe(true,false,false,false,VOICE));
 }
 @Test public void aiRemainsExcluded(){
  RecordingModeGate g=new RecordingModeGate();
  assertEquals(NONE,g.observe(true,false,false,true,VOICE));
  assertEquals(NONE,g.observe(true,false,false,true,TEXT));
  assertEquals(NONE,g.observe(true,false,false,false,VOICE));
 }
 @Test public void manualTextNeverStarts(){
  RecordingModeGate g=new RecordingModeGate();
  assertEquals(NONE,g.observe(true,false,false,false,TEXT));
  assertEquals(NONE,g.observe(true,false,false,false,VOICE));
 }
 @Test public void unknownFailsClosed(){
  RecordingModeGate g=new RecordingModeGate();
  assertEquals(NONE,g.observe(true,false,false,false,UNKNOWN));
  assertEquals(START,g.observe(true,false,false,false,VOICE));
  assertEquals(ABORT,g.observe(true,false,false,false,UNKNOWN));
 }
 @Test public void normalEnd(){
  RecordingModeGate g=new RecordingModeGate();
  assertEquals(START,g.observe(true,false,false,false,VOICE));
  assertEquals(NONE,g.observe(false,false,false,false,UNKNOWN));
  assertEquals(FINISH,g.observe(false,false,true,false,UNKNOWN));
  assertEquals(NONE,g.observe(false,false,true,false,UNKNOWN));
 }
}