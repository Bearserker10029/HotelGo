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

import com.example.hotelgo.R;
import com.google.android.material.switchmaterial.SwitchMaterial;

public class HomeFragment extends Fragment {

    public HomeFragment() {
        // Required empty public constructor
    }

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

        // Cada <include> representa un pedido de taxi "SOLICITADO" (mock).
        // Tocar "Aceptar" simula la transición SOLICITADO -> ASIGNADO del plan
        // y navega a la pantalla del viaje en curso.
        View.OnClickListener acceptTrip = v -> {
            Toast.makeText(requireContext(), "Viaje asignado", Toast.LENGTH_SHORT).show();
            Navigation.findNavController(view)
                    .navigate(R.id.action_driverHomeFragment_to_driverActiveTripFragment);
        };

        wireAcceptButton(view, R.id.includeTrip1, acceptTrip);
        wireAcceptButton(view, R.id.includeTrip2, acceptTrip);
        wireAcceptButton(view, R.id.includeTrip3, acceptTrip);
    }

    private void wireAcceptButton(View root, int includeId, View.OnClickListener listener) {
        View tripCard = root.findViewById(includeId);
        if (tripCard != null) {
            tripCard.findViewById(R.id.btnAcceptTrip).setOnClickListener(listener);
        }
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
