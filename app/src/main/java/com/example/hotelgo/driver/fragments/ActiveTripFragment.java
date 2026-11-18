package com.example.hotelgo.driver.fragments;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.net.Uri;
import android.os.Bundle;
import android.text.InputType;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;

import com.example.hotelgo.ApplicationThreads;
import com.example.hotelgo.R;
import com.example.hotelgo.data.DriverTripRepository;
import com.example.hotelgo.data.local.DriverPreferences;
import com.example.hotelgo.data.local.DriverTripEntity;
import com.example.hotelgo.firestore.CuentaFirestore;
import com.example.hotelgo.firestore.LogFirestore;
import com.example.hotelgo.driver.DriverNotifications;
import com.example.hotelgo.network.ApiClient;
import com.example.hotelgo.network.dto.CambiarEstadoViajeRequest;
import com.example.hotelgo.network.dto.FinalizarRequest;
import com.example.hotelgo.network.dto.UbicacionRequest;
import com.example.hotelgo.network.dto.ViajeDto;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.zxing.BinaryBitmap;
import com.google.zxing.MultiFormatReader;
import com.google.zxing.RGBLuminanceSource;
import com.google.zxing.Result;
import com.google.zxing.common.HybridBinarizer;

import java.io.IOException;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;

import retrofit2.Response;

/**
 * Pantalla de viaje en curso del taxista conectada a la API REST:
 * - ASIGNADO    -> "Salir hacia el hotel" -> PATCH /api/viajes/{id}/estado {"estado": "EN_CAMINO"}
 * - EN_CAMINO   -> "Pasajero a bordo / Iniciar traslado" -> PATCH /api/viajes/{id}/estado {"estado": "EN_TRASLADO"}
 * - EN_TRASLADO -> "Escanear QR para finalizar" -> POST /api/viajes/{id}/finalizar {"codigoQr": "TX-..."}
 * - Cada ~5 s reporta ubicación GPS con PUT /api/viajes/{id}/ubicacion y verifica si fue CANCELADO.
 */
public class ActiveTripFragment extends Fragment {

    private static final String TAG = "ActiveTripFragment";
    public static final String ARG_CODE = "code";
    public static final String ARG_GUEST = "guest";
    public static final String ARG_ORIGIN = "origin";
    public static final String ARG_DESTINATION = "destination";

    private static final long REPORT_INTERVAL_SECONDS = 5;
    private static final double DEFAULT_LAT = 0;
    private static final double DEFAULT_LNG = 0;
    private static final String PICKUP_NAME = "Hotel";

    private long tripId = -1L;
    private String tripCode;
    private String origin;
    private String destination;
    private String currentState = "ASIGNADO";

    private volatile double lastLat = DEFAULT_LAT;
    private volatile double lastLng = DEFAULT_LNG;

    private TextView tvPassengerName;
    private TextView tvTripStatus;
    private TextView tvEtaPill;
    private TextView btnTripAction;

    private final ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor();
    private ScheduledFuture<?> reportTask;
    private LocationManager locationManager;

    private final LocationListener locationListener = new LocationListener() {
        @Override
        public void onLocationChanged(@NonNull Location location) {
            lastLat = location.getLatitude();
            lastLng = location.getLongitude();
        }
    };

    private final ActivityResultLauncher<String[]> locationPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestMultiplePermissions(), result -> {
                if (hasLocationPermission()) {
                    startLocationUpdates();
                }
            });

    private final ActivityResultLauncher<Void> qrCameraLauncher =
            registerForActivityResult(new ActivityResultContracts.TakePicturePreview(), this::onQrPhotoCaptured);

    public ActiveTripFragment() {
        // Required empty public constructor
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        return inflater.inflate(R.layout.driver_active_trip, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        view.findViewById(R.id.btnBack).setOnClickListener(v ->
                Navigation.findNavController(v).navigateUp());

        Context context = requireContext();
        Bundle args = getArguments();
        if (args != null && args.containsKey(ARG_CODE)
                && !args.getString(ARG_CODE).equals(DriverPreferences.getTripValue(context, DriverPreferences.KEY_TRIP_CODE))) {
            DriverPreferences.saveActiveTrip(context, args.getString(ARG_CODE), args.getString(ARG_GUEST),
                    args.getString(ARG_ORIGIN), args.getString(ARG_DESTINATION));
        }

        tvPassengerName = view.findViewById(R.id.tvPassengerName);
        tvTripStatus = view.findViewById(R.id.tvTripStatus);
        tvEtaPill = view.findViewById(R.id.tvEtaPill);
        btnTripAction = view.findViewById(R.id.btnTripAction);

        if (!DriverPreferences.hasActiveTrip(context)) {
            renderEmptyState(view);
            return;
        }

        bindActiveTripFromPrefs(view, context);

        // El número del pasajero no forma parte del contrato actual de la API.
        view.findViewById(R.id.btnCall).setVisibility(View.GONE);

        view.findViewById(R.id.mapPlaceholder).setOnClickListener(v -> openInGoogleMaps());

        btnTripAction.setOnClickListener(v -> onMainActionClicked());
    }

    @Override
    public void onResume() {
        super.onResume();
        if (!DriverPreferences.hasActiveTrip(requireContext())) {
            if (getView() != null) renderEmptyState(getView());
            return;
        }
        if (getView() != null) {
            bindActiveTripFromPrefs(getView(), requireContext());
        }
        ensureLocationAndStartReporting();
    }

    @Override
    public void onPause() {
        super.onPause();
        stopReporting();
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        stopReporting();
        scheduler.shutdownNow();
    }

    private void renderEmptyState(View view) {
        tvPassengerName.setText("Sin viaje en curso");
        tvTripStatus.setText("Acepta un viaje en Inicio");
        view.findViewById(R.id.llRoute).setVisibility(View.GONE);
        view.findViewById(R.id.btnCall).setVisibility(View.GONE);
        tvEtaPill.setVisibility(View.GONE);
        btnTripAction.setText("Ver viajes disponibles");
        btnTripAction.setOnClickListener(v -> goToHomeTab());
    }

    private void bindActiveTripFromPrefs(View view, Context context) {
        view.findViewById(R.id.llRoute).setVisibility(View.VISIBLE);
        view.findViewById(R.id.btnCall).setVisibility(View.GONE);
        tvEtaPill.setVisibility(View.VISIBLE);
        android.content.SharedPreferences prefs = context.getSharedPreferences("driver_prefs", Context.MODE_PRIVATE);
        int passengers = prefs.getInt(DriverPreferences.KEY_TRIP_PASSENGERS, 1);
        int children = prefs.getInt(DriverPreferences.KEY_TRIP_CHILDREN, 0);
        int pets = prefs.getInt(DriverPreferences.KEY_TRIP_PETS, 0);
        String party = passengers + (passengers == 1 ? " pasajero" : " pasajeros");
        if (children > 0) party += " • " + children + (children == 1 ? " niño" : " niños");
        party += pets > 0 ? " • " + pets + (pets == 1 ? " mascota" : " mascotas") : " • Sin mascotas";
        ((TextView) view.findViewById(R.id.tvTripParty)).setText(party);
        ((TextView) view.findViewById(R.id.tvTripSchedule)).setText(com.example.hotelgo.adapter.TripAdapter
                .formatSchedule(DriverPreferences.getTripValue(context, DriverPreferences.KEY_TRIP_SCHEDULE)));
        com.example.hotelgo.util.ImageLoader.load(view.findViewById(R.id.ivPassengerAvatar),
                DriverPreferences.getTripValue(context, DriverPreferences.KEY_TRIP_GUEST_PHOTO), R.drawable.ic_person);

        tripId = DriverPreferences.getActiveTripId(context);
        tripCode = DriverPreferences.getTripValue(context, DriverPreferences.KEY_TRIP_CODE);
        origin = DriverPreferences.getTripValue(context, DriverPreferences.KEY_TRIP_ORIGIN);
        destination = DriverPreferences.getTripValue(context, DriverPreferences.KEY_TRIP_DESTINATION);
        currentState = DriverPreferences.getActiveTripState(context);

        String origLatStr = DriverPreferences.getTripValue(context, DriverPreferences.KEY_TRIP_ORIGIN_LAT);
        String origLngStr = DriverPreferences.getTripValue(context, DriverPreferences.KEY_TRIP_ORIGIN_LNG);
        if (!origLatStr.isEmpty() && !origLngStr.isEmpty()) {
            try {
                lastLat = Double.parseDouble(origLatStr);
                lastLng = Double.parseDouble(origLngStr);
            } catch (NumberFormatException ignored) {
            }
        }

        tvPassengerName.setText(DriverPreferences.getTripValue(context, DriverPreferences.KEY_TRIP_GUEST));
        ((TextView) view.findViewById(R.id.tvPickup)).setText(origin);
        ((TextView) view.findViewById(R.id.tvDropoff)).setText(destination);

        renderStateUi(currentState);
    }

    private void renderStateUi(String estado) {
        currentState = estado != null ? estado : "ASIGNADO";
        if ("EN_TRASLADO".equals(currentState)) {
            tvTripStatus.setText("En traslado al destino");
            tvEtaPill.setText("Traslado en curso");
            btnTripAction.setText("Escanear QR para finalizar");
        } else if ("EN_CAMINO".equals(currentState)) {
            tvTripStatus.setText("En camino al hotel");
            tvEtaPill.setText("Recojo en curso");
            btnTripAction.setText("Pasajero a bordo / Iniciar traslado");
        } else {
            tvTripStatus.setText("Viaje asignado");
            tvEtaPill.setText("Listo para recoger al huésped");
            btnTripAction.setText("Salir hacia el hotel");
        }
    }

    private void onMainActionClicked() {
        if ("ASIGNADO".equals(currentState)) {
            avanzarEstado("EN_CAMINO");
        } else if ("EN_CAMINO".equals(currentState)) {
            avanzarEstado("EN_TRASLADO");
        } else {
            mostrarDialogoQr();
        }
    }

    private void avanzarEstado(String nuevoEstado) {
        if (tripId <= 0) {
            DriverPreferences.saveActiveTripState(requireContext(), nuevoEstado);
            renderStateUi(nuevoEstado);
            return;
        }
        btnTripAction.setEnabled(false);
        ((ApplicationThreads) requireActivity().getApplication()).executorService.execute(() -> {
            try {
                Response<ViajeDto> response = ApiClient.taxiApi()
                        .cambiarEstado(tripId, new CambiarEstadoViajeRequest(nuevoEstado))
                        .execute();
                int code = response.code();
                ViajeDto body = response.body();
                if (isAdded() && getActivity() != null) {
                    getActivity().runOnUiThread(() -> {
                        if (!isAdded()) return;
                        btnTripAction.setEnabled(true);
                        if (response.isSuccessful() && body != null) {
                            DriverPreferences.saveActiveTrip(requireContext(), body);
                            LogFirestore.evento(CuentaFirestore.ROL_TAXISTA, "Cambió el estado del viaje",
                                    "Viaje " + tripId + " pasó a " + nuevoEstado + ".", "Taxi");
                            renderStateUi(body.estado != null ? body.estado : nuevoEstado);
                            Toast.makeText(requireContext(),
                                    "EN_CAMINO".equals(nuevoEstado) ? "En camino hacia el hotel" : "Pasajero a bordo",
                                    Toast.LENGTH_SHORT).show();
                        } else if (code == 409) {
                            // Verificar si fue cancelado por el huésped
                            verificarSiFueCancelado();
                        } else {
                            Toast.makeText(requireContext(),
                                    "No se pudo actualizar el estado (código " + code + ")",
                                    Toast.LENGTH_SHORT).show();
                        }
                    });
                }
            } catch (IOException e) {
                if (isAdded() && getActivity() != null) {
                    getActivity().runOnUiThread(() -> {
                        if (!isAdded()) return;
                        btnTripAction.setEnabled(true);
                        Toast.makeText(requireContext(),
                                "Sin conexión: no se pudo cambiar el estado",
                                Toast.LENGTH_SHORT).show();
                    });
                }
            }
        });
    }

    // ───────────────────────── Ubicación en vivo y verificación de cancelación ─────────────────────────

    private void ensureLocationAndStartReporting() {
        if (hasLocationPermission()) {
            startLocationUpdates();
        } else {
            locationPermissionLauncher.launch(new String[]{
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
            });
        }
        startPeriodicReportTask();
    }

    private boolean hasLocationPermission() {
        if (!isAdded()) return false;
        return ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_GRANTED
                || ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.ACCESS_COARSE_LOCATION)
                == PackageManager.PERMISSION_GRANTED;
    }

    @SuppressLint("MissingPermission")
    private void startLocationUpdates() {
        if (!isAdded() || !hasLocationPermission()) return;
        locationManager = (LocationManager) requireContext().getSystemService(Context.LOCATION_SERVICE);
        if (locationManager == null) return;
        try {
            for (String provider : new String[]{
                    LocationManager.GPS_PROVIDER,
                    LocationManager.NETWORK_PROVIDER,
                    LocationManager.PASSIVE_PROVIDER}) {
                if (locationManager.isProviderEnabled(provider)) {
                    Location last = locationManager.getLastKnownLocation(provider);
                    if (last != null) {
                        lastLat = last.getLatitude();
                        lastLng = last.getLongitude();
                    }
                    locationManager.requestLocationUpdates(provider, 3000L, 2f, locationListener);
                }
            }
        } catch (Exception e) {
            Log.w(TAG, "No se pudo suscribir al GPS: " + e.getMessage());
        }
    }

    private void startPeriodicReportTask() {
        stopPeriodicReportTaskOnly();
        reportTask = scheduler.scheduleWithFixedDelay(this::reportarUbicacionYVerificarEstadoSync,
                1, REPORT_INTERVAL_SECONDS, TimeUnit.SECONDS);
    }

    private void stopPeriodicReportTaskOnly() {
        if (reportTask != null) {
            reportTask.cancel(false);
            reportTask = null;
        }
    }

    private void stopReporting() {
        stopPeriodicReportTaskOnly();
        if (locationManager != null) {
            try {
                locationManager.removeUpdates(locationListener);
            } catch (Exception ignored) {
            }
        }
    }

    private void reportarUbicacionYVerificarEstadoSync() {
        if (!isAdded() || tripId <= 0) return;
        if (!"ASIGNADO".equals(currentState)
                && !"EN_CAMINO".equals(currentState)
                && !"EN_TRASLADO".equals(currentState)) {
            return;
        }
        try {
            // 1. Verificar estado actual en el servidor (por si el huésped canceló en ASIGNADO)
            Response<ViajeDto> checkRes = ApiClient.taxiApi().obtenerViaje(tripId).execute();
            if (checkRes.code() == 404 || (checkRes.isSuccessful() && checkRes.body() != null
                    && "CANCELADO".equalsIgnoreCase(checkRes.body().estado))) {
                onTripCancelledByGuest();
                return;
            }
            if (checkRes.isSuccessful() && checkRes.body() != null && checkRes.body().estado != null
                    && !checkRes.body().estado.equals(currentState)) {
                ViajeDto actualizado = checkRes.body();
                if (isAdded() && getActivity() != null) {
                    getActivity().runOnUiThread(() -> {
                        if (!isAdded()) return;
                        DriverPreferences.saveActiveTrip(requireContext(), actualizado);
                        renderStateUi(actualizado.estado);
                    });
                }
            }

            // 2. Enviar la ubicación actual del GPS cada ~5 s
            Response<ViajeDto> locRes = ApiClient.taxiApi()
                    .actualizarUbicacion(tripId, new UbicacionRequest(lastLat, lastLng))
                    .execute();
            if (locRes.isSuccessful() && locRes.body() != null
                    && "CANCELADO".equalsIgnoreCase(locRes.body().estado)) {
                onTripCancelledByGuest();
            }
        } catch (IOException e) {
            Log.d(TAG, "Reintentando reporte de ubicación en el siguiente ciclo: " + e.getMessage());
        }
    }

    private void verificarSiFueCancelado() {
        if (tripId <= 0) return;
        ((ApplicationThreads) requireActivity().getApplication()).executorService.execute(() -> {
            try {
                Response<ViajeDto> res = ApiClient.taxiApi().obtenerViaje(tripId).execute();
                if (res.code() == 404 || (res.isSuccessful() && res.body() != null
                        && "CANCELADO".equalsIgnoreCase(res.body().estado))) {
                    onTripCancelledByGuest();
                } else {
                    if (isAdded() && getActivity() != null) {
                        getActivity().runOnUiThread(() -> {
                            if (!isAdded()) return;
                            Toast.makeText(requireContext(),
                                    "Conflicto al cambiar el estado del viaje",
                                    Toast.LENGTH_SHORT).show();
                        });
                    }
                }
            } catch (IOException ignored) {
            }
        });
    }

    private void onTripCancelledByGuest() {
        stopReporting();
        if (isAdded() && getActivity() != null) {
            getActivity().runOnUiThread(() -> {
                if (!isAdded()) return;
                DriverPreferences.clearActiveTrip(requireContext());
                Toast.makeText(requireContext(),
                        "El huésped canceló el servicio de taxi",
                        Toast.LENGTH_LONG).show();
                goToHomeTab();
            });
        }
    }

    // ───────────────────────── Finalizar escaneando QR ─────────────────────────

    private void mostrarDialogoQr() {
        Context context = requireContext();
        EditText input = new EditText(context);
        input.setHint("Ej. TX-...");
        input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS);
        input.setSingleLine(true);

        int pad = Math.round(20 * getResources().getDisplayMetrics().density);
        FrameLayout container = new FrameLayout(context);
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.leftMargin = pad;
        lp.rightMargin = pad;
        input.setLayoutParams(lp);
        container.addView(input);

        new AlertDialog.Builder(context)
                .setTitle("Escanear QR para finalizar")
                .setMessage("Escanea el código QR del huésped con la cámara o ingresa el código TX-... manualmente:")
                .setView(container)
                .setPositiveButton("Validar código", (dialog, which) -> {
                    String codigo = input.getText() != null ? input.getText().toString().trim() : "";
                    if (codigo.isEmpty()) {
                        Toast.makeText(requireContext(), "Ingresa o escanea el código QR", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    finalizarConCodigoQr(codigo);
                })
                .setNeutralButton("Usar cámara", (dialog, which) -> qrCameraLauncher.launch(null))
                .setNegativeButton("Cancelar", null)
                .show();
    }

    private void onQrPhotoCaptured(@Nullable Bitmap bitmap) {
        if (bitmap == null || !isAdded()) return;
        String decoded = decodeQrFromBitmap(bitmap);
        if (decoded == null || decoded.trim().isEmpty()) {
            Toast.makeText(requireContext(),
                    "No se detectó un código QR en la imagen. Intenta de nuevo o ingrésalo manualmente.",
                    Toast.LENGTH_LONG).show();
            mostrarDialogoQr();
            return;
        }
        finalizarConCodigoQr(decoded.trim());
    }

    @Nullable
    private static String decodeQrFromBitmap(Bitmap bitmap) {
        try {
            int width = bitmap.getWidth();
            int height = bitmap.getHeight();
            int[] pixels = new int[width * height];
            bitmap.getPixels(pixels, 0, width, 0, 0, width, height);
            RGBLuminanceSource source = new RGBLuminanceSource(width, height, pixels);
            BinaryBitmap binaryBitmap = new BinaryBitmap(new HybridBinarizer(source));
            Result result = new MultiFormatReader().decode(binaryBitmap);
            return result != null ? result.getText() : null;
        } catch (Exception e) {
            return null;
        }
    }

    private void finalizarConCodigoQr(String codigoQr) {
        if (tripId <= 0) {
            completarViajeLocalmente();
            return;
        }
        btnTripAction.setEnabled(false);
        ((ApplicationThreads) requireActivity().getApplication()).executorService.execute(() -> {
            try {
                Response<ViajeDto> response = ApiClient.taxiApi()
                        .finalizarViaje(tripId, new FinalizarRequest(codigoQr))
                        .execute();
                int code = response.code();
                if (isAdded() && getActivity() != null) {
                    getActivity().runOnUiThread(() -> {
                        if (!isAdded()) return;
                        btnTripAction.setEnabled(true);
                        if (response.isSuccessful()) {
                            LogFirestore.evento(CuentaFirestore.ROL_TAXISTA, "Finalizó un viaje",
                                    "Viaje " + tripId + " finalizado con el QR del huésped.", "Taxi");
                            completarViajeLocalmente();
                        } else if (code == 409) {
                            Toast.makeText(requireContext(),
                                    "El código QR no corresponde a este servicio",
                                    Toast.LENGTH_LONG).show();
                        } else {
                            Toast.makeText(requireContext(),
                                    "No se pudo finalizar el viaje (código " + code + ")",
                                    Toast.LENGTH_SHORT).show();
                        }
                    });
                }
            } catch (IOException e) {
                if (isAdded() && getActivity() != null) {
                    getActivity().runOnUiThread(() -> {
                        if (!isAdded()) return;
                        btnTripAction.setEnabled(true);
                        Toast.makeText(requireContext(),
                                "Sin conexión: no se pudo finalizar el viaje",
                                Toast.LENGTH_SHORT).show();
                    });
                }
            }
        });
    }

    private void completarViajeLocalmente() {
        stopReporting();
        DriverTripRepository repo = new DriverTripRepository(requireActivity().getApplication());
        repo.insert(new DriverTripEntity(
                tripCode != null && !tripCode.isEmpty() ? tripCode : ("TX-" + tripId),
                (origin != null ? origin : "Hotel") + " → " + (destination != null ? destination : "Aeropuerto"),
                0,
                System.currentTimeMillis()));
        repo.syncFromApi();
        DriverPreferences.clearActiveTrip(requireContext());
        DriverNotifications.notifyTripFinished(requireContext(), tripCode, 0);
        Toast.makeText(requireContext(), "Viaje finalizado. ¡Buen trabajo!", Toast.LENGTH_LONG).show();
        goToHomeTab();
    }

    private void goToHomeTab() {
        BottomNavigationView bottomNav = requireActivity().findViewById(R.id.bottomNavDriver);
        bottomNav.setSelectedItemId(R.id.driverHomeFragment);
    }

    private void openInGoogleMaps() {
        String lat = DriverPreferences.getTripValue(requireContext(), DriverPreferences.KEY_TRIP_ORIGIN_LAT);
        String lng = DriverPreferences.getTripValue(requireContext(), DriverPreferences.KEY_TRIP_ORIGIN_LNG);
        if (lat.isEmpty() || lng.isEmpty()) {
            Toast.makeText(requireContext(), "El viaje no incluye coordenadas de recojo", Toast.LENGTH_SHORT).show();
            return;
        }
        String label = origin != null && !origin.isEmpty() ? origin : PICKUP_NAME;
        Uri uri = Uri.parse("geo:" + lat + "," + lng
                + "?q=" + lat + "," + lng + "(" + Uri.encode(label) + ")");
        Intent intent = new Intent(Intent.ACTION_VIEW, uri);
        try {
            startActivity(intent);
        } catch (ActivityNotFoundException e) {
            Uri webUri = Uri.parse("https://www.google.com/maps/search/?api=1&query=" + lat + "," + lng);
            startActivity(new Intent(Intent.ACTION_VIEW, webUri));
        }
    }
}
