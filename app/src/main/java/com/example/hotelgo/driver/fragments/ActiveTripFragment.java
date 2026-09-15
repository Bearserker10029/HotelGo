package com.example.hotelgo.driver.fragments;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;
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
import androidx.navigation.Navigation;

import com.example.hotelgo.R;

/**
 * Pantalla de viaje en curso del taxista. Mapea los estados de servicio del
 * plan de proyecto (SOLICITADO -> ASIGNADO -> EN CAMINO -> EN TRASLADO ->
 * FINALIZADO) sobre el único botón de acción del diseño:
 *
 *   - Al entrar aquí el pedido ya fue ASIGNADO (se aceptó en HomeFragment).
 *   - EN_CAMINO: el taxista va rumbo al punto de recojo.
 *   - "Llegué al punto de recojo"  -> pasa a EN_TRASLADO (pasajero a bordo).
 *   - "Finalizar viaje"            -> pide validar el QR del cliente y,
 *                                      al confirmarlo, pasa a FINALIZADO.
 *
 * El escaneo real de QR (cámara + ML Kit) queda pendiente; por ahora se
 * simula con un diálogo de confirmación.
 */
public class ActiveTripFragment extends Fragment {

    private enum TripState { EN_CAMINO, EN_TRASLADO }

    private TripState state = TripState.EN_CAMINO;

    private static final String PICKUP_LAT = "-13.5357";
    private static final String PICKUP_LNG = "-71.9388";
    private static final String PICKUP_NAME = "Aeropuerto Alejandro Velasco Astete";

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

        view.findViewById(R.id.btnCall).setOnClickListener(v ->
                Toast.makeText(requireContext(), "Llamando al pasajero…", Toast.LENGTH_SHORT).show());

        view.findViewById(R.id.mapPlaceholder).setOnClickListener(v -> openInGoogleMaps());

        TextView tvTripStatus = view.findViewById(R.id.tvTripStatus);
        TextView tvEtaPill = view.findViewById(R.id.tvEtaPill);
        TextView btnTripAction = view.findViewById(R.id.btnTripAction);

        btnTripAction.setOnClickListener(v -> {
            if (state == TripState.EN_CAMINO) {
                state = TripState.EN_TRASLADO;
                tvTripStatus.setText("En traslado al destino");
                tvEtaPill.setText("En traslado • ~18 min");
                btnTripAction.setText("Finalizar viaje");
                Toast.makeText(requireContext(), "Pasajero a bordo", Toast.LENGTH_SHORT).show();
            } else {
                confirmFinishTrip(view);
            }
        });
    }

    private void confirmFinishTrip(View view) {
        new AlertDialog.Builder(requireContext())
                .setTitle("Finalizar viaje")
                .setMessage("Pide al cliente que muestre su código QR para validar la llegada.")
                .setPositiveButton("Simular escaneo ✓", (dialog, which) -> {
                    Toast.makeText(requireContext(), "Viaje finalizado. ¡Buen trabajo!", Toast.LENGTH_LONG).show();
                    Navigation.findNavController(view).navigateUp();
                })
                .setNegativeButton("Cancelar", null)
                .show();
    }

    private void openInGoogleMaps() {
        Uri uri = Uri.parse("geo:" + PICKUP_LAT + "," + PICKUP_LNG
                + "?q=" + PICKUP_LAT + "," + PICKUP_LNG + "(" + Uri.encode(PICKUP_NAME) + ")");
        Intent intent = new Intent(Intent.ACTION_VIEW, uri);
        try {
            startActivity(intent);
        } catch (ActivityNotFoundException e) {
            Uri webUri = Uri.parse("https://www.google.com/maps/search/?api=1&query=" + PICKUP_LAT + "," + PICKUP_LNG);
            startActivity(new Intent(Intent.ACTION_VIEW, webUri));
        }
    }

}
