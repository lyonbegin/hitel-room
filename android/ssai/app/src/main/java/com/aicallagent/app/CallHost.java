package com.aicallagent.app;

import com.aicallagent.app.local.ReplyEngine;
import com.aicallagent.app.local.ReplyRequest;
import com.aicallagent.app.model.AutoReplyFlow;
import com.aicallagent.app.model.CallConversation;
import java.util.List;

/** What the app decides for the call service. Every method runs on the main thread. */
public interface CallHost {
    /** A line to say, and whether the call ends once it has been said. */
    final class Line {
        public final String text;
        public final boolean close;
        public Line(String text, boolean close) { this.text = text; this.close = close; }
    }
    ReplyEngine engine();
    boolean answersCalls();
    void ringing();
    /** Asked repeatedly while the phone rings. */
    boolean wantsCall(long ringingMs);
    /** The AI has taken an incoming call, or its outgoing call was connected. */
    Line begin(boolean incoming);
    ReplyRequest request(List<CallConversation.Message> history);
    Line interpret(String raw);
    /** The model could not answer this turn. */
    Line trouble(String code);
    void progress(AutoReplyFlow.Stage stage, AutoReplyFlow.Failure failure, List<CallConversation.Message> history);
    void outgoingStatus(String status);
    void incomingEnded();
    void engineUnavailable(String code);
    /** The owner is on a call of their own. Returns true when it should be recorded and turned into text. */
    boolean ownCallStarted();
    /** The owner switched to text call, which Samsung already turns into text. */
    void ownCallBecameText();
    void ownCallEnded();
    void recordButton(String code);
    /** Turning a text call into the owner's voice call: SWITCHING, DONE or FAILED. */
    void voice(String code);
}
