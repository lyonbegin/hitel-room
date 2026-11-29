package com.google.ai.edge.gallery.services.tts;

final class NativeClauseQueue {
  static { System.loadLibrary("hitel_supertonic_session"); }
  static native long create();
  static native void append(long handle, int[] codePoints);
  static native void finish(long handle);
  static native void cancel(long handle);
  static native int[] take(long handle);
  static native void release(long handle);
}
