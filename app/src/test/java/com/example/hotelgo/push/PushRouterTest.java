package com.example.hotelgo.push;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.robolectric.Shadows.shadowOf;

import android.Manifest;
import android.app.Application;
import android.app.Notification;
import android.app.NotificationManager;
import android.content.Context;

import androidx.test.core.app.ApplicationProvider;

import com.google.firebase.FirebaseApp;
import com.google.firebase.FirebaseOptions;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;

import java.util.HashMap;
import java.util.Map;

/** Que cada mensaje de datos de FCM termine en la notificacion correcta (o en ninguna). */
@RunWith(RobolectricTestRunner.class)
public class PushRouterTest {

    private Application app;
    private NotificationManager manager;

    @Before
    public void setUp() {
        app = ApplicationProvider.getApplicationContext();
        // La bandeja del huesped tambien se replica en Firestore: basta un Firebase de mentira (no hay red)
        if (FirebaseApp.getApps(app).isEmpty()) {
            FirebaseApp.initializeApp(app, new FirebaseOptions.Builder()
                    .setApplicationId("1:1:android:test").setApiKey("test").setProjectId("test").build());
        }
        shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS);
        manager = (NotificationManager) app.getSystemService(Context.NOTIFICATION_SERVICE);
        manager.cancelAll();
    }

    private static Map<String, String> data(String type, String title, String body) {
        Map<String, String> m = new HashMap<>();
        if (type != null) m.put("type", type);
        if (title != null) m.put("title", title);
        if (body != null) m.put("body", body);
        return m;
    }

    private String titulo(int indice) {
        Notification n = shadowOf(manager).getAllNotifications().get(indice);
        return n.extras.getString(Notification.EXTRA_TITLE);
    }

    @Test
    public void nuevoViajeLlegaAlTaxistaConElTextoDelServidor() {
        boolean mostrado = PushRouter.mostrar(app,
                data("NUEVO_VIAJE", "Nuevo servicio de taxi", "Harold • Kuntur Wasi → CUZ"), true);

        assertTrue(mostrado);
        assertEquals(1, shadowOf(manager).size());
        assertEquals("Nuevo servicio de taxi", titulo(0));
    }

    @Test
    public void nuevoViajeSeMuestraAunqueLaAppEsteAbierta() {
        // El taxista en linea no tiene un ViewModel de seguimiento: el push es su aviso
        PushRouter.mostrar(app, data("NUEVO_VIAJE", "Nuevo servicio de taxi", "x"), true);
        assertEquals(1, shadowOf(manager).size());
    }

    @Test
    public void unSegundoNuevoViajeReemplazaAlPrimeroEnVezDeApilarse() {
        PushRouter.mostrar(app, data("NUEVO_VIAJE", "Nuevo servicio A", "x"), false);
        PushRouter.mostrar(app, data("NUEVO_VIAJE", "Nuevo servicio B", "y"), false);

        assertEquals(1, shadowOf(manager).size());
        assertEquals("Nuevo servicio B", titulo(0));
    }

    @Test
    public void viajeCanceladoAvisaAlTaxistaAsignado() {
        assertTrue(PushRouter.mostrar(app, data("TAXI_CANCELADO", "Viaje cancelado", "El huésped canceló"), false));
        assertEquals("Viaje cancelado", titulo(0));
    }

    @Test
    public void avisosDelHuespedSeMuestranSoloConLaAppEnSegundoPlano() {
        assertTrue(PushRouter.mostrar(app, data("TAXI_EN_CAMINO", "Tu taxista va en camino", "Luis"), true));
        assertEquals("con la app abierta ya avisa la pantalla del taxi", 0, shadowOf(manager).size());

        assertTrue(PushRouter.mostrar(app, data("TAXI_EN_CAMINO", "Tu taxista va en camino", "Luis"), false));
        assertEquals(1, shadowOf(manager).size());
        assertEquals("Tu taxista va en camino", titulo(0));
    }

    @Test
    public void ignoraMensajesSinTipoSinTituloOTipoDesconocido() {
        assertFalse(PushRouter.mostrar(app, null, false));
        assertFalse(PushRouter.mostrar(app, data(null, "t", "b"), false));
        assertFalse(PushRouter.mostrar(app, data("NUEVO_VIAJE", null, "b"), false));
        assertFalse(PushRouter.mostrar(app, data("NUEVO_VIAJE", "", "b"), false));
        assertFalse(PushRouter.mostrar(app, data("OTRA_COSA", "t", "b"), false));
        assertEquals(0, shadowOf(manager).size());
    }
}
