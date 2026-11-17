package com.example.hotelgo.data;

import com.example.hotelgo.firestore.ChatDto;
import com.example.hotelgo.firestore.ChatFirestore;
import com.example.hotelgo.model.ChatMessage;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Chat privado cliente ↔ hotel, una conversación por reserva (código HG-…).
 * Cliente y admin leen y escriben la misma conversación; cada mensaje guarda fecha y hora.
 * Lab 6: cada mensaje nuevo también se guarda en Cloud Firestore (chats/{código}/mensajes) y los que llegan
 * desde allí (del otro rol, de otro celular o del asistente virtual) se mezclan aquí con {@link #receive}.
 * Los mensajes de ejemplo siguen solo en memoria.
 */
public class ChatRepository {

    private static final Map<String, List<ChatMessage>> conversations = new HashMap<>();
    /** Último estado conocido de cada conversación (quién atiende y si requiere atención), según Firestore. */
    private static final Map<String, ChatDto> estados = new HashMap<>();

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

    /**
     * Guarda un mensaje nuevo en la conversación y en Firestore.
     * @param guestName nombre del huésped, para que el admin vea de quién es la conversación (puede ser null)
     */
    public static synchronized ChatMessage send(String reservationCode, String sender, String text, String guestName) {
        ChatMessage message = new ChatMessage(ChatFirestore.nuevoId(reservationCode), sender, text, System.currentTimeMillis());
        insert(reservationCode, message);
        ChatFirestore.enviar(reservationCode, message, guestName);
        return message;
    }

    /**
     * Mezcla un mensaje que llegó desde Firestore. Si ya estaba (lo enviamos nosotros y Firestore lo devuelve)
     * no hace nada y devuelve false.
     */
    public static synchronized boolean receive(String reservationCode, ChatMessage message) {
        List<ChatMessage> messages = conversations.get(reservationCode);
        if (messages != null) {
            for (ChatMessage m : messages) {
                if (message.getId() != null && message.getId().equals(m.getId())) return false;
            }
        }
        insert(reservationCode, message);
        return true;
    }

    /** Inserta respetando el orden por fecha (los mensajes de ejemplo y los de Firestore se intercalan bien). */
    private static void insert(String reservationCode, ChatMessage message) {
        List<ChatMessage> messages = conversations.get(reservationCode);
        if (messages == null) {
            messages = new ArrayList<>();
            conversations.put(reservationCode, messages);
        }
        int index = messages.size();
        while (index > 0 && messages.get(index - 1).getTimestamp() > message.getTimestamp()) index--;
        messages.add(index, message);
    }

    public static synchronized void setEstado(String reservationCode, ChatDto estado) {
        estados.put(reservationCode, estado);
    }

    public static synchronized ChatDto getEstado(String reservationCode) {
        return estados.get(reservationCode);
    }

    /** true si el bot derivó esta conversación y el encargado todavía no la atendió. */
    public static synchronized boolean requiereAtencion(String reservationCode) {
        ChatDto dto = estados.get(reservationCode);
        return dto != null && dto.isRequiereAtencion();
    }

    /** true si atiende una persona (el bot no responde). */
    public static synchronized boolean atiendeHumano(String reservationCode) {
        ChatDto dto = estados.get(reservationCode);
        return dto != null && ChatDto.ESTADO_HUMANO.equals(dto.getEstado());
    }

    public static synchronized ChatMessage getLastMessage(String reservationCode) {
        List<ChatMessage> messages = conversations.get(reservationCode);
        return messages == null || messages.isEmpty() ? null : messages.get(messages.size() - 1);
    }
}
