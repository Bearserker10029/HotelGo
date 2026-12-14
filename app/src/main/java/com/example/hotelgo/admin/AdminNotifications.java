package com.example.hotelgo.admin;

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
import com.example.hotelgo.model.PendingCheckout;

/**
 * Notificaciones del administrador de hotel (Lab 5). Canal
 * channelAdminAlerts (IMPORTANCE_HIGH) para eventos operativos urgentes como
 * el checkout de un cliente, y channelDefaultPri (IMPORTANCE_DEFAULT) para
 * avisos generales como los mensajes de clientes con reserva activa.
 */
public final class AdminNotifications {

    private static final String TAG = "AdminNotifications";

    // Id propio: "channelDefaultPri" lo crea también el cliente con otra descripción y una pisaba a la otra
    public static final String CHANNEL_DEFAULT = "channelAdminDefault";

    /** Mensajes de chat: 4000-4999, fuera de los rangos de los demás roles (ver SuperadminNotifications). */
    private static final int CHAT_ID_BASE = 4000;
    public static final String CHANNEL_ALERTS = "channelAdminAlerts";

    private AdminNotifications() {
    }

    public static void createChannels(Context context) {
        NotificationManager manager = context.getSystemService(NotificationManager.class);

        NotificationChannel defaultChannel = new NotificationChannel(CHANNEL_DEFAULT,
                "Canal notificaciones default", NotificationManager.IMPORTANCE_DEFAULT);
        defaultChannel.setDescription("Avisos generales del panel del administrador");
        manager.createNotificationChannel(defaultChannel);

        NotificationChannel alertsChannel = new NotificationChannel(CHANNEL_ALERTS,
                "Alertas de operación del hotel", NotificationManager.IMPORTANCE_HIGH);
        alertsChannel.setDescription("Eventos operativos urgentes: checkouts, cobros pendientes");
        manager.createNotificationChannel(alertsChannel);
    }

    public static boolean hasPermission(Context context) {
        return ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
                == PackageManager.PERMISSION_GRANTED;
    }

    /** Alerta urgente: un cliente confirmó el checkout y el admin debe realizar el cobro. */
    public static void notifyCheckoutAlert(Context context, PendingCheckout checkout) {
        if (!hasPermission(context)) {
            Log.e(TAG, "Sin permiso POST_NOTIFICATIONS: no se muestra la alerta de checkout");
            return;
        }
        createChannels(context); // idempotente

        Intent intent = new Intent(context, AdminActivity.class)
                .putExtra(AdminActivity.EXTRA_CHECKOUT_ID, checkout.getId())
                .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        PendingIntent pendingIntent = PendingIntent.getActivity(
                context, checkout.getId(), intent, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);

        String text = checkout.getGuestName() + " hizo checkout de la habitación "
                + checkout.getRoomLabel() + ". Realiza el cobro.";

        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, CHANNEL_ALERTS)
                .setSmallIcon(R.drawable.ic_stat_hotelgo)
                .setContentTitle("Checkout realizado")
                .setContentText(text)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(text))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setContentIntent(pendingIntent)
                .setAutoCancel(true);

        try {
            NotificationManagerCompat.from(context).notify(checkout.getId(), builder.build());
        } catch (SecurityException e) {
            // El permiso se revocó entre la verificación y la publicación
            Log.e(TAG, "Permiso revocado al publicar la notificación", e);
        }
    }

    /**
     * Alerta del asistente virtual: derivó una consulta que debe atender una persona (pago, queja, emergencia...).
     * Va por el canal de alertas (alta importancia) y reemplaza al aviso general de esa misma conversación.
     */
    public static void notifyChatEscalated(Context context, String clientName, String reservationCode, String motivo) {
        if (!hasPermission(context)) {
            Log.e(TAG, "Sin permiso POST_NOTIFICATIONS: no se muestra la alerta de consulta derivada");
            return;
        }
        createChannels(context);

        int notificationId = CHAT_ID_BASE + Math.floorMod(reservationCode.hashCode(), 1000);
        Intent intent = new Intent(context, AdminActivity.class)
                .putExtra(AdminActivity.EXTRA_CHAT_CODE, reservationCode)
                .putExtra(AdminActivity.EXTRA_CHAT_TITLE, clientName)
                .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        PendingIntent pendingIntent = PendingIntent.getActivity(
                context, notificationId, intent, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);

        String text = clientName + " (reserva " + reservationCode + ") necesita atención: "
                + (motivo != null ? motivo : "consulta derivada") + ".";

        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, CHANNEL_ALERTS)
                .setSmallIcon(R.drawable.ic_stat_hotelgo)
                .setContentTitle("Consulta derivada por el asistente")
                .setContentText(text)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(text))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setContentIntent(pendingIntent)
                .setAutoCancel(true);

        try {
            NotificationManagerCompat.from(context).notify(notificationId, builder.build());
        } catch (SecurityException e) {
            Log.e(TAG, "Permiso revocado al publicar la notificación", e);
        }
    }

    private static final int RESERVATION_ID_BASE = 5000;

    /** Aviso: un cliente hizo una reserva nueva y falta confirmarla. */
    public static void notifyNewReservation(Context context, String clientName, String reservationCode) {
        if (!hasPermission(context)) return;
        createChannels(context);

        int notificationId = RESERVATION_ID_BASE + Math.floorMod(reservationCode.hashCode(), 1000);
        Intent intent = new Intent(context, AdminActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        PendingIntent pendingIntent = PendingIntent.getActivity(
                context, notificationId, intent, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);

        String text = clientName + " hizo la reserva " + reservationCode + ". Confírmala desde Reservas.";
        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, CHANNEL_DEFAULT)
                .setSmallIcon(R.drawable.ic_stat_hotelgo)
                .setContentTitle("Nueva reserva por confirmar")
                .setContentText(text)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(text))
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setContentIntent(pendingIntent)
                .setAutoCancel(true);
        try {
            NotificationManagerCompat.from(context).notify(notificationId, builder.build());
        } catch (SecurityException e) {
            Log.e(TAG, "Permiso revocado al publicar la notificación", e);
        }
    }

    /** Aviso general: mensaje nuevo de un cliente con reserva activa (chat). */
    public static void notifyServiceRequest(Context context, String serviceName, String reservationCode) {
        if (!hasPermission(context)) return;
        String text = serviceName + " • reserva " + reservationCode
                + ". Confírmalo en Reservas → detalle → Cargos.";
        PendingIntent pendingIntent = PendingIntent.getActivity(context, reservationCode.hashCode(),
                new android.content.Intent(context, AdminActivity.class),
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, CHANNEL_DEFAULT)
                .setSmallIcon(R.drawable.ic_stat_hotelgo)
                .setContentTitle("Nuevo pedido de servicio")
                .setContentText(text)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(text))
                .setContentIntent(pendingIntent)
                .setAutoCancel(true);
        try {
            NotificationManagerCompat.from(context).notify((serviceName + reservationCode).hashCode(),
                    builder.build());
        } catch (SecurityException e) {
            Log.e(TAG, "Permiso revocado al publicar la notificación", e);
        }
    }

    public static void notifyNewChatMessage(Context context, String clientName, String reservationCode) {
        if (!hasPermission(context)) {
            Log.e(TAG, "Sin permiso POST_NOTIFICATIONS: no se muestra el aviso de mensaje");
            return;
        }
        createChannels(context);

        int notificationId = CHAT_ID_BASE + Math.floorMod(reservationCode.hashCode(), 1000);
        Intent intent = new Intent(context, AdminActivity.class)
                .putExtra(AdminActivity.EXTRA_CHAT_CODE, reservationCode)
                .putExtra(AdminActivity.EXTRA_CHAT_TITLE, clientName)
                .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        PendingIntent pendingIntent = PendingIntent.getActivity(
                context, notificationId, intent, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);

        String text = "Te escribió sobre la reserva " + reservationCode + ".";

        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, CHANNEL_DEFAULT)
                .setSmallIcon(R.drawable.ic_stat_hotelgo)
                .setContentTitle("Nuevo mensaje de " + clientName)
                .setContentText(text)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(text))
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setContentIntent(pendingIntent)
                .setAutoCancel(true);

        try {
            NotificationManagerCompat.from(context).notify(notificationId, builder.build());
        } catch (SecurityException e) {
            Log.e(TAG, "Permiso revocado al publicar la notificación", e);
        }
    }
}
