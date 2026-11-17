package com.example.hotelgo.driver.viewmodel;

import android.app.Application;
import android.text.format.DateUtils;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.Transformations;

import com.example.hotelgo.data.DriverTripRepository;
import com.example.hotelgo.data.local.DriverTripEntity;
import com.example.hotelgo.model.TripRecord;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class DriverHistoryViewModel extends AndroidViewModel {

    private static final Locale ES = Locale.forLanguageTag("es-PE");
    private static final int RECENT_LIMIT = 20;
    private static final String[] DAY_LABELS = {"Dom", "Lun", "Mar", "Mié", "Jue", "Vie", "Sáb"};

    /** Ganancias calculadas a partir de los viajes guardados en Room. */
    public static class Earnings {
        public double today;
        public double week;
        public double month;
        /** Últimos 7 días; la posición 6 es hoy. */
        public final double[] daily = new double[7];
        public final String[] dailyLabels = new String[7];
    }

    private final DriverTripRepository repository;
    private final LiveData<List<TripRecord>> trips;
    private final LiveData<Earnings> earnings;

    public DriverHistoryViewModel(@NonNull Application application) {
        super(application);
        repository = new DriverTripRepository(application);
        repository.syncFromApi();
        LiveData<List<DriverTripEntity>> all = repository.getAll();
        trips = Transformations.map(all, DriverHistoryViewModel::toRecords);
        earnings = Transformations.map(all, DriverHistoryViewModel::toEarnings);
    }

    public void refresh() {
        repository.syncFromApi();
    }

    public LiveData<List<TripRecord>> getTrips() {
        return trips;
    }

    public LiveData<Earnings> getEarnings() {
        return earnings;
    }

    private static List<TripRecord> toRecords(List<DriverTripEntity> entities) {
        List<TripRecord> records = new ArrayList<>();
        for (DriverTripEntity e : entities) {
            if (records.size() == RECENT_LIMIT) break;
            records.add(new TripRecord(e.code, e.route, formatDate(e.finishedAt) + " • Completado", e.amount));
        }
        return records;
    }

    private static Earnings toEarnings(List<DriverTripEntity> entities) {
        Earnings result = new Earnings();
        long[] dayStarts = new long[8];
        for (int i = 0; i < 7; i++) {
            Calendar c = startOfDay(6 - i);
            dayStarts[i] = c.getTimeInMillis();
            result.dailyLabels[i] = DAY_LABELS[c.get(Calendar.DAY_OF_WEEK) - 1];
        }
        dayStarts[7] = startOfDay(-1).getTimeInMillis();

        Calendar monthStart = startOfDay(0);
        monthStart.set(Calendar.DAY_OF_MONTH, 1);

        for (DriverTripEntity e : entities) {
            if (e.finishedAt >= monthStart.getTimeInMillis()) result.month += e.amount;
            for (int i = 0; i < 7; i++) {
                if (e.finishedAt >= dayStarts[i] && e.finishedAt < dayStarts[i + 1]) {
                    result.daily[i] += e.amount;
                    result.week += e.amount;
                }
            }
        }
        result.today = result.daily[6];
        return result;
    }

    private static Calendar startOfDay(int daysAgo) {
        Calendar c = Calendar.getInstance();
        c.add(Calendar.DAY_OF_YEAR, -daysAgo);
        c.set(Calendar.HOUR_OF_DAY, 0);
        c.set(Calendar.MINUTE, 0);
        c.set(Calendar.SECOND, 0);
        c.set(Calendar.MILLISECOND, 0);
        return c;
    }

    private static String formatDate(long millis) {
        String hour = new SimpleDateFormat("hh:mm a", ES).format(new Date(millis));
        if (DateUtils.isToday(millis)) return "Hoy, " + hour;
        if (DateUtils.isToday(millis + DateUtils.DAY_IN_MILLIS)) return "Ayer, " + hour;
        return new SimpleDateFormat("d MMM", ES).format(new Date(millis)) + ", " + hour;
    }
}
