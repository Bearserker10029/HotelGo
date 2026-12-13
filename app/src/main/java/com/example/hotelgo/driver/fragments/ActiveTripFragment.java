package com.example.hotelgo.driver.fragments;

import android.Manifest;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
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
import com.example.hotelgo.driver.TaxiLocationService;
import com.example.hotelgo.network.ApiClient;
import com.example.hotelgo.network.dto.CambiarEstadoViajeRequest;
import com.example.hotelgo.network.dto.FinalizarRequest;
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
    private static final String PICKUP_NAME = "Hotel";

    private long tripId = -1L;
    private String tripCode;
    private String origin;
    private String destination;
    private String currentState = "ASIGNADO";

    private TextView tvPassengerName;
    private TextView tvTripStatus;
    private TextView tvEtaPill;
    private TextView btnTripAction;

    // El reporte de ubicación en sí (GPS + PUT /ubicacion) lo hace TaxiLocationService en primer plano, para
    // que siga corriendo aunque esta pantalla no esté visible. Aquí solo se consulta el estado del viaje
    // cada pocos segundos para refrescar la interfaz y detectar una cancelación mientras se mira la pantalla.
    private final ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor();
    private ScheduledFuture<?> reportTask;

    private final ActivityResultLauncher<String[]> locationPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestMultiplePermissions(), result -> {
                if (hasLocationPermission()) {
                    startTrackingService();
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
        com.example.hotelgo.map.MapConfig.init(requireContext()); // MapView exige MapLibre inicializado ANTES de inflar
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
            view.findViewById(R.id.mapViewDriver).setVisibility(View.GONE);
            view.findViewById(R.id.btnOpenMaps).setVisibility(View.GONE);
            renderEmptyState(view);
            return;
        }

        bindActiveTripFromPrefs(view, context);

        // Mapa real: recojo (hotel), destino (aeropuerto) y, si hay permiso, la posición del taxista
        com.example.hotelgo.map.HotelMap.attach(view.findViewById(R.id.mapViewDriver), getViewLifecycleOwner(),
                savedInstanceState, map -> {
                    hotelMap = map;
                    pintarMapa();
                });

        // El número del pasajero no forma parte del contrato actual de la API.
        view.findViewById(R.id.btnCall).setVisibility(View.GONE);

        view.findViewById(R.id.btnOpenMaps).setOnClickListener(v -> openInGoogleMaps());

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
            pintarMapa(); // actualiza la posición del taxista y las coordenadas del viaje
        }
        ensureLocationAndStartReporting();
    }

    @Override
    public void onPause() {
        super.onPause();
        // El servicio de ubicación NO se detiene aquí a propósito: debe seguir reportando aunque esta
        // pantalla deje de verse mientras el viaje siga activo.
        stopPeriodicStateRefresh();
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        stopPeriodicStateRefresh();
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
        if (prefs.getBoolean(DriverPreferences.KEY_TRIP_ACCESSIBLE, false)) party += " • Vehículo accesible";
        party += " • Lo paga el hotel";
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
            // Sin un id real de la API no hay nada que avanzar: cambiar el estado solo en el celular
            // dejaría este viaje "adelantado" en la pantalla sin que el servidor (ni el hotel, ni el
            // cliente) se enteraran.
            Toast.makeText(requireContext(), "No se pudo identificar este viaje. Vuelve a Inicio e inténtalo "
                    + "de nuevo.", Toast.LENGTH_LONG).show();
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

    // ───────────────────────── Ubicación en vivo (foreground service) y refresco de la pantalla ─────────────────────────

    /** El GPS y el PUT /ubicacion periódico corren en {@link TaxiLocationService}, no aquí: así siguen activos
     * aunque el taxista cambie de pestaña o bloquee el celular mientras el viaje sigue en curso. */
    private void startTrackingService() {
        if (!isAdded() || tripId <= 0) return;
        TaxiLocationService.start(requireContext(), tripId);
    }

    private boolean hasLocationPermission() {
        if (!isAdded()) return false;
        return ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_GRANTED
                || ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.ACCESS_COARSE_LOCATION)
                == PackageManager.PERMISSION_GRANTED;
    }

    private void ensureLocationAndStartReporting() {
        if (hasLocationPermission()) {
            startTrackingService();
        } else {
            locationPermissionLauncher.launch(new String[]{
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
            });
        }
        startPeriodicStateRefresh();
    }

    private void startPeriodicStateRefresh() {
        stopPeriodicStateRefresh();
        reportTask = scheduler.scheduleWithFixedDelay(this::verificarEstadoSync,
                1, REPORT_INTERVAL_SECONDS, TimeUnit.SECONDS);
    }

    private void stopPeriodicStateRefresh() {
        if (reportTask != null) {
            reportTask.cancel(false);
            reportTask = null;
        }
    }

    /** Solo refresca lo que se ve en pantalla; el reporte de ubicación lo hace el servicio en segundo plano. */
    private void verificarEstadoSync() {
        if (!isAdded() || tripId <= 0) return;
        if (!"ASIGNADO".equals(currentState)
                && !"EN_CAMINO".equals(currentState)
                && !"EN_TRASLADO".equals(currentState)) {
            return;
        }
        try {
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
        } catch (IOException e) {
            Log.d(TAG, "Reintentando la próxima vez: " + e.getMessage());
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
        stopPeriodicStateRefresh();
        if (isAdded() && getActivity() != null) {
            getActivity().runOnUiThread(() -> {
                if (!isAdded()) return;
                TaxiLocationService.stop(requireContext());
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
            // Igual que al avanzar de estado: sin id real de la API no se puede finalizar un viaje de verdad.
            Toast.makeText(requireContext(), "No se pudo identificar este viaje. Vuelve a Inicio e inténtalo "
                    + "de nuevo.", Toast.LENGTH_LONG).show();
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
        stopPeriodicStateRefresh();
        TaxiLocationService.stop(requireContext());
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

    private com.example.hotelgo.map.HotelMap hotelMap;
    private boolean mapaAjustado;

    private static Double coordenada(String valor) {
        if (valor == null || valor.isEmpty() || "null".equals(valor)) return null;
        try {
            return Double.parseDouble(valor);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /** Dibuja recojo, destino, la línea entre ambos y la posición del taxista; se puede llamar varias veces. */
    private void pintarMapa() {
        if (hotelMap == null || !isAdded()) return;
        Context ctx = requireContext();
        Double oLat = coordenada(DriverPreferences.getTripValue(ctx, DriverPreferences.KEY_TRIP_ORIGIN_LAT));
        Double oLng = coordenada(DriverPreferences.getTripValue(ctx, DriverPreferences.KEY_TRIP_ORIGIN_LNG));
        Double dLat = coordenada(DriverPreferences.getTripValue(ctx, DriverPreferences.KEY_TRIP_DEST_LAT));
        Double dLng = coordenada(DriverPreferences.getTripValue(ctx, DriverPreferences.KEY_TRIP_DEST_LNG));
        java.util.List<org.maplibre.android.geometry.LatLng> puntos = new java.util.ArrayList<>();
        org.maplibre.android.geometry.LatLng recojo = oLat != null && oLng != null
                ? new org.maplibre.android.geometry.LatLng(oLat, oLng) : null;
        org.maplibre.android.geometry.LatLng destino = dLat != null && dLng != null
                ? new org.maplibre.android.geometry.LatLng(dLat, dLng) : null;
        // Orden de dibujo: primero la línea, luego los puntos
        if (recojo != null && destino != null) {
            hotelMap.setLine("ruta", androidx.core.content.ContextCompat.getColor(ctx, R.color.hg_gold), 4f, true,
                    java.util.Arrays.asList(recojo, destino));
        }
        if (recojo != null) {
            hotelMap.setPoint("recojo", androidx.core.content.ContextCompat.getColor(ctx, R.color.hg_gold_dark), 9f,
                    recojo.getLatitude(), recojo.getLongitude());
            puntos.add(recojo);
        }
        if (destino != null) {
            hotelMap.setPoint("destino", androidx.core.content.ContextCompat.getColor(ctx, R.color.hg_ink), 9f,
                    destino.getLatitude(), destino.getLongitude());
            puntos.add(destino);
        }
        android.location.Location yo = ultimaUbicacion(ctx);
        if (yo != null) {
            hotelMap.setPoint("taxista", androidx.core.content.ContextCompat.getColor(ctx, R.color.hg_orange), 11f,
                    yo.getLatitude(), yo.getLongitude());
            puntos.add(new org.maplibre.android.geometry.LatLng(yo.getLatitude(), yo.getLongitude()));
        }
        if (!mapaAjustado) {
            mapaAjustado = true;
            if (puntos.size() >= 2) hotelMap.fit(puntos, 110, false);
            else if (puntos.size() == 1) hotelMap.moveTo(puntos.get(0).getLatitude(), puntos.get(0).getLongitude(), 14);
            else hotelMap.moveTo(-13.5167, -71.9785, 12); // sin coordenadas del viaje: Cusco
        }
    }

    private static android.location.Location ultimaUbicacion(Context ctx) {
        if (androidx.core.content.ContextCompat.checkSelfPermission(ctx, android.Manifest.permission.ACCESS_FINE_LOCATION)
                != android.content.pm.PackageManager.PERMISSION_GRANTED
                && androidx.core.content.ContextCompat.checkSelfPermission(ctx, android.Manifest.permission.ACCESS_COARSE_LOCATION)
                != android.content.pm.PackageManager.PERMISSION_GRANTED) {
            return null;
        }
        android.location.LocationManager lm = (android.location.LocationManager) ctx.getSystemService(Context.LOCATION_SERVICE);
        if (lm == null) return null;
        android.location.Location mejor = null;
        for (String proveedor : new String[]{android.location.LocationManager.GPS_PROVIDER,
                android.location.LocationManager.NETWORK_PROVIDER}) {
            try {
                android.location.Location l = lm.getLastKnownLocation(proveedor);
                if (l != null && (mejor == null || l.getTime() > mejor.getTime())) mejor = l;
            } catch (SecurityException | IllegalArgumentException ignorada) {
                // sin permiso o sin ese proveedor: se prueba el otro
            }
        }
        return mejor;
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
