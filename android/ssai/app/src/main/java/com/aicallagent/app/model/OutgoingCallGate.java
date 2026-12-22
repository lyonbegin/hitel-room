package com.aicallagent.app.model;

/** One explicit user-originated call. OFFHOOK alone is not remote-answer proof. */
public final class OutgoingCallGate {
    public enum Phase { IDLE, PREPARING, DIALING, CONNECTED, BLOCKED }
    private Phase phase = Phase.IDLE;
    private long start, previousAt;
    private int previousSeconds = -1;
    private boolean sawCall;
    public Phase phase() { return phase; }
    public boolean busy() { return phase != Phase.IDLE; }
    public boolean begin(long now) {
        if (busy()) return false;
        phase = Phase.PREPARING; start = now; return true;
    }
    public void submitted(long now) {
        if (phase != Phase.PREPARING) throw new IllegalStateException("OUTGOING_NOT_PREPARED");
        phase = Phase.DIALING; start = now; previousSeconds = -1; sawCall = false;
    }
    public boolean observe(Boolean active, Boolean ringing, int timerSeconds, long now) {
        if (phase != Phase.DIALING) return false;
        if (Boolean.TRUE.equals(active)) sawCall = true;
        if (Boolean.TRUE.equals(ringing)) { phase = Phase.BLOCKED; return false; }
        if (now - start > 90000) { phase = Phase.BLOCKED; return false; }
        if (!Boolean.TRUE.equals(active) || !Boolean.FALSE.equals(ringing) || timerSeconds < 0) {
            previousSeconds = -1; return false;
        }
        if (previousSeconds < 0 || timerSeconds < previousSeconds) {
            previousSeconds = timerSeconds; previousAt = now; return false;
        }
        if (timerSeconds > previousSeconds && now - previousAt >= 500) {
            phase = Phase.CONNECTED; return true;
        }
        return false;
    }
    /** The owner stepped in while it was dialing. */
    public void block() { if (phase == Phase.DIALING) phase = Phase.BLOCKED; }
    public boolean neverStarted(long now) { return phase == Phase.DIALING && !sawCall && now - start > 15000; }
    public boolean preparationExpired(long now) { return phase == Phase.PREPARING && now - start > 130000; }
    public boolean ended(boolean stableIdle) {
        return stableIdle && (phase == Phase.CONNECTED || phase == Phase.BLOCKED || (phase == Phase.DIALING && sawCall));
    }
    public void reset() { phase = Phase.IDLE; sawCall = false; previousSeconds = -1; }
    public static int parseTimer(CharSequence value) {
        if (value == null) return -1;
        String t = value.toString().trim();
        if (!t.matches("[0-9]{1,3}:[0-5][0-9](:[0-5][0-9])?")) return -1;
        String[] parts = t.split(":");
        int result = 0;
        for (String part : parts) result = result * 60 + Integer.parseInt(part);
        return result;
    }
}
