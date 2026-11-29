package com.google.ai.edge.gallery.services.tts;

import java.util.concurrent.*;


public final class SessionTest {
  static void append(long h, String value) { NativeClauseQueue.append(h, value.codePoints().toArray()); }
  static String next(long h) {
    int[] data = NativeClauseQueue.take(h);
    return data == null ? null : new String(data, 0, data.length);
  }
  static void equal(String expected, String actual) {
    if (!java.util.Objects.equals(expected, actual)) throw new AssertionError(expected + " != " + actual);
  }
  public static void main(String[] args) throws Exception {
    long h = NativeClauseQueue.create();
    ExecutorService worker = Executors.newSingleThreadExecutor();
    CountDownLatch first = new CountDownLatch(1), resume = new CountDownLatch(1);
    Future<?> playback = worker.submit(() -> {
      equal("안녕하세요.", next(h));
      first.countDown();
      try { if (!resume.await(3, TimeUnit.SECONDS)) throw new AssertionError("producer blocked"); }
      catch (InterruptedException e) { throw new AssertionError(e); }
      equal("한국어", next(h));
      equal("시험입니다", next(h));
      equal(null, next(h));
    });
    try {
      append(h, "안녕"); append(h, "하세요. ");
      if (!first.await(3, TimeUnit.SECONDS)) throw new AssertionError("first clause late");
      append(h, "한국어 "); append(h, "시험입니다");
      NativeClauseQueue.finish(h); NativeClauseQueue.finish(h);
      resume.countDown();
      playback.get(4, TimeUnit.SECONDS);
    } finally { NativeClauseQueue.cancel(h); resume.countDown(); worker.shutdownNow(); worker.awaitTermination(4, TimeUnit.SECONDS); NativeClauseQueue.release(h); }
    worker = Executors.newSingleThreadExecutor();
    long second = NativeClauseQueue.create();
    try {
      append(second, "야");
      Future<String> word = worker.submit(() -> next(second));
      try { word.get(150, TimeUnit.MILLISECONDS); throw new AssertionError("unfinished word released"); }
      catch (TimeoutException expected) { }
      append(second, " ");
      equal("야", word.get(2, TimeUnit.SECONDS));
      append(second, "안녕");
      word = worker.submit(() -> next(second));
      try { word.get(150, TimeUnit.MILLISECONDS); throw new AssertionError("word split at two chars"); }
      catch (TimeoutException expected) { }
      append(second, "하세요 ");
      equal("안녕하세요", word.get(2, TimeUnit.SECONDS));
      Future<String> idle = worker.submit(() -> next(second));
      NativeClauseQueue.cancel(second);
      equal(null, idle.get(2, TimeUnit.SECONDS));
      append(second, "late.");
      equal(null, next(second));
    } finally {
      NativeClauseQueue.cancel(second);
      worker.shutdownNow();
      if (!worker.awaitTermination(4, TimeUnit.SECONDS)) throw new AssertionError("worker alive");
      NativeClauseQueue.release(second);
    }
    System.out.println("TWO_CHAR_BOUNDARY_JNI_PASS");
  }
}
