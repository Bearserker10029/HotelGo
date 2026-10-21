package com.example.hotelgo.driver;

import android.app.Application;
import android.content.Context;

import androidx.annotation.NonNull;
import androidx.work.Data;
import androidx.work.ExistingWorkPolicy;
import androidx.work.OneTimeWorkRequest;
import androidx.work.WorkManager;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import com.example.hotelgo.data.DriverTripRepository;
import com.example.hotelgo.data.TaxiRepository;
import com.example.hotelgo.data.local.DriverPreferences;
import com.example.hotelgo.model.TaxiService;

import java.util.concurrent.TimeUnit;

/**
 * Simula la llegada de una solicitud de traslado mientras el taxista está en línea.
 * Cuando exista la API REST, aquí se consultarán los pedidos disponibles.
 */
public class NewTripWorker extends Worker {

    private static final String WORK_NAME = "driver_new_trip";
    private static final long DELAY_SECONDS = 10;

    public NewTripWorker(@NonNull Context context, @NonNull WorkerParameters workerParams) {
        super(context, workerParams);
    }

    /** Al ponerse en línea: REPLACE reinicia la espera aunque ya hubiera una solicitud programada. */
    public static void schedule(Context context) {
        enqueue(context, ExistingWorkPolicy.REPLACE);
    }

    /**
     * Al abrir la app ya en línea (estado restaurado de SharedPreferences): KEEP no duplica ni reinicia
     * una solicitud que ya esté programada; si el Worker anterior ya terminó, programa uno nuevo.
     */
    public static void scheduleIfAbsent(Context context) {
        enqueue(context, ExistingWorkPolicy.KEEP);
    }

    private static void enqueue(Context context, ExistingWorkPolicy policy) {
        OneTimeWorkRequest request = new OneTimeWorkRequest.Builder(NewTripWorker.class)
                .setInitialDelay(DELAY_SECONDS, TimeUnit.SECONDS)
                .build();
        WorkManager.getInstance(context).enqueueUniqueWork(WORK_NAME, policy, request);
    }

    public static void cancel(Context context) {
        WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME);
    }

    @NonNull
    @Override
    public Result doWork() {
        Context context = getApplicationContext();
        if (!DriverPreferences.isOnline(context)) return Result.success();
        // Con un viaje en curso no se ofrecen otros
        if (DriverPreferences.hasActiveTrip(context)) return Result.success();

        // doWork corre en un hilo de fondo: aquí sí se puede consultar Room de forma síncrona
        DriverTripRepository history = new DriverTripRepository((Application) context);
        for (TaxiService trip : TaxiRepository.getHotelServices()) {
            if (TaxiService.SOLICITADO.equals(trip.getStatus()) && !history.isFinishedSync(trip.getCode())) {
                DriverNotifications.notifyNewTrip(context, trip.getCode(), trip.getGuestName(),
                        trip.getHotel().getName(), trip.getAirport().getName());
                Data output = new Data.Builder().putString("code", trip.getCode()).build();
                return Result.success(output);
            }
        }
        return Result.success();
    }
}
