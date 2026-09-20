package com.example.hotelgo.client.fragments;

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
import androidx.navigation.Navigation;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.hotelgo.R;
import com.example.hotelgo.client.adapters.PaymentMethodAdapter;
import com.example.hotelgo.client.adapters.PriceLineAdapter;
import com.example.hotelgo.client.data.HotelRepository;
import com.example.hotelgo.client.data.PaymentRepository;
import com.example.hotelgo.client.data.RoomRepository;
import com.example.hotelgo.client.model.Hotel;
import com.example.hotelgo.client.model.PriceLine;
import com.example.hotelgo.client.model.Room;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class ConfirmReservationFragment extends Fragment {

    public static final String ARG_ROOM_ID = "roomId";

    private static final int NIGHTS = 3;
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
        ((TextView) view.findViewById(R.id.tvConfirmGuests))
                .setText(room.getGuests() == 1 ? "1 Adulto" : room.getGuests() + " Adultos");

        double subtotal = room.getPricePerNight() * NIGHTS;
        double igv = subtotal * IGV_RATE;
        String total = money(subtotal + igv);

        List<PriceLine> lines = new ArrayList<>();
        lines.add(new PriceLine(NIGHTS + " noches × S/ " + room.getPricePerNight(), money(subtotal)));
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
            Toast.makeText(requireContext(), "¡Reserva confirmada!", Toast.LENGTH_SHORT).show();
            Navigation.findNavController(v).navigate(R.id.action_confirmReservationFragment_to_reservationsFragment);
        });
    }

    private static String money(double amount) {
        return String.format(Locale.US, "S/ %,.2f", amount);
    }
}
