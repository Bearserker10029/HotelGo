package com.example.hotelgo.data;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.hotelgo.model.AppNotification;
import com.example.hotelgo.model.Reservation;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Bandeja de notificaciones del cliente. En memoria hasta que se persista
 * (Lab 5: storage local / Lab 6: Firebase). Se puede escribir desde hilos de fondo.
 */
public class NotificationRepository {

    private static final List<AppNotification> notifications = new ArrayList<>();
    private static final AtomicInteger nextId = new AtomicInteger(100);
    private static final MutableLiveData<Integer> unreadCount;

    static {
        Reservation current = ReservationRepository.findById(1);
        Reservation past = ReservationRepository.findById(2);
        String pastDate = Reservation.formatLong(past.getCheckOutDate()).substring(5);

        notifications.add(new AppNotification(4, AppNotification.CHAT, "Nuevo mensaje de Kuntur Wasi Boutique",
                "¡Bienvenido! Su habitación estará lista desde las 13:00. Cualquier consulta, escríbanos por aquí.",
                "Ayer, 18:42", false));
        notifications.add(new AppNotification(3, AppNotification.RESERVATION, "Reserva confirmada",
                "Tu reserva " + current.getCode() + " en Kuntur Wasi Boutique (" + current.getDateRange()
                        + ") está confirmada. Ya puedes chatear con el hotel.",
                Reservation.formatLong(current.getCheckInDate().minusDays(5)).substring(5), true));
        notifications.add(new AppNotification(2, AppNotification.EXTRA_CHARGE, "Cargo adicional • S/ 60.00",
                "Tierra Viva Cusco registró un cargo adicional. Motivo: toalla manchada. Observación: mancha de tinte irrecuperable.",
                pastDate, true));
        notifications.add(new AppNotification(1, AppNotification.CHARGE, "Cobro realizado • S/ 283.20",
                "Tierra Viva Cusco cobró S/ 283.20 a tu Visa •••• 4242 por tu estadía del " + past.getDateRange() + ".",
                pastDate, true));
        // Valor inicial por constructor: el bloque estático puede ejecutarse fuera del hilo principal
        unreadCount = new MutableLiveData<>(countUnread());
    }

    public static synchronized List<AppNotification> getAll() {
        return new ArrayList<>(notifications);
    }

    public static synchronized AppNotification add(String type, String title, String message) {
        AppNotification notification = new AppNotification(nextId.getAndIncrement(), type, title, message, "Ahora", false);
        notifications.add(0, notification);
        unreadCount.postValue(countUnread());
        return notification;
    }

    public static synchronized void markRead(AppNotification notification) {
        notification.setRead(true);
        unreadCount.postValue(countUnread());
    }

    public static synchronized void markAllRead() {
        for (AppNotification n : notifications) n.setRead(true);
        unreadCount.postValue(0);
    }

    public static LiveData<Integer> getUnreadCount() {
        return unreadCount;
    }

    private static int countUnread() {
        int count = 0;
        for (AppNotification n : notifications) {
            if (!n.isRead()) count++;
        }
        return count;
    }
}
