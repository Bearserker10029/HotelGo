package com.example.hotelgo.client.fragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.RatingBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.hotelgo.R;
import com.example.hotelgo.util.ImageLoader;
import com.example.hotelgo.firestore.CheckoutFirestore;
import com.example.hotelgo.firestore.ResenaDto;
import com.example.hotelgo.data.ReviewRepository;
import com.example.hotelgo.adapter.PriceLineAdapter;
import com.example.hotelgo.data.ProfileRepository;
import com.example.hotelgo.data.HotelRepository;
import com.example.hotelgo.data.PaymentRepository;
import com.example.hotelgo.data.ReservationRepository;
import com.example.hotelgo.data.RoomRepository;
import com.example.hotelgo.data.TaxiRepository;
import com.example.hotelgo.model.Hotel;
import com.example.hotelgo.model.PaymentMethod;
import com.example.hotelgo.model.PendingCheckout;
import com.example.hotelgo.model.PriceLine;
import com.example.hotelgo.model.Reservation;
import com.example.hotelgo.model.Room;
import com.example.hotelgo.util.SeasonPricing;
import com.google.android.material.switchmaterial.SwitchMaterial;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class CheckoutFragment extends Fragment {

    private static final double IGV_RATE = 0.18;
    private static final int MIN_OBSERVATIONS_LENGTH = 10;

    private static final String[] RATING_LABELS = {
            "Toca las estrellas para calificar", "Muy mala", "Mala", "Regular", "Buena", "¡Excelente!"
    };

    /** Foto opcional de la reseña, ya reducida y codificada; null si el cliente no eligió ninguna. */
    private String reviewPhoto;
    private final androidx.activity.result.ActivityResultLauncher<String> pickPhoto = registerForActivityResult(
            new androidx.activity.result.contract.ActivityResultContracts.GetContent(), uri -> {
                if (uri == null) return;
                android.content.Context appContext = requireContext().getApplicationContext();
                new Thread(() -> {
                    try {
                        String encoded = com.example.hotelgo.util.ReviewPhoto.toDataUri(appContext, uri);
                        View root = getView();
                        if (root == null) return;
                        root.post(() -> {
                            reviewPhoto = encoded;
                            ImageView preview = root.findViewById(R.id.imgReviewPhotoPreview);
                            preview.setVisibility(View.VISIBLE);
                            ImageLoader.show(preview, encoded, ImageLoader.MAX_PX_GRANDE);
                            ((TextView) root.findViewById(R.id.btnAddReviewPhoto)).setText("Cambiar foto");
                        });
                    } catch (Exception e) {
                        View root = getView();
                        if (root != null) root.post(() -> Toast.makeText(root.getContext(),
                                "No se pudo usar esa foto", Toast.LENGTH_SHORT).show());
                    }
                }).start();
            });

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                              @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.client_checkout, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        Bundle args = getArguments();
        Reservation reservation = ReservationRepository.findById(
                args != null ? args.getInt(ReservationDetailFragment.ARG_RESERVATION_ID, 0) : 0);
        if (reservation == null) {
            Navigation.findNavController(view).navigateUp(); return;
        }
        Hotel hotel = HotelRepository.findById(reservation.getHotelId());
        Room room = RoomRepository.findById(reservation.getHotelId(), reservation.getRoomId());
        List<PaymentMethod> cards = PaymentRepository.getMethods();
        final double nightlyTotal = RoomRepository.nightlyTotal(reservation.getHotelId(), reservation.getRoomIds());
        final String roomLabel = RoomRepository.labelFor(reservation.getHotelId(), reservation.getRoomIds());
        if (hotel == null || room == null || cards.isEmpty()) {
            Toast.makeText(requireContext(), "Faltan datos de la reserva o del método de pago", Toast.LENGTH_LONG).show();
            Navigation.findNavController(view).navigateUp(); return;
        }

        ImageView photo = view.findViewById(R.id.imgCheckoutHotel);
        ImageLoader.show(photo, hotel.getImageUrl());
        photo.setContentDescription(hotel.getName());
        ((TextView) view.findViewById(R.id.tvCheckoutHotel)).setText(hotel.getName());
        ((TextView) view.findViewById(R.id.tvCheckoutRoom)).setText(roomLabel + " • " + reservation.getGuests());
        int nights = reservation.getNights();
        ((TextView) view.findViewById(R.id.tvCheckoutDates))
                .setText(reservation.getDateRange() + " • " + nights + (nights == 1 ? " noche" : " noches"));

        double stay = nightlyTotal * nights;
        double total = reservation.getTotal();
        double igv = total - total / (1 + IGV_RATE);

        List<PriceLine> lines = new ArrayList<>();
        lines.add(new PriceLine(nights + (nights == 1 ? " noche × " : " noches × ") + money(nightlyTotal), money(stay)));
        double surcharge = 0;
        for (int roomId : reservation.getRoomIds()) {
            Room each = RoomRepository.findAny(reservation.getHotelId(), roomId);
            if (each != null) {
                surcharge += SeasonPricing.surcharge(hotel, each, reservation.getCheckInDate(), reservation.getCheckOutDate());
            }
        }
        if (surcharge > 0.005) {
            lines.add(new PriceLine("Temporada: " + SeasonPricing.label(hotel, reservation.getCheckInDate(),
                    reservation.getCheckOutDate()), money(surcharge)));
        }
        for (String service : reservation.getAdditionalServices()) lines.add(new PriceLine(service, "Incluido en la reserva"));
        lines.add(new PriceLine("IGV (18%)", money(igv)));
        RecyclerView rvLines = view.findViewById(R.id.rvCheckoutLines);
        rvLines.setLayoutManager(new LinearLayoutManager(requireContext()));
        rvLines.setAdapter(new PriceLineAdapter(lines));
        ((TextView) view.findViewById(R.id.tvCheckoutTotal)).setText(money(total));

        PaymentMethod card = PaymentRepository.getMethods().get(0);
        ((TextView) view.findViewById(R.id.tvCheckoutPayment)).setText(
                "El hotel realizará el cobro a tu " + card.getName() + " " + card.getLastDigits()
                        + " y te enviaremos una notificación. Cualquier cargo adicional se detallará con su motivo.");

        RatingBar ratingStay = view.findViewById(R.id.ratingStay);
        TextView tvRatingLabel = view.findViewById(R.id.tvRatingLabel);
        ratingStay.setOnRatingBarChangeListener((bar, rating, fromUser) -> {
            tvRatingLabel.setText(RATING_LABELS[Math.round(rating)]);
            tvRatingLabel.setTextColor(ContextCompat.getColor(requireContext(),
                    rating > 0 ? R.color.hg_gold_dark : R.color.hg_gray));
        });

        SwitchMaterial switchTaxi = view.findViewById(R.id.switchTaxi);
        bindTaxiBenefit(view, switchTaxi, hotel, total);

        view.findViewById(R.id.btnBack).setOnClickListener(v ->
                Navigation.findNavController(v).navigateUp());

        EditText etObservations = view.findViewById(R.id.etObservations);
        view.findViewById(R.id.btnAddReviewPhoto).setOnClickListener(v -> pickPhoto.launch("image/*"));
        view.findViewById(R.id.btnFinishCheckout).setOnClickListener(v -> {
            // La calificación y las observaciones son opcionales; si escribe un comentario, que tenga sentido
            String observaciones = etObservations.getText().toString().trim();
            if (!observaciones.isEmpty() && observaciones.length() < MIN_OBSERVATIONS_LENGTH) {
                etObservations.setError("Cuéntanos un poco más (mínimo " + MIN_OBSERVATIONS_LENGTH
                        + " caracteres) o déjalo vacío");
                return;
            }
            final int calificacion = Math.round(ratingStay.getRating());

            ReservationRepository.complete(reservation.getId());
            Toast.makeText(requireContext(), calificacion > 0
                    ? "Checkout realizado. ¡Gracias por tu valoración!" : "Checkout realizado. ¡Gracias por tu estadía!",
                    Toast.LENGTH_SHORT).show();
            // El hotel recibe la alerta de checkout y es quien realiza el cobro (el cliente recibe la notificación)
            PendingCheckout checkout = new PendingCheckout(0, ProfileRepository.fullName(requireContext(),
                    ProfileRepository.ROLE_CLIENT), roomLabel, reservation.getCode(), total,
                    card.getName() + " " + card.getLastDigits(), true, calificacion, observaciones);
            // Lab 6: el checkout va a Firestore con el hotel; solo el admin de ESE hotel lo recibe (en su celular)
            CheckoutFirestore.crearDesdeCliente(checkout, hotel.getId(), hotel.getName());
            // La reseña (con foto opcional) queda en el hotel para que otros clientes la vean y el hotel responda
            // Solo se publica reseña si el cliente calificó (sin estrellas no hay valoración que mostrar)
            if (calificacion > 0) {
                ResenaDto resena = new ResenaDto();
                resena.setCodigo(reservation.getCode());
                resena.setHotelId(hotel.getId());
                resena.setAutor(ProfileRepository.fullName(requireContext(), ProfileRepository.ROLE_CLIENT));
                resena.setCalificacion(calificacion);
                resena.setComentario(observaciones);
                resena.setEstancia(nights + (nights == 1 ? " noche • " : " noches • ") + roomLabel);
                resena.setFoto(reviewPhoto);
                ReviewRepository.guardar(resena);
            }
            if (switchTaxi.isChecked()) {
                Bundle taxiArgs = new Bundle();
                taxiArgs.putInt(HotelDetailFragment.ARG_HOTEL_ID, hotel.getId());
                // El taxi se pide para ESTA reserva: la API recibe el mismo código HG que ven hotel y cliente
                taxiArgs.putString(RequestTaxiFragment.ARG_RESERVATION_CODE, reservation.getCode());
                Navigation.findNavController(v).navigate(R.id.action_checkoutFragment_to_requestTaxiFragment, taxiArgs);
            } else {
                Navigation.findNavController(v).navigate(R.id.action_checkoutFragment_to_reservationsFragment);
            }
        });
    }

    private void bindTaxiBenefit(View view, SwitchMaterial switchTaxi, Hotel hotel, double total) {
        double minAmount = TaxiRepository.getMinAmount(hotel.getId());
        TextView subtitle = view.findViewById(R.id.tvTaxiBenefitSubtitle);

        if (total >= minAmount) {
            subtitle.setText("Tu reserva superó el monto mínimo de " + money(minAmount) + ". Es opcional.");
            view.findViewById(R.id.cardTaxiBenefit).setOnClickListener(v -> switchTaxi.toggle());
        } else {
            subtitle.setText("Disponible en reservas desde " + money(minAmount));
            switchTaxi.setEnabled(false);
            switchTaxi.setChecked(false);
            view.findViewById(R.id.cardTaxiBenefit).setBackgroundResource(R.drawable.bg_input_box);
            ((ImageView) view.findViewById(R.id.imgTaxiBenefit))
                    .setColorFilter(ContextCompat.getColor(requireContext(), R.color.hg_gray));
        }
    }

    private static String money(double amount) {
        return String.format(Locale.US, "S/ %,.2f", amount);
    }
}
