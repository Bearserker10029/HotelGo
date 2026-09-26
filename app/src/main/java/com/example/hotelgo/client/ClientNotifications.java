package com.example.hotelgo.client;

import android.Manifest;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.pm.PackageManager;
import android.os.Handler;
import android.os.Looper;

import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;
import androidx.navigation.NavDeepLinkBuilder;

import com.example.hotelgo.R;
import com.example.hotelgo.data.NotificationRepository;
import com.example.hotelgo.model.AppNotification;

import java.util.Locale;

/**
 * Notificaciones del cliente: las guarda en la bandeja (NotificationRepository) y,
 * si hay permiso, además las publica en la barra del sistema.
 */
public final class ClientNotifications {

    public static final String CHANNEL_PAYMENTS = "hg_payments";
    public static final String CHANNEL_TAXI = "hg_taxi";
    public static final String CHANNEL_GENERAL = "hg_general";

    /** Tiempo simulado hasta que el administrador del hotel procesa el cobro tras el checkout. */
    private static final long CHARGE_DELAY_MS = 6000;

    private ClientNotifications() {
    }

    public static void createChannels(Context context) {
        NotificationManager manager = context.getSystemService(NotificationManager.class);
        manager.createNotificationChannel(new NotificationChannel(CHANNEL_PAYMENTS,
                "Cobros y pagos", NotificationManager.IMPORTANCE_HIGH));
        manager.createNotificationChannel(new NotificationChannel(CHANNEL_TAXI,
                "Servicio de taxi", NotificationManager.IMPORTANCE_HIGH));
        manager.createNotificationChannel(new NotificationChannel(CHANNEL_GENERAL,
                "Reservas y mensajes", NotificationManager.IMPORTANCE_DEFAULT));
    }

    public static boolean hasPermission(Context context) {
        return ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
                == PackageManager.PERMISSION_GRANTED;
    }

    /** Registra la notificación en la bandeja y la muestra en el sistema. Se puede llamar desde cualquier hilo. */
    public static void notify(Context context, String type, String title, String message) {
        AppNotification notification = NotificationRepository.add(type, title, message);
        if (!hasPermission(context)) return;

        PendingIntent openInbox = new NavDeepLinkBuilder(context)
                .setComponentName(ClientActivity.class)
                .setGraph(R.navigation.nav_graph_client)
                .setDestination(R.id.notificationsFragment)
                .createPendingIntent();

        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, channelFor(type))
                .setSmallIcon(R.drawable.ic_hotel)
                .setColor(ContextCompat.getColor(context, R.color.hg_gold_dark))
                .setContentTitle(title)
                .setContentText(message)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(message))
                .setContentIntent(openInbox)
                .setAutoCancel(true);

        try {
            NotificationManagerCompat.from(context).notify(notification.getId(), builder.build());
        } catch (SecurityException ignored) {
            // El permiso se revocó entre la verificación y la publicación
        }
    }

    /** Simula que el hotel procesa el cobro unos segundos después del checkout. */
    public static void simulateHotelCharge(Context context, String hotelName, double amount, String card) {
        Context app = context.getApplicationContext();
        String total = String.format(Locale.US, "S/ %,.2f", amount);
        new Handler(Looper.getMainLooper()).postDelayed(() -> notify(app, AppNotification.CHARGE,
                "Cobro realizado • " + total,
                hotelName + " cobró " + total + " a tu " + card + " por tu estadía."), CHARGE_DELAY_MS);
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
