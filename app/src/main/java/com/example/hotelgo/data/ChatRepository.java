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
        harold.add(new ChatMessage(ChatMessage.FROM_CLIENT,
                "Buenas tardes, llegamos mañana en el vuelo de las 11:30. ¿Podemos hacer check-in temprano?", now - 50 * hour));
        harold.add(new ChatMessage(ChatMessage.FROM_HOTEL,
                "Buenas tardes, Harold. Haremos lo posible; si la habitación no está lista puede esperar en el lounge.", now - 49 * hour));
        harold.add(new ChatMessage(ChatMessage.FROM_CLIENT, "Perfecto, muchas gracias.", now - 49 * hour + 10 * 60 * 1000));
        harold.add(new ChatMessage(ChatMessage.FROM_HOTEL,
                "¡Bienvenido! Su habitación estará lista desde las 13:00. Cualquier consulta, escríbanos por aquí.", now - 26 * hour));
        harold.add(new ChatMessage(ChatMessage.FROM_CLIENT,
                "¿Nos recomiendan un restaurante cerca para cenar comida cusqueña?", now - 22 * hour));
        harold.add(new ChatMessage(ChatMessage.FROM_HOTEL,
                "Le recomendamos Pachapapa, en San Blas, a 8 minutos a pie. Si desea le hacemos la reserva.", now - 21 * hour));
        harold.add(new ChatMessage(ChatMessage.FROM_CLIENT, "Sí, por favor, para dos personas a las 8 pm.", now - 21 * hour + 5 * 60 * 1000));
        harold.add(new ChatMessage(ChatMessage.FROM_CLIENT, "Hola, ¿pueden guardar mis maletas hasta la tarde?", now - 3 * hour));
        harold.add(new ChatMessage(ChatMessage.FROM_HOTEL, "Claro, déjelas en recepción y se las guardamos sin costo.", now - 2 * hour));
        conversations.put(appClient, harold);

        // Reserva futura en Máncora: el hotel escribió primero
        List<ChatMessage> mancora = new ArrayList<>();
        mancora.add(new ChatMessage(ChatMessage.FROM_HOTEL,
                "¡Hola! ¿Desea que le reservemos una clase de surf para el día de su llegada?", now - 2 * hour));
        conversations.put(ReservationRepository.findById(4).getCode(), mancora);

        List<ChatMessage> jorge = new ArrayList<>();
        jorge.add(new ChatMessage(ChatMessage.FROM_CLIENT, "Buenas, llego en el vuelo de las 13:20. ¿Tienen transfer?", now - 5 * hour));
        conversations.put(BookingRepository.findById(6).getCodigo(), jorge);

        List<ChatMessage> ana = new ArrayList<>();
        ana.add(new ChatMessage(ChatMessage.FROM_CLIENT, "¿La habitación tiene vista a la montaña?", now - 30 * hour));
        ana.add(new ChatMessage(ChatMessage.FROM_HOTEL, "Sí, la Deluxe Vista da al Sacsayhuamán.", now - 29 * hour));
        conversations.put(BookingRepository.findById(4).getCodigo(), ana);

        List<ChatMessage> sofia = new ArrayList<>();
        sofia.add(new ChatMessage(ChatMessage.FROM_CLIENT, "Hola, ¿el desayuno está incluido en la tarifa?", now - 8 * hour));
        sofia.add(new ChatMessage(ChatMessage.FROM_HOTEL, "Buenos días, Sofía. Sí, el buffet de 6:30 a 10:00 está incluido.", now - 7 * hour));
        sofia.add(new ChatMessage(ChatMessage.FROM_CLIENT, "Genial, gracias. ¿Pueden organizar un tour al Valle Sagrado?", now - 6 * hour));
        conversations.put(BookingRepository.findById(8).getCodigo(), sofia);

        List<ChatMessage> diego = new ArrayList<>();
        diego.add(new ChatMessage(ChatMessage.FROM_CLIENT, "Llegaré hacia las 16:00, ¿hay problema con el check-in?", now - 4 * hour));
        diego.add(new ChatMessage(ChatMessage.FROM_HOTEL, "Ningún problema, Diego. Lo esperamos; su habitación 105 ya está lista.", now - 3 * hour));
        conversations.put(BookingRepository.findById(9).getCodigo(), diego);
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
