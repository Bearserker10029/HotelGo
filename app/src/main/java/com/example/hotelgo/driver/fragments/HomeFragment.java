package com.example.hotelgo.driver.fragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.hotelgo.R;
import com.example.hotelgo.adapter.TripAdapter;
import com.example.hotelgo.data.local.DriverPreferences;
import com.example.hotelgo.driver.NewTripWorker;
import com.example.hotelgo.model.TaxiService;
import com.google.android.material.switchmaterial.SwitchMaterial;

import java.util.Arrays;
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

        List<TaxiService> viajes = com.example.hotelgo.data.TaxiRepository.getHotelServices();

        RecyclerView rvTrips = view.findViewById(R.id.rvTrips);
        rvTrips.setLayoutManager(new LinearLayoutManager(requireContext()));
        rvTrips.setAdapter(new TripAdapter(viajes, requireContext(), trip -> {
            Toast.makeText(requireContext(), "Viaje asignado", Toast.LENGTH_SHORT).show();
            Bundle args = new Bundle();
            args.putString(ActiveTripFragment.ARG_CODE, trip.getCode());
            args.putString(ActiveTripFragment.ARG_GUEST, trip.getGuestName());
            args.putString(ActiveTripFragment.ARG_ORIGIN, trip.getHotel().getName());
            args.putString(ActiveTripFragment.ARG_DESTINATION, trip.getAirport().getName());
            Navigation.findNavController(view)
                    .navigate(R.id.action_driverHomeFragment_to_driverActiveTripFragment, args);
        }));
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
            } else {
                NewTripWorker.cancel(requireContext());
            }
            Toast.makeText(requireContext(),
                    isChecked ? "Ahora recibirás pedidos de taxi" : "Dejaste de recibir pedidos",
                    Toast.LENGTH_SHORT).show();
        });
    }

    private void renderOnline(boolean online, View dot, TextView tvStatus) {
        dot.setBackgroundResource(online ? R.drawable.bg_dot_green : R.drawable.bg_dot_gray);
        tvStatus.setText(online ? "Estás en línea" : "Estás desconectado");
    }
}
