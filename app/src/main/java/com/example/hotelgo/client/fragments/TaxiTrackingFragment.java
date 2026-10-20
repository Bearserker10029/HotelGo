package com.example.hotelgo.client.fragments;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.NavController;
import androidx.navigation.fragment.NavHostFragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.hotelgo.R;
import com.example.hotelgo.adapter.TaxiStepAdapter;
import com.example.hotelgo.client.viewmodel.ClientTaxiViewModel;
import com.example.hotelgo.map.MapConfig;
import com.example.hotelgo.map.HotelMap;
import com.example.hotelgo.map.TaxiMapController;
import com.example.hotelgo.model.TaxiService;
import com.example.hotelgo.model.TaxiStep;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Seguimiento del taxi: estado del servicio, datos del taxista y su ubicación. */
public class TaxiTrackingFragment extends Fragment {

    private static final String[] STEP_DESCRIPTIONS = {
            "Pedido enviado al servicio de taxis",
            "Un taxista aceptó tu pedido",
            "El taxista va hacia tu hotel",
            "En ruta al aeropuerto",
            "El taxista validó tu código QR"
    };

    private TaxiStepAdapter stepAdapter;
    private HotelMap hotelMap;
    private TaxiMapController taxiMap;
    private TaxiService lastService;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                              @Nullable Bundle savedInstanceState) {
        MapConfig.init(requireContext()); // MapView exige MapLibre inicializado ANTES de inflar el layout
        return inflater.inflate(R.layout.client_taxi_tracking, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        NavController nav = NavHostFragment.findNavController(this);
        setupSteps(view);

        // Mapa del recorrido (MapLibre). Hasta que llegue la API REST, la posición del taxi es simulada
        HotelMap.attach(view.findViewById(R.id.mapView), getViewLifecycleOwner(), savedInstanceState, map -> {
            hotelMap = map;
            syncMap();
        });

        view.findViewById(R.id.btnBack).setOnClickListener(v -> nav.navigateUp());
        view.findViewById(R.id.btnShowQr).setOnClickListener(v ->
                nav.navigate(R.id.action_taxiTrackingFragment_to_taxiQrFragment));

        ClientTaxiViewModel viewModel = new ViewModelProvider(requireActivity()).get(ClientTaxiViewModel.class);
        viewModel.getService().observe(getViewLifecycleOwner(), service -> {
            if (service == null) {
                Toast.makeText(requireContext(), "No tienes un servicio de taxi activo", Toast.LENGTH_SHORT).show();
                nav.navigateUp();
                return;
            }
            bind(view, service);
            if (TaxiService.FINALIZADO.equals(service.getStatus())
                    && nav.getCurrentDestination() != null
                    && nav.getCurrentDestination().getId() == R.id.taxiTrackingFragment) {
                nav.navigate(R.id.action_taxiTrackingFragment_to_rateDriverFragment);
            }
        });
    }

    private void setupSteps(View view) {
        List<TaxiStep> steps = new ArrayList<>();
        for (int i = 0; i < TaxiService.STATES.length; i++) {
            steps.add(new TaxiStep(TaxiService.STATES[i], STEP_DESCRIPTIONS[i]));
        }
        stepAdapter = new TaxiStepAdapter(steps);
        RecyclerView rvSteps = view.findViewById(R.id.rvSteps);
        rvSteps.setLayoutManager(new LinearLayoutManager(requireContext()));
        rvSteps.setAdapter(stepAdapter);
    }

    /** Dibuja o reubica el taxi cuando ya hay mapa y servicio (llegan en orden indeterminado). */
    private void syncMap() {
        if (hotelMap == null || lastService == null) return;
        if (taxiMap == null) {
            taxiMap = new TaxiMapController(requireContext(), hotelMap, lastService.getHotel(), lastService.getAirport());
        }
        taxiMap.update(lastService.getStatus(), lastService.hasDriver());
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (taxiMap != null) taxiMap.stop();
        taxiMap = null;
        hotelMap = null;
    }

    private void bind(View view, TaxiService service) {
        lastService = service;
        syncMap();
        ((TextView) view.findViewById(R.id.tvServiceCode)).setText("Servicio " + service.getCode());
        ((TextView) view.findViewById(R.id.tvRoute)).setText(service.getHotel().getName() + " → "
                + service.getAirport().getName() + " (" + service.getAirport().getCode() + ")");

        stepAdapter.setProgress(service.getStep(), TaxiService.FINALIZADO.equals(service.getStatus()));

        ((TextView) view.findViewById(R.id.tvEta)).setText(etaText(service));

        boolean hasDriver = service.hasDriver();
        view.findViewById(R.id.layoutSearching).setVisibility(hasDriver ? View.GONE : View.VISIBLE);
        view.findViewById(R.id.layoutDriver).setVisibility(hasDriver ? View.VISIBLE : View.GONE);
        if (!hasDriver) return;

        ImageView photo = view.findViewById(R.id.imgDriver);
        photo.setImageResource(service.getDriverPhotoRes());
        photo.setContentDescription(service.getDriverName());
        ((TextView) view.findViewById(R.id.tvDriverName)).setText(service.getDriverName());
        ((TextView) view.findViewById(R.id.tvDriverRating))
                .setText(String.format(Locale.US, "%.1f", service.getDriverRating()));
        ((TextView) view.findViewById(R.id.tvDriverVehicle)).setText(service.getVehicle());
        ((TextView) view.findViewById(R.id.tvDriverPlate)).setText(service.getPlate());

        view.findViewById(R.id.btnCallDriver).setOnClickListener(v ->
                startActivity(new Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + service.getDriverPhone()))));
    }

    private static String etaText(TaxiService service) {
        switch (service.getStatus()) {
            case TaxiService.ASIGNADO:
            case TaxiService.EN_CAMINO:
                return "Llega a tu hotel en " + service.getEtaMinutes() + " min";
            case TaxiService.EN_TRASLADO:
                return "Llegada al aeropuerto en " + service.getEtaMinutes() + " min";
            case TaxiService.FINALIZADO:
                return "Servicio finalizado";
            default:
                return "Buscando taxista…";
        }
    }

}
