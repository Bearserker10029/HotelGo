package com.example.hotelgo.client;

import android.Manifest;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.util.Log;

import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;

import com.example.hotelgo.R;
import com.example.hotelgo.data.NotificationRepository;
import com.example.hotelgo.model.AppNotification;
import com.example.hotelgo.model.ExtraCharge;
import com.example.hotelgo.model.PendingCheckout;

import java.util.Locale;

/**
 * Notificaciones del cliente: las guarda en la bandeja (NotificationRepository) y,
 * si hay permiso, además las publica en la barra del sistema.
 */
public final class ClientNotifications {

    public static final String CHANNEL_PAYMENTS = "hg_payments";
    public static final String CHANNEL_TAXI = "hg_taxi";
    public static final String CHANNEL_GENERAL = "hg_general";
    /** Canal de la clase de notificaciones (Lab 5): avisos de almacenamiento local. */
    public static final String CHANNEL_DEFAULT_PRI = "channelDefaultPri";

    private static final String TAG = "ClientNotifications";
    // Fuera de los rangos de otros roles: checkouts del admin desde 100, taxista 2001-2002, bandeja desde 10000
    private static final int ID_ARCHIVO_GUARDADO = 9001;
    private static final int REQ_OPEN_INBOX = 1;

    private ClientNotifications() {
    }

    /**
     * Notificación "Archivo guardado": al tocarla abre SegundaActivity con el texto guardado.
     * No pasa por la bandeja (NotificationRepository): es un aviso del sistema, no un evento de reserva.
     */
    public static void notifyFileSaved(Context context, String texto) {
        if (!hasPermission(context)) {
            Log.e(TAG, "Sin permiso POST_NOTIFICATIONS: no se muestra la notificación de archivo guardado");
            return;
        }

        Intent intent = new Intent(context, SegundaActivity.class)
                .putExtra(SegundaActivity.EXTRA_TEXTO, texto);
        // UPDATE_CURRENT: con el mismo requestCode, sin esto el extra del primer guardado quedaría fijo
        PendingIntent pendingIntent = PendingIntent.getActivity(context, 0, intent,
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);

        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, CHANNEL_DEFAULT_PRI)
                .setSmallIcon(R.drawable.ic_hotel)
                .setContentTitle("Archivo guardado")
                .setContentText(texto)
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setContentIntent(pendingIntent)
                .setAutoCancel(true);

        try {
            NotificationManagerCompat.from(context).notify(ID_ARCHIVO_GUARDADO, builder.build());
        } catch (SecurityException e) {
            Log.e(TAG, "El permiso se revocó antes de publicar la notificación", e);
        }
    }

    public static void createChannels(Context context) {
        NotificationManager manager = context.getSystemService(NotificationManager.class);

        NotificationChannel payments = new NotificationChannel(CHANNEL_PAYMENTS,
                "Cobros y pagos", NotificationManager.IMPORTANCE_HIGH);
        payments.setDescription("Cobros de estadía y cargos adicionales que registra el hotel");
        manager.createNotificationChannel(payments);

        NotificationChannel taxi = new NotificationChannel(CHANNEL_TAXI,
                "Servicio de taxi", NotificationManager.IMPORTANCE_HIGH);
        taxi.setDescription("Estado de tu traslado al aeropuerto: taxista asignado, en camino y finalizado");
        manager.createNotificationChannel(taxi);

        NotificationChannel general = new NotificationChannel(CHANNEL_GENERAL,
                "Reservas y mensajes", NotificationManager.IMPORTANCE_DEFAULT);
        general.setDescription("Confirmaciones de reserva y mensajes del hotel");
        manager.createNotificationChannel(general);
    }

    public static boolean hasPermission(Context context) {
        return ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
                == PackageManager.PERMISSION_GRANTED;
    }

    /** Registra la notificación en la bandeja y la muestra en el sistema. Se puede llamar desde cualquier hilo. */
    public static void notify(Context context, String type, String title, String message) {
        notify(context, type, title, message, null);
    }

    /** Aviso de un mensaje del hotel: al tocarlo en la bandeja se abre el chat de esa reserva. */
    public static void notifyChatMessage(Context context, String hotelName, String text, String reservationCode) {
        notify(context, AppNotification.CHAT, "Mensaje de " + hotelName,
                text != null && !text.trim().isEmpty() ? text : "Te respondió sobre la reserva " + reservationCode + ".",
                reservationCode);
    }

    /** Igual, vinculada a una reserva (reservationCode puede ser null). */
    public static void notify(Context context, String type, String title, String message, String reservationCode) {
        NotificationRepository.init(context); // el admin puede cobrar antes de que se abra el rol cliente
        AppNotification notification = NotificationRepository.add(type, title, message, reservationCode);
        if (!hasPermission(context)) {
            Log.e(TAG, "Sin permiso POST_NOTIFICATIONS: la notificación solo queda en la bandeja");
            return;
        }
        createChannels(context); // idempotente: el admin puede cobrar antes de que se abra el rol cliente

        // Intent explícito (no NavDeepLinkBuilder): este arma una pila artificial que parte del Login y "Atrás"
        // volvía a esa pantalla. ClientActivity decide cómo llegar a la bandeja (ver handleNotificationIntent).
        // CLEAR_TOP|SINGLE_TOP: si ClientActivity ya está en la pila (aunque no arriba) se reutiliza en vez de
        // crear una segunda que pase otra vez por Login → Home
        Intent inboxIntent = new Intent(context, ClientActivity.class)
                .putExtra(ClientActivity.EXTRA_OPEN_INBOX, true)
                .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        PendingIntent openInbox = PendingIntent.getActivity(context, REQ_OPEN_INBOX, inboxIntent,
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);

        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, channelFor(type))
                .setSmallIcon(R.drawable.ic_hotel)
                .setColor(ContextCompat.getColor(context, R.color.hg_gold_dark))
                .setContentTitle(title)
                .setContentText(message)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(message))
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setContentIntent(openInbox)
                .setAutoCancel(true);

        try {
            NotificationManagerCompat.from(context).notify(notification.getId(), builder.build());
        } catch (SecurityException e) {
            // El permiso se revocó entre la verificación y la publicación
            Log.e(TAG, "El permiso se revocó antes de publicar la notificación", e);
        }
    }

    /**
     * Avisa al cliente que el hotel realizó el cobro del checkout y, por separado,
     * cada cobro adicional con su monto, motivo y observación.
     */
    public static void notifyCheckoutCharged(Context context, String hotelName, PendingCheckout checkout) {
        notify(context, AppNotification.CHARGE, "Cobro realizado • " + money(checkout.getStayAmount()),
                hotelName + " cobró " + money(checkout.getStayAmount()) + " a tu " + checkout.getCardLabel()
                        + " por tu estadía.");
        for (ExtraCharge charge : checkout.getExtraCharges()) {
            notify(context, AppNotification.EXTRA_CHARGE, "Cargo adicional • " + money(charge.getAmount()),
                    hotelName + " registró un cargo adicional. Motivo: " + charge.getReason()
                            + ". Observación: " + charge.getObservation());
        }
    }

    private static String money(double amount) {
        return String.format(Locale.US, "S/ %,.2f", amount);
    }

    private static String channelFor(String type) {
        switch (type) {
            case AppNotification.CHARGE:
            case AppNotification.EXTRA_CHARGE:
                return CHANNEL_PAYMENTS;
            case AppNotification.TAXI:
                return CHANNEL_TAXI;
            default:
                return CHANNEL_GENERAL;
        }
    }
}
