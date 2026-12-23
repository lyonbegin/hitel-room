package com.aicallagent.app.local;

import com.google.ai.edge.litertlm.Backend;
import com.google.ai.edge.litertlm.Content;
import com.google.ai.edge.litertlm.Contents;
import com.google.ai.edge.litertlm.Conversation;
import com.google.ai.edge.litertlm.ConversationConfig;
import com.google.ai.edge.litertlm.Engine;
import com.google.ai.edge.litertlm.EngineConfig;
import com.google.ai.edge.litertlm.LogSeverity;
import com.google.ai.edge.litertlm.Message;
import com.google.ai.edge.litertlm.Role;
import com.google.ai.edge.litertlm.ThinkingConfig;
import com.google.ai.edge.litertlm.ExperimentalFlags;
import com.aicallagent.app.model.CallConversation;
import java.io.File;
import android.util.Log;
import java.util.Collections;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;

/** No network operations. Each synthetic test gets a fresh conversation. */
final class LiteRtModelDriver implements LocalModelSession.Driver {
    private final File cache;
    private final Object conversationLock = new Object();
    private Engine engine;
    private boolean usingGpu;
    private Conversation active;

    LiteRtModelDriver(File cache) { this.cache = cache; }

    @Override public void load(File file, boolean gpu) throws Exception {
        if (!cache.isDirectory() && !cache.mkdirs()) throw new IllegalStateException("CACHE");
        Engine.Companion.setNativeMinLogSeverity(LogSeverity.ERROR);
        ExperimentalFlags.INSTANCE.setEnableBenchmark(true);
        Engine candidate = null;
        // Smaller models are built for a shorter context than Gemma 4; they refuse a longer one.
        int[] contexts = file.length() > 2_000_000_000L ? new int[]{ReplyRequest.CONTEXT_TOKENS} : new int[]{ReplyRequest.CONTEXT_TOKENS, 4096, 1024};
        for (int i = 0; i < contexts.length; i++) {
            Engine next = new Engine(new EngineConfig(file.getAbsolutePath(),
                    gpu ? new Backend.GPU() : new Backend.CPU(), null, null, contexts[i], null, cache.getAbsolutePath()));
            try { next.initialize(); candidate = next; break; }
            catch (Exception failure) {
                try { next.close(); } catch (RuntimeException ignored) { }
                if (i == contexts.length - 1) throw failure;
            }
        }
        engine = candidate;
        usingGpu = gpu;
    }

    @Override public String generate(ReplyRequest request, BooleanSupplier cancelled) throws Exception {
        GenerationTrace trace = new GenerationTrace(request, line -> Log.i("LocalGeneration", line));
        trace.start(usingGpu);
        return generateOnce(request, cancelled, trace);
    }

    private String generateOnce(ReplyRequest request, BooleanSupplier cancelled, GenerationTrace trace) throws Exception {
        List<Message> initial = new ArrayList<>();
        for (int i = 0; i < request.history.size()-1; i++) {
            CallConversation.Message message = request.history.get(i);
            initial.add("user".equals(message.role) ? Message.Companion.user(message.content) : Message.Companion.model(message.content));
        }
        int number = 1;
        trace.event(number, GenerationTrace.Phase.CREATE, GenerationTrace.Detail.START, -1, -1);
        Conversation conversation;
        try {
            conversation = engine.createConversation(new ConversationConfig(
                Contents.Companion.of(request.system),
                initial, com.hitel.ssai.GemmaTools.of(request.tools), null, false, null,
                Collections.emptyMap(), null, false, request.outputTokens, new ThinkingConfig(false, 0)));
        } catch (Exception | LinkageError | OutOfMemoryError failure) {
            trace.failure(number, GenerationTrace.Phase.CREATE, failure);
            throw failure;
        }
        trace.event(number, GenerationTrace.Phase.CREATE, GenerationTrace.Detail.READY, -1, -1);
        int chars = -1, decoded = -1;
        try {
            synchronized (conversationLock) {
                active = conversation;
                if (cancelled.getAsBoolean()) return "";
            }
            trace.event(number, GenerationTrace.Phase.NATIVE, GenerationTrace.Detail.START, -1, -1);
            Message reply;
            try { reply = conversation.sendMessage(request.latest().content); }
            catch (RuntimeException unread) {
                // The library refuses a call it cannot parse; the words themselves are in the message and are often readable.
                String said = String.valueOf(unread.getMessage());
                if (request.tools.isEmpty() || cancelled.getAsBoolean() || !said.contains("tool call") || !said.contains("{")) throw unread;
                return said.substring(said.indexOf('{'));
            }
            trace.event(number, GenerationTrace.Phase.NATIVE, GenerationTrace.Detail.RETURNED, -1, -1);
            if (reply.getRole() != Role.MODEL) {
                trace.event(number, GenerationTrace.Phase.OUTPUT, GenerationTrace.Detail.WRONG_ROLE, -1, -1);
                throw new ReplyFailure("INVALID_RESPONSE");
            }
            if (!request.tools.isEmpty() && !reply.getToolCalls().isEmpty()) {
                com.google.ai.edge.litertlm.ToolCall call = reply.getToolCalls().get(0);
                java.util.Map<String, Object> out = new java.util.LinkedHashMap<>();
                out.put("name", call.getName()); out.put("arguments", call.getArguments());
                return cancelled.getAsBoolean() ? "" : new com.google.gson.Gson().toJson(out);
            }
            if (!reply.getToolCalls().isEmpty()) {
                trace.event(number, GenerationTrace.Phase.OUTPUT, GenerationTrace.Detail.TOOL_CALLS, -1, -1);
                throw new ReplyFailure("INVALID_RESPONSE");
            }
            StringBuilder text = new StringBuilder();
            for (Content content : reply.getContents().getContents()) {
                if (!(content instanceof Content.Text)) {
                    trace.event(number, GenerationTrace.Phase.OUTPUT, GenerationTrace.Detail.NON_TEXT_CONTENT, -1, -1);
                    throw new ReplyFailure("INVALID_RESPONSE");
                }
                text.append(((Content.Text) content).getText());
            }
            chars = text.length();
            trace.shape(number, text.toString());
            decoded = conversation.getBenchmarkInfo().getLastDecodeTokenCount();
            if (cancelled.getAsBoolean()) return "";
            ReplyRequest.OutputProblem problem = ReplyRequest.outputProblem(text.toString(), decoded, request.outputTokens, request.maxChars);
            trace.output(number, problem, chars, decoded);
            if (problem != ReplyRequest.OutputProblem.NONE) throw new ReplyFailure(
                    decoded >= request.outputTokens ? "INCOMPLETE_RESPONSE" : "INVALID_RESPONSE");
            // Only primary text is displayed. Thinking/tool channels are never concatenated.
            return cancelled.getAsBoolean() ? "" : text.toString();
        } catch (Exception | LinkageError | OutOfMemoryError failure) {
            trace.failure(number, GenerationTrace.Phase.NATIVE, failure);
            throw failure;
        } finally {
            synchronized (conversationLock) {
                active = null;
                trace.event(number, GenerationTrace.Phase.CLOSE, GenerationTrace.Detail.START, chars, decoded);
                try {
                    conversation.close();
                    trace.event(number, GenerationTrace.Phase.CLOSE, GenerationTrace.Detail.CLOSED, chars, decoded);
                } catch (RuntimeException | LinkageError failedRelease) {
                    trace.event(number, GenerationTrace.Phase.CLOSE, GenerationTrace.Detail.RELEASE_FAILED, chars, decoded);
                    throw new ReplyFailure("RELEASE_FAILED");
                }
            }
        }
    }

    @Override public void cancel() {
        synchronized (conversationLock) {
            if (active != null) active.cancelProcess();
        }
    }

    @Override public void close() {
        if (engine != null) {
            engine.close(); engine = null;
        }
    }
}
