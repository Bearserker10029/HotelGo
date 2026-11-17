package com.example.hotelgo.push;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.example.hotelgo.network.ApiClient;
import com.example.hotelgo.network.TaxiApi;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;

import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import okhttp3.mockwebserver.RecordedRequest;

/** El registro del token FCM contra la API (servidor falso, sin Firebase). */
@RunWith(RobolectricTestRunner.class)
public class PushRegistrarTest {

    private MockWebServer servidor;
    private TaxiApi api;

    @Before
    public void setUp() throws Exception {
        servidor = new MockWebServer();
        servidor.start();
        // ApiClient.crear es de paquete: se usa el mismo constructor que en produccion mediante reflexion
        java.lang.reflect.Method crear = ApiClient.class.getDeclaredMethod("crear", String.class,
                com.example.hotelgo.network.TokenProvider.class, boolean.class);
        crear.setAccessible(true);
        api = (TaxiApi) crear.invoke(null, servidor.url("/").toString(),
                (com.example.hotelgo.network.TokenProvider) forzar -> "idtoken", false);
    }

    @After
    public void tearDown() throws Exception {
        servidor.shutdown();
    }

    @Test
    public void registraElTokenConBearerYPlataformaAndroid() throws Exception {
        servidor.enqueue(new MockResponse().setResponseCode(200).setBody("{\"registrado\":true}"));

        assertTrue(PushRegistrar.registrarSync(api, "fcm-abc"));

        RecordedRequest r = servidor.takeRequest();
        assertEquals("POST", r.getMethod());
        assertEquals("/api/dispositivos", r.getPath());
        assertEquals("Bearer idtoken", r.getHeader("Authorization"));
        String cuerpo = r.getBody().readUtf8();
        assertTrue(cuerpo, cuerpo.contains("\"fcmToken\":\"fcm-abc\""));
        assertTrue(cuerpo, cuerpo.contains("\"plataforma\":\"ANDROID\""));
    }

    @Test
    public void unRechazoDelServidorNoLanzaExcepcion() {
        servidor.enqueue(new MockResponse().setResponseCode(403));
        assertFalse(PushRegistrar.registrarSync(api, "fcm-abc"));
    }

    @Test
    public void sinRedNoLanzaExcepcion() throws Exception {
        servidor.shutdown();
        assertFalse(PushRegistrar.registrarSync(api, "fcm-abc"));
        servidor = new MockWebServer(); // para que tearDown no falle
        servidor.start();
    }

    @Test
    public void quitaElDispositivoAlCerrarSesion() throws Exception {
        servidor.enqueue(new MockResponse().setResponseCode(204));

        assertTrue(PushRegistrar.quitarSync(api, "fcm abc/1"));

        RecordedRequest r = servidor.takeRequest();
        assertEquals("DELETE", r.getMethod());
        assertEquals("/api/dispositivos?token=fcm%20abc%2F1", r.getPath());
    }
}
