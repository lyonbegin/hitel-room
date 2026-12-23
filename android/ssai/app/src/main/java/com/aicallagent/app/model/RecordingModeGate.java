package com.aicallagent.app.model;

/** Phone state starts/ends IXIO; only positive Samsung text-call evidence suppresses it. */
public final class RecordingModeGate {
 public enum Action { NONE, START, ABORT, FINISH }
 private boolean textLatched, started, running;
 public Action observe(Boolean active, Boolean ringing, boolean stableIdle, boolean textDetected){
  if(stableIdle){
   Action a=running?Action.FINISH:Action.NONE;
   reset();return a;
  }
  if(Boolean.TRUE.equals(active)&&textDetected){
   textLatched=true;
   if(running){running=false;return Action.ABORT;}
  }
  // Missing UI or transient system-state loss does not indicate text call or call end.
  if(!started&&!textLatched&&Boolean.TRUE.equals(active)&&Boolean.FALSE.equals(ringing)){
   started=running=true;return Action.START;
  }
  return Action.NONE;
 }
 public void reset(){textLatched=started=running=false;}
}
