package com.aicallagent.app.local;

import android.content.Context;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

/** Process-wide owner. Activities never own native handles or wait for their release. */
public final class LocalModelRuntime implements ReplyEngine {
    public interface InputSource { InputStream open() throws IOException; }
    private static LocalModelRuntime instance;
    public static synchronized LocalModelRuntime get(Context context) throws IOException {
        if (instance == null) instance = new LocalModelRuntime(context.getApplicationContext());
        return instance;
    }
    final LocalModelSession session;
    private final BooleanSupplier gpuChoice;
    private final Consumer<Boolean> saveGpuChoice;
    private Object callOwner;
    private final LocalModelStore store;
    private final ExecutorService worker;
    private final ScheduledExecutorService control;
    private boolean busy, cancelled, closeRequested, timedOut;
    private long ticket;
    private String operation = "", error = "", modelHash = "";
    /** The model in memory. The one chosen for calls is [modelHash]; other uses may have picked another. */
    private String loadedHash = "";
    private int idleTicket;
    private long modelBytes;

    private LocalModelRuntime(Context context) throws IOException {
        this(new LocalModelStore(new File(context.getNoBackupFilesDir(), "local-models"), LocalModelStore.MAX_BYTES),
                new LiteRtModelDriver(new File(context.getCacheDir(), "litertlm")),
                Executors.newSingleThreadExecutor(), Executors.newSingleThreadScheduledExecutor(),
                () -> context.getSharedPreferences("local_model", Context.MODE_PRIVATE).getBoolean("gpu", false),
                gpu -> context.getSharedPreferences("local_model", Context.MODE_PRIVATE).edit().putBoolean("gpu", gpu).apply());
    }

    LocalModelRuntime(LocalModelStore store, LocalModelSession.Driver driver, ExecutorService worker,
            ScheduledExecutorService control, BooleanSupplier gpuChoice, Consumer<Boolean> saveGpuChoice) throws IOException {
        this.store = store;
        this.session = new LocalModelSession(driver);
        this.worker = worker; this.control = control;
        this.gpuChoice = gpuChoice; this.saveGpuChoice = saveGpuChoice;
        updateModel();
    }

    public static final class Snapshot {
        public final boolean busy, cancelling;
        public final String operation, error, hash;
        public final long bytes;
        public final LocalModelSession.Snapshot session;
        Snapshot(boolean busy, boolean cancelling, String operation, String error, String hash,
                long bytes, LocalModelSession.Snapshot session) {
            this.busy = busy; this.cancelling = cancelling; this.operation = operation;
            this.error = error; this.hash = hash; this.bytes = bytes; this.session = session;
        }
    }
    public synchronized Snapshot snapshot() {
        return new Snapshot(busy, cancelled, operation, error, modelHash, modelBytes, session.snapshot());
    }

    synchronized void importModel(InputSource input, long size, String hash) {
        if (callOwner != null) return;
        submit("IMPORT", 0, () -> {
            session.cancelAndClose();
            if (!session.canStart()) throw new IOException("RELEASE_FAILED");
            try (InputStream stream = input.open()) {
                if (stream == null) throw new IOException("PROVIDER");
                store.importModel(stream, size, hash, this::isCancelled);
            }
            updateModel();
        });
    }
    /** Import directly from the selected document, calculating its digest during the copy. */
    public synchronized boolean importSelectedModel(InputSource input, long size, String name) {
        if (callOwner != null) return false;
        return submit("IMPORT", 0, () -> {
            session.cancelAndClose();
            if (!session.canStart()) throw new IOException("RELEASE_FAILED");
            try (InputStream stream = input.open()) {
                if (stream == null) throw new IOException("PROVIDER");
                LocalModelStore.Model before = null;
                try { before = store.current(); } catch (IOException ignored) { }
                store.importModel(stream, size, null, name, this::isCancelled);
                // Adding a model does not change which one answers calls.
                if (before != null) store.select(before.sha256);
            }
            updateModel();
        });
    }
    public List<LocalModelStore.Entry> models() { return store.models(); }
    /** Changes which stored model answers. Refused while a call owns the current one. */
    public synchronized boolean selectModel(String hash) {
        if (callOwner != null) return false;
        return submit("SELECT", 0, () -> {
            session.cancelAndClose();
            if (!session.canStart()) throw new IOException("RELEASE_FAILED");
            store.select(hash);
            updateModel();
        });
    }
    public synchronized boolean deleteModel(String hash) {
        if (callOwner != null) return false;
        return submit("DELETE", 0, () -> {
            session.cancelAndClose();
            if (!session.canStart()) throw new IOException("RELEASE_FAILED");
            store.delete(hash);
            updateModel();
        });
    }
    public synchronized boolean hasModel() { return !modelHash.isEmpty(); }
    @Override public synchronized String preparationError() {
        return "RELEASE_FAILED".equals(session.snapshot().error) ? "RELEASE_FAILED" : "LOCAL_BUSY";
    }
    public synchronized boolean callOwned() { return callOwner != null; }
    public boolean selectedGpu() { return gpuChoice.getAsBoolean(); }
    public void selectGpu(boolean gpu) { saveGpuChoice.accept(gpu); }
    public synchronized void load(boolean gpu) {
        if (callOwner != null) return;
        selectGpu(gpu);
        loadModel(gpu, null);
    }
    private boolean loadModel(boolean gpu, Callback callback) {
        return submit("LOAD", 120, () -> {
            session.cancelAndClose();
            if (!session.canStart()) throw new IOException("RELEASE_FAILED");
            LocalModelStore.Model model = store.verifyCurrent(this::isCancelled);
            if (!isCancelled()) { session.load(model.file, gpu); loadedHash = model.sha256; }
        }, callback);
    }
    @Override public synchronized boolean prepareForCalls(Object owner, Callback callback) {
        if (owner == null || callOwner != null) return false;
        if (busy) {
            // Calls come first: a chat answer is dropped, anything else is waited for, then loading starts.
            callOwner = owner;
            if (SHARED.equals(operation)) stop(true);
            retryPrepare(owner, callback, 0);
            return true;
        }
        if (!session.canStart()) return false;
        callOwner = owner;
        if (loadModel(selectedGpu(), callback)) return true;
        callOwner = null;
        return false;
    }
    @Override public synchronized boolean isReady(Object owner) {
        return owner != null && owner == callOwner && !busy && session.canStart() && loadedHash.equals(modelHash)
                && session.snapshot().state == LocalModelSession.State.READY;
    }
    @Override public synchronized boolean generate(Object owner, ReplyRequest request, Callback callback) {
        // The service asks again shortly after a refusal, so a caller waits only for the other use to stop.
        if (owner != null && owner == callOwner && busy && SHARED.equals(operation)) stop(false);
        if (!isReady(owner)) return false;
        return submit("CALL", 30, () -> { if (!isCancelled()) session.generate(request); }, callback);
    }
    @Override public synchronized void cancel(Object owner) {
        if (owner == callOwner) stop(false);
    }
    @Override public synchronized void release(Object owner) {
        if (owner != callOwner) return;
        callOwner = null;
        stop(true);
    }
    private static final String SHARED = "SHARED";
    private void retryPrepare(Object owner, Callback callback, int tries) {
        control.schedule(() -> {
            synchronized (this) {
                if (callOwner != owner) return;
                if (loadModel(selectedGpu(), callback)) return;
                if (tries < 150) { retryPrepare(owner, callback, tries + 1); return; }
                callOwner = null;
            }
            callback.complete("", "LOCAL_BUSY");
        }, 200, TimeUnit.MILLISECONDS);
    }
    /**
     * One answer for the chat or for work in an app, from any stored model. Never disturbs a call:
     * while the phone waits for calls only the model it holds can be shared.
     * Returns "" when the work was accepted, otherwise why not.
     */
    public synchronized String ask(String hash, ReplyRequest request, int seconds, Callback callback) {
        LocalModelStore.Model model;
        try { model = store.find(hash); } catch (IOException e) { return "MISSING_MODEL"; }
        if (model == null) return "MISSING_MODEL";
        if (callOwner != null && !hash.equals(loadedHash)) return "HELD";
        if (busy) return "LOCAL_BUSY";
        boolean gpu = selectedGpu();
        boolean accepted = submit(SHARED, seconds, () -> {
            if (!hash.equals(loadedHash) || session.snapshot().state != LocalModelSession.State.READY) {
                session.cancelAndClose();
                if (!session.canStart()) throw new IOException("RELEASE_FAILED");
                loadedHash = "";
                if (isCancelled()) return;
                session.load(model.file, gpu);
                if (!session.snapshot().error.isEmpty()) return;
                loadedHash = hash;
            }
            if (!isCancelled()) session.generate(request);
        }, (answer, failure) -> {
            callback.complete(answer, failure);
            releaseWhenIdle();
        });
        return accepted ? "" : "LOCAL_BUSY";
    }
    public synchronized void cancelAsk() { if (busy && SHARED.equals(operation)) stop(false); }
    /** Keeps the model for the next question, but not for long: it takes gigabytes of memory. */
    private synchronized void releaseWhenIdle() {
        final int mine = ++idleTicket;
        control.schedule(() -> { synchronized (this) { if (mine == idleTicket && callOwner == null && !busy) stop(true); } }, 90, TimeUnit.SECONDS);
    }
    public synchronized void generate() {
        if (callOwner == null) submit("GENERATE", 30, () -> { if (!isCancelled()) session.generate(); });
    }
    public synchronized void release() { if (callOwner == null) stop(true); }
    public synchronized void cancel() { if (callOwner == null) stop(false); }

    private boolean submit(String name, int timeoutSeconds, Work work) {
        return submit(name, timeoutSeconds, work, null);
    }
    private boolean submit(String name, int timeoutSeconds, Work work, Callback callback) {
        final long id;
        synchronized (this) {
            if (busy || !session.canStart()) return false;
            busy = true; cancelled = closeRequested = timedOut = false;
            operation = name; error = ""; id = ++ticket;
        }
        if (timeoutSeconds > 0) control.schedule(() -> {
            long version;
            synchronized (this) {
                if (!busy || ticket != id) return;
                timedOut = cancelled = true;
                version = session.snapshot().version;
            }
            session.cancel(version);
        }, timeoutSeconds, TimeUnit.SECONDS);
        worker.execute(() -> {
            try { if (!isCancelled()) work.run(); }
            catch (Exception | LinkageError | OutOfMemoryError failure) {
                synchronized (this) { error = safeError(failure); }
            } finally {
                String result = session.snapshot().answer;
                if (name.equals("CALL") || name.equals(SHARED)) session.clearAnswer();
                String diagnostic;
                boolean released = false;
                while (true) {
                    synchronized (this) {
                        if (released || !(closeRequested || (cancelled && name.equals("LOAD")))) {
                            if (timedOut) error = "TIMEOUT";
                            else if (cancelled) error = "CANCELLED";
                            if (error.isEmpty()) error = session.snapshot().error;
                            if ("RELEASE_FAILED".equals(session.snapshot().error)) error = "RELEASE_FAILED";
                            diagnostic = error;
                            busy = false;
                            break;
                        }
                    }
                    session.cancelAndClose();
                    released = true;
                }
                if (callback != null) callback.complete(diagnostic.isEmpty() ? result : "", diagnostic);
            }
        });
        return true;
    }
    private void stop(boolean close) {
        long version;
        synchronized (this) {
            if (!busy) {
                if (!close) return;
                // Reserve the worker before queuing a release; new activities cannot race it.
                submit("RELEASE", 0, session::cancelAndClose);
                return;
            }
            cancelled = true;
            closeRequested |= close;
            version = session.snapshot().version;
        }
        control.execute(() -> session.cancel(version));
    }
    private synchronized boolean isCancelled() { return cancelled; }
    private void updateModel() throws IOException {
        LocalModelStore.Model model = store.current();
        synchronized (this) {
            modelHash = model == null ? "" : model.sha256;
            modelBytes = model == null ? 0 : model.file.length();
        }
    }
    private static String safeError(Throwable failure) {
        String code = failure instanceof IOException ? failure.getMessage() : "";
        if (code != null && code.matches("MODEL_SIZE|INVALID_MODEL|MISSING_MODEL|HASH_MISMATCH|CANCELLED|STORAGE|RELEASE_FAILED")) return code;
        return failure instanceof OutOfMemoryError ? "MEMORY" : "LOCAL_FAILED";
    }
    private interface Work { void run() throws Exception; }
}
