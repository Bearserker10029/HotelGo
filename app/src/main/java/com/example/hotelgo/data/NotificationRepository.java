package com.example.hotelgo.data;

import android.content.Context;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.hotelgo.firestore.NotificacionFirestore;
import com.example.hotelgo.model.AppNotification;
import com.example.hotelgo.model.Reservation;
import com.example.hotelgo.storage.StorageHelper;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Bandeja de notificaciones del cliente. Las de ejemplo viven en memoria; las que se generan
 * en la app (cobros, taxi, reservas) se guardan en un JSON interno y el estado leído/no leído
 * en SharedPreferences, y se restauran en {@link #init(Context)} (Lab 5). Lab 6: Firebase.
 * Se puede escribir desde hilos de fondo.
 */
public class NotificationRepository {

    private static final String FILE = "notificaciones_cliente.json";
    private static final String PREFS = "cliente_notificaciones";
    private static final String KEY_READ_IDS = "ids_leidas";

    /**
     * Las notificaciones nuevas parten de 10 000 porque su id es también el id de la notificación
     * del sistema: así no pisan a las de admin (checkouts desde 100) ni a las del taxista (2001+).
     */
    private static final int FIRST_DYNAMIC_ID = 10_000;

    private static final List<AppNotification> notifications = new ArrayList<>();
    private static final AtomicInteger nextId = new AtomicInteger(FIRST_DYNAMIC_ID);
    private static final MutableLiveData<Integer> unreadCount;
    /** Un solo hilo: dos escrituras seguidas (cobro + cargo extra) deben guardarse en orden. */
    private static final ExecutorService writer = Executors.newSingleThreadExecutor();
    private static Context appContext;

    static {
        Reservation current = ReservationRepository.findById(1);
        Reservation past = ReservationRepository.findById(2);
        String pastDate = Reservation.formatLong(past.getCheckOutDate()).substring(5);
        Reservation mancora = ReservationRepository.findById(4);
        Reservation cancelada = ReservationRepository.findById(7);
        Reservation barranco = ReservationRepository.findById(6);
        Reservation titicaca = ReservationRepository.findById(8);

        notifications.add(new AppNotification(9, AppNotification.CHAT, "Nuevo mensaje de Máncora Beach Resort",
                "¡Hola! ¿Desea que le reservemos una clase de surf para el día de su llegada?",
                "Hace 2 h", false).forReservation(mancora.getCode()));
        notifications.add(new AppNotification(4, AppNotification.CHAT, "Nuevo mensaje de Kuntur Wasi Boutique",
                "¡Bienvenido! Su habitación estará lista desde las 13:00. Cualquier consulta, escríbanos por aquí.",
                "Ayer, 18:42", false).forReservation(current.getCode()));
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
        // Anteriores (ya leídas)
        notifications.add(new AppNotification(5, AppNotification.RESERVATION, "Reserva confirmada",
                "Tu reserva " + mancora.getCode() + " en Máncora Beach Resort (" + mancora.getDateRange() + ") está confirmada.",
                Reservation.formatLong(LocalDate.now().minusDays(38)).substring(5), true));
        notifications.add(new AppNotification(6, AppNotification.RESERVATION, "Reserva cancelada",
                "Cancelaste tu reserva " + cancelada.getCode() + " en Mirador de los Apus (" + cancelada.getDateRange() + ").",
                Reservation.formatLong(cancelada.getCheckInDate().minusDays(4)).substring(5), true));
        notifications.add(new AppNotification(7, AppNotification.CHARGE, "Cobro realizado • S/ 2,548.80",
                "Hotel B Barranco cobró S/ 2,548.80 a tu Mastercard •••• 5555 por tu estadía del " + barranco.getDateRange() + ".",
                Reservation.formatLong(barranco.getCheckOutDate()).substring(5), true));
        notifications.add(new AppNotification(8, AppNotification.TAXI, "Servicio de taxi finalizado",
                "Llegaste al Aeropuerto Internacional Jorge Chávez. ¡Buen viaje! Recuerda calificar a tu taxista.",
                Reservation.formatLong(barranco.getCheckOutDate()).substring(5), true));
        notifications.add(new AppNotification(10, AppNotification.CHARGE, "Cobro realizado • S/ 1,115.10",
                "Libertador Lago Titicaca cobró S/ 1,115.10 a tu Visa •••• 4242 por tu estadía del " + titicaca.getDateRange() + ".",
                Reservation.formatLong(titicaca.getCheckOutDate()).substring(5), true));
        notifications.add(new AppNotification(11, AppNotification.RESERVATION, "Recordatorio de check-in",
                "Mañana es tu check-in en Kuntur Wasi Boutique. Recuerda llevar tu DNI o pasaporte.",
                Reservation.formatLong(current.getCheckInDate().minusDays(1)).substring(5), true));
        notifications.add(new AppNotification(12, AppNotification.TAXI, "Taxi asignado",
                "Tu taxista Carlos Quispe (Toyota Yaris Blanco, V2C-452) llegará en 4 minutos.",
                Reservation.formatLong(current.getCheckInDate().minusDays(2)).substring(5), true));
        // Valor inicial por constructor: el bloque estático puede ejecutarse fuera del hilo principal
        unreadCount = new MutableLiveData<>(countUnread());
    }

    /** Restaura lo guardado. Idempotente: solo la primera llamada lee los archivos. */
    public static synchronized void init(Context context) {
        if (appContext != null) return;
        // La bandeja referencia reservas por código: primero se restauran las reservas guardadas
        ReservationRepository.init(context);
        appContext = context.getApplicationContext();

        AppNotification[] saved = StorageHelper.leerJsonInterno(appContext, FILE, AppNotification[].class);
        if (saved != null) {
            int maxId = FIRST_DYNAMIC_ID - 1;
            for (AppNotification n : saved) {
                n.setTime(timeLabel(n.getCreatedAt()));
                maxId = Math.max(maxId, n.getId());
            }
            notifications.addAll(0, Arrays.asList(saved)); // ya vienen de la más nueva a la más antigua
            nextId.set(maxId + 1);
        }

        Set<String> readIds = appContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .getStringSet(KEY_READ_IDS, new HashSet<>());
        for (AppNotification n : notifications) {
            if (readIds.contains(String.valueOf(n.getId()))) n.setRead(true);
        }
        unreadCount.postValue(countUnread());
    }

    public static synchronized List<AppNotification> getAll() {
        return new ArrayList<>(notifications);
    }

    public static synchronized AppNotification add(String type, String title, String message) {
        AppNotification notification = new AppNotification(nextId.getAndIncrement(), type, title, message, "Ahora", false)
                .createdNow();
        notifications.add(0, notification);
        unreadCount.postValue(countUnread());
        persist();
        NotificacionFirestore.agregar(notification); // Lab 6: también en Cloud Firestore, con id autogenerado
        return notification;
    }

    public static synchronized void markRead(AppNotification notification) {
        notification.setRead(true);
        unreadCount.postValue(countUnread());
        persist();
    }

    public static synchronized void markAllRead() {
        for (AppNotification n : notifications) n.setRead(true);
        unreadCount.postValue(0);
        persist();
    }

    /** Guarda los ids leídos (apply, asíncrono) y las notificaciones nuevas (archivo, hilo de fondo). */
    private static void persist() {
        if (appContext == null) return; // init aún no se llamó (solo ocurre en pruebas)

        Set<String> readIds = new HashSet<>();
        List<AppNotification> dynamic = new ArrayList<>();
        for (AppNotification n : notifications) {
            if (n.isRead()) readIds.add(String.valueOf(n.getId()));
            if (n.getId() >= FIRST_DYNAMIC_ID) dynamic.add(n);
        }
        appContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit().putStringSet(KEY_READ_IDS, readIds).apply();

        // El JSON se arma aquí (con el lock tomado): luego otro hilo puede marcar leídas sin afectar lo guardado
        Context context = appContext;
        String json = StorageHelper.toJson(dynamic);
        writer.execute(() -> StorageHelper.guardarTextoInterno(context, FILE, json));
    }

    /** Hora relativa para las notificaciones restauradas ("Ahora", "Hace 5 min", "Hace 2 h" o fecha). */
    private static String timeLabel(long createdAt) {
        long minutes = (System.currentTimeMillis() - createdAt) / 60_000;
        if (minutes < 1) return "Ahora";
        if (minutes < 60) return "Hace " + minutes + " min";
        if (minutes < 24 * 60) return "Hace " + (minutes / 60) + " h";
        LocalDate date = Instant.ofEpochMilli(createdAt).atZone(ZoneId.systemDefault()).toLocalDate();
        return Reservation.formatLong(date).substring(5);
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
