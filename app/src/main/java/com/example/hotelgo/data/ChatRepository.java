package com.example.hotelgo.data;

import com.example.hotelgo.model.ChatMessage;

import java.util.ArrayList;
import java.util.List;

public class ChatRepository {
    public static List<ChatMessage> getConversation() {
        List<ChatMessage> messages = new ArrayList<>();
        messages.add(new ChatMessage(ChatMessage.TYPE_RECEIVED, "¡Hola! ¿En qué podemos ayudarte?", "10:00 AM"));
        messages.add(new ChatMessage(ChatMessage.TYPE_SENT, "Hola, tengo una duda sobre mi reserva.", "10:05 AM"));
        messages.add(new ChatMessage(ChatMessage.TYPE_RECEIVED, "Claro, dinos qué necesitas.", "10:06 AM"));
        return messages;
    }
}
