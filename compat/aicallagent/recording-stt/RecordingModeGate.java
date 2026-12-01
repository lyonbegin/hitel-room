package com.aicallagent.app.model;
public final class RecordingModeGate {
 public enum Mode { UNKNOWN, VOICE, TEXT }
 public enum Action { NONE, START, ABORT, FINISH }
 private boolean suppressed, started, running;
 public Action observe(Boolean active,Boolean ringing,boolean stableIdle,boolean ai,Mode mode){
  if(stableIdle){Action a=running?Action.FINISH:Action.NONE;reset();return a;}
  if(Boolean.TRUE.equals(active)&&(ai||mode==Mode.TEXT))suppressed=true;
  if(running&&(suppressed||ai||!Boolean.TRUE.equals(active)||!Boolean.FALSE.equals(ringing)||mode!=Mode.VOICE)){
   if(Boolean.FALSE.equals(active)&&!suppressed&&!ai)return Action.NONE;
   running=false;suppressed=true;return Action.ABORT;
  }
  if(!started&&!suppressed&&!ai&&Boolean.TRUE.equals(active)&&Boolean.FALSE.equals(ringing)&&mode==Mode.VOICE){
   started=running=true;return Action.START;
  }
  return Action.NONE;
 }
 public void reset(){suppressed=started=running=false;}
}