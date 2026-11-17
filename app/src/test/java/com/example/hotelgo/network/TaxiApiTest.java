package com.example.hotelgo.network;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.example.hotelgo.network.dto.AceptarRequest;
import com.example.hotelgo.network.dto.FirebaseLoginResponse;
import com.example.hotelgo.network.dto.SolicitarViajeRequest;
import com.example.hotelgo.network.dto.ViajeDto;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import okhttp3.mockwebserver.RecordedRequest;

/** Contrato de la API y del interceptor de autenticacion contra un servidor falso (sin emulador). */
public class TaxiApiTest {

    private MockWebServer servidor;

    @Before
    public void setUp() throws Exception {
        servidor = new MockWebServer();
        servidor.start();
    }

    @After
    public void tearDown() throws Exception {
        servidor.shutdown();
    }

    private TaxiApi api(TokenProvider tokens) {
        return ApiClient.crear(servidor.url("/").toString(), tokens, false);
    }

    private static TokenProvider token(String valor) {
        return forzar -> valor;
    }

    @Test
    public void solicitarViajeEnviaBearerYParseaLaRespuesta() throws Exception {
        servidor.enqueue(new MockResponse().setResponseCode(201).setBody(
                "{\"id\":12,\"codigoReserva\":\"HG-1\",\"estado\":\"SOLICITADO\",\"codigoQr\":\"TX-ABC\","
                        + "\"conductor\":null,\"ubicacion\":null}"));

        SolicitarViajeRequest req = new SolicitarViajeRequest();
        req.codigoReserva = "HG-1";
        req.pasajero = "Harold";
        req.hotelNombre = "Kuntur Wasi Boutique";
        req.aeropuerto = "CUZ";
        ViajeDto viaje = api(token("idtoken123")).solicitarViaje(req).execute().body();

        RecordedRequest enviada = servidor.takeRequest();
        assertEquals("POST", enviada.getMethod());
        assertEquals("/api/viajes", enviada.getPath());
        assertEquals("Bearer idtoken123", enviada.getHeader("Authorization"));
        assertTrue(enviada.getBody().readUtf8().contains("\"codigoReserva\":\"HG-1\""));
        assertNotNull(viaje);
        assertEquals(Long.valueOf(12), viaje.id);
        assertEquals("SOLICITADO", viaje.estado);
        assertEquals("TX-ABC", viaje.codigoQr);
        assertNull(viaje.conductor);
    }

    @Test
    public void sinSesionNoSeEnviaCabeceraAuthorization() throws Exception {
        servidor.enqueue(new MockResponse().setBody("[]"));

        List<ViajeDto> lista = api(token(null)).listarViajes("SOLICITADO", null).execute().body();

        RecordedRequest enviada = servidor.takeRequest();
        assertNull(enviada.getHeader("Authorization"));
        assertEquals("/api/viajes?estado=SOLICITADO", enviada.getPath());
        assertTrue(lista.isEmpty());
    }

    @Test
    public void tras401PideTokenNuevoYReintentaUnaVez() throws Exception {
        servidor.enqueue(new MockResponse().setResponseCode(401));
        servidor.enqueue(new MockResponse().setBody("{\"id\":5,\"estado\":\"ASIGNADO\"}"));
        AtomicBoolean pidioRefresco = new AtomicBoolean(false);
        TokenProvider tokens = forzar -> {
            if (forzar) {
                pidioRefresco.set(true);
                return "nuevo";
            }
            return "viejo";
        };

        ViajeDto viaje = api(tokens).obtenerViaje(5).execute().body();

        assertTrue(pidioRefresco.get());
        assertEquals("Bearer viejo", servidor.takeRequest().getHeader("Authorization"));
        assertEquals("Bearer nuevo", servidor.takeRequest().getHeader("Authorization"));
        assertEquals("ASIGNADO", viaje.estado);
        assertEquals(2, servidor.getRequestCount());
    }

    @Test
    public void aceptarViajeUsaLaRutaYElCuerpoDelContrato() throws Exception {
        servidor.enqueue(new MockResponse().setBody("{\"id\":7,\"estado\":\"ASIGNADO\"}"));

        api(token("t")).aceptarViaje(7, new AceptarRequest(3L)).execute();

        RecordedRequest enviada = servidor.takeRequest();
        assertEquals("POST", enviada.getMethod());
        assertEquals("/api/viajes/7/aceptar", enviada.getPath());
        assertEquals("{\"taxistaId\":3}", enviada.getBody().readUtf8());
    }

    @Test
    public void loginFirebaseDevuelveEstadoDeAprobacion() throws Exception {
        servidor.enqueue(new MockResponse().setBody(
                "{\"message\":\"Taxista aun no habilitado\",\"habilitado\":false,\"estado\":\"PENDIENTE\",\"taxistaId\":9}"));

        FirebaseLoginResponse r = api(token("t")).loginFirebase().execute().body();

        assertEquals("/api/auth/firebase", servidor.takeRequest().getPath());
        assertEquals(false, r.habilitado);
        assertEquals("PENDIENTE", r.estado);
        assertEquals(Long.valueOf(9), r.taxistaId);
    }
}
