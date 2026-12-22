package com.aicallagent.app.local;

import com.aicallagent.app.model.CallConversation;
import java.util.ArrayList;
import java.util.List;
import org.junit.Test;
import static org.junit.Assert.*;

public class ReplyRequestTest {
    private static CallConversation.Message say(String role, String text) { return new CallConversation.Message(role, text); }
    @Test public void consecutiveLinesOfOneSideAreMerged() {
        ReplyRequest request = ReplyRequest.of("s", List.of(say("assistant", "삼성 안내"), say("assistant", "첫인사"), say("user", "예약이요")), 8192);
        assertEquals(2, request.history.size());
        assertEquals("삼성 안내\n첫인사", request.history.get(0).content);
        assertEquals("예약이요", request.latest().content);
    }
    @Test public void longCallForgetsItsOldestLinesFirst() {
        List<CallConversation.Message> lines = new ArrayList<>();
        for (int i = 0; i < 80; i++) lines.add(say(i % 2 == 0 ? "user" : "assistant", i + "가".repeat(100)));
        lines.add(say("user", "마지막 질문"));
        ReplyRequest request = ReplyRequest.of("s", lines, 8192);
        assertTrue(request.history.size() < 81);
        assertEquals("마지막 질문", request.latest().content);
        assertTrue(request.inputBudget <= 8192);
    }
    @Test public void aRequestMustEndWithTheOtherSide() {
        assertThrows(IllegalArgumentException.class, () -> ReplyRequest.of("s", List.of(say("assistant", "네")), 8192));
    }
}
