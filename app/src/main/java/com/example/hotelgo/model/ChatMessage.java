package com.example.hotelgo.model;

public class ChatMessage {
    public static final int TYPE_SENT = 0;
    public static final int TYPE_RECEIVED = 1;

    private int type;
    private String text;
    private String time;

    public ChatMessage(int type, String text, String time) {
        this.type = type;
        this.text = text;
        this.time = time;
    }

    public int getType() {
        return type;
    }

    public String getText() {
        return text;
    }

    public String getTime() {
        return time;
    }
}
