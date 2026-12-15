package com.example.hotelgo.client.fragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.example.hotelgo.R;
import com.example.hotelgo.util.ImageLoader;
import com.example.hotelgo.adapter.PaymentMethodAdapter;
import com.example.hotelgo.adapter.PriceLineAdapter;
import com.example.hotelgo.client.ClientNotifications;
import com.example.hotelgo.client.SearchCriteria;
import com.example.hotelgo.data.AdminHotelRepository;
import com.example.hotelgo.data.HotelRepository;
import com.example.hotelgo.data.PaymentRepository;
import com.example.hotelgo.data.ReservationRepository;
import com.example.hotelgo.data.RoomRepository;
import com.example.hotelgo.model.AppNotification;
import com.example.hotelgo.model.Hotel;
import com.example.hotelgo.model.HotelService;
import com.example.hotelgo.model.PriceLine;
import com.example.hotelgo.model.Reservation;
import com.example.hotelgo.util.SeasonPricing;
import com.example.hotelgo.model.Room;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class ConfirmReservationFragment extends Fragment {
    public static final String ARG_ROOM_ID = "roomId";
    public static final String ARG_ROOM_IDS = "roomIds";
    private static final double IGV_RATE = 0.18;

    @Nullable @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle state) {
        return inflater.inflate(R.layout.client_confirm_reservation, container, false);
    }

    @Override public void onViewCreated(@NonNull View view, @Nullable Bundle state) {
        super.onViewCreated(view, state);
        Bundle args = getArguments();
        int hotelId = args != null ? args.getInt(HotelDetailFragment.ARG_HOTEL_ID, 0) : 0;
        int[] roomIdsArg = args != null ? args.getIntArray(ARG_ROOM_IDS) : null;
        if (roomIdsArg == null || roomIdsArg.length == 0) {
            roomIdsArg = new int[]{args != null ? args.getInt(ARG_ROOM_ID, 0) : 0};
        }
        Hotel hotel = HotelRepository.findById(hotelId);
        final List<Room> rooms = new ArrayList<>();
        final List<Integer> roomIdList = new ArrayList<>();
        for (int id : roomIdsArg) {
            Room found = RoomRepository.findById(hotelId, id);
            if (found != null) {
                rooms.add(found);
                roomIdList.add(id);
            }
        }
        Room room = rooms.isEmpty() ? null : rooms.get(0);
        final double nightly = nightlyOf(rooms);
        final int capacity = capacityOf(rooms);
        final String roomsLabel = labelOf(rooms);
        if (hotel == null || room == null || rooms.size() != roomIdsArg.length || args == null
                || !args.containsKey(RoomSelectionFragment.ARG_CHECK_IN)
                || !args.containsKey(RoomSelectionFragment.ARG_CHECK_OUT)) {
            Toast.makeText(requireContext(), "Selecciona fechas y una habitación disponible", Toast.LENGTH_LONG).show();
            Navigation.findNavController(view).navigateUp();
            return;
        }
        LocalDate checkIn = LocalDate.ofEpochDay(args.getLong(RoomSelectionFragment.ARG_CHECK_IN));
        LocalDate checkOut = LocalDate.ofEpochDay(args.getLong(RoomSelectionFragment.ARG_CHECK_OUT));
        int nights = (int) (checkOut.toEpochDay() - checkIn.toEpochDay());
        if (nights < 1 || SearchCriteria.getTotalGuests() > capacity) {
            Toast.makeText(requireContext(), "Las habitaciones no tienen capacidad para los huéspedes indicados", Toast.LENGTH_LONG).show();
            Navigation.findNavController(view).navigateUp();
            return;
        }
        if (SearchCriteria.getPets() > 0 && !hotel.isPetsAllowed()) {
            Toast.makeText(requireContext(), "Este hotel no admite mascotas", Toast.LENGTH_LONG).show();
            Navigation.findNavController(view).navigateUp();
            return;
        }
        if (SearchCriteria.getChildren() > 0 && !hotel.isChildrenAllowed()) {
            Toast.makeText(requireContext(), "Este hotel no admite niños", Toast.LENGTH_LONG).show();
            Navigation.findNavController(view).navigateUp();
            return;
        }

        ImageView photo = view.findViewById(R.id.imgConfirmHotel);
        ImageLoader.show(photo, hotel.getImageUrl());
        photo.setContentDescription(hotel.getName());
        ((TextView) view.findViewById(R.id.tvConfirmHotel)).setText(hotel.getName());
        ((TextView) view.findViewById(R.id.tvConfirmRoom)).setText(roomsLabel);
        ((TextView) view.findViewById(R.id.tvConfirmGuests)).setText(SearchCriteria.guestsLabel());
        ((TextView) view.findViewById(R.id.tvConfirmDates)).setText(Reservation.formatRange(checkIn, checkOut));

        RecyclerView rvLines = view.findViewById(R.id.rvPriceLines);
        rvLines.setLayoutManager(new LinearLayoutManager(requireContext()));
        List<HotelService> services = new ArrayList<>();
        for (HotelService service : com.example.hotelgo.data.HotelServiceRepository.getForHotel(hotelId)) {
            // Los traslados se piden desde la reserva, no se eligen como servicio adicional al reservar
            if (!service.isTransfer()) services.add(service);
        }
        List<HotelService> selected = new ArrayList<>();
        LinearLayout serviceContainer = view.findViewById(R.id.llAdditionalServices);
        serviceContainer.removeAllViews();
        if (services.isEmpty()) {
            TextView empty = new TextView(requireContext());
            empty.setText("Este hotel no ha publicado servicios adicionales");
            empty.setTextColor(getResources().getColor(R.color.hg_gray_nav));
            empty.setPadding(8, 12, 8, 12);
            serviceContainer.addView(empty);
        }
        Runnable updatePrice = new Runnable() {
            @Override public void run() {
                double extras = 0;
                for (HotelService service : selected) if (service.isPaid()) extras += service.getPrice();
                // Tarifa base por noche (todas las habitaciones) más el recargo de las temporadas que toque la estadía
                double surcharge = 0;
                for (Room each : rooms) surcharge += SeasonPricing.surcharge(hotel, each, checkIn, checkOut);
                double subtotal = nightly * nights + surcharge + extras;
                double igv = subtotal * IGV_RATE;
                List<PriceLine> lines = new ArrayList<>();
                if (rooms.size() > 1) {
                    for (Room each : rooms) {
                        lines.add(new PriceLine(each.getName() + " · " + nights + (nights == 1 ? " noche" : " noches"),
                                money(each.getPricePerNight() * nights)));
                    }
                } else {
                    lines.add(new PriceLine(nights + (nights == 1 ? " noche × " : " noches × ")
                            + money(nightly), money(nightly * nights)));
                }
                if (surcharge > 0.005) {
                    lines.add(new PriceLine("Temporada: " + SeasonPricing.label(hotel, checkIn, checkOut),
                            money(surcharge)));
                }
                for (HotelService service : selected) lines.add(new PriceLine(service.getName(),
                        service.isPaid() ? money(service.getPrice()) : "Gratis"));
                lines.add(new PriceLine("IGV (18%)", money(igv)));
                rvLines.setAdapter(new PriceLineAdapter(lines));
                String total = money(subtotal + igv);
                ((TextView) view.findViewById(R.id.tvConfirmTotal)).setText(total);
                ((TextView) view.findViewById(R.id.btnConfirmReservation)).setText("Confirmar reserva • " + total);
            }
        };
        for (HotelService service : services) {
            CheckBox box = new CheckBox(requireContext());
            box.setText(service.getName() + " • " + (service.isPaid() ? money(service.getPrice()) : "Gratis"));
            box.setTextColor(getResources().getColor(R.color.hg_ink));
            box.setPadding(8, 8, 8, 8);
            box.setOnCheckedChangeListener((button, checked) -> {
                if (checked && !selected.contains(service)) selected.add(service);
                if (!checked) selected.remove(service);
                updatePrice.run();
            });
            serviceContainer.addView(box);
        }
        updatePrice.run();

        RecyclerView rvPayment = view.findViewById(R.id.rvPayment);
        rvPayment.setLayoutManager(new LinearLayoutManager(requireContext()));
        TextView tvNoCards = view.findViewById(R.id.tvNoCards);
        TextView btnAddCard = view.findViewById(R.id.btnAddCardInline);
        Runnable renderPayments = () -> {
            boolean hasCards = !PaymentRepository.getMethods().isEmpty();
            rvPayment.setAdapter(new PaymentMethodAdapter(PaymentRepository.getMethods()));
            tvNoCards.setVisibility(hasCards ? View.GONE : View.VISIBLE);
            btnAddCard.setText(hasCards ? "+ Agregar otra tarjeta" : "+ Agregar tarjeta");
        };
        renderPayments.run();
        // Agregar la tarjeta aquí mismo, sin tener que salir a Perfil → Pagos
        btnAddCard.setOnClickListener(v ->
                com.example.hotelgo.client.AddCardDialog.show(requireContext(), method -> {
                    if (isAdded()) renderPayments.run();
                }));
        view.findViewById(R.id.btnBack).setOnClickListener(v -> Navigation.findNavController(v).navigateUp());
        view.findViewById(R.id.btnConfirmReservation).setOnClickListener(v -> {
            if (PaymentRepository.getMethods().isEmpty()) {
                Toast.makeText(requireContext(), "Agrega una tarjeta para continuar", Toast.LENGTH_LONG).show();
                btnAddCard.performClick();
                return;
            }
            Reservation overlap = ReservationRepository.findOverlap(checkIn, checkOut);
            if (overlap != null) {
                Hotel otherHotel = HotelRepository.findById(overlap.getHotelId());
                new AlertDialog.Builder(requireContext()).setTitle("Fechas no disponibles")
                        .setMessage("Ya tienes la reserva " + overlap.getCode()
                                + (otherHotel != null ? " en " + otherHotel.getName() : "") + " del "
                                + overlap.getDateRange() + ". Elige otras fechas.")
                        .setPositiveButton("Entendido", null).show();
                return;
            }
            double extras = 0;
            List<String> names = new ArrayList<>();
            for (HotelService service : selected) {
                names.add(service.getName());
                if (service.isPaid()) extras += service.getPrice();
            }
            double stay = 0;
            for (Room each : rooms) stay += SeasonPricing.stayCost(hotel, each, checkIn, checkOut);
            double total = (stay + extras) * (1 + IGV_RATE);
            // Reservar es una transacción en Firestore y necesita internet: sin red se avisa al instante en lugar de
            // dejar el botón en "Verificando…" hasta que Firestore se rinde (~1 min)
            android.net.ConnectivityManager cm = (android.net.ConnectivityManager)
                    requireContext().getSystemService(android.content.Context.CONNECTIVITY_SERVICE);
            android.net.NetworkCapabilities caps = cm != null && cm.getActiveNetwork() != null
                    ? cm.getNetworkCapabilities(cm.getActiveNetwork()) : null;
            if (caps == null || !caps.hasCapability(android.net.NetworkCapabilities.NET_CAPABILITY_VALIDATED)) {
                Toast.makeText(requireContext(), "Sin conexión a internet. Conéctate para reservar.",
                        Toast.LENGTH_LONG).show();
                return;
            }
            TextView button = (TextView) v;
            CharSequence buttonText = button.getText();
            button.setEnabled(false);
            button.setText("Verificando disponibilidad…");
            // Si la conexión va lenta se le dice al usuario (no se cancela: la reserva puede estar creándose)
            button.postDelayed(() -> {
                if (isAdded() && !button.isEnabled()) {
                    button.setText("Conexión lenta, sigue intentando…");
                }
            }, 15000);
            ReservationRepository.create(hotel.getId(), roomIdList, SearchCriteria.guestsLabel(), checkIn,
                    checkOut, total, names,
                    SearchCriteria.isAccessible(),
                    new ReservationRepository.CreateCallback() {
                @Override public void onCreated(Reservation reservation) {
                    // La notificación se publica aunque el usuario ya haya salido de la pantalla
                    ClientNotifications.notify(v.getContext().getApplicationContext(), AppNotification.RESERVATION,
                            "Reserva enviada", "Tu reserva " + reservation.getCode() + " en " + hotel.getName()
                                    + " (" + reservation.getDateRange() + ") espera la confirmación del hotel. "
                                    + "Te avisaremos cuando la confirme.");
                    if (!isAdded()) return;
                    Toast.makeText(requireContext(), "Reserva " + reservation.getCode() + " enviada: el hotel debe confirmarla",
                            Toast.LENGTH_LONG).show();
                    Bundle result = new Bundle();
                    result.putInt(ReservationsFragment.ARG_NEW_RESERVATION_ID, reservation.getId());
                    Navigation.findNavController(v).navigate(R.id.action_confirmReservationFragment_to_reservationsFragment, result);
                }

                @Override public void onRoomInMaintenance() {
                    if (!isAdded()) return;
                    restore();
                    new AlertDialog.Builder(requireContext()).setTitle("Habitación no disponible")
                            .setMessage("Una de las habitaciones (" + roomsLabel + ") está en mantenimiento y no se puede reservar por ahora. "
                                    + "Elige otra.")
                            .setPositiveButton("Entendido", null).show();
                }

                @Override public void onRoomTaken() {
                    if (!isAdded()) return;
                    restore();
                    new AlertDialog.Builder(requireContext()).setTitle("Habitación no disponible")
                            .setMessage("Alguna de las habitaciones (" + roomsLabel + ") ya está reservada en alguna de las noches del "
                                    + Reservation.formatRange(checkIn, checkOut) + ". Elige otras fechas u otra habitación.")
                            .setPositiveButton("Entendido", null).show();
                }

                @Override public void onError(Exception e) {
                    if (!isAdded()) return;
                    restore();
                    boolean quota = e instanceof com.google.firebase.firestore.FirebaseFirestoreException
                            && ((com.google.firebase.firestore.FirebaseFirestoreException) e).getCode()
                            == com.google.firebase.firestore.FirebaseFirestoreException.Code.RESOURCE_EXHAUSTED;
                    Toast.makeText(requireContext(), quota
                                    ? "El servicio llegó a su límite de hoy. Inténtalo más tarde."
                                    : "No se pudo confirmar la reserva. Revisa tu conexión e inténtalo de nuevo.",
                            Toast.LENGTH_LONG).show();
                }

                private void restore() {
                    button.setEnabled(true);
                    button.setText(buttonText);
                }
            });
        });
    }
    private static String money(double amount) { return String.format(Locale.US, "S/ %,.2f", amount); }

    private static double nightlyOf(List<Room> rooms) {
        double total = 0;
        for (Room r : rooms) total += r.getPricePerNight();
        return total;
    }

    private static int capacityOf(List<Room> rooms) {
        int total = 0;
        for (Room r : rooms) total += r.getGuests();
        return total;
    }

    private static String labelOf(List<Room> rooms) {
        StringBuilder sb = new StringBuilder();
        for (Room r : rooms) {
            if (sb.length() > 0) sb.append(" + ");
            sb.append(r.getName());
        }
        return sb.toString();
    }
}
