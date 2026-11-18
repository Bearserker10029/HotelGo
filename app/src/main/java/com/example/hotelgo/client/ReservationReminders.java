package com.example.hotelgo.client;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.annotation.NonNull;
import androidx.work.ExistingPeriodicWorkPolicy;
import androidx.work.PeriodicWorkRequest;
import androidx.work.WorkManager;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import com.example.hotelgo.data.HotelRepository;
import com.example.hotelgo.data.ReservationRepository;
import com.example.hotelgo.model.AppNotification;
import com.example.hotelgo.model.Hotel;
import com.example.hotelgo.model.Reservation;

import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.TimeUnit;

/**
 * Recordatorios de las reservas confirmadas: un aviso el día anterior al check-in y otro el día anterior al
 * check-out. Se revisan al abrir la app y cada 6 horas con WorkManager (aunque la app esté cerrada). Cada aviso
 * se manda una sola vez por reserva.
 */
public final class ReservationReminders {

    private static final String PREFS = "cliente_recordatorios";
    private static final String KEY_AVISADOS = "avisados";
    private static final String WORK_NAME = "hg_recordatorios_reservas";

    private ReservationReminders() {
    }

    /** Programa la revisión periódica (idempotente: si ya existe no se duplica). */
    public static void schedule(Context context) {
        PeriodicWorkRequest request = new PeriodicWorkRequest.Builder(ReminderWorker.class, 6, TimeUnit.HOURS).build();
        WorkManager.getInstance(context.getApplicationContext())
                .enqueueUniquePeriodicWork(WORK_NAME, ExistingPeriodicWorkPolicy.KEEP, request);
    }

    /** Manda los recordatorios que correspondan hoy y todavía no se hayan mandado. */
    public static void check(Context context) {
        Context app = context.getApplicationContext();
        ReservationRepository.init(app);
        HotelRepository.init(app);
        LocalDate tomorrow = LocalDate.now().plusDays(1);
        List<Reservation> reservations = ReservationRepository.getAll();
        for (Reservation r : reservations) {
            if (!Reservation.CONFIRMED.equals(r.getStatus())) continue;
            Hotel hotel = HotelRepository.findById(r.getHotelId());
            String hotelName = hotel != null ? hotel.getName() : "tu hotel";
            if (tomorrow.equals(r.getCheckInDate()) && markSent(app, "in_" + r.getCode())) {
                ClientNotifications.notify(app, AppNotification.RESERVATION, "Mañana es tu check-in",
                        "Tu estadía en " + hotelName + " empieza mañana (" + r.getDateRange()
                                + "). Código de reserva: " + r.getCode() + ".");
            }
            if (tomorrow.equals(r.getCheckOutDate()) && markSent(app, "out_" + r.getCode())) {
                ClientNotifications.notify(app, AppNotification.RESERVATION, "Mañana es tu check-out",
                        "Tu estadía en " + hotelName + " termina mañana. Puedes hacer el checkout desde la app "
                                + "y calificar tu estadía.");
            }
        }
    }

    /** @return true si el aviso aún no se había mandado (y queda marcado). */
    private static boolean markSent(Context context, String key) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        Set<String> sent = new HashSet<>(prefs.getStringSet(KEY_AVISADOS, new HashSet<>()));
        if (!sent.add(key)) return false;
        prefs.edit().putStringSet(KEY_AVISADOS, sent).apply();
        return true;
    }

    public static final class ReminderWorker extends Worker {
        public ReminderWorker(@NonNull Context context, @NonNull WorkerParameters params) {
            super(context, params);
        }

        @NonNull
        @Override
        public Result doWork() {
            try {
                check(getApplicationContext());
            } catch (Exception e) {
                return Result.retry();
            }
            return Result.success();
        }
    }
}
