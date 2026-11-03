package com.example.hotelgo.driver.fragments;

import android.content.ActivityNotFoundException;
import android.content.Context;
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
import com.example.hotelgo.firestore.ViajeFirestore;
import com.example.hotelgo.model.TaxiService;
import com.example.hotelgo.data.DriverTripRepository;
import com.example.hotelgo.data.local.DriverPreferences;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.example.hotelgo.data.local.DriverTripEntity;
import com.example.hotelgo.driver.DriverNotifications;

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

    public static final String ARG_CODE = "code";
    public static final String ARG_GUEST = "guest";
    public static final String ARG_ORIGIN = "origin";
    public static final String ARG_DESTINATION = "destination";

    private static final double TRIP_AMOUNT = 45;

    private enum TripState { EN_CAMINO, EN_TRASLADO }

    private TripState state = TripState.EN_CAMINO;

    private String tripCode;
    private String origin;
    private String destination;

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

        Context context = requireContext();
        Bundle args = getArguments();
        if (args != null && args.containsKey(ARG_CODE)
                && !args.getString(ARG_CODE).equals(DriverPreferences.getTripValue(context, DriverPreferences.KEY_TRIP_CODE))) {
            DriverPreferences.saveActiveTrip(context, args.getString(ARG_CODE), args.getString(ARG_GUEST),
                    args.getString(ARG_ORIGIN), args.getString(ARG_DESTINATION));
        }

        TextView tvPassengerName = view.findViewById(R.id.tvPassengerName);
        TextView tvTripStatus = view.findViewById(R.id.tvTripStatus);
        TextView tvEtaPill = view.findViewById(R.id.tvEtaPill);
        TextView btnTripAction = view.findViewById(R.id.btnTripAction);

        if (!DriverPreferences.hasActiveTrip(context)) {
            tvPassengerName.setText("Sin viaje en curso");
            tvTripStatus.setText("Acepta un viaje en Inicio");
            view.findViewById(R.id.llRoute).setVisibility(View.GONE);
            view.findViewById(R.id.btnCall).setVisibility(View.GONE);
            tvEtaPill.setVisibility(View.GONE);
            btnTripAction.setText("Ver viajes disponibles");
            btnTripAction.setOnClickListener(v -> goToHomeTab());
            return;
        }

        tripCode = DriverPreferences.getTripValue(context, DriverPreferences.KEY_TRIP_CODE);
        origin = DriverPreferences.getTripValue(context, DriverPreferences.KEY_TRIP_ORIGIN);
        destination = DriverPreferences.getTripValue(context, DriverPreferences.KEY_TRIP_DESTINATION);
        tvPassengerName.setText(DriverPreferences.getTripValue(context, DriverPreferences.KEY_TRIP_GUEST));
        ((TextView) view.findViewById(R.id.tvPickup)).setText(origin);
        ((TextView) view.findViewById(R.id.tvDropoff)).setText(destination);

        if (DriverPreferences.get(context, DriverPreferences.KEY_TRIP_ON_BOARD, false)) {
            showOnBoard(tvTripStatus, tvEtaPill, btnTripAction);
        }

        view.findViewById(R.id.btnCall).setOnClickListener(v ->
                Toast.makeText(requireContext(), "Llamando al pasajero…", Toast.LENGTH_SHORT).show());

        view.findViewById(R.id.mapPlaceholder).setOnClickListener(v -> openInGoogleMaps());

        btnTripAction.setOnClickListener(v -> {
            if (state == TripState.EN_CAMINO) {
                DriverPreferences.set(requireContext(), DriverPreferences.KEY_TRIP_ON_BOARD, true);
                showOnBoard(tvTripStatus, tvEtaPill, btnTripAction);
                Toast.makeText(requireContext(), "Pasajero a bordo", Toast.LENGTH_SHORT).show();
            } else {
                confirmFinishTrip();
            }
        });
    }

    private void showOnBoard(TextView tvTripStatus, TextView tvEtaPill, TextView btnTripAction) {
        state = TripState.EN_TRASLADO;
        tvTripStatus.setText("En traslado al destino");
        tvEtaPill.setText("En traslado • ~18 min");
        btnTripAction.setText("Finalizar viaje");
    }

    private void goToHomeTab() {
        BottomNavigationView bottomNav = requireActivity().findViewById(R.id.bottomNavDriver);
        bottomNav.setSelectedItemId(R.id.driverHomeFragment);
    }

    private void confirmFinishTrip() {
        new AlertDialog.Builder(requireContext())
                .setTitle("Finalizar viaje")
                .setMessage("Pide al cliente que muestre su código QR para validar la llegada.")
                .setPositiveButton("Simular escaneo ✓", (dialog, which) -> {
                    new DriverTripRepository(requireActivity().getApplication()).insert(new DriverTripEntity(
                            tripCode, origin + " → " + destination, TRIP_AMOUNT, System.currentTimeMillis()));
                    ViajeFirestore.actualizarEstado(tripCode, TaxiService.FINALIZADO); // Lab 6
                    DriverPreferences.clearActiveTrip(requireContext());
                    DriverNotifications.notifyTripFinished(requireContext(), tripCode, TRIP_AMOUNT);
                    Toast.makeText(requireContext(), "Viaje finalizado. ¡Buen trabajo!", Toast.LENGTH_LONG).show();
                    goToHomeTab();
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
