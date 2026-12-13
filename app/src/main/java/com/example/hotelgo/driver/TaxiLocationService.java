package com.example.hotelgo.driver;

import android.Manifest;
import android.annotation.SuppressLint;
import android.app.Notification;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Build;
import android.os.IBinder;
import android.util.Log;

import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;
import androidx.core.content.ContextCompat;

import com.example.hotelgo.R;
import com.example.hotelgo.data.local.DriverPreferences;
import com.example.hotelgo.network.ApiClient;
import com.example.hotelgo.network.dto.UbicacionRequest;
import com.example.hotelgo.network.dto.ViajeDto;

import java.io.IOException;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;

import retrofit2.Response;

/**
 * Reporta la ubicación del taxista durante TODO el viaje activo (Sección 9), no solo mientras la pantalla de
 * Viaje en curso está en pantalla: antes el seguimiento se detenía en cuanto el taxista cambiaba de pestaña o
 * bloqueaba el celular (la app lo hacía desde {@code onPause}), así que el hotel y el huésped dejaban de ver
 * su posición apenas la app pasaba a segundo plano. La notificación visible es obligatoria para un foreground
 * service de tipo "location" (Android 10+).
 */
public class TaxiLocationService extends android.app.Service {

    private static final String TAG = "TaxiLocationService";
    public static final String EXTRA_TRIP_ID = "tripId";
    private static final long REPORT_INTERVAL_SECONDS = 5;

    private ScheduledExecutorService scheduler;
    private ScheduledFuture<?> reportTask;
    private LocationManager locationManager;
    private long tripId = -1L;

    private volatile double lastLat;
    private volatile double lastLng;
    /** 0 = todavía no se obtuvo ninguna ubicación real; evita enviar (0,0) al servidor. */
    private volatile long lastLocationAt;

    private final LocationListener locationListener = new LocationListener() {
        @Override
        public void onLocationChanged(Location location) {
            lastLat = location.getLatitude();
            lastLng = location.getLongitude();
            lastLocationAt = System.currentTimeMillis();
        }
    };

    /** El permiso de ubicación debe estar concedido ANTES de llamar: un foreground service de tipo
     * "location" no puede pedirlo por sí mismo. */
    public static void start(Context context, long tripId) {
        Intent intent = new Intent(context, TaxiLocationService.class).putExtra(EXTRA_TRIP_ID, tripId);
        ContextCompat.startForegroundService(context, intent);
    }

    public static void stop(Context context) {
        context.stopService(new Intent(context, TaxiLocationService.class));
    }

    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    @Override
    public void onCreate() {
        super.onCreate();
        scheduler = Executors.newSingleThreadScheduledExecutor();
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        DriverNotifications.createChannel(this);
        startForeground(DriverNotifications.ID_TRACKING, buildNotification());

        long nuevoTripId = intent != null ? intent.getLongExtra(EXTRA_TRIP_ID, -1L) : -1L;
        if (nuevoTripId <= 0) {
            Log.w(TAG, "Sin id de viaje válido: se detiene el servicio");
            stopSelf();
            return START_NOT_STICKY;
        }
        if (nuevoTripId == tripId && reportTask != null) {
            return START_STICKY; // ya está reportando este mismo viaje
        }
        tripId = nuevoTripId;
        startLocationUpdates();
        startPeriodicReport();
        return START_STICKY;
    }

    private Notification buildNotification() {
        Intent openApp = new Intent(this, DriverActivity.class);
        PendingIntent pendingIntent = PendingIntent.getActivity(this, 0, openApp,
                PendingIntent.FLAG_IMMUTABLE);
        return new NotificationCompat.Builder(this, DriverNotifications.CHANNEL_TRACKING)
                .setContentTitle("Viaje en curso")
                .setContentText("Compartiendo tu ubicación con el hotel y el huésped")
                .setSmallIcon(R.drawable.ic_stat_hotelgo)
                .setOngoing(true)
                .setContentIntent(pendingIntent)
                .build();
    }

    @SuppressLint("MissingPermission")
    private void startLocationUpdates() {
        boolean fine = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_GRANTED;
        boolean coarse = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION)
                == PackageManager.PERMISSION_GRANTED;
        if (!fine && !coarse) {
            Log.w(TAG, "Sin permiso de ubicación: no se puede iniciar el reporte en primer plano");
            return;
        }
        locationManager = (LocationManager) getSystemService(Context.LOCATION_SERVICE);
        if (locationManager == null) return;
        try {
            for (String provider : new String[]{
                    LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER, LocationManager.PASSIVE_PROVIDER}) {
                if (!locationManager.isProviderEnabled(provider)) continue;
                Location last = locationManager.getLastKnownLocation(provider);
                if (last != null) {
                    lastLat = last.getLatitude();
                    lastLng = last.getLongitude();
                    lastLocationAt = last.getTime() > 0 ? last.getTime() : System.currentTimeMillis();
                }
                locationManager.requestLocationUpdates(provider, 3000L, 2f, locationListener);
            }
        } catch (Exception e) {
            Log.w(TAG, "No se pudo suscribir al GPS: " + e.getMessage());
        }
    }

    private void startPeriodicReport() {
        if (reportTask != null) reportTask.cancel(false);
        reportTask = scheduler.scheduleWithFixedDelay(this::reportarYVerificar,
                1, REPORT_INTERVAL_SECONDS, TimeUnit.SECONDS);
    }

    private void reportarYVerificar() {
        if (tripId <= 0) return;
        try {
            Response<ViajeDto> estado = ApiClient.taxiApi().obtenerViaje(tripId).execute();
            if (estado.code() == 404 || (estado.isSuccessful() && estado.body() != null
                    && "CANCELADO".equalsIgnoreCase(estado.body().estado))) {
                detenerPorCancelacion();
                return;
            }
            if (estado.isSuccessful() && estado.body() != null
                    && "FINALIZADO".equalsIgnoreCase(estado.body().estado)) {
                // El QR ya lo finalizó (lo hace la pantalla de Viaje en curso); aquí solo se deja de reportar
                stopSelf();
                return;
            }

            // Sin una ubicación real todavía no se envía (0,0): pondría al taxista en el océano en el mapa
            // del hotel y del huésped. Con una ya conocida (aunque tenga un rato) se sigue enviando esa.
            if (lastLocationAt == 0L) return;
            ApiClient.taxiApi().actualizarUbicacion(tripId, new UbicacionRequest(lastLat, lastLng)).execute();
        } catch (IOException e) {
            Log.d(TAG, "Reintentando reporte de ubicación en el siguiente ciclo: " + e.getMessage());
        }
    }

    private void detenerPorCancelacion() {
        String codigo = DriverPreferences.getTripValue(getApplicationContext(), DriverPreferences.KEY_TRIP_CODE);
        DriverPreferences.clearActiveTrip(getApplicationContext());
        DriverNotifications.notifyTripCancelledWhileTracking(getApplicationContext(), codigo);
        stopSelf();
    }

    @Override
    public void onDestroy() {
        if (reportTask != null) reportTask.cancel(false);
        if (scheduler != null) scheduler.shutdownNow();
        if (locationManager != null) {
            try {
                locationManager.removeUpdates(locationListener);
            } catch (Exception ignored) {
            }
        }
        tripId = -1L;
        super.onDestroy();
    }
}
