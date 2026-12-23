package com.aicallagent.app.local;

import com.aicallagent.app.model.CallConversation;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;

/** A fresh conversation is rebuilt from the confirmed call history for every request. */
public final class ReplyRequest {
    public static final int CONTEXT_TOKENS = 8192, OUTPUT_TOKENS = 256;
    private static final AtomicLong IDS = new AtomicLong();
    /** What a call reply may hold. Other uses ask for more room through [roomy]. */
    public final int outputTokens, maxChars;
    /** Descriptions of tools the model may call instead of writing text. */
    public final List<String> tools;
    public final long diagnosticId = IDS.incrementAndGet();
    public final String system;
    public final int inputBudget;
    public final List<CallConversation.Message> history;

    private ReplyRequest(String system, List<CallConversation.Message> source, int limit, int outputTokens, int maxChars, List<String> tools) {
        this.system = system; this.tools = tools; this.outputTokens = outputTokens; this.maxChars = maxChars;
        List<CallConversation.Message> merged = new ArrayList<>();
        for (CallConversation.Message message : source) {
            if (message == null || message.content == null || message.content.trim().isEmpty()) continue;
            // Samsung's own greeting and ours are both ours: chat templates need alternating roles.
            CallConversation.Message last = merged.isEmpty() ? null : merged.get(merged.size() - 1);
            if (last != null && last.role.equals(message.role)) {
                merged.set(merged.size() - 1, new CallConversation.Message(last.role, last.content + "\n" + message.content));
            } else merged.add(message);
        }
        if (merged.isEmpty() || !"user".equals(merged.get(merged.size() - 1).role))
            throw new IllegalArgumentException("INVALID_RESPONSE");
        int bytes = size(system) + 512 + outputTokens;
        for (CallConversation.Message message : merged) bytes += size(message.content) + 64;
        // A long call forgets its oldest lines instead of falling silent.
        while (bytes > limit && merged.size() > 1) bytes -= size(merged.remove(0).content) + 64;
        if (bytes > limit) throw new IllegalArgumentException("CONTEXT_LIMIT");
        history = Collections.unmodifiableList(merged);
        inputBudget = bytes;
    }
    private static int size(String text) { return text.getBytes(StandardCharsets.UTF_8).length; }

    /** [limit] counts UTF-8 bytes, an upper bound on tokens. */
    public static ReplyRequest of(String system, List<CallConversation.Message> history, int limit) {
        return new ReplyRequest(system, history, limit, OUTPUT_TOKENS, 1000, Collections.emptyList());
    }
    /** For the chat and for work in apps, whose answers are longer than a spoken line. */
    public static ReplyRequest roomy(String system, List<CallConversation.Message> history, int limit, int outputTokens) {
        return new ReplyRequest(system, history, limit, outputTokens, outputTokens * 6, Collections.emptyList());
    }
    /** One step of work in an app. The answer is one tool call, handed back as {"name":…,"arguments":{…}}. */
    public static ReplyRequest withTools(String system, List<CallConversation.Message> history, int limit, int outputTokens, List<String> tools) {
        return new ReplyRequest(system, history, limit, outputTokens, outputTokens * 6, tools);
    }
    public static ReplyRequest test() {
        return of("전화를 대신 받는 한국어 상담원입니다. 한두 문장으로 답하세요.",
                Collections.singletonList(new CallConversation.Message("user", "안녕하세요. 지금 통화할 수 있나요?")), CONTEXT_TOKENS);
    }
    public CallConversation.Message latest() { return history.get(history.size() - 1); }
    public enum OutputProblem { NONE, TOKEN_LIMIT, NO_DECODE_TOKENS, EMPTY, TOO_LONG, THINK_TAG }
    public static OutputProblem outputProblem(String text, int decodedTokens) {
        return outputProblem(text, decodedTokens, OUTPUT_TOKENS, 1000);
    }
    public static OutputProblem outputProblem(String text, int decodedTokens, int outputTokens, int maxChars) {
        if (decodedTokens >= outputTokens) return OutputProblem.TOKEN_LIMIT;
        if (decodedTokens <= 0) return OutputProblem.NO_DECODE_TOKENS;
        if (text == null || text.trim().isEmpty()) return OutputProblem.EMPTY;
        if (text.trim().length() > maxChars) return OutputProblem.TOO_LONG;
        if (text.contains("<think>") || text.contains("</think>")) return OutputProblem.THINK_TAG;
        return OutputProblem.NONE;
    }
}
