package com.example.hotelgo.push;

import android.content.Context;

import com.example.hotelgo.client.ClientNotifications;
import com.example.hotelgo.driver.DriverNotifications;
import com.example.hotelgo.model.AppNotification;

import java.util.Map;

/**
 * Convierte un mensaje de datos de FCM (lo arma la Lambda con lo que manda Spring) en la notificacion de
 * pantalla que corresponde. data: type, title, body, viajeId, codigoReserva, estado.
 */
public final class PushRouter {

    public static final String NUEVO_VIAJE = "NUEVO_VIAJE";
    public static final String TAXI_CANCELADO = "TAXI_CANCELADO";
    public static final String PREFIJO_HUESPED = "TAXI_";

    private PushRouter() {
    }

    /** @return true si el mensaje se mostro (o se descarto a proposito), false si no se reconocio. */
    public static boolean mostrar(Context context, Map<String, String> data, boolean appVisible) {
        if (data == null) return false;
        String type = data.get("type");
        String title = data.get("title");
        String body = data.get("body") != null ? data.get("body") : "";
        if (type == null || title == null || title.isEmpty()) return false;

        if (NUEVO_VIAJE.equals(type)) {
            // Id fijo en DriverNotifications: si NewTripWorker avisa tambien, se reemplazan en vez de duplicarse
            DriverNotifications.notifyFromPush(context, DriverNotifications.PushKind.NEW_TRIP, title, body);
            return true;
        }
        if (TAXI_CANCELADO.equals(type)) {
            DriverNotifications.notifyFromPush(context, DriverNotifications.PushKind.CANCELLED, title, body);
            return true;
        }
        if (type.startsWith(PREFIJO_HUESPED)) {
            // Con la app a la vista, ClientTaxiViewModel ya notifica el cambio al consultarlo
            if (appVisible) return true;
            ClientNotifications.notify(context, AppNotification.TAXI, title, body);
            return true;
        }
        return false;
    }
}
