package com.example.hotelgo.superadmin;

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

public final class SuperadminNotifications {

    private static final String TAG = "SuperadminNotif";

    public static final String CHANNEL_SUPERADMIN = "channelSuperadminAlerts";
    // Todos los roles comparten proceso, así que los ids no pueden repetirse entre roles:
    // admin (checkouts) desde 100, taxista 2001-2002, superadmin 3001-3002,
    // cliente 9001 (archivo guardado) y desde 10000 (bandeja).
    public static final int NOTIF_HOTEL_ID = 3001;
    public static final int NOTIF_USER_ID = 3002;

    private SuperadminNotifications() {
    }

    public static void createChannels(Context context) {
        NotificationManager manager = context.getSystemService(NotificationManager.class);
        if (manager == null) return;

        NotificationChannel channel = new NotificationChannel(
                CHANNEL_SUPERADMIN,
                "Alertas de Superadministrador",
                NotificationManager.IMPORTANCE_DEFAULT
        );
        channel.setDescription("Notificaciones operativas de registro de hoteles y estados de usuarios");
        manager.createNotificationChannel(channel);
    }

    public static boolean hasPermission(Context context) {
        return ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
                == PackageManager.PERMISSION_GRANTED;
    }

    /** Evento: Hotel registrado exitosamente. */
    public static void notifyHotelRegistered(Context context, String hotelName) {
        if (!hasPermission(context)) {
            Log.e(TAG, "Sin permiso POST_NOTIFICATIONS: no se muestra la alerta de hotel registrado");
            return;
        }
        createChannels(context);

        Intent intent = new Intent(context, SuperadminActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);

        PendingIntent pendingIntent = PendingIntent.getActivity(
                context, NOTIF_HOTEL_ID, intent, PendingIntent.FLAG_IMMUTABLE);

        String text = "El hotel \"" + hotelName + "\" fue registrado exitosamente.";

        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, CHANNEL_SUPERADMIN)
                .setSmallIcon(R.drawable.ic_location)
                .setContentTitle("Nuevo hotel registrado")
                .setContentText(text)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(text))
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setContentIntent(pendingIntent)
                .setAutoCancel(true);

        try {
            NotificationManagerCompat.from(context).notify(NOTIF_HOTEL_ID, builder.build());
        } catch (SecurityException e) {
            Log.e(TAG, "Permiso revocado al publicar la notificación", e);
        }
    }

    /** Evento: Usuario activado o suspendido. */
    public static void notifyUserStatusChanged(Context context, String userName, boolean isActive) {
        if (!hasPermission(context)) {
            Log.e(TAG, "Sin permiso POST_NOTIFICATIONS: no se muestra el cambio de estado de usuario");
            return;
        }
        createChannels(context);

        Intent intent = new Intent(context, SuperadminActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);

        PendingIntent pendingIntent = PendingIntent.getActivity(
                context, NOTIF_USER_ID, intent, PendingIntent.FLAG_IMMUTABLE);

        String title = isActive ? "Usuario activado" : "Usuario suspendido";
        String text = "El usuario " + userName + " ahora se encuentra " + (isActive ? "activo." : "suspendido.");

        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, CHANNEL_SUPERADMIN)
                .setSmallIcon(R.drawable.ic_person)
                .setContentTitle(title)
                .setContentText(text)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(text))
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setContentIntent(pendingIntent)
                .setAutoCancel(true);

        try {
            NotificationManagerCompat.from(context).notify(NOTIF_USER_ID, builder.build());
        } catch (SecurityException e) {
            Log.e(TAG, "Permiso revocado al publicar la notificación", e);
        }
    }
}