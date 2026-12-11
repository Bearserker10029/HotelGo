package com.example.hotelgo.model;

import java.util.ArrayList;
import java.util.List;

/** Mensaje de la conversación con el asistente IA; solo guarda los ids de los hoteles recomendados. */
public class AiMessage {
    public static final String FROM_CLIENT = "client";
    public static final String FROM_AI = "ia";

    private final String id;
    private final String sender;
    private final String text;
    private final long timestamp;
    private final List<Integer> hotelIds;

    public AiMessage(String id, String sender, String text, long timestamp, List<Integer> hotelIds) {
        this.id = id;
        this.sender = sender == null ? FROM_AI : sender;
        this.text = text == null ? "" : text;
        this.timestamp = timestamp;
        this.hotelIds = hotelIds == null ? new ArrayList<>() : hotelIds;
    }

    public String getId() { return id; }
    public String getSender() { return sender; }
    public String getText() { return text; }
    public long getTimestamp() { return timestamp; }
    public List<Integer> getHotelIds() { return hotelIds; }
    public boolean isFromClient() { return FROM_CLIENT.equals(sender); }
}
