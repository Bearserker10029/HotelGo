package com.example.hotelgo.client.fragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.hotelgo.R;
import com.example.hotelgo.adapter.PaymentMethodAdapter;
import com.example.hotelgo.adapter.PriceLineAdapter;
import com.example.hotelgo.client.ClientNotifications;
import com.example.hotelgo.data.HotelRepository;
import com.example.hotelgo.data.PaymentRepository;
import com.example.hotelgo.data.ReservationRepository;
import com.example.hotelgo.data.RoomRepository;
import com.example.hotelgo.model.AppNotification;
import com.example.hotelgo.model.Hotel;
import com.example.hotelgo.model.PriceLine;
import com.example.hotelgo.model.Reservation;
import com.example.hotelgo.model.Room;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class ConfirmReservationFragment extends Fragment {

    public static final String ARG_ROOM_ID = "roomId";

    private static final double IGV_RATE = 0.18;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                              @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.client_confirm_reservation, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        Bundle args = getArguments();
        Hotel hotel = HotelRepository.findById(args != null ? args.getInt(HotelDetailFragment.ARG_HOTEL_ID, 1) : 1);
        Room room = RoomRepository.findById(hotel.getId(), args != null ? args.getInt(ARG_ROOM_ID, 1) : 1);

        ImageView photo = view.findViewById(R.id.imgConfirmHotel);
        photo.setImageResource(hotel.getImageRes());
        photo.setContentDescription(hotel.getName());
        ((TextView) view.findViewById(R.id.tvConfirmHotel)).setText(hotel.getName());
        ((TextView) view.findViewById(R.id.tvConfirmRoom)).setText(room.getName());
        String guests = room.getGuests() == 1 ? "1 Adulto" : room.getGuests() + " Adultos";
        ((TextView) view.findViewById(R.id.tvConfirmGuests)).setText(guests);

        LocalDate today = LocalDate.now();
        LocalDate checkIn = args != null && args.containsKey(RoomSelectionFragment.ARG_CHECK_IN)
                ? LocalDate.ofEpochDay(args.getLong(RoomSelectionFragment.ARG_CHECK_IN)) : today.plusDays(7);
        LocalDate checkOut = args != null && args.containsKey(RoomSelectionFragment.ARG_CHECK_OUT)
                ? LocalDate.ofEpochDay(args.getLong(RoomSelectionFragment.ARG_CHECK_OUT)) : checkIn.plusDays(3);
        int nights = (int) (checkOut.toEpochDay() - checkIn.toEpochDay());
        ((TextView) view.findViewById(R.id.tvConfirmDates)).setText(Reservation.formatRange(checkIn, checkOut));

        double subtotal = room.getPricePerNight() * nights;
        double igv = subtotal * IGV_RATE;
        String total = money(subtotal + igv);

        List<PriceLine> lines = new ArrayList<>();
        lines.add(new PriceLine(nights + (nights == 1 ? " noche × " : " noches × ") + money(room.getPricePerNight()),
                money(subtotal)));
        lines.add(new PriceLine("IGV (18%)", money(igv)));
        RecyclerView rvLines = view.findViewById(R.id.rvPriceLines);
        rvLines.setLayoutManager(new LinearLayoutManager(requireContext()));
        rvLines.setAdapter(new PriceLineAdapter(lines));

        ((TextView) view.findViewById(R.id.tvConfirmTotal)).setText(total);
        ((TextView) view.findViewById(R.id.btnConfirmReservation)).setText("Confirmar reserva • " + total);

        PaymentMethodAdapter paymentAdapter = new PaymentMethodAdapter(PaymentRepository.getMethods());
        RecyclerView rvPayment = view.findViewById(R.id.rvPayment);
        rvPayment.setLayoutManager(new LinearLayoutManager(requireContext()));
        rvPayment.setAdapter(paymentAdapter);

        view.findViewById(R.id.btnBack).setOnClickListener(v ->
                Navigation.findNavController(v).navigateUp());

        view.findViewById(R.id.btnConfirmReservation).setOnClickListener(v -> {
            // Regla del negocio: no se permiten reservas del cliente con fechas superpuestas
            Reservation overlap = ReservationRepository.findOverlap(checkIn, checkOut);
            if (overlap != null) {
                new AlertDialog.Builder(requireContext())
                        .setTitle("Fechas no disponibles")
                        .setMessage("Ya tienes la reserva " + overlap.getCode() + " en "
                                + HotelRepository.findById(overlap.getHotelId()).getName() + " del "
                                + overlap.getDateRange() + ", que se cruza con estas fechas. Elige otras fechas.")
                        .setPositiveButton("Entendido", null)
                        .show();
                return;
            }

            Reservation reservation = ReservationRepository.create(hotel.getId(), room.getId(), guests, checkIn, checkOut);
            ClientNotifications.notify(requireContext(), AppNotification.RESERVATION, "Reserva confirmada",
                    "Tu reserva " + reservation.getCode() + " en " + hotel.getName() + " ("
                            + reservation.getDateRange() + ") está confirmada. Ya puedes chatear con el hotel.");
            Toast.makeText(requireContext(), "¡Reserva " + reservation.getCode() + " confirmada!", Toast.LENGTH_SHORT).show();
            Bundle result = new Bundle();
            result.putInt(ReservationsFragment.ARG_NEW_RESERVATION_ID, reservation.getId());
            Navigation.findNavController(v).navigate(R.id.action_confirmReservationFragment_to_reservationsFragment, result);
        });
    }

    private static String money(double amount) {
        return String.format(Locale.US, "S/ %,.2f", amount);
    }
}
