package com.example.hotelgo.driver;

import android.Manifest;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.pm.PackageManager;

import androidx.annotation.IdRes;
import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;
import androidx.navigation.NavDeepLinkBuilder;

import com.example.hotelgo.R;
import com.example.hotelgo.data.local.DriverPreferences;

import java.util.Locale;

/** Notificaciones del taxista. Respetan el switch "Notificaciones push" de Configuración. */
public final class DriverNotifications {

    public static final String CHANNEL_TRIPS = "hg_driver_trips";

    private static final int ID_NEW_TRIP = 2001;
    private static final int ID_TRIP_FINISHED = 2002;

    private DriverNotifications() {}

    public static void createChannel(Context context) {
        NotificationManager manager = context.getSystemService(NotificationManager.class);
        manager.createNotificationChannel(new NotificationChannel(CHANNEL_TRIPS,
                "Viajes del taxista", NotificationManager.IMPORTANCE_HIGH));
    }

    public static boolean hasPermission(Context context) {
        return ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
                == PackageManager.PERMISSION_GRANTED;
    }

    public static void notifyNewTrip(Context context, String code, String guest, String origin, String destination) {
        show(context, ID_NEW_TRIP, R.id.driverHomeFragment,
                "Nueva solicitud de traslado",
                guest + " • " + origin + " → " + destination + " (Ref: " + code + ")");
    }

    public static void notifyTripFinished(Context context, String code, double amount) {
        show(context, ID_TRIP_FINISHED, R.id.driverHistoryFragment,
                "Viaje finalizado • " + String.format(Locale.US, "S/ %.2f", amount),
                "El viaje " + code + " se guardó en tu historial.");
    }

    private static void show(Context context, int id, @IdRes int destination, String title, String message) {
        if (!DriverPreferences.isPushEnabled(context) || !hasPermission(context)) return;
        createChannel(context);

        PendingIntent openApp = new NavDeepLinkBuilder(context)
                .setComponentName(DriverActivity.class)
                .setGraph(R.navigation.nav_graph_driver)
                .setDestination(destination)
                .createPendingIntent();

        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, CHANNEL_TRIPS)
                .setSmallIcon(R.drawable.ic_taxi)
                .setColor(ContextCompat.getColor(context, R.color.hg_gold_dark))
                .setContentTitle(title)
                .setContentText(message)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(message))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setContentIntent(openApp)
                .setAutoCancel(true);

        try {
            NotificationManagerCompat.from(context).notify(id, builder.build());
        } catch (SecurityException ignored) {
            // El permiso se revocó entre la verificación y la publicación
        }
    }
}
