package com.example.hotelgo.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.example.hotelgo.model.Airport;
import com.example.hotelgo.model.Hotel;
import com.example.hotelgo.model.TaxiService;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

/**
 * Requerimiento: el taxi gratuito al aeropuerto solo está disponible si la reserva alcanza el monto mínimo que
 * define cada hotel. Los hoteles se cargan sin Firestore con {@code HotelRepository.replaceAllForTest}.
 * Los aeropuertos por distancia se prueban en TaxiRepositoryTest.
 */
public class TaxiMontoMinimoTest {

    private Hotel cusco;
    private Hotel paracas;
    private Hotel sinMonto;

    @Before
    public void cargarHoteles() {
        cusco = new Hotel(1, "Kuntur Wasi", "Cusco", 4.8f, 10, "Calle Palacio 123", "", 0, -13.5147, -71.9754);
        cusco.setTaxiMinAmount(800.0);
        paracas = new Hotel(2, "Costa Paracas", "Paracas", 4.5f, 5, "Av. Paracas 1", "", 0, -13.8331, -76.2502);
        paracas.setTaxiMinAmount(600.0);
        sinMonto = new Hotel(3, "Hotel sin taxi", "Lima", 4.0f, 1, "Av. Lima 1", "", 0, -12.0464, -77.0428);

        List<Hotel> hoteles = new ArrayList<>();
        hoteles.add(cusco);
        hoteles.add(paracas);
        hoteles.add(sinMonto);
        HotelRepository.replaceAllForTest(hoteles);
    }

    @After
    public void limpiar() {
        HotelRepository.replaceAllForTest(new ArrayList<>());
    }

    @Test
    public void getMinAmount_cadaHotelDefineElSuyo() {
        assertEquals(800.0, TaxiRepository.getMinAmount(1), 0.001);
        assertEquals(600.0, TaxiRepository.getMinAmount(2), 0.001);
    }

    @Test
    public void getMinAmount_unHotelQueNoLoPublicoOUnoInexistenteDevuelveCero() {
        assertEquals(0.0, TaxiRepository.getMinAmount(3), 0.001);
        assertEquals(0.0, TaxiRepository.getMinAmount(99), 0.001);
    }

    @Test
    public void getAirports_sale_de_laUbicacionDelHotelYElMasCercanoVaPrimero() {
        assertEquals("CUZ", TaxiRepository.getAirports(1).get(0).getCode());
        assertEquals("PIO", TaxiRepository.getAirports(2).get(0).getCode());
        assertEquals("LIM", TaxiRepository.getAirports(3).get(0).getCode());
    }

    @Test
    public void hasLocation_requiereCoordenadasYDireccion() {
        assertTrue(TaxiRepository.hasLocation(cusco));
        assertTrue(TaxiRepository.hasLocation(paracas));
        // Como llegó Kuntur Wasi desde Firestore: sin dirección y con latitud/longitud en 0
        Hotel sinNada = new Hotel(4, "Sin datos", "Cusco", 4f, 1, null, "", 0, 0, 0);
        assertFalse(TaxiRepository.hasLocation(sinNada));
        Hotel sinDireccion = new Hotel(5, "Sin dirección", "Cusco", 4f, 1, "  ", "", 0, -13.5, -71.9);
        assertFalse("La API exige la dirección", TaxiRepository.hasLocation(sinDireccion));
        Hotel sinCoordenadas = new Hotel(6, "Sin coordenadas", "Cusco", 4f, 1, "Calle Saphi 482", "", 0, 0, 0);
        assertFalse("Sin coordenadas no hay aeropuertos", TaxiRepository.hasLocation(sinCoordenadas));
        assertFalse(TaxiRepository.hasLocation(null));
    }

    @Test
    public void getAirports_unHotelInexistenteNoOfreceDestinos() {
        assertTrue(TaxiRepository.getAirports(99).isEmpty());
    }

    @Test
    public void newService_empiezaSolicitadoSinTaxistaYConElMontoDelHotel() {
        Airport destino = TaxiRepository.getAirports(1).get(0);

        TaxiService service = TaxiRepository.newService(cusco, destino);

        assertEquals(TaxiService.SOLICITADO, service.getStatus());
        assertFalse(service.hasDriver());
        // Sin reserva el código es TX- más 6 caracteres aleatorios (sin O/0 ni I/1)
        assertTrue(service.getCode(), service.getCode().matches("TX-[A-HJ-NP-Z2-9]{6}"));
        assertEquals(800.0, service.getAmount(), 0.001);
    }

    @Test
    public void newService_conReserva_usaElCodigoDeLaReservaParaQueTodosHablenDeLoMismo() {
        Airport destino = TaxiRepository.getAirports(1).get(0);

        TaxiService service = TaxiRepository.newService(cusco, destino, "HG-AB23CD");

        assertEquals("HG-AB23CD", service.getCode());
    }

    @Test
    public void newService_dosServiciosSinReserva_noRepitenCodigo() {
        Airport destino = TaxiRepository.getAirports(1).get(0);
        java.util.Set<String> codigos = new java.util.HashSet<>();
        for (int i = 0; i < 200; i++) codigos.add(TaxiRepository.newService(cusco, destino).getCode());
        assertEquals(200, codigos.size());
    }
}
