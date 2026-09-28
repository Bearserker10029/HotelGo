package com.example.hotelgo.data;

import com.example.hotelgo.model.ChatMessage;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Chat privado cliente ↔ hotel, una conversación por reserva (código HG-…).
 * Cliente y admin leen y escriben la misma conversación; cada mensaje guarda fecha y hora.
 * En memoria hasta Lab 6 (Firebase).
 */
public class ChatRepository {

    private static final Map<String, List<ChatMessage>> conversations = new HashMap<>();

    static {
        long now = System.currentTimeMillis();
        long hour = 60L * 60 * 1000;

        String appClient = ReservationRepository.findById(1).getCode();
        List<ChatMessage> harold = new ArrayList<>();
        harold.add(new ChatMessage(ChatMessage.FROM_HOTEL,
                "¡Bienvenido! Su habitación estará lista desde las 13:00. Cualquier consulta, escríbanos por aquí.", now - 26 * hour));
        harold.add(new ChatMessage(ChatMessage.FROM_CLIENT, "Hola, ¿pueden guardar mis maletas hasta la tarde?", now - 3 * hour));
        harold.add(new ChatMessage(ChatMessage.FROM_HOTEL, "Claro, déjelas en recepción y se las guardamos sin costo.", now - 2 * hour));
        conversations.put(appClient, harold);

        List<ChatMessage> jorge = new ArrayList<>();
        jorge.add(new ChatMessage(ChatMessage.FROM_CLIENT, "Buenas, llego en el vuelo de las 13:20. ¿Tienen transfer?", now - 5 * hour));
        conversations.put(BookingRepository.findById(6).getCodigo(), jorge);

        List<ChatMessage> ana = new ArrayList<>();
        ana.add(new ChatMessage(ChatMessage.FROM_CLIENT, "¿La habitación tiene vista a la montaña?", now - 30 * hour));
        ana.add(new ChatMessage(ChatMessage.FROM_HOTEL, "Sí, la Deluxe Vista da al Sacsayhuamán.", now - 29 * hour));
        conversations.put(BookingRepository.findById(4).getCodigo(), ana);
    }

    public static synchronized List<ChatMessage> getConversation(String reservationCode) {
        List<ChatMessage> messages = conversations.get(reservationCode);
        return messages == null ? new ArrayList<>() : new ArrayList<>(messages);
    }

    public static synchronized ChatMessage send(String reservationCode, String sender, String text) {
        ChatMessage message = new ChatMessage(sender, text, System.currentTimeMillis());
        List<ChatMessage> messages = conversations.get(reservationCode);
        if (messages == null) {
            messages = new ArrayList<>();
            conversations.put(reservationCode, messages);
        }
        messages.add(message);
        return message;
    }

    public static synchronized ChatMessage getLastMessage(String reservationCode) {
        List<ChatMessage> messages = conversations.get(reservationCode);
        return messages == null || messages.isEmpty() ? null : messages.get(messages.size() - 1);
    }
}
