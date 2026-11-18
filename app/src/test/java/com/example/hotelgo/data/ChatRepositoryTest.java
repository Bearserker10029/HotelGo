package com.example.hotelgo.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.ArgumentMatchers.same;
import static org.mockito.Mockito.mockStatic;

import com.example.hotelgo.firestore.ChatDto;
import com.example.hotelgo.firestore.ChatFirestore;
import com.example.hotelgo.firestore.ReservaDto;
import com.example.hotelgo.model.ChatMessage;
import com.example.hotelgo.model.Reservation;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.mockito.MockedStatic;

import java.util.Collections;
import java.util.List;

/**
 * Requerimiento: chat privado cliente ↔ hotel por reserva, con mensajes que persisten con fecha y hora.
 * Mockito reemplaza a {@link ChatFirestore} para no tocar Firebase: se comprueba que cada mensaje se
 * guarda en memoria y que se manda a Firestore.
 */
public class ChatRepositoryTest {

    private MockedStatic<ChatFirestore> firestore;

    @Before
    public void abrirMock() {
        firestore = mockStatic(ChatFirestore.class);
        firestore.when(() -> ChatFirestore.nuevoId(anyString())).thenReturn("msg-1", "msg-2", "msg-3");
    }

    @After
    public void cerrarMock() {
        firestore.close();
    }

    @Test
    public void send_guardaElMensajeConFechaYHoraYLoManda_aFirestore() {
        String code = "HG-TEST-SEND";
        long antes = System.currentTimeMillis();

        ChatMessage enviado = ChatRepository.send(code, ChatMessage.FROM_CLIENT, "¿Hay desayuno?", "Harold Cueva");

        assertEquals("msg-1", enviado.getId());
        assertEquals(ChatMessage.FROM_CLIENT, enviado.getSender());
        assertEquals("¿Hay desayuno?", enviado.getText());
        assertTrue(enviado.getTimestamp() >= antes && enviado.getTimestamp() <= System.currentTimeMillis());

        List<ChatMessage> conversacion = ChatRepository.getConversation(code);
        assertEquals(1, conversacion.size());
        assertSame(enviado, conversacion.get(0));
        assertSame(enviado, ChatRepository.getLastMessage(code));

        // Sin una reserva conocida con ese código el hotel es 0
        firestore.verify(() -> ChatFirestore.enviar(eq(code), same(enviado), eq("Harold Cueva"), eq(0), isNull()));
    }

    @Test
    public void send_mandaElHotelDeLaReservaParaQueCadaAdminVeaSoloSusChats() {
        String code = "HG-TEST-HOTEL";
        ReservaDto reserva = new ReservaDto();
        reserva.setCodigo(code);
        reserva.setHotelId(7);
        reserva.setHabitacionId(1);
        reserva.setHuespedes("2 Adultos");
        reserva.setEstado(Reservation.CONFIRMED);
        reserva.setCheckIn("2031-01-10");
        reserva.setCheckOut("2031-01-12");
        ReservationRepository.applyRemote(Collections.singletonList(reserva), null);

        ChatMessage enviado = ChatRepository.send(code, ChatMessage.FROM_CLIENT, "Hola", "Harold Cueva");

        firestore.verify(() -> ChatFirestore.enviar(eq(code), same(enviado), eq("Harold Cueva"), eq(7), isNull()));
    }

    @Test
    public void getConversation_devuelveUnaCopiaQueNoModificaElHistorial() {
        String code = "HG-TEST-COPIA";
        ChatRepository.send(code, ChatMessage.FROM_HOTEL, "Bienvenido", null);

        ChatRepository.getConversation(code).clear();

        assertEquals(1, ChatRepository.getConversation(code).size());
    }

    @Test
    public void conversacionInexistente_estaVaciaYSinUltimoMensaje() {
        assertTrue(ChatRepository.getConversation("HG-NO-EXISTE").isEmpty());
        assertNull(ChatRepository.getLastMessage("HG-NO-EXISTE"));
    }

    @Test
    public void receive_ignoraElMensajeQueYaEstabaPorId() {
        String code = "HG-TEST-DUP";
        ChatMessage m = new ChatMessage("dup-1", ChatMessage.FROM_HOTEL, "Hola", 1_000L);

        assertTrue(ChatRepository.receive(code, m));
        assertFalse("Firestore devuelve el mismo mensaje: no se duplica",
                ChatRepository.receive(code, new ChatMessage("dup-1", ChatMessage.FROM_HOTEL, "Hola", 1_000L)));
        assertEquals(1, ChatRepository.getConversation(code).size());
    }

    @Test
    public void receive_ordenaLosMensajesPorFecha() {
        String code = "HG-TEST-ORDEN";
        ChatRepository.receive(code, new ChatMessage("c", ChatMessage.FROM_CLIENT, "tercero", 300L));
        ChatRepository.receive(code, new ChatMessage("a", ChatMessage.FROM_CLIENT, "primero", 100L));
        ChatRepository.receive(code, new ChatMessage("b", ChatMessage.FROM_HOTEL, "segundo", 200L));

        List<ChatMessage> conversacion = ChatRepository.getConversation(code);
        assertEquals("primero", conversacion.get(0).getText());
        assertEquals("segundo", conversacion.get(1).getText());
        assertEquals("tercero", conversacion.get(2).getText());
        assertEquals("tercero", ChatRepository.getLastMessage(code).getText());
    }

    @Test
    public void conversacionesDeDistintasReservas_noSeMezclan() {
        ChatRepository.receive("HG-TEST-A", new ChatMessage("x", ChatMessage.FROM_CLIENT, "de A", 1L));
        ChatRepository.receive("HG-TEST-B", new ChatMessage("y", ChatMessage.FROM_CLIENT, "de B", 1L));

        assertEquals("de A", ChatRepository.getConversation("HG-TEST-A").get(0).getText());
        assertEquals(1, ChatRepository.getConversation("HG-TEST-B").size());
    }

    @Test
    public void estado_sinDatosNoRequiereAtencionNiAtiendeHumano() {
        assertFalse(ChatRepository.requiereAtencion("HG-TEST-SIN-ESTADO"));
        assertFalse(ChatRepository.atiendeHumano("HG-TEST-SIN-ESTADO"));
    }

    @Test
    public void estado_reflejaQuienAtiendeLaConversacion() {
        ChatDto derivado = new ChatDto();
        derivado.setEstado(ChatDto.ESTADO_BOT);
        derivado.setRequiereAtencion(true);
        ChatRepository.setEstado("HG-TEST-ESTADO", derivado);
        assertTrue(ChatRepository.requiereAtencion("HG-TEST-ESTADO"));
        assertFalse(ChatRepository.atiendeHumano("HG-TEST-ESTADO"));

        ChatDto humano = new ChatDto();
        humano.setEstado(ChatDto.ESTADO_HUMANO);
        ChatRepository.setEstado("HG-TEST-ESTADO", humano);
        assertFalse(ChatRepository.requiereAtencion("HG-TEST-ESTADO"));
        assertTrue(ChatRepository.atiendeHumano("HG-TEST-ESTADO"));
    }
}
