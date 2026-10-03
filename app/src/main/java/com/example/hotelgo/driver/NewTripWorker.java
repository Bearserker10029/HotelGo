package com.example.hotelgo.driver;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.work.Data;
import androidx.work.ExistingWorkPolicy;
import androidx.work.OneTimeWorkRequest;
import androidx.work.WorkManager;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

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

    public static void schedule(Context context) {
        OneTimeWorkRequest request = new OneTimeWorkRequest.Builder(NewTripWorker.class)
                .setInitialDelay(DELAY_SECONDS, TimeUnit.SECONDS)
                .build();
        WorkManager.getInstance(context).enqueueUniqueWork(WORK_NAME, ExistingWorkPolicy.REPLACE, request);
    }

    public static void cancel(Context context) {
        WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME);
    }

    @NonNull
    @Override
    public Result doWork() {
        Context context = getApplicationContext();
        if (!DriverPreferences.isOnline(context)) return Result.success();

        for (TaxiService trip : TaxiRepository.getHotelServices()) {
            if (TaxiService.SOLICITADO.equals(trip.getStatus())) {
                DriverNotifications.notifyNewTrip(context, trip.getCode(), trip.getGuestName(),
                        trip.getHotel().getName(), trip.getAirport().getName());
                Data output = new Data.Builder().putString("code", trip.getCode()).build();
                return Result.success(output);
            }
        }
        return Result.success();
    }
}
