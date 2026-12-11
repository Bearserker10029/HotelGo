package com.example.hotelgo.client.fragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.RatingBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.NavController;
import androidx.navigation.fragment.NavHostFragment;

import com.example.hotelgo.R;
import com.example.hotelgo.util.ImageLoader;
import com.example.hotelgo.client.viewmodel.ClientTaxiViewModel;
import com.example.hotelgo.model.TaxiService;

/** Calificación del taxista al finalizar el servicio; alimenta su valoración promedio en la API. */
public class RateDriverFragment extends Fragment {

    private static final String[] RATING_LABELS = {
            "Toca las estrellas para calificar", "Muy malo", "Malo", "Regular", "Bueno", "¡Excelente!"
    };

    private ClientTaxiViewModel viewModel;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                              @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.client_rate_driver, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        NavController nav = NavHostFragment.findNavController(this);
        viewModel = new ViewModelProvider(requireActivity()).get(ClientTaxiViewModel.class);

        TaxiService service = viewModel.getService().getValue();
        if (service != null && service.hasDriver()) {
            // El nombre completo: tomar solo la primera palabra dejaba "¿Cómo fue tu viaje con El?" para "El carry cueva"
            String driverName = service.getDriverName();
            ((TextView) view.findViewById(R.id.tvArrived)).setText("Llegaste a " + service.getAirport().getName());
            ImageView photo = view.findViewById(R.id.imgRateDriver);
            if (service.getDriverPhotoRes() != 0) {
                photo.setImageResource(service.getDriverPhotoRes());
            } else {
                ImageLoader.load(photo, service.getDriverPhotoUrl(), R.drawable.ic_person);
            }
            photo.setContentDescription(service.getDriverName());
            ((TextView) view.findViewById(R.id.tvRateDriverName)).setText(service.getDriverName());
            ((TextView) view.findViewById(R.id.tvRateVehicle)).setText(service.getVehicle() + " • " + service.getPlate());
            ((TextView) view.findViewById(R.id.tvRateQuestion)).setText("¿Cómo fue tu viaje con " + driverName + "?");
        }

        RatingBar ratingDriver = view.findViewById(R.id.ratingDriver);
        TextView tvLabel = view.findViewById(R.id.tvDriverRatingLabel);
        ratingDriver.setOnRatingBarChangeListener((bar, rating, fromUser) -> {
            tvLabel.setText(RATING_LABELS[Math.round(rating)]);
            tvLabel.setTextColor(ContextCompat.getColor(requireContext(),
                    rating > 0 ? R.color.hg_gold_dark : R.color.hg_gray));
        });

        view.findViewById(R.id.btnSendRating).setOnClickListener(v -> {
            if (ratingDriver.getRating() < 1) {
                Toast.makeText(requireContext(), "Selecciona al menos una estrella", Toast.LENGTH_SHORT).show();
                return;
            }
            // El servidor responde en segundo plano; el ViewModel muestra el resultado aunque esta pantalla ya se haya cerrado
            String comment = ((android.widget.EditText) view.findViewById(R.id.etDriverComment)).getText().toString().trim();
            viewModel.rateDriver(Math.round(ratingDriver.getRating()), comment.isEmpty() ? null : comment);
            finish(nav);
        });
        view.findViewById(R.id.btnSkipRating).setOnClickListener(v -> finish(nav));

        // El servicio ya terminó: volver atrás no debe regresar al seguimiento
        requireActivity().getOnBackPressedDispatcher().addCallback(getViewLifecycleOwner(),
                new OnBackPressedCallback(true) {
                    @Override
                    public void handleOnBackPressed() {
                        finish(nav);
                    }
                });
    }

    private void finish(NavController nav) {
        viewModel.clear();
        nav.navigate(R.id.action_rateDriverFragment_to_reservationsFragment);
    }
}
