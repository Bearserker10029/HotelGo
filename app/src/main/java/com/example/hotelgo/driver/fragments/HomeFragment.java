package com.example.hotelgo.driver.fragments;

import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.hotelgo.ApplicationThreads;
import com.example.hotelgo.R;
import com.example.hotelgo.adapter.TripAdapter;
import com.example.hotelgo.data.local.DriverPreferences;
import com.example.hotelgo.driver.DriverActivity;
import com.example.hotelgo.driver.DriverNotifications;
import com.example.hotelgo.driver.NewTripWorker;
import com.example.hotelgo.firestore.CuentaFirestore;
import com.example.hotelgo.firestore.LogFirestore;
import com.example.hotelgo.model.TaxiService;
import com.example.hotelgo.network.ApiClient;
import com.example.hotelgo.network.ViajeMapper;
import com.example.hotelgo.network.dto.AceptarRequest;
import com.example.hotelgo.network.dto.ViajeDto;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.switchmaterial.SwitchMaterial;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;

import retrofit2.Response;

public class HomeFragment extends Fragment {

    private static final String TAG = "DriverHomeFragment";
    private static final long POLL_SECONDS = 6;

    private final ScheduledExecutorService poller = Executors.newSingleThreadScheduledExecutor();
    private ScheduledFuture<?> pollTask;
    private RecyclerView rvTrips;
    private TextView tvEmpty;

    public HomeFragment() {}

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        return inflater.inflate(R.layout.driver_home, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        view.findViewById(R.id.btnNotification).setOnClickListener(v ->
                Toast.makeText(requireContext(), "No tienes notificaciones nuevas", Toast.LENGTH_SHORT).show());

        setupOnlineSwitch(view);

        rvTrips = view.findViewById(R.id.rvTrips);
        rvTrips.setLayoutManager(new LinearLayoutManager(requireContext()));
        tvEmpty = view.findViewById(R.id.tvEmptyTrips);
    }

    @Override
    public void onResume() {
        super.onResume();
        checkActiveTripAndRefreshAvailable();
        startPollingAvailableTrips();
    }

    @Override
    public void onPause() {
        super.onPause();
        stopPollingAvailableTrips();
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        stopPollingAvailableTrips();
        poller.shutdownNow();
    }

    private void startPollingAvailableTrips() {
        stopPollingAvailableTrips();
        pollTask = poller.scheduleWithFixedDelay(this::fetchAvailableTripsSync,
                POLL_SECONDS, POLL_SECONDS, TimeUnit.SECONDS);
    }

    private void stopPollingAvailableTrips() {
        if (pollTask != null) {
            pollTask.cancel(false);
            pollTask = null;
        }
    }

    /**
     * Verifica si el taxista tiene un viaje en curso en el servidor (ASIGNADO, EN_CAMINO o EN_TRASLADO)
     * y luego consulta la lista de pedidos disponibles (estado=SOLICITADO).
     */
    private void checkActiveTripAndRefreshAvailable() {
        if (!isAdded()) return;
        ((ApplicationThreads) requireActivity().getApplication()).executorService.execute(() -> {
            try {
                // taxistaId del propio taxista: sin este filtro se traían los viajes de CUALQUIER taxista y
                // el primero que apareciera ASIGNADO/EN_CAMINO/EN_TRASLADO se mostraba como "mi viaje en curso".
                long taxistaId = DriverPreferences.getTaxistaId(requireContext());
                Response<List<ViajeDto>> myTripsRes = ApiClient.taxiApi()
                        .listarViajes(null, taxistaId > 0 ? taxistaId : null).execute();
                if (myTripsRes.isSuccessful() && myTripsRes.body() != null) {
                    for (ViajeDto dto : myTripsRes.body()) {
                        if ("ASIGNADO".equals(dto.estado)
                                || "EN_CAMINO".equals(dto.estado)
                                || "EN_TRASLADO".equals(dto.estado)) {
                            if (isAdded() && getActivity() != null) {
                                getActivity().runOnUiThread(() -> {
                                    if (!isAdded()) return;
                                    DriverPreferences.saveActiveTrip(requireContext(), dto);
                                    openActiveTripTab();
                                });
                            }
                            return;
                        }
                    }
                    if (isAdded() && getActivity() != null) {
                        getActivity().runOnUiThread(() -> {
                            if (isAdded() && DriverPreferences.hasActiveTrip(requireContext())) {
                                DriverPreferences.clearActiveTrip(requireContext());
                            }
                        });
                    }
                }
            } catch (IOException e) {
                Log.w(TAG, "No se pudo consultar viajes del taxista: " + e.getMessage());
            }
            fetchAvailableTripsSync();
        });
    }

    private void fetchAvailableTripsSync() {
        if (!isAdded()) return;
        try {
            Response<List<ViajeDto>> response = ApiClient.taxiApi()
                    .listarViajes("SOLICITADO", null)
                    .execute();
            if (!response.isSuccessful() || response.body() == null) return;

            List<TaxiService> disponibles = new ArrayList<>();
            for (ViajeDto dto : response.body()) {
                if (dto.estado == null || "SOLICITADO".equalsIgnoreCase(dto.estado)) {
                    disponibles.add(ViajeMapper.desdeDto(dto));
                }
            }
            if (isAdded() && getActivity() != null) {
                getActivity().runOnUiThread(() -> {
                    if (!isAdded() || rvTrips == null || tvEmpty == null) return;
                    rvTrips.setAdapter(new TripAdapter(disponibles, requireContext(), this::acceptTrip));
                    tvEmpty.setVisibility(disponibles.isEmpty() ? View.VISIBLE : View.GONE);
                });
            }
        } catch (IOException e) {
            Log.w(TAG, "Sin conexión al consultar pedidos disponibles: " + e.getMessage());
        }
    }

    private void acceptTrip(TaxiService trip) {
        if (DriverPreferences.hasActiveTrip(requireContext())) {
            new AlertDialog.Builder(requireContext())
                    .setTitle("Ya tienes un viaje en curso")
                    .setMessage("Finaliza el viaje actual antes de aceptar otro.")
                    .setPositiveButton("Ver viaje en curso", (d, w) -> openActiveTripTab())
                    .setNegativeButton("Cerrar", null)
                    .show();
            return;
        }
        Long viajeId = trip.getServerId();
        if (viajeId == null || viajeId <= 0) {
            Toast.makeText(requireContext(), "Pedido inválido", Toast.LENGTH_SHORT).show();
            return;
        }
        ((ApplicationThreads) requireActivity().getApplication()).executorService.execute(() -> {
            try {
                Response<ViajeDto> response = ApiClient.taxiApi()
                        .aceptarViaje(viajeId, new AceptarRequest())
                        .execute();
                int code = response.code();
                ViajeDto body = response.body();
                if (isAdded() && getActivity() != null) {
                    getActivity().runOnUiThread(() -> {
                        if (!isAdded()) return;
                        if (response.isSuccessful() && body != null) {
                            DriverPreferences.saveActiveTrip(requireContext(), body);
                            LogFirestore.evento(CuentaFirestore.ROL_TAXISTA, "Aceptó un viaje",
                                    "Viaje " + viajeId + " asignado al taxista.", "Taxi");
                            DriverNotifications.cancelNewTrip(requireContext());
                            Toast.makeText(requireContext(), "Viaje asignado", Toast.LENGTH_SHORT).show();
                            openActiveTripTab();
                        } else if (code == 409) {
                            Toast.makeText(requireContext(),
                                    "Otro taxista ya tomó este pedido o fue cancelado",
                                    Toast.LENGTH_LONG).show();
                            ((ApplicationThreads) requireActivity().getApplication())
                                    .executorService.execute(this::fetchAvailableTripsSync);
                        } else {
                            Toast.makeText(requireContext(),
                                    "No se pudo aceptar el viaje (código " + code + ")",
                                    Toast.LENGTH_SHORT).show();
                        }
                    });
                }
            } catch (IOException e) {
                if (isAdded() && getActivity() != null) {
                    getActivity().runOnUiThread(() -> {
                        if (!isAdded()) return;
                        Toast.makeText(requireContext(),
                                "Sin conexión: no se pudo aceptar el pedido",
                                Toast.LENGTH_SHORT).show();
                    });
                }
            }
        });
    }

    /** Se cambia de pestaña: el viaje en curso vive en SharedPreferences (con su id de la API). */
    private void openActiveTripTab() {
        BottomNavigationView bottomNav = requireActivity().findViewById(R.id.bottomNavDriver);
        bottomNav.setSelectedItemId(R.id.driverActiveTripFragment);
    }

    private void setupOnlineSwitch(View view) {
        SwitchMaterial switchOnline = view.findViewById(R.id.switchOnline);
        View dot = view.findViewById(R.id.dotOnlineStatus);
        TextView tvStatus = view.findViewById(R.id.tvOnlineStatus);

        boolean online = DriverPreferences.isOnline(requireContext());
        switchOnline.setChecked(online);
        renderOnline(online, dot, tvStatus);

        switchOnline.setOnCheckedChangeListener((buttonView, isChecked) -> {
            DriverPreferences.set(requireContext(), DriverPreferences.KEY_ONLINE, isChecked);
            renderOnline(isChecked, dot, tvStatus);
            if (isChecked) {
                NewTripWorker.schedule(requireContext());
                if (!DriverNotifications.hasPermission(requireContext())) {
                    Toast.makeText(requireContext(),
                            "Estás en línea, pero sin permiso de notificaciones no recibirás alertas de viajes",
                            Toast.LENGTH_LONG).show();
                    if (getActivity() instanceof DriverActivity) {
                        ((DriverActivity) getActivity()).askNotificationPermission();
                    }
                } else if (!DriverPreferences.isPushEnabled(requireContext())) {
                    Toast.makeText(requireContext(),
                            "Estás en línea, pero las notificaciones push están desactivadas en Configuración",
                            Toast.LENGTH_LONG).show();
                } else {
                    Toast.makeText(requireContext(), "Ahora recibirás pedidos de taxi", Toast.LENGTH_SHORT).show();
                }
            } else {
                NewTripWorker.cancel(requireContext());
                DriverNotifications.cancelNewTrip(requireContext());
                Toast.makeText(requireContext(), "Dejaste de recibir pedidos", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void renderOnline(boolean online, View dot, TextView tvStatus) {
        dot.setBackgroundResource(online ? R.drawable.bg_dot_green : R.drawable.bg_dot_gray);
        tvStatus.setText(online ? "Estás en línea" : "Estás desconectado");
    }
}
