package com.hitel.space;

import android.app.ActivityManager;
import android.app.DownloadManager;
import android.content.Context;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import com.google.ai.edge.litertlm.Backend;
import com.google.ai.edge.litertlm.Content;
import com.google.ai.edge.litertlm.Contents;
import com.google.ai.edge.litertlm.Conversation;
import com.google.ai.edge.litertlm.ConversationConfig;
import com.google.ai.edge.litertlm.Engine;
import com.google.ai.edge.litertlm.EngineConfig;
import com.google.ai.edge.litertlm.LogSeverity;
import com.google.ai.edge.litertlm.Message;
import com.google.ai.edge.litertlm.ThinkingConfig;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Collections;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import org.json.JSONException;
import org.json.JSONObject;

/**
 * Gemma 4 on this phone. One engine, one question at a time, each in a fresh conversation, as SSAI does it.
 * Fetching the model is the only thing here that touches the network.
 */
final class Gemma {
    interface Out { void state(String json); void answer(int id, String text, String error, long ms); }

    static final String TAG = "SpaceGemma", FILE = "gemma-4-E2B-it.litertlm";
    private static final String URL = "https://huggingface.co/litert-community/gemma-4-E2B-it-litert-lm/resolve/6e5c4f1e395deb959c494953478fa5cec4b8008f/" + FILE + "?download=true";
    private static final long BYTES = 2_588_147_712L, SMALLEST = 2_000_000_000L, SPARE = 300_000_000L;
    private static final byte[] MAGIC = "LITERTLM".getBytes(StandardCharsets.US_ASCII);

    private final Context context;
    private final SharedPreferences prefs;
    private final DownloadManager loads;
    private final File folder, model, part;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final ExecutorService worker = Executors.newSingleThreadExecutor(), files = Executors.newSingleThreadExecutor();
    private final ScheduledExecutorService clock = Executors.newSingleThreadScheduledExecutor();
    private final Object lock = new Object();
    private volatile Out out;
    private Engine engine;
    private Conversation active;
    private volatile String ai = "none", error = "", moving = "";
    private volatile long got, total;
    private volatile boolean stop, asleep;

    Gemma(Context context) {
        this.context = context.getApplicationContext();
        prefs = this.context.getSharedPreferences("gemma", Context.MODE_PRIVATE);
        loads = this.context.getSystemService(DownloadManager.class);
        File outer = this.context.getExternalFilesDir(null);
        folder = outer != null ? outer : this.context.getFilesDir();
        model = new File(folder, FILE); part = new File(folder, FILE + ".part");
        // The graphics driver once ended the whole app while loading: use the processor from now on.
        if (prefs.getBoolean("gpuTrying", false)) prefs.edit().putBoolean("gpu", false).putBoolean("gpuTrying", false).commit();
    }

    void listen(Out out) { this.out = out; }
    boolean has() { return model.isFile() && model.length() >= SMALLEST; }
    private boolean gpu() { return prefs.getBoolean("gpu", false); }

    String state() {
        ActivityManager.MemoryInfo memory = new ActivityManager.MemoryInfo();
        context.getSystemService(ActivityManager.class).getMemoryInfo(memory);
        JSONObject o = new JSONObject();
        try {
            o.put("model", has() ? 1 : 0).put("ai", ai).put("err", error).put("gpu", gpu() ? 1 : 0).put("need", BYTES)
                    .put("ram", (int) Math.ceil(memory.totalMem / 1073741824.0));
            if (!moving.isEmpty()) o.put("dl", moving).put("got", got).put("total", total);
        } catch (JSONException impossible) { throw new IllegalStateException(impossible); }
        return o.toString();
    }
    private void tell() { main.post(() -> { Out o = out; if (o != null) o.state(state()); }); }
    private void fail(String code) { error = code; tell(); }

    // ---- fetching

    void start() {
        asleep = false;
        if (has()) wake(); else if (prefs.contains("load")) watch();
        tell();
    }
    void download() {
        if (!moving.isEmpty() || has()) return;
        error = "";
        if (folder.getUsableSpace() < BYTES + SPARE) { fail("STORAGE"); return; }
        part.delete();
        DownloadManager.Request r = new DownloadManager.Request(Uri.parse(URL)).setTitle("Gemma 4 받는 중").setDescription("이어지는 공간")
                .setDestinationUri(Uri.fromFile(part)).setAllowedOverMetered(true).setAllowedOverRoaming(false)
                .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE);
        try { prefs.edit().putLong("load", loads.enqueue(r)).commit(); }
        catch (RuntimeException refused) { Log.w(TAG, "download", refused); fail("NETWORK"); return; }
        watch();
    }
    private void watch() {
        moving = "get"; total = BYTES; tell();
        main.removeCallbacks(looking); main.postDelayed(looking, 500);
    }
    private final Runnable looking = this::look;
    private void look() {
        long id = prefs.getLong("load", -1);
        int status = -1, reason = 0;
        try (Cursor c = loads.query(new DownloadManager.Query().setFilterById(id))) {
            if (c != null && c.moveToFirst()) {
                status = c.getInt(c.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS));
                reason = c.getInt(c.getColumnIndexOrThrow(DownloadManager.COLUMN_REASON));
                got = Math.max(0, c.getLong(c.getColumnIndexOrThrow(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR)));
            }
        }
        if (status == DownloadManager.STATUS_SUCCESSFUL) {
            prefs.edit().remove("load").apply(); moving = "";
            if (part.length() == BYTES && genuine(part) && part.renameTo(model)) wake();
            else { part.delete(); fail("NETWORK"); }
        } else if (status == DownloadManager.STATUS_FAILED || status == -1) {
            Log.w(TAG, "download ended " + status + " " + reason);
            loads.remove(id); prefs.edit().remove("load").apply(); moving = ""; part.delete();
            fail(reason == DownloadManager.ERROR_INSUFFICIENT_SPACE ? "STORAGE" : "NETWORK");
        } else {
            moving = status == DownloadManager.STATUS_RUNNING ? "get" : "wait"; tell();
            main.postDelayed(looking, 1000);
        }
    }
    void stop() {
        if (prefs.contains("load")) {
            loads.remove(prefs.getLong("load", -1)); prefs.edit().remove("load").apply();
            main.removeCallbacks(looking); part.delete(); moving = ""; tell();
        } else stop = true;
    }
    /** A file the owner already has, for example from another Gemma app. */
    void take(Uri uri) {
        if (!moving.isEmpty()) return;
        moving = "copy"; error = ""; got = 0; total = BYTES; stop = false; tell();
        files.execute(() -> {
            String bad = "";
            try (InputStream in = context.getContentResolver().openInputStream(uri)) {
                if (in == null) throw new IOException("closed");
                try (android.content.res.AssetFileDescriptor d = context.getContentResolver().openAssetFileDescriptor(uri, "r")) {
                    if (d != null && d.getLength() > 0) total = d.getLength();
                }
                if (folder.getUsableSpace() < total + SPARE) bad = "STORAGE";
                else try (FileOutputStream to = new FileOutputStream(part)) {
                    byte[] b = new byte[1 << 20]; long told = 0;
                    for (int n; bad.isEmpty() && (n = in.read(b)) > 0; ) {
                        if (got == 0 && !starts(b, n)) { bad = "FILE"; break; }
                        to.write(b, 0, n); got += n;
                        if (stop) bad = "STOP";
                        if (System.currentTimeMillis() - told > 500) { told = System.currentTimeMillis(); tell(); }
                    }
                    to.getFD().sync();
                }
                if (bad.isEmpty() && (part.length() < SMALLEST || !part.renameTo(model))) bad = "FILE";
            } catch (IOException | RuntimeException e) { Log.w(TAG, "copy", e); if (bad.isEmpty()) bad = "FILE"; }
            if (!bad.isEmpty()) part.delete();
            moving = "";
            if (bad.isEmpty()) wake(); else fail("STOP".equals(bad) ? "" : bad);
        });
    }
    private static boolean starts(byte[] b, int n) { return n >= MAGIC.length && Arrays.equals(Arrays.copyOf(b, MAGIC.length), MAGIC); }
    private static boolean genuine(File f) {
        byte[] b = new byte[MAGIC.length];
        try (FileInputStream in = new FileInputStream(f)) { return in.read(b) == b.length && starts(b, b.length); }
        catch (IOException e) { return false; }
    }

    // ---- thinking

    void wake() {
        if ("loading".equals(ai) || "ready".equals(ai)) return;
        ai = "loading"; error = ""; tell();
        worker.execute(() -> {
            boolean gpu = gpu();
            long began = System.currentTimeMillis();
            if (gpu) prefs.edit().putBoolean("gpuTrying", true).commit();
            try {
                File cache = new File(context.getCacheDir(), "litertlm");
                if (!cache.isDirectory() && !cache.mkdirs()) throw new IOException("cache");
                Engine.Companion.setNativeMinLogSeverity(LogSeverity.ERROR);
                Exception last = null;
                // A question is short, so a small context saves memory; SSAI's own length is the fallback.
                for (int tokens : new int[]{4096, 8192}) {
                    Engine next = new Engine(new EngineConfig(model.getAbsolutePath(), gpu ? new Backend.GPU() : new Backend.CPU(),
                            null, null, tokens, null, cache.getAbsolutePath()));
                    try { next.initialize(); engine = next; last = null; Log.i(TAG, "ready in " + (System.currentTimeMillis() - began) + "ms, context " + tokens + ", " + (gpu ? "GPU" : "CPU")); break; }
                    catch (Exception e) { last = e; Log.w(TAG, "load " + tokens, e); try { next.close(); } catch (RuntimeException ignored) { } }
                }
                if (last != null) throw last;
                ai = "ready"; error = "";
            } catch (Exception | LinkageError | OutOfMemoryError e) {
                Log.w(TAG, "load", e);
                if (gpu) { prefs.edit().putBoolean("gpu", false).commit(); ai = "none"; main.post(this::wake); }
                else { ai = "error"; error = e instanceof OutOfMemoryError ? "MEMORY" : "LOAD"; }
            }
            if (gpu) prefs.edit().putBoolean("gpuTrying", false).commit();
            tell();
        });
    }
    /** Gives the memory back while the game is not on the screen. */
    void sleep() {
        asleep = true;
        synchronized (lock) { if (active != null) active.cancelProcess(); }
        worker.execute(() -> { if (asleep) { drop(); ai = "none"; tell(); } });
    }
    private void drop() {
        Engine e = engine; engine = null;
        if (e != null) try { e.close(); } catch (RuntimeException x) { Log.w(TAG, "close", x); }
    }
    void useGpu(boolean on) {
        prefs.edit().putBoolean("gpu", on).commit();
        if (!has()) { tell(); return; }
        synchronized (lock) { if (active != null) active.cancelProcess(); }
        ai = "none"; error = "";
        worker.execute(this::drop);
        wake();
    }

    void ask(int id, String system, String question) {
        worker.execute(() -> {
            long began = System.currentTimeMillis();
            String text = "", bad = "";
            Conversation talk = null;
            ScheduledFuture<?> limit = null;
            try {
                if (engine == null) throw new IllegalStateException("asleep");
                talk = engine.createConversation(new ConversationConfig(Contents.Companion.of(system), Collections.emptyList(), Collections.emptyList(),
                        null, false, null, Collections.emptyMap(), null, false, 80, new ThinkingConfig(false, 0)));
                synchronized (lock) { active = talk; }
                final Conversation mine = talk;
                limit = clock.schedule(() -> { synchronized (lock) { if (active == mine) mine.cancelProcess(); } }, 120, TimeUnit.SECONDS);
                Message reply = talk.sendMessage(question);
                StringBuilder s = new StringBuilder();
                for (Content c : reply.getContents().getContents()) if (c instanceof Content.Text) s.append(((Content.Text) c).getText());
                text = s.toString().trim();
            } catch (Exception | LinkageError | OutOfMemoryError e) {
                Log.w(TAG, "ask", e); bad = e instanceof OutOfMemoryError ? "MEMORY" : e.getClass().getSimpleName();
            } finally {
                if (limit != null) limit.cancel(false);
                synchronized (lock) { active = null; if (talk != null) try { talk.close(); } catch (RuntimeException e) { Log.w(TAG, "talk", e); } }
            }
            long ms = System.currentTimeMillis() - began;
            Log.i(TAG, "answer " + ms + "ms in=" + question.length() + " [" + text + "] " + bad);
            String t = text, b = bad;
            main.post(() -> { Out o = out; if (o != null) o.answer(id, t, b, ms); });
        });
    }
}
