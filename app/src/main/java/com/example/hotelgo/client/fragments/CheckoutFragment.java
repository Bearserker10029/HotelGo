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
import com.example.hotelgo.data.Traslado;
import com.example.hotelgo.util.ImageLoader;
import com.example.hotelgo.firestore.CheckoutFirestore;
import com.example.hotelgo.firestore.ResenaDto;
import com.example.hotelgo.data.ReviewRepository;
import com.example.hotelgo.adapter.PriceLineAdapter;
import com.example.hotelgo.data.ProfileRepository;
import com.example.hotelgo.data.HotelRepository;
import com.example.hotelgo.data.PaymentRepository;
import com.example.hotelgo.data.ReservationRepository;
import com.example.hotelgo.data.HotelServiceRepository;
import com.example.hotelgo.data.RoomRepository;
import com.example.hotelgo.model.Hotel;
import com.example.hotelgo.model.HotelService;
import com.example.hotelgo.model.PaymentMethod;
import com.example.hotelgo.model.PendingCheckout;
import com.example.hotelgo.model.PriceLine;
import com.example.hotelgo.model.Reservation;
import com.example.hotelgo.model.Room;
import com.example.hotelgo.util.SeasonPricing;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.Locale;

public class CheckoutFragment extends Fragment {

    private static final double IGV_RATE = 0.18;
    private static final int MIN_OBSERVATIONS_LENGTH = 10;

    private static final String[] RATING_LABELS = {
            "Toca las estrellas para calificar", "Muy mala", "Mala", "Regular", "Buena", "¡Excelente!"
    };

    /** Foto opcional de la reseña, ya reducida y codificada; null si el cliente no eligió ninguna. */
    private String reviewPhoto;
    /** La misma foto como archivo del celular, para subirla a S3 al terminar el checkout. */
    private android.net.Uri reviewPhotoUri;
    private final androidx.activity.result.ActivityResultLauncher<String> pickPhoto = registerForActivityResult(
            new androidx.activity.result.contract.ActivityResultContracts.GetContent(), uri -> {
                if (uri == null) return;
                reviewPhotoUri = uri;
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
        if (!reservation.canCheckout()) {
            // Reserva ya completada/cancelada, o todavía sin check-in en recepción: no se repite el checkout
            Toast.makeText(requireContext(), "Esta reserva ya no puede hacer checkout.", Toast.LENGTH_LONG).show();
            Navigation.findNavController(view).navigateUp();
            return;
        }
        Hotel hotel = HotelRepository.findById(reservation.getHotelId());
        Room room = RoomRepository.findById(reservation.getHotelId(), reservation.getRoomId());
        List<PaymentMethod> cards = PaymentRepository.getMethods();
        final double nightlyTotal = RoomRepository.nightlyTotal(reservation.getHotelId(), reservation.getRoomIds());
        final String roomLabel = RoomRepository.labelFor(reservation.getHotelId(), reservation.getRoomIds());
        if (hotel == null || room == null) {
            Toast.makeText(requireContext(), "Faltan datos de la reserva", Toast.LENGTH_LONG).show();
            Navigation.findNavController(view).navigateUp(); return;
        }
        if (cards.isEmpty()) {
            // Sin tarjeta no hay con qué cobrar el checkout: se explica y se deja agregar una aquí mismo,
            // en vez de devolver al usuario con un aviso que desaparece
            new androidx.appcompat.app.AlertDialog.Builder(requireContext())
                    .setTitle("Necesitas una tarjeta")
                    .setMessage("El hotel cobra el checkout a tu tarjeta. Agrega una para continuar.")
                    .setCancelable(false)
                    .setPositiveButton("Agregar tarjeta", (d, w) ->
                            com.example.hotelgo.client.AddCardDialog.show(requireContext(),
                                    method -> onViewCreated(view, savedInstanceState)))
                    .setNegativeButton("Cancelar", (d, w) -> Navigation.findNavController(view).navigateUp())
                    .show();
            return;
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

        // El traslado ya no se elige con un interruptor: se pregunta al confirmar el checkout
        view.findViewById(R.id.cardTaxiBenefit).setVisibility(View.GONE);

        view.findViewById(R.id.btnBack).setOnClickListener(v ->
                Navigation.findNavController(v).navigateUp());

        EditText etObservations = view.findViewById(R.id.etObservations);
        View btnFinish = view.findViewById(R.id.btnFinishCheckout);
        view.findViewById(R.id.btnAddReviewPhoto).setOnClickListener(v -> pickPhoto.launch("image/*"));
        btnFinish.setOnClickListener(v -> {
            // La calificación (1 a 5) y una observación con sentido son obligatorias antes de completar el checkout
            int calificacion = Math.round(ratingStay.getRating());
            String observaciones = etObservations.getText().toString().trim();
            if (calificacion <= 0) {
                tvRatingLabel.setText("Toca las estrellas para calificar tu estadía");
                tvRatingLabel.setTextColor(ContextCompat.getColor(requireContext(), R.color.hg_red));
                return;
            }
            if (observaciones.length() < MIN_OBSERVATIONS_LENGTH) {
                etObservations.setError("Cuéntanos tu estadía (mínimo " + MIN_OBSERVATIONS_LENGTH + " caracteres)");
                return;
            }

            HotelService transfer = HotelServiceRepository.transferForHotel(hotel.getId(), false);
            boolean alreadyRequested = Traslado.cobrado(reservation.getAdditionalServices(), false) != null
                    || reservation.getCode().equals(
                            com.example.hotelgo.data.ClientTaxiPreferences.getReservationCode(requireContext()));
            double fee = Traslado.costo(transfer, reservation.getTotal(), hotel.getTaxiMinAmount());
            Consumer<Boolean> submit = wantsTaxi -> {
                // Se deshabilita de inmediato: un doble toque no debe crear el checkout dos veces
                btnFinish.setEnabled(false);
                Runnable send = () -> sendCheckout(v, reservation, hotel, roomLabel, card, nights, calificacion,
                        observaciones, btnFinish, wantsTaxi);
                if (!wantsTaxi || fee <= 0) {
                    send.run();
                    return;
                }
                // Traslado pagado: entra en la cuenta ANTES de cerrar la estadía; después ya no se puede cobrar
                ReservationRepository.addService(reservation.getId(), 0, Traslado.linea(false, fee), fee,
                        new ReservationRepository.OnServiceAdded() {
                            @Override public void onListo() { if (isAdded()) send.run(); }

                            @Override public void onError(Exception e) {
                                if (!isAdded()) return;
                                btnFinish.setEnabled(true);
                                Toast.makeText(requireContext(), "No se pudo sumar el traslado. Revisa tu conexión "
                                        + "e inténtalo de nuevo.", Toast.LENGTH_LONG).show();
                            }
                        });
            };
            if (fee == Traslado.NO_DISPONIBLE || alreadyRequested) {
                submit.accept(false);
                return;
            }
            new androidx.appcompat.app.AlertDialog.Builder(requireContext())
                    .setTitle("¿Necesitas transporte al aeropuerto?")
                    .setMessage(fee > 0
                            ? "Cuesta " + money(fee) + " y se suma a tu checkout. Después podrás pedir el taxi."
                            : "Es gratis con tu reserva. Después del checkout podrás pedir el taxi.")
                    .setPositiveButton("Sí, pedir taxi", (d, w) -> submit.accept(true))
                    .setNegativeButton("No", (d, w) -> submit.accept(false))
                    .show();
        });
    }

    private void sendCheckout(View v, Reservation reservation, Hotel hotel, String roomLabel, PaymentMethod card,
                              int nights, int calificacion, String observaciones, View btnFinish, boolean wantsTaxi) {
        // El total se lee ahora: puede incluir el traslado que se acaba de sumar
        double total = reservation.getTotal();
            PendingCheckout checkout = new PendingCheckout(0, ProfileRepository.fullName(requireContext(),
                    ProfileRepository.ROLE_CLIENT), roomLabel, reservation.getCode(), total,
                    card.getName() + " " + card.getLastDigits(), true, calificacion, observaciones);
            // Lab 6: el checkout va a Firestore con el hotel; solo el admin de ESE hotel lo recibe (en su celular).
            // Solo con esa confirmación se marca la reserva Completed y se avanza de pantalla.
            CheckoutFirestore.crearDesdeCliente(checkout, hotel.getId(), hotel.getName(),
                    new CheckoutFirestore.OnResultado() {
                        @Override
                        public void onListo() {
                            if (!isAdded()) return;
                            ResenaDto resena = new ResenaDto();
                            resena.setCodigo(reservation.getCode());
                            resena.setHotelId(hotel.getId());
                            resena.setAutor(ProfileRepository.fullName(requireContext(), ProfileRepository.ROLE_CLIENT));
                            resena.setCalificacion(calificacion);
                            resena.setComentario(observaciones);
                            resena.setEstancia(nights + (nights == 1 ? " noche • " : " noches • ") + roomLabel);
                            // La foto va a S3 y en Firestore solo queda la URL; si no se puede subir, queda incrustada como antes
                            if (reviewPhotoUri != null) {
                                com.example.hotelgo.storage.FotoStorage.subirResena(requireContext(), reviewPhotoUri,
                                        hotel.getId(), reservation.getCode(),
                                        new com.example.hotelgo.storage.FotoStorage.Resultado() {
                                            @Override public void ok(String url) {
                                                resena.setFoto(url);
                                                ReviewRepository.guardar(resena);
                                            }

                                            @Override public void error(Exception e) {
                                                android.util.Log.w("Checkout", "La foto de la reseña no se subió a S3", e);
                                                resena.setFoto(reviewPhoto);
                                                ReviewRepository.guardar(resena);
                                            }
                                        });
                            } else {
                                resena.setFoto(reviewPhoto);
                                ReviewRepository.guardar(resena);
                            }

                            ReservationRepository.complete(reservation.getId());
                            Toast.makeText(requireContext(), "Checkout realizado. ¡Gracias por tu valoración!",
                                    Toast.LENGTH_SHORT).show();
                            if (wantsTaxi) {
                                Bundle taxiArgs = new Bundle();
                                taxiArgs.putInt(HotelDetailFragment.ARG_HOTEL_ID, hotel.getId());
                                // El taxi se pide para ESTA reserva: la API recibe el mismo código HG que ven hotel y cliente
                                taxiArgs.putString(RequestTaxiFragment.ARG_RESERVATION_CODE, reservation.getCode());
                                Navigation.findNavController(v).navigate(
                                        R.id.action_checkoutFragment_to_requestTaxiFragment, taxiArgs);
                            } else {
                                Navigation.findNavController(v)
                                        .navigate(R.id.action_checkoutFragment_to_reservationsFragment);
                            }
                        }

                        @Override
                        public void onError(Exception e) {
                            if (!isAdded()) return;
                            btnFinish.setEnabled(true);
                            Toast.makeText(requireContext(), "No se pudo completar el checkout. Revisa tu conexión "
                                    + "e inténtalo de nuevo.", Toast.LENGTH_LONG).show();
                        }
                    });
    }

    private static String money(double amount) {
        return String.format(Locale.US, "S/ %,.2f", amount);
    }
}
