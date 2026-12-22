package com.aicallagent.app.model;

/** One line of a call. History lives only in the flow's process memory. */
public final class CallConversation {
    private CallConversation() { }
    public static final class Message {
        public final String role;
        public final String content;
        public Message(String role, String content) { this.role = role; this.content = content; }
    }
}
