package com.example.hotelgo.client.fragments;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.NavController;
import androidx.navigation.fragment.NavHostFragment;

import com.example.hotelgo.R;
import com.example.hotelgo.client.viewmodel.ClientTaxiViewModel;
import com.example.hotelgo.model.TaxiService;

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

    private View[] stepViews;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                              @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.client_taxi_tracking, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        NavController nav = NavHostFragment.findNavController(this);
        inflateSteps(view);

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

    private void inflateSteps(View view) {
        LinearLayout container = view.findViewById(R.id.layoutSteps);
        LayoutInflater inflater = LayoutInflater.from(requireContext());
        stepViews = new View[TaxiService.STATES.length];
        for (int i = 0; i < stepViews.length; i++) {
            View step = inflater.inflate(R.layout.item_taxi_step, container, false);
            ((TextView) step.findViewById(R.id.stepTitle)).setText(TaxiService.STATES[i]);
            ((TextView) step.findViewById(R.id.stepSubtitle)).setText(STEP_DESCRIPTIONS[i]);
            if (i == stepViews.length - 1) step.findViewById(R.id.stepLine).setVisibility(View.INVISIBLE);
            container.addView(step);
            stepViews[i] = step;
        }
    }

    private void bind(View view, TaxiService service) {
        ((TextView) view.findViewById(R.id.tvServiceCode)).setText("Servicio " + service.getCode());
        ((TextView) view.findViewById(R.id.tvRoute)).setText(service.getHotel().getName() + " → "
                + service.getAirport().getName() + " (" + service.getAirport().getCode() + ")");

        int current = service.getStep();
        for (int i = 0; i < stepViews.length; i++) {
            View step = stepViews[i];
            TextView title = step.findViewById(R.id.stepTitle);
            if (i < current) {
                step.findViewById(R.id.stepDot).setBackgroundResource(R.drawable.bg_step_dot_done);
                title.setTextColor(color(R.color.hg_ink));
            } else if (i == current) {
                step.findViewById(R.id.stepDot).setBackgroundResource(TaxiService.FINALIZADO.equals(service.getStatus())
                        ? R.drawable.bg_step_dot_done : R.drawable.bg_step_dot_current);
                title.setTextColor(color(R.color.hg_gold_dark));
            } else {
                step.findViewById(R.id.stepDot).setBackgroundResource(R.drawable.bg_step_dot_pending);
                title.setTextColor(color(R.color.hg_gray));
            }
            step.findViewById(R.id.stepLine).setBackgroundColor(color(i < current ? R.color.hg_gold : R.color.hg_border));
        }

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

    private int color(int res) {
        return ContextCompat.getColor(requireContext(), res);
    }
}
