package com.example.hotelgo.data;

import android.content.Context;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.hotelgo.firestore.NotificacionFirestore;
import com.example.hotelgo.model.AppNotification;
import com.example.hotelgo.model.Reservation;
import com.example.hotelgo.storage.StorageHelper;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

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

    private static final String KEY_READ_IDS = "ids_leidas";

    /** Nombres de archivo/preferencia con el uid: antes eran los mismos para cualquier cuenta de cliente. */
    private static String uidActual() {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        return user != null ? user.getUid() : "anonimo";
    }
    private static String archivo() { return "notificaciones_cliente_" + uidActual() + ".json"; }
    private static String prefsName() { return "cliente_notificaciones_" + uidActual(); }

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
        unreadCount = new MutableLiveData<>(0);
    }

    /** Restaura lo guardado. Idempotente: solo la primera llamada lee los archivos. */
    public static synchronized void init(Context context) {
        if (appContext != null) return;
        // La bandeja referencia reservas por código: primero se restauran las reservas guardadas
        ReservationRepository.init(context);
        appContext = context.getApplicationContext();

        AppNotification[] saved = StorageHelper.leerJsonInterno(appContext, archivo(), AppNotification[].class);
        if (saved != null) {
            int maxId = FIRST_DYNAMIC_ID - 1;
            for (AppNotification n : saved) {
                n.setTime(timeLabel(n.getCreatedAt()));
                maxId = Math.max(maxId, n.getId());
            }
            notifications.addAll(0, Arrays.asList(saved)); // ya vienen de la más nueva a la más antigua
            nextId.set(maxId + 1);
        }

        Set<String> readIds = appContext.getSharedPreferences(prefsName(), Context.MODE_PRIVATE)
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
        appContext.getSharedPreferences(prefsName(), Context.MODE_PRIVATE)
                .edit().putStringSet(KEY_READ_IDS, readIds).apply();

        // El JSON se arma aquí (con el lock tomado): luego otro hilo puede marcar leídas sin afectar lo guardado
        Context context = appContext;
        String archivo = archivo();
        String json = StorageHelper.toJson(dynamic);
        writer.execute(() -> StorageHelper.guardarTextoInterno(context, archivo, json));
        // En la nube van las 50 más recientes, con su estado de lectura
        PrefsSync.save(PrefsSync.NOTIFICATIONS,
                StorageHelper.toJson(dynamic.subList(0, Math.min(50, dynamic.size()))));
    }

    /** Une lo de la nube con lo del celular: ninguna se pierde y leída en un lado es leída. */
    static synchronized void sync(Context context, Object value) {
        init(context);
        if (!(value instanceof String)) {
            for (AppNotification n : notifications) {
                if (n.getId() >= FIRST_DYNAMIC_ID) {
                    persist();
                    break;
                }
            }
            return;
        }
        AppNotification[] remote = new com.google.gson.Gson().fromJson((String) value, AppNotification[].class);
        if (remote == null) return;
        boolean changed = false;
        for (AppNotification incoming : remote) {
            AppNotification local = null;
            for (AppNotification n : notifications) {
                if (n.getId() == incoming.getId() && n.getCreatedAt() == incoming.getCreatedAt()) local = n;
            }
            if (local == null) {
                incoming.setTime(timeLabel(incoming.getCreatedAt()));
                notifications.add(incoming);
                nextId.set(Math.max(nextId.get(), incoming.getId() + 1));
                changed = true;
            } else if (incoming.isRead() && !local.isRead()) {
                local.setRead(true);
                changed = true;
            }
        }
        if (!changed) return;
        notifications.sort((a, b) -> Long.compare(b.getCreatedAt(), a.getCreatedAt()));
        unreadCount.postValue(countUnread());
        persist();
    }

    /** Al cerrar sesión o cambiar de cuenta: nada de esta cuenta debe seguir en memoria para la siguiente. */
    public static synchronized void reset() {
        notifications.clear();
        nextId.set(FIRST_DYNAMIC_ID);
        unreadCount.postValue(0);
        appContext = null;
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
