package com.gem.assistant.db;

public class ChatMessage {
    public long id;
    public String role;     // "user" or "model"
    public String content;
    public long timestamp;

    public ChatMessage(long id, String role, String content, long timestamp) {
        this.id = id;
        this.role = role;
        this.content = content;
        this.timestamp = timestamp;
    }

    public ChatMessage(String role, String content) {
        this(0, role, content, System.currentTimeMillis());
    }
}
