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
import com.example.hotelgo.model.Trip;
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

        List<Trip> viajes = Arrays.asList(
                new Trip("Rodrigo Huamán", "#HG-001", "Aeropuerto Jorge Chávez", "Miraflores", "S/ 45", "12 km", "25 min"),
                new Trip("Carmen Solís", "#HG-002", "San Isidro", "Barranco", "S/ 32", "8 km", "18 min"),
                new Trip("Luis Torres", "#HG-003", "Miraflores", "Aeropuerto", "S/ 50", "14 km", "30 min"),
                new Trip("Ana Vargas", "#HG-004", "La Molina", "San Borja", "S/ 28", "7 km", "15 min")
        );

        RecyclerView rvTrips = view.findViewById(R.id.rvTrips);
        rvTrips.setLayoutManager(new LinearLayoutManager(requireContext()));
        rvTrips.setAdapter(new TripAdapter(viajes, requireContext(), trip -> {
            Toast.makeText(requireContext(), "Viaje asignado", Toast.LENGTH_SHORT).show();
            Navigation.findNavController(view)
                    .navigate(R.id.action_driverHomeFragment_to_driverActiveTripFragment);
        }));
    }

    private void setupOnlineSwitch(View view) {
        SwitchMaterial switchOnline = view.findViewById(R.id.switchOnline);
        View dot = view.findViewById(R.id.dotOnlineStatus);
        TextView tvStatus = view.findViewById(R.id.tvOnlineStatus);

        switchOnline.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (isChecked) {
                dot.setBackgroundResource(R.drawable.bg_dot_green);
                tvStatus.setText("Estás en línea");
            } else {
                dot.setBackgroundResource(R.drawable.bg_dot_gray);
                tvStatus.setText("Estás desconectado");
            }
            Toast.makeText(requireContext(),
                    isChecked ? "Ahora recibirás pedidos de taxi" : "Dejaste de recibir pedidos",
                    Toast.LENGTH_SHORT).show();
        });
    }
}
