package com.example.hotelgo.data;

import android.app.Application;
import android.util.Log;

import androidx.lifecycle.LiveData;

import com.example.hotelgo.ApplicationThreads;
import com.example.hotelgo.data.local.DriverPreferences;
import com.example.hotelgo.data.local.DriverTripDao;
import com.example.hotelgo.data.local.DriverTripEntity;
import com.example.hotelgo.data.local.HotelGoDatabase;
import com.example.hotelgo.network.ApiClient;
import com.example.hotelgo.network.dto.ViajeDto;

import java.io.IOException;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;

import retrofit2.Response;

/**
 * Historial del taxista sincronizado desde la API REST (GET /api/viajes?estado=FINALIZADO)
 * y cacheado en Room. Las escrituras corren en el ExecutorService de la app.
 */
public class DriverTripRepository {

    private static final String TAG = "DriverTripRepo";
    private static final double DEFAULT_TRIP_AMOUNT = 45.0;

    private final DriverTripDao dao;
    private final ExecutorService executorService;
    private final Application application;

    public DriverTripRepository(Application application) {
        this.application = application;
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
        executorService.execute(() -> dao.insert(trip));
    }

    /**
     * Descarga el historial de viajes FINALIZADO del taxista autenticado desde la API REST
     * y actualiza la tabla local de Room (reemplazando cualquier dato de prueba previo).
     */
    public void syncFromApi() {
        executorService.execute(() -> {
            try {
                // taxistaId del propio taxista: sin este filtro el historial local se llenaba con los viajes
                // FINALIZADO de CUALQUIER taxista, no solo los suyos.
                long taxistaId = DriverPreferences.getTaxistaId(application);
                Response<List<ViajeDto>> response = ApiClient.taxiApi()
                        .listarViajes("FINALIZADO", taxistaId > 0 ? taxistaId : null)
                        .execute();
                if (!response.isSuccessful() || response.body() == null) {
                    return;
                }
                List<DriverTripEntity> entities = new ArrayList<>();
                for (ViajeDto dto : response.body()) {
                    if (dto.estado != null && !"FINALIZADO".equalsIgnoreCase(dto.estado)) {
                        continue;
                    }
                    String code = dto.codigoReserva != null && !dto.codigoReserva.isEmpty()
                            ? dto.codigoReserva
                            : (dto.id != null ? "TX-" + dto.id : "TX-0000");
                    String hotel = dto.hotelNombre != null && !dto.hotelNombre.isEmpty() ? dto.hotelNombre : "Hotel";
                    String aero = dto.aeropuerto != null && !dto.aeropuerto.isEmpty() ? dto.aeropuerto : "Aeropuerto";
                    String route = "AEROPUERTO_HOTEL".equals(dto.sentido) ? aero + " → " + hotel : hotel + " → " + aero;
                    long finishedAt = parseTimestamp(
                            dto.fechaFinalizacion != null ? dto.fechaFinalizacion
                                    : (dto.fechaAsignacion != null ? dto.fechaAsignacion : dto.fechaSolicitud));
                    entities.add(new DriverTripEntity(code, route, DEFAULT_TRIP_AMOUNT, finishedAt));
                }
                synchronized (DriverTripRepository.class) {
                    dao.deleteAll();
                    if (!entities.isEmpty()) {
                        dao.insertAll(entities);
                    }
                }
            } catch (IOException e) {
                Log.w(TAG, "No se pudo sincronizar historial desde la API: " + e.getMessage());
            }
        });
    }

    private static long parseTimestamp(String iso) {
        if (iso == null || iso.trim().isEmpty()) {
            return System.currentTimeMillis();
        }
        String text = iso.trim();
        try {
            return Instant.parse(text).toEpochMilli();
        } catch (Exception ignored) {
        }
        try {
            return OffsetDateTime.parse(text).toInstant().toEpochMilli();
        } catch (Exception ignored) {
        }
        try {
            return LocalDateTime.parse(text).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli();
        } catch (Exception ignored) {
        }
        return System.currentTimeMillis();
    }
}
