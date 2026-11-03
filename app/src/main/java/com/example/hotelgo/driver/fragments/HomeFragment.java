package com.example.hotelgo.driver.fragments;

import android.os.Bundle;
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

import com.example.hotelgo.R;
import com.example.hotelgo.adapter.TripAdapter;
import com.example.hotelgo.data.DriverTripRepository;
import com.example.hotelgo.firestore.ViajeFirestore;
import com.example.hotelgo.data.local.DriverPreferences;
import com.example.hotelgo.driver.DriverActivity;
import com.example.hotelgo.driver.DriverNotifications;
import com.example.hotelgo.driver.NewTripWorker;
import com.example.hotelgo.model.TaxiService;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.switchmaterial.SwitchMaterial;

import java.util.ArrayList;
import java.util.List;

public class HomeFragment extends Fragment {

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

        RecyclerView rvTrips = view.findViewById(R.id.rvTrips);
        rvTrips.setLayoutManager(new LinearLayoutManager(requireContext()));
        TextView tvEmpty = view.findViewById(R.id.tvEmptyTrips);

        // Lab 6: los viajes disponibles se leen de Firestore con get() (una vez por apertura de Inicio).
        // Por si el cambio de estado aún no llegó al servidor, se descartan también los finalizados (Room)
        // y el que está en curso (SharedPreferences).
        new DriverTripRepository(requireActivity().getApplication()).getFinishedCodes()
                .observe(getViewLifecycleOwner(), finished ->
                        ViajeFirestore.obtenerDisponibles(viajesFirestore -> {
                            if (!isAdded()) return;
                            List<TaxiService> viajes = availableTrips(viajesFirestore, finished);
                            rvTrips.setAdapter(new TripAdapter(viajes, requireContext(), this::acceptTrip));
                            tvEmpty.setVisibility(viajes.isEmpty() ? View.VISIBLE : View.GONE);
                        }));
    }

    private List<TaxiService> availableTrips(List<TaxiService> fromFirestore, List<String> finishedCodes) {
        String active = DriverPreferences.getTripValue(requireContext(), DriverPreferences.KEY_TRIP_CODE);
        List<TaxiService> result = new ArrayList<>();
        for (TaxiService t : fromFirestore) {
            if (!finishedCodes.contains(t.getCode()) && !t.getCode().equals(active)) {
                result.add(t);
            }
        }
        return result;
    }

    private void acceptTrip(TaxiService trip) {
        if (DriverPreferences.hasActiveTrip(requireContext())) {
            // Antes se sobrescribía el viaje en curso aunque el pasajero ya estuviera a bordo
            new AlertDialog.Builder(requireContext())
                    .setTitle("Ya tienes un viaje en curso")
                    .setMessage("Finaliza el viaje actual antes de aceptar otro.")
                    .setPositiveButton("Ver viaje en curso", (d, w) -> openActiveTripTab())
                    .setNegativeButton("Cerrar", null)
                    .show();
            return;
        }
        DriverPreferences.saveActiveTrip(requireContext(), trip.getCode(), trip.getGuestName(),
                trip.getHotel().getName(), trip.getAirport().getName());
        ViajeFirestore.actualizarEstado(trip.getCode(), TaxiService.ASIGNADO); // ya no aparece como disponible
        DriverNotifications.cancelNewTrip(requireContext());
        Toast.makeText(requireContext(), "Viaje asignado", Toast.LENGTH_SHORT).show();
        openActiveTripTab();
    }

    /** Se cambia de pestaña (sin argumentos): el viaje en curso vive en SharedPreferences. */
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
