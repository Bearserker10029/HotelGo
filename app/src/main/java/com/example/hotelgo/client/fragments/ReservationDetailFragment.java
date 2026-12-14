package com.example.hotelgo.client.fragments;

import com.example.hotelgo.data.Traslado;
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
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.Navigation;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.hotelgo.R;
import com.example.hotelgo.adapter.ExtraServiceAdapter;
import com.example.hotelgo.adapter.InfoRowAdapter;
import com.example.hotelgo.client.CancellationPolicy;
import com.example.hotelgo.client.ClientNotifications;
import com.example.hotelgo.client.viewmodel.ClientTaxiViewModel;
import com.example.hotelgo.model.AppNotification;
import com.example.hotelgo.data.ExtraServiceRepository;
import com.example.hotelgo.data.HotelRepository;
import com.example.hotelgo.map.HotelMap;
import com.example.hotelgo.map.MapConfig;
import com.example.hotelgo.data.ReservationRepository;
import com.example.hotelgo.data.RoomRepository;
import com.example.hotelgo.model.ExtraService;
import com.example.hotelgo.model.Hotel;
import com.example.hotelgo.model.InfoRow;
import com.example.hotelgo.model.Reservation;
import com.example.hotelgo.model.Room;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class ReservationDetailFragment extends Fragment {

    public static final String ARG_RESERVATION_ID = "reservationId";

    private static final int TRANSFER_IN = -1;
    private static final int TRANSFER_OUT = -2;
    private Hotel hotel;
    private Runnable servicesListener;
    private Runnable stateListener;
    private com.google.firebase.firestore.ListenerRegistration myServicesListener;
    /** Diálogo del QR de check-in mientras está abierto: se cierra solo cuando recepción lo registra. */
    private AlertDialog checkinQrDialog;

    /** Botones que dependen del estado de la reserva (checkout, chat, QR de check-in y cancelar). */
    private void bindStateButtons(View view, Reservation reservation) {
        view.findViewById(R.id.btnCheckout).setVisibility(reservation.canCheckout() ? View.VISIBLE : View.GONE);
        view.findViewById(R.id.btnContactHotel).setVisibility(
                Reservation.CONFIRMED.equals(reservation.getStatus()) ? View.VISIBLE : View.GONE);
        // QR de check-in: con la reserva confirmada, hasta que el hotel registre la llegada
        view.findViewById(R.id.btnCheckinQr).setVisibility(Reservation.CONFIRMED.equals(reservation.getStatus())
                && !reservation.isCheckedIn()
                && LocalDate.now().isBefore(reservation.getCheckOutDate()) ? View.VISIBLE : View.GONE);
        view.findViewById(R.id.btnCancelReservation).setVisibility(
                reservation.isActive() && !reservation.canCheckout() ? View.VISIBLE : View.GONE);
    }

    @Override
    public void onDestroyView() {
        if (stateListener != null) {
            ReservationRepository.removeListener(stateListener);
            stateListener = null;
        }
        if (servicesListener != null) {
            com.example.hotelgo.data.HotelServiceRepository.removeListener(servicesListener);
            servicesListener = null;
        }
        if (checkinQrDialog != null) {
            checkinQrDialog.dismiss();
            checkinQrDialog = null;
        }
        if (myServicesListener != null) {
            myServicesListener.remove();
            myServicesListener = null;
        }
        super.onDestroyView();
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                              @Nullable Bundle savedInstanceState) {
        MapConfig.init(requireContext()); // MapView exige MapLibre inicializado ANTES de inflar el layout
        return inflater.inflate(R.layout.client_reservation_detail, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        Bundle args = getArguments();
        Reservation reservation = ReservationRepository.findById(args != null ? args.getInt(ARG_RESERVATION_ID, 0) : 0);
        if (reservation == null) {
            Toast.makeText(requireContext(), "La reserva ya no está disponible", Toast.LENGTH_SHORT).show();
            Navigation.findNavController(view).navigateUp(); return;
        }
        hotel = HotelRepository.findById(reservation.getHotelId());
        Room room = RoomRepository.findById(reservation.getHotelId(), reservation.getRoomId());
        if (hotel == null || room == null) {
            Toast.makeText(requireContext(), "Los datos del hotel o habitación aún no están disponibles", Toast.LENGTH_LONG).show();
            Navigation.findNavController(view).navigateUp(); return;
        }

        bindHeader(view, reservation);

        ((TextView) view.findViewById(R.id.tvResHotelName)).setText(hotel.getName());
        ((TextView) view.findViewById(R.id.tvCheckInDate)).setText(reservation.getCheckIn());
        ((TextView) view.findViewById(R.id.tvCheckOutDate)).setText(reservation.getCheckOut());
        ((TextView) view.findViewById(R.id.tvMapHotel)).setText(hotel.getName());

        List<InfoRow> rows = new ArrayList<>();
        rows.add(new InfoRow(R.drawable.ic_bed, reservation.getRoomIds().size() > 1
                ? RoomRepository.labelFor(reservation.getHotelId(), reservation.getRoomIds())
                        + " (" + reservation.getRoomIds().size() + " habitaciones)"
                : room.getName() + " • " + room.getBeds()));
        rows.add(new InfoRow(R.drawable.ic_person, reservation.getGuests()));
        RecyclerView rvInfo = view.findViewById(R.id.rvInfoRows);
        rvInfo.setLayoutManager(new LinearLayoutManager(requireContext()));
        rvInfo.setAdapter(new InfoRowAdapter(rows));

        bindServices(view, hotel, reservation);
        listenMyServices(view, reservation);
        // Los servicios y los traslados llegan de Firestore: se vuelven a dibujar cuando cambian
        servicesListener = () -> {
            if (isAdded() && getView() != null) bindServices(getView(), hotel, reservation);
        };
        com.example.hotelgo.data.HotelServiceRepository.addListener(servicesListener);

        // Checkout, chat, QR y cancelación dependen del estado: se dibujan ahora y otra vez cuando el hotel
        // confirma o registra el check-in (antes había que salir y volver a abrir la app para ver "Realizar checkout")
        View btnCheckout = view.findViewById(R.id.btnCheckout);
        View btnCheckinQr = view.findViewById(R.id.btnCheckinQr);
        btnCheckinQr.setOnClickListener(v -> showCheckinQr(reservation));
        bindStateButtons(view, reservation);
        final int reservationId = reservation.getId();
        stateListener = () -> {
            if (!isAdded() || getView() == null) return;
            Reservation current = ReservationRepository.findById(reservationId);
            if (current == null) return;
            getView().post(() -> {
                if (isAdded() && getView() != null) {
                    bindHeader(getView(), current);
                    bindStateButtons(getView(), current);
                    confirmCheckinIfWaiting(current);
                }
            });
        };
        ReservationRepository.addListener(stateListener);
        btnCheckout.setOnClickListener(v -> openCheckout(view, reservation.getId()));

        View btnTrackTaxi = view.findViewById(R.id.btnTrackTaxi);
        // El ViewModel es de Activity y guarda UN solo viaje activo: sin este filtro, el taxi pedido
        // para otra reserva aparecía al entrar a cualquier reserva. El servicio usa el código HG de
        // su reserva, así que solo se muestra el botón cuando ambos códigos coinciden.
        new ViewModelProvider(requireActivity()).get(ClientTaxiViewModel.class).getService()
                .observe(getViewLifecycleOwner(), taxi ->
                        btnTrackTaxi.setVisibility(taxi != null && taxi.getCode().equals(reservation.getCode())
                                ? View.VISIBLE : View.GONE));
        btnTrackTaxi.setOnClickListener(v ->
                Navigation.findNavController(v).navigate(R.id.action_reservationDetailFragment_to_taxiTrackingFragment));

        view.findViewById(R.id.btnBack).setOnClickListener(v ->
                Navigation.findNavController(v).navigateUp());

        // Mapa de solo lectura con el hotel; al tocarlo se abre la app de mapas para ir ("Cómo llegar")
        view.findViewById(R.id.mapTouchOverlay).setOnClickListener(v -> openInGoogleMaps());
        HotelMap.attach(view.findViewById(R.id.mapView), getViewLifecycleOwner(), savedInstanceState, map -> {
            map.setPoint("hotel", ContextCompat.getColor(requireContext(), R.color.hg_gold_dark), 11f,
                    hotel.getLatitude(), hotel.getLongitude());
            map.moveTo(hotel.getLatitude(), hotel.getLongitude(), 15);
        });

        view.findViewById(R.id.btnContactHotel).setOnClickListener(v -> {
            Bundle chatArgs = new Bundle();
            chatArgs.putString(ChatFragment.ARG_RESERVATION_CODE, reservation.getCode());
            chatArgs.putString(ChatFragment.ARG_TITLE, hotel.getName());
            Navigation.findNavController(v).navigate(R.id.action_reservationDetailFragment_to_chatFragment, chatArgs);
        });

        view.findViewById(R.id.btnCancelReservation).setOnClickListener(v ->
                new AlertDialog.Builder(requireContext())
                        .setTitle("Cancelar reserva")
                        .setMessage("¿Seguro que quieres cancelar tu reserva " + reservation.getCode() + " en "
                                + hotel.getName() + " (" + reservation.getDateRange() + ")?\n\n"
                                + CancellationPolicy.describe(reservation, LocalDate.now()))
                        .setPositiveButton("Sí, cancelar", (dialog, which) -> {
                            // Se calcula antes de cancelar: después el estado cambia
                            int percent = CancellationPolicy.refundPercent(reservation, LocalDate.now());
                            double refund = CancellationPolicy.refundAmount(reservation, LocalDate.now());
                            ReservationRepository.cancel(reservation.getId());
                            ClientNotifications.notify(requireContext().getApplicationContext(), AppNotification.RESERVATION,
                                    "Reserva cancelada",
                                    "Cancelaste tu reserva " + reservation.getCode() + " en " + hotel.getName() + ". "
                                            + (percent > 0 ? "Reembolso simulado de " + percent + "%: "
                                            + CancellationPolicy.money(refund) + " a tu tarjeta."
                                            : "No corresponde reembolso."));
                            Toast.makeText(requireContext(), percent > 0
                                    ? "Reserva cancelada. Reembolso simulado: " + CancellationPolicy.money(refund)
                                    : "Reserva cancelada", Toast.LENGTH_LONG).show();
                            Navigation.findNavController(view).navigateUp();
                        })
                        .setNegativeButton("No", null)
                        .show());
    }

    /** Si el huésped está mostrando su QR y recepción registra la llegada, se le confirma en ese momento. */
    private void confirmCheckinIfWaiting(Reservation current) {
        if (!current.isCheckedIn() || checkinQrDialog == null) return;
        boolean showing = checkinQrDialog.isShowing();
        checkinQrDialog.dismiss();
        checkinQrDialog = null;
        if (!showing) return;
        new AlertDialog.Builder(requireContext())
                .setTitle("Check-in confirmado")
                .setMessage("El hotel registró tu llegada. ¡Disfruta tu estadía!")
                .setPositiveButton("Entendido", null)
                .show();
    }

    /** QR de la reserva para el check-in: recepción lo escanea (mismo mecanismo que el QR del taxi). */
    private void showCheckinQr(Reservation reservation) {
        android.graphics.Bitmap qr = com.example.hotelgo.util.CheckinQr.bitmap(
                com.example.hotelgo.util.CheckinQr.encode(reservation.getCode()), 600);
        if (qr == null) {
            Toast.makeText(requireContext(), "No se pudo generar el QR", Toast.LENGTH_SHORT).show();
            return;
        }
        android.widget.LinearLayout box = new android.widget.LinearLayout(requireContext());
        box.setOrientation(android.widget.LinearLayout.VERTICAL);
        box.setGravity(android.view.Gravity.CENTER_HORIZONTAL);
        int pad = Math.round(20 * getResources().getDisplayMetrics().density);
        box.setPadding(pad, pad, pad, 0);
        android.widget.ImageView image = new android.widget.ImageView(requireContext());
        image.setImageBitmap(qr);
        image.setAdjustViewBounds(true);
        image.setLayoutParams(new android.widget.LinearLayout.LayoutParams(
                Math.round(240 * getResources().getDisplayMetrics().density),
                Math.round(240 * getResources().getDisplayMetrics().density)));
        box.addView(image);
        TextView code = new TextView(requireContext());
        code.setText(reservation.getCode());
        code.setTextSize(20);
        code.setTypeface(null, android.graphics.Typeface.BOLD);
        code.setGravity(android.view.Gravity.CENTER);
        code.setPadding(0, pad / 2, 0, 0);
        box.addView(code);
        checkinQrDialog = new AlertDialog.Builder(requireContext())
                .setTitle("QR de check-in")
                .setMessage("Muéstralo en recepción de " + hotel.getName() + " para registrar tu llegada.")
                .setView(box)
                .setPositiveButton("Cerrar", null)
                .show();
    }

    /**
     * Servicios de la reserva: primero los traslados que el hotel creó como servicio (si aún están habilitados),
     * luego los demás servicios. Los traslados usan su precio y el mínimo de las políticas del hotel.
     */
    private void bindServices(View view, Hotel hotel, Reservation reservation) {
        List<ExtraService> services = new ArrayList<>();
        for (boolean pickup : new boolean[]{true, false}) {
            com.example.hotelgo.model.HotelService transfer =
                    com.example.hotelgo.data.HotelServiceRepository.transferForHotel(hotel.getId(), pickup);
            double fee = Traslado.costo(transfer, reservation.getTotal(), hotel.getTaxiMinAmount());
            if (fee == Traslado.NO_DISPONIBLE) continue;
            services.add(new ExtraService(pickup ? TRANSFER_IN : TRANSFER_OUT,
                    transfer.getName(),
                    fee == 0 ? "Gratis" : String.format(java.util.Locale.US, "S/ %.2f", fee), R.drawable.ic_taxi));
        }
        for (ExtraService service : ExtraServiceRepository.getServices(reservation.getHotelId())) {
            services.add(service);
        }
        RecyclerView rvServices = view.findViewById(R.id.rvServices);
        rvServices.setLayoutManager(new LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false));
        rvServices.setAdapter(new ExtraServiceAdapter(services, service -> {
            if (service.getId() == TRANSFER_IN || service.getId() == TRANSFER_OUT) {
                requestTransfer(view, hotel, reservation, service.getId() == TRANSFER_IN);
            } else {
                orderService(reservation, service);
            }
        }));
    }

    /** Lo que el huésped ya pidió y en qué estado lo tiene el hotel; se actualiza en vivo. */
    private void listenMyServices(View view, Reservation reservation) {
        com.google.firebase.auth.FirebaseUser user =
                com.google.firebase.auth.FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) return;
        TextView box = view.findViewById(R.id.tvMyServices);
        myServicesListener = com.example.hotelgo.firestore.ConsumoServicioFirestore.escucharDeReserva(
                reservation.getCode(), user.getUid(), pedidos -> {
                    StringBuilder text = new StringBuilder("Tus pedidos");
                    for (com.example.hotelgo.firestore.ConsumoServicioDto pedido : pedidos) {
                        text.append("\n• ").append(pedido.getNombreServicio()).append(": ")
                                .append(com.example.hotelgo.util.ServiceStatus.label(pedido.getEstado()));
                    }
                    box.setText(text);
                    box.setVisibility(pedidos.isEmpty() ? View.GONE : View.VISIBLE);
                });
    }

    /**
     * Pedir un servicio adicional durante la estadía. Solo con la reserva confirmada; los gratuitos no se cobran
     * y los de pago se suman al total de la reserva (el hotel hace el cobro al hacer el checkout).
     */
    private void orderService(Reservation reservation, ExtraService service) {
        if (!Reservation.CONFIRMED.equals(reservation.getStatus())) {
            Toast.makeText(requireContext(), "Podrás pedir servicios cuando el hotel confirme tu reserva",
                    Toast.LENGTH_LONG).show();
            return;
        }
        double price = 0;
        for (com.example.hotelgo.model.HotelService s
                : com.example.hotelgo.data.HotelServiceRepository.getForHotel(reservation.getHotelId())) {
            if (s.getId() == service.getId() && s.isPaid()) price = s.getPrice();
        }
        double finalPrice = price;
        new AlertDialog.Builder(requireContext())
                .setTitle(service.getName())
                .setMessage(finalPrice > 0
                        ? "Se agregará a tu reserva " + reservation.getCode() + " por "
                                + CancellationPolicy.money(finalPrice) + ". El hotel lo cobrará a tu tarjeta en el checkout."
                        : "Se enviará el pedido al hotel. No tiene costo.")
                .setNegativeButton("Cancelar", null)
                .setPositiveButton("Pedir", (d, w) -> ReservationRepository.addService(reservation.getId(),
                        service.getId(), service.getName(), finalPrice, new ReservationRepository.OnServiceAdded() {
                            @Override
                            public void onListo() {
                                if (!isAdded()) return;
                                ClientNotifications.notify(requireContext().getApplicationContext(),
                                        AppNotification.RESERVATION, "Servicio pedido",
                                        "Pediste " + service.getName() + " (" + CancellationPolicy.money(finalPrice)
                                                + ") para tu reserva " + reservation.getCode() + ".");
                                Toast.makeText(requireContext(), service.getName() + " agregado a tu reserva",
                                        Toast.LENGTH_SHORT).show();
                            }

                            @Override
                            public void onError(Exception e) {
                                if (!isAdded()) return;
                                Toast.makeText(requireContext(), "No se pudo agregar el servicio. Revisa tu "
                                        + "conexión e inténtalo de nuevo.", Toast.LENGTH_LONG).show();
                            }
                        }))
                .show();
    }

    private void bindHeader(View view, Reservation reservation) {
        TextView title = view.findViewById(R.id.tvBannerTitle);
        int color;
        switch (reservation.getStatus()) {
            case Reservation.PENDING:
                title.setText("Tu reserva está pendiente de confirmación");
                color = R.color.hg_orange;
                break;
            case Reservation.COMPLETED:
                title.setText("Estadía completada");
                color = R.color.hg_blue;
                break;
            case Reservation.CANCELLED:
                title.setText("Reserva cancelada");
                color = R.color.hg_red;
                break;
            default:
                title.setText(reservation.canCheckout() ? "Estás hospedado aquí" : "¡Tu estadía está confirmada!");
                color = R.color.hg_green;
                break;
        }
        view.findViewById(R.id.bannerStatus).setBackgroundColor(ContextCompat.getColor(requireContext(), color));
        ((TextView) view.findViewById(R.id.tvConfirmationCode))
                .setText("Código de confirmación: " + reservation.getCode());
    }

    private void openCheckout(View view, int reservationId) {
        Bundle checkoutArgs = new Bundle();
        checkoutArgs.putInt(ARG_RESERVATION_ID, reservationId);
        Navigation.findNavController(view).navigate(R.id.action_reservationDetailFragment_to_checkoutFragment,
                checkoutArgs);
    }

    /** Los dos traslados salen como servicios del hotel; tocarlos pide el taxi de verdad. */
    private void requestTransfer(View view, Hotel hotel, Reservation reservation, boolean pickup) {
        String problem = !Reservation.CONFIRMED.equals(reservation.getStatus())
                ? "Podrás pedirlo cuando el hotel confirme tu reserva"
                : pickup && reservation.isCheckedIn() ? "El traslado al hotel se pide antes del check-in"
                : !pickup && !reservation.isCheckedIn() ? "El traslado al aeropuerto se pide cuando ya estés hospedado"
                : Traslado.cobrado(reservation.getAdditionalServices(), pickup) != null ? "Ya pediste ese traslado"
                : null;
        if (problem != null) {
            Toast.makeText(requireContext(), problem, Toast.LENGTH_LONG).show();
            return;
        }
        Bundle taxiArgs = new Bundle();
        taxiArgs.putInt(HotelDetailFragment.ARG_HOTEL_ID, hotel.getId());
        taxiArgs.putString(RequestTaxiFragment.ARG_RESERVATION_CODE, reservation.getCode());
        taxiArgs.putBoolean(RequestTaxiFragment.ARG_PICKUP, pickup);
        Navigation.findNavController(view).navigate(R.id.action_reservationDetailFragment_to_requestTaxiFragment,
                taxiArgs);
    }

    private void openInGoogleMaps() {
        String coords = hotel.getLatitude() + "," + hotel.getLongitude();
        Uri uri = Uri.parse("geo:" + coords + "?q=" + coords + "(" + Uri.encode(hotel.getName()) + ")");
        Intent intent = new Intent(Intent.ACTION_VIEW, uri);
        try {
            startActivity(intent);
        } catch (ActivityNotFoundException e) {
            Uri webUri = Uri.parse("https://www.google.com/maps/search/?api=1&query=" + coords);
            startActivity(new Intent(Intent.ACTION_VIEW, webUri));
        }
    }
}