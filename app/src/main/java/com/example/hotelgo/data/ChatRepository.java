package com.example.hotelgo.data;

import com.example.hotelgo.firestore.ChatDto;
import com.example.hotelgo.firestore.ChatFirestore;
import com.example.hotelgo.model.ChatMessage;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Conversaciones reales cliente ↔ hotel, sincronizadas con Firestore. */
public final class ChatRepository {
    private static final Map<String, List<ChatMessage>> conversations = new HashMap<>();
    private static final Map<String, ChatDto> estados = new HashMap<>();
    private ChatRepository() {}
    public static synchronized List<ChatMessage> getConversation(String reservationCode) {
        List<ChatMessage> messages = conversations.get(reservationCode);
        return messages == null ? new ArrayList<>() : new ArrayList<>(messages);
    }
    public static synchronized ChatMessage send(String reservationCode, String sender, String text, String guestName) {
        ChatMessage message = new ChatMessage(ChatFirestore.nuevoId(reservationCode), sender, text, System.currentTimeMillis());
        insert(reservationCode, message);
        // clienteUid: solo lo conoce el hotel (sale de la reserva en Firestore); en el celular del cliente es null y
        // ChatFirestore usa su propia cuenta
        ChatFirestore.enviar(reservationCode, message, guestName, hotelIdOf(reservationCode),
                BookingRepository.clienteUidOf(reservationCode));
        return message;
    }
    /** Hotel de la reserva: el cliente lo sabe por su reserva; el admin, porque el chat es de su hotel. */
    private static int hotelIdOf(String reservationCode) {
        com.example.hotelgo.model.Reservation r = ReservationRepository.findByCode(reservationCode);
        if (r != null) return r.getHotelId();
        return BookingRepository.findByCode(reservationCode) != null ? AdminHotelRepository.getHotelId() : 0;
    }
    public static synchronized boolean receive(String reservationCode, ChatMessage message) {
        List<ChatMessage> messages = conversations.get(reservationCode);
        if (messages != null) for (ChatMessage m : messages) {
            if (message.getId() != null && message.getId().equals(m.getId())) return false;
        }
        insert(reservationCode, message); return true;
    }
    private static void insert(String reservationCode, ChatMessage message) {
        List<ChatMessage> messages = conversations.computeIfAbsent(reservationCode, key -> new ArrayList<>());
        int index = messages.size();
        while (index > 0 && messages.get(index - 1).getTimestamp() > message.getTimestamp()) index--;
        messages.add(index, message);
    }
    public static synchronized void setEstado(String reservationCode, ChatDto estado) { estados.put(reservationCode, estado); }
    public static synchronized ChatDto getEstado(String reservationCode) { return estados.get(reservationCode); }
    public static synchronized boolean requiereAtencion(String reservationCode) {
        ChatDto dto = estados.get(reservationCode); return dto != null && dto.isRequiereAtencion();
    }
    public static synchronized boolean atiendeHumano(String reservationCode) {
        ChatDto dto = estados.get(reservationCode); return dto != null && ChatDto.ESTADO_HUMANO.equals(dto.getEstado());
    }
    public static synchronized ChatMessage getLastMessage(String reservationCode) {
        List<ChatMessage> messages = conversations.get(reservationCode);
        return messages == null || messages.isEmpty() ? null : messages.get(messages.size() - 1);
    }
}
