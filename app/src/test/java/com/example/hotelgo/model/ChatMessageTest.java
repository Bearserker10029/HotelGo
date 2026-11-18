package com.example.hotelgo.model;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/** Requerimiento: los mensajes del chat persisten indicando fecha y hora. */
public class ChatMessageTest {

    @Test
    public void getTypeFor_elQueEscribeLoVeEnviadoYElOtroRecibido() {
        ChatMessage fromClient = new ChatMessage(ChatMessage.FROM_CLIENT, "Hola", 1L);
        assertEquals(ChatMessage.TYPE_SENT, fromClient.getTypeFor(ChatMessage.FROM_CLIENT));
        assertEquals(ChatMessage.TYPE_RECEIVED, fromClient.getTypeFor(ChatMessage.FROM_HOTEL));
    }

    @Test
    public void getTypeFor_elBotCuentaComoHotel() {
        ChatMessage fromBot = new ChatMessage(ChatMessage.FROM_BOT, "Soy el asistente virtual", 1L);
        assertTrue(fromBot.isBot());
        assertEquals(ChatMessage.TYPE_SENT, fromBot.getTypeFor(ChatMessage.FROM_HOTEL));
        assertEquals(ChatMessage.TYPE_RECEIVED, fromBot.getTypeFor(ChatMessage.FROM_CLIENT));
    }

    @Test
    public void getTime_siEsDeHoyMuestraSoloLaHora() {
        ChatMessage today = new ChatMessage(ChatMessage.FROM_CLIENT, "Hola", System.currentTimeMillis());
        assertTrue("Esperaba HH:mm pero fue " + today.getTime(), today.getTime().matches("\\d{2}:\\d{2}"));
    }

    @Test
    public void getTime_siEsDeOtroDiaIncluyeLaFecha() {
        long threeDaysAgo = System.currentTimeMillis() - 3L * 24 * 60 * 60 * 1000;
        ChatMessage old = new ChatMessage(ChatMessage.FROM_HOTEL, "Bienvenido", threeDaysAgo);
        assertTrue("Esperaba 'd MMM, HH:mm' pero fue " + old.getTime(), old.getTime().contains(","));
        assertTrue(old.getTime().matches(".*\\d{2}:\\d{2}"));
    }

    @Test
    public void elMensajeConservaTextoEmisorYMarcaDeTiempo() {
        ChatMessage m = new ChatMessage("abc123", ChatMessage.FROM_HOTEL, "Su habitación está lista", 1_700_000_000_000L);
        assertEquals("abc123", m.getId());
        assertEquals(ChatMessage.FROM_HOTEL, m.getSender());
        assertEquals("Su habitación está lista", m.getText());
        assertEquals(1_700_000_000_000L, m.getTimestamp());
        assertFalse(m.isBot());
    }

    @Test
    public void losMensajesDeEjemploNoTienenId() {
        assertNull(new ChatMessage(ChatMessage.FROM_CLIENT, "Hola", 1L).getId());
    }
}
