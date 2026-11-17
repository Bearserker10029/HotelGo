package com.example.hotelgo.model;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

/**
 * Mensaje del chat privado cliente ↔ hotel. Se guarda con fecha y hora; si es "enviado"
 * o "recibido" depende de quién esté mirando la conversación.
 */
public class ChatMessage {
    public static final int TYPE_SENT = 0;
    public static final int TYPE_RECEIVED = 1;

    public static final String FROM_CLIENT = "client";
    public static final String FROM_HOTEL = "hotel";
    /** Asistente virtual del hotel: responde lo automatizable y deriva el resto al encargado de oficina. */
    public static final String FROM_BOT = "bot";

    /** Id del documento en Firestore (null en los mensajes de ejemplo, que solo viven en memoria). */
    private final String id;
    private final String sender;
    private final String text;
    private final long timestamp;

    public ChatMessage(String sender, String text, long timestamp) {
        this(null, sender, text, timestamp);
    }

    public ChatMessage(String id, String sender, String text, long timestamp) {
        this.id = id;
        this.sender = sender;
        this.text = text;
        this.timestamp = timestamp;
    }

    /** Lo que dice el bot es del hotel: para el admin va a la derecha (enviado), para el cliente a la izquierda. */
    public int getTypeFor(String viewer) {
        String effective = FROM_BOT.equals(sender) ? FROM_HOTEL : sender;
        return effective.equals(viewer) ? TYPE_SENT : TYPE_RECEIVED;
    }

    public boolean isBot() { return FROM_BOT.equals(sender); }
    public String getId() { return id; }

    /** "10:05" si es de hoy, "23 sept, 10:05" si es de otro día. */
    public String getTime() {
        Calendar now = Calendar.getInstance();
        Calendar sent = Calendar.getInstance();
        sent.setTimeInMillis(timestamp);
        boolean today = now.get(Calendar.YEAR) == sent.get(Calendar.YEAR)
                && now.get(Calendar.DAY_OF_YEAR) == sent.get(Calendar.DAY_OF_YEAR);
        String pattern = today ? "HH:mm" : "d MMM, HH:mm";
        return new SimpleDateFormat(pattern, new Locale("es", "PE")).format(new Date(timestamp));
    }

    public String getSender() { return sender; }
    public String getText() { return text; }
    public long getTimestamp() { return timestamp; }
}
