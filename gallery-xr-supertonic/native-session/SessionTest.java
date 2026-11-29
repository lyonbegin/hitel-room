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
      equal("안녕", next(h));
      first.countDown();
      try { if (!resume.await(3, TimeUnit.SECONDS)) throw new AssertionError("producer blocked"); }
      catch (InterruptedException e) { throw new AssertionError(e); }
      equal("하세요. ", next(h));
      equal("Dr. Kim said 3.", next(h));
      equal("14 💬", next(h));
      equal(null, next(h));
    });
    try {
      append(h, "안녕");
      if (!first.await(3, TimeUnit.SECONDS)) throw new AssertionError("first delta blocked before sentence");
      append(h, "하세요. ");
      append(h, "Dr. Kim said 3."); append(h, "14 💬");
      NativeClauseQueue.finish(h); NativeClauseQueue.finish(h);
      resume.countDown();
      playback.get(4, TimeUnit.SECONDS);
    } finally { NativeClauseQueue.cancel(h); resume.countDown(); worker.shutdownNow(); worker.awaitTermination(4, TimeUnit.SECONDS); NativeClauseQueue.release(h); }
    worker = Executors.newSingleThreadExecutor();
    long second = NativeClauseQueue.create();
    try {
      append(second, "가".repeat(61));
      equal("가".repeat(61), next(second));
      Future<String> idle = worker.submit(() -> next(second));
      append(second, "다");
      equal("다", idle.get(2, TimeUnit.SECONDS));
      idle = worker.submit(() -> next(second));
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
    System.out.println("IMMEDIATE_FIFO_JNI_PASS");
  }
}
