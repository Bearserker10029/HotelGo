package com.example.hotelgo.data;

import android.app.Application;

import androidx.lifecycle.LiveData;

import com.example.hotelgo.ApplicationThreads;
import com.example.hotelgo.data.local.DriverTripDao;
import com.example.hotelgo.data.local.DriverTripEntity;
import com.example.hotelgo.data.local.HotelGoDatabase;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.concurrent.ExecutorService;

/** Historial del taxista en Room. Las escrituras corren en el ExecutorService de la app. */
public class DriverTripRepository {

    private final DriverTripDao dao;
    private final ExecutorService executorService;

    public DriverTripRepository(Application application) {
        dao = HotelGoDatabase.getInstance(application).driverTripDao();
        executorService = ((ApplicationThreads) application).executorService;
    }

    public LiveData<List<DriverTripEntity>> getAll() {
        return dao.getAll();
    }

    public LiveData<List<String>> getFinishedCodes() {
        return dao.getFinishedCodes();
    }

    /** Consulta síncrona: llamar solo desde un hilo de fondo. */
    public boolean isFinishedSync(String code) {
        return dao.countByCode(code) > 0;
    }

    public void insert(DriverTripEntity trip) {
        executorService.execute(() -> {
            seedIfEmptySync();
            dao.insert(trip);
        });
    }

    public void seedIfEmpty() {
        executorService.execute(this::seedIfEmptySync);
    }

    private static final String[] SEED_ROUTES = {
            "Kuntur Wasi Boutique → Aeropuerto Alejandro Velasco Astete",
            "Aeropuerto Alejandro Velasco Astete → Casa Andina Premium",
            "Palacio del Inka → Aeropuerto Alejandro Velasco Astete",
            "Tierra Viva Cusco → Aeropuerto de Chinchero",
            "Aeropuerto Alejandro Velasco Astete → Mirador de los Apus",
            "Casa Andina Premium → Aeropuerto de Chinchero"
    };
    private static final double[] SEED_AMOUNTS = {45, 50, 50, 85, 45, 60};
    private static final int[] TRIPS_PER_DAY = {3, 2, 3, 1, 4, 2, 3};
    private static final int[][] SEED_TIMES = {{8, 10}, {11, 40}, {14, 20}, {17, 50}};
    private static final int SEED_DAYS = 21;

    /** Carga ~3 semanas de viajes de ejemplo solo la primera vez. Sincronizado para no duplicarlo entre hilos. */
    private void seedIfEmptySync() {
        synchronized (DriverTripRepository.class) {
            if (dao.count() > 0) return;
            List<DriverTripEntity> seed = new ArrayList<>();
            long now = System.currentTimeMillis();
            int code = 840;
            int route = 0;
            for (int day = 0; day < SEED_DAYS; day++) {
                int trips = TRIPS_PER_DAY[day % TRIPS_PER_DAY.length];
                for (int i = 0; i < trips; i++) {
                    long finishedAt = day == 0
                            ? now - (i + 1) * 80L * 60_000L
                            : at(day, SEED_TIMES[i][0], SEED_TIMES[i][1]);
                    int r = route++ % SEED_ROUTES.length;
                    seed.add(new DriverTripEntity("TX-2025-0" + code--, SEED_ROUTES[r], SEED_AMOUNTS[r], finishedAt));
                }
            }
            dao.insertAll(seed);
        }
    }

    private static long at(int daysAgo, int hour, int minute) {
        Calendar c = Calendar.getInstance();
        c.add(Calendar.DAY_OF_YEAR, -daysAgo);
        c.set(Calendar.HOUR_OF_DAY, hour);
        c.set(Calendar.MINUTE, minute);
        c.set(Calendar.SECOND, 0);
        c.set(Calendar.MILLISECOND, 0);
        return c.getTimeInMillis();
    }
}
