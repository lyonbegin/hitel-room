package com.aicallagent.app.local;

/** Produces one reply at a time for the call service that owns it. */
public interface ReplyEngine {
    interface Callback { void complete(String answer, String error); }
    /** Returns false when it cannot start; the callback gets an empty error once ready. */
    boolean prepareForCalls(Object owner, Callback callback);
    String preparationError();
    boolean isReady(Object owner);
    boolean generate(Object owner, ReplyRequest request, Callback callback);
    void cancel(Object owner);
    void release(Object owner);
}
