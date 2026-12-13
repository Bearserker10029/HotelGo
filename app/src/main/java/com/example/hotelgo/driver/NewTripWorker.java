package com.example.hotelgo.driver;

import android.app.Application;
import android.content.Context;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.work.Data;
import androidx.work.ExistingWorkPolicy;
import androidx.work.OneTimeWorkRequest;
import androidx.work.WorkManager;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import com.example.hotelgo.data.DriverTripRepository;
import com.example.hotelgo.data.local.DriverPreferences;
import com.example.hotelgo.network.ApiClient;
import com.example.hotelgo.network.dto.ViajeDto;

import java.io.IOException;
import java.util.List;
import java.util.concurrent.TimeUnit;

import retrofit2.Response;

/**
 * Consulta periódicamente los pedidos disponibles (GET /api/viajes?estado=SOLICITADO)
 * mientras el taxista está en línea y notifica nuevas solicitudes.
 */
public class NewTripWorker extends Worker {

    private static final String TAG = "NewTripWorker";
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

        DriverTripRepository history = new DriverTripRepository((Application) context);
        try {
            Response<List<ViajeDto>> response = ApiClient.taxiApi()
                    .listarViajes("SOLICITADO", null)
                    .execute();
            if (response.isSuccessful() && response.body() != null) {
                for (ViajeDto dto : response.body()) {
                    String code = dto.codigoReserva != null && !dto.codigoReserva.isEmpty()
                            ? dto.codigoReserva
                            : (dto.id != null ? "TX-" + dto.id : "TX-0000");
                    if (!history.isFinishedSync(code)) {
                        String guest = dto.pasajero != null ? dto.pasajero : "Huésped";
                        String hotel = dto.hotelNombre != null ? dto.hotelNombre : "Hotel";
                        String airport = dto.aeropuerto != null ? dto.aeropuerto : "Aeropuerto";
                        boolean ida = "AEROPUERTO_HOTEL".equals(dto.sentido);
                        DriverNotifications.notifyNewTrip(context, code, guest, ida ? airport : hotel, ida ? hotel : airport);
                        if (DriverPreferences.isOnline(context)) {
                            schedule(context);
                        }
                        Data output = new Data.Builder().putString("code", code).build();
                        return Result.success(output);
                    }
                }
            }
        } catch (IOException e) {
            Log.w(TAG, "No se pudo consultar pedidos disponibles en segundo plano: " + e.getMessage());
        }

        if (DriverPreferences.isOnline(context)) {
            schedule(context);
        }
        return Result.success();
    }
}
