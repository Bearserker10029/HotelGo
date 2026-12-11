package com.example.hotelgo.client;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import com.example.hotelgo.ai.AiReply;
import com.example.hotelgo.model.Hotel;
import com.example.hotelgo.model.Room;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/** Reglas de filtrado que comparten el buscador y el asistente IA. */
public class HotelSearchTest {

    private static Hotel hotel(int id, String address, float rating, boolean children, boolean pets) {
        Hotel h = new Hotel(id, "Hotel " + id, "Lima", rating, 1, address, "", 0, 0);
        h.setChildrenAllowed(children);
        h.setPetsAllowed(pets);
        return h;
    }

    private static Room room(int id, int guests) {
        Room r = new Room(String.valueOf(id), "Doble", "S/ 100", "available");
        r.setClientData(id, "Doble", 100, guests, "");
        return r;
    }

    private static HotelSearch.Query query(String location, int adults, int children, int pets) {
        HotelSearch.Query q = new HotelSearch.Query();
        q.location = location;
        q.adults = adults;
        q.children = children;
        q.pets = pets;
        q.sort = SearchCriteria.SORT_BEST_RATED;
        return q;
    }

    private static List<Integer> ids(List<Hotel> hotels, HotelSearch.Query q, List<Room> rooms) {
        List<Integer> ids = new ArrayList<>();
        for (Hotel h : HotelSearch.filter(hotels, q, id -> rooms, (hotelId, roomId) -> roomId != 1)) {
            ids.add(h.getId());
        }
        return ids;
    }

    private final List<Hotel> hotels = Arrays.asList(
            hotel(1, "Av. Primavera, Santiago de Surco", 4.0f, true, true),
            hotel(2, "Calle Berlín, Miraflores", 4.9f, true, true),
            hotel(3, "Jr. Surco 100", 4.8f, false, true),
            hotel(4, "Av. Caminos del Inca, Surco", 4.5f, true, false));
    private final List<Room> rooms = Arrays.asList(room(1, 2), room(2, 2));

    @Test
    public void surcoEnLaDireccionDeUnHotelDeLima() {
        assertEquals(Arrays.asList(3, 4, 1), ids(hotels, query("surco", 2, 0, 0), rooms));
    }

    @Test
    public void sinTildesNiMayusculas() {
        assertEquals(Collections.singletonList(2), ids(hotels, query("BERLIN", 2, 0, 0), rooms));
    }

    @Test
    public void politicasDeNinosYMascotas() {
        assertEquals(Collections.singletonList(1), ids(hotels, query("Surco", 2, 1, 1), rooms));
    }

    @Test
    public void ubicacionDesconocida_noAmpliaLaBusqueda() {
        assertTrue(ids(hotels, query("Barranco", 2, 0, 0), rooms).isEmpty());
    }

    @Test
    public void capacidadSinFechas_combinaHabitaciones() {
        assertEquals(3, ids(hotels, query("Surco", 4, 0, 0), rooms).size());
        assertTrue(ids(hotels, query("Surco", 5, 0, 0), rooms).isEmpty());
        assertTrue(ids(hotels, query("Surco", 1, 0, 0), Collections.emptyList()).isEmpty());
    }

    @Test
    public void conDisponibilidadConfirmada_soloCuentanHabitacionesLibres() {
        HotelSearch.Query q = query("Surco", 3, 0, 0);
        assertEquals(3, ids(hotels, q, rooms).size()); // pendiente: todavía no se descarta nada
        q.availabilityKnown = true;                    // la habitación 1 está ocupada
        assertTrue(ids(hotels, q, rooms).isEmpty());
    }

    @Test
    public void hotelSuspendido_noAparece() {
        Hotel h = hotel(9, "Surco", 5f, true, true);
        h.setEstado("Suspendido");
        assertTrue(ids(Collections.singletonList(h), query("", 1, 0, 0), rooms).isEmpty());
    }

    @Test
    public void respuesta_recomiendaMaximoTresYNoAfirmaDisponibilidadSinFechas() {
        AiReply reply = AiReply.of("Surco", 2, 1, 1, hotels, AiReply.Availability.NO_DATES, true);
        assertEquals(Arrays.asList(1, 2, 3), reply.hotelIds);
        assertTrue(reply.text.contains("elige fechas para comprobar disponibilidad"));
        AiReply loading = AiReply.of("", 2, 0, 0, Collections.emptyList(), AiReply.Availability.NO_DATES, false);
        assertTrue(loading.text.contains("cargando"));
    }
}
