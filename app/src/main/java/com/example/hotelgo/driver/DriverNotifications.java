package com.example.hotelgo.driver;

import android.Manifest;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.pm.PackageManager;
import android.os.Build;
import android.util.Log;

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

    private static final String TAG = "DriverNotifications";

    public static final String CHANNEL_TRIPS = "hg_driver_trips";
    /** Notificación fija del foreground service de ubicación: no es una alerta, por eso es IMPORTANCE_LOW. */
    public static final String CHANNEL_TRACKING = "hg_driver_tracking";

    private static final int ID_NEW_TRIP = 2001;
    private static final int ID_TRIP_FINISHED = 2002;
    private static final int ID_TRIP_CANCELLED = 2003;
    public static final int ID_TRACKING = 2004;

    private DriverNotifications() {}

    public static void createChannel(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationManager manager = context.getSystemService(NotificationManager.class);
            if (manager != null) {
                NotificationChannel channel = new NotificationChannel(CHANNEL_TRIPS,
                        "Viajes del taxista", NotificationManager.IMPORTANCE_HIGH);
                channel.setDescription("Alertas de solicitudes de viajes y confirmaciones de traslados");
                manager.createNotificationChannel(channel);

                NotificationChannel tracking = new NotificationChannel(CHANNEL_TRACKING,
                        "Viaje en curso", NotificationManager.IMPORTANCE_LOW);
                tracking.setDescription("Se muestra mientras compartes tu ubicación durante un viaje activo");
                manager.createNotificationChannel(tracking);
            }
        }
    }

    public static boolean hasPermission(Context context) {
        return ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
                == PackageManager.PERMISSION_GRANTED;
    }

    /** Al desconectarse o cerrar sesión: la solicitud pendiente ya no aplica. */
    public static void cancelNewTrip(Context context) {
        NotificationManagerCompat.from(context).cancel(ID_NEW_TRIP);
    }

    public static void notifyNewTrip(Context context, String code, String guest, String origin, String destination) {
        show(context, ID_NEW_TRIP, R.id.driverHomeFragment,
                "Nueva solicitud de traslado",
                guest + " • " + origin + " → " + destination + " (Ref: " + code + ")");
    }

    /** Tipos de aviso que llegan por push (FCM). Cada uno tiene su id: un aviso nuevo reemplaza al anterior. */
    public enum PushKind { NEW_TRIP, CANCELLED }

    /** Aviso recibido por push: el titulo y el cuerpo ya vienen redactados desde el servidor. */
    public static void notifyFromPush(Context context, PushKind kind, String title, String message) {
        show(context, kind == PushKind.NEW_TRIP ? ID_NEW_TRIP : ID_TRIP_CANCELLED,
                R.id.driverHomeFragment, title, message);
    }

    /** El servicio de ubicación en primer plano detectó que el huésped canceló mientras la app estaba en segundo plano. */
    public static void notifyTripCancelledWhileTracking(Context context, String code) {
        show(context, ID_TRIP_CANCELLED, R.id.driverHomeFragment, "Viaje cancelado",
                "El huésped canceló el servicio" + (code != null && !code.isEmpty() ? " " + code : "") + ".");
    }

    public static void notifyTripFinished(Context context, String code, double amount) {
        show(context, ID_TRIP_FINISHED, R.id.driverHistoryFragment,
                "Viaje finalizado • " + String.format(Locale.US, "S/ %.2f", amount),
                "El viaje " + code + " se guardó en tu historial.");
    }

    private static void show(Context context, int id, @IdRes int destination, String title, String message) {
        if (!hasPermission(context)) {
            Log.e(TAG, "Sin permiso POST_NOTIFICATIONS: no se puede mostrar la notificación de viajes");
            return;
        }
        if (!DriverPreferences.isPushEnabled(context)) {
            Log.d(TAG, "Notificaciones push desactivadas en configuración");
            return;
        }
        createChannel(context);

        PendingIntent openApp = new NavDeepLinkBuilder(context)
                .setComponentName(DriverActivity.class)
                .setGraph(R.navigation.nav_graph_driver)
                .setDestination(destination)
                .createPendingIntent();

        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, CHANNEL_TRIPS)
                .setSmallIcon(R.drawable.ic_stat_hotelgo)
                .setColor(ContextCompat.getColor(context, R.color.hg_gold_dark))
                .setContentTitle(title)
                .setContentText(message)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(message))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setContentIntent(openApp)
                .setAutoCancel(true);

        try {
            NotificationManagerCompat.from(context).notify(id, builder.build());
        } catch (SecurityException e) {
            Log.e(TAG, "El permiso de notificación se revocó antes de publicar", e);
        }
    }
}
