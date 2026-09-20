package com.example.hotelgo.admin.fragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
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
import com.example.hotelgo.adapter.ExtraServiceAdapter;
import com.example.hotelgo.adapter.InfoRowAdapter;
import com.example.hotelgo.data.ExtraServiceRepository;
import com.example.hotelgo.data.ReservationRepository;
import com.example.hotelgo.model.InfoRow;
import com.example.hotelgo.model.Reservation;

import java.util.ArrayList;
import java.util.List;

public class AdminReservationDetailFragment extends Fragment {

    public static final String ARG_BOOKING_ID = "bookingId";

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                              @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.admin_reservation_detail, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        Bundle args = getArguments();
        int bookingId = args != null ? args.getInt(ARG_BOOKING_ID, 1) : 1;
        
        // Using existing repository for now, adapted for Admin
        Reservation reservation = ReservationRepository.findById(bookingId);

        bindHeader(view, reservation);

        ((TextView) view.findViewById(R.id.tvGuestName)).setText("Huésped: " + (bookingId == 1 ? "Rodrigo Huamán" : "María Gutiérrez"));
        ((TextView) view.findViewById(R.id.tvRoomName)).setText("Habitación: " + (bookingId == 1 ? "Doble Superior" : "Suite Imperial"));
        ((TextView) view.findViewById(R.id.tvCheckInDate)).setText(reservation.getCheckIn());
        ((TextView) view.findViewById(R.id.tvCheckOutDate)).setText(reservation.getCheckOut());

        List<InfoRow> rows = new ArrayList<>();
        rows.add(new InfoRow(R.drawable.ic_person, reservation.getGuests()));
        rows.add(new InfoRow(R.drawable.ic_credit_card, "Pago: Tarjeta Visa •••• 4242"));
        RecyclerView rvInfo = view.findViewById(R.id.rvInfoRows);
        rvInfo.setLayoutManager(new LinearLayoutManager(requireContext()));
        rvInfo.setAdapter(new InfoRowAdapter(rows));

        RecyclerView rvServices = view.findViewById(R.id.rvServices);
        rvServices.setLayoutManager(new LinearLayoutManager(requireContext()));
        rvServices.setAdapter(new ExtraServiceAdapter(ExtraServiceRepository.getServices(), service -> {
            Toast.makeText(requireContext(), "Gestionando servicio: " + service.getName(), Toast.LENGTH_SHORT).show();
        }));

        view.findViewById(R.id.btnBack).setOnClickListener(v ->
                Navigation.findNavController(v).navigateUp());

        view.findViewById(R.id.btnCallGuest).setOnClickListener(v ->
                Toast.makeText(requireContext(), "Llamando al huésped…", Toast.LENGTH_SHORT).show());

        view.findViewById(R.id.btnChatGuest).setOnClickListener(v ->
                Toast.makeText(requireContext(), "Abriendo chat con el huésped…", Toast.LENGTH_SHORT).show());

        view.findViewById(R.id.btnConfirmAction).setOnClickListener(v ->
                Toast.makeText(requireContext(), "Acción administrativa confirmada", Toast.LENGTH_SHORT).show());

        view.findViewById(R.id.btnCancelReservation).setOnClickListener(v ->
                Toast.makeText(requireContext(), "Reserva cancelada por Admin", Toast.LENGTH_SHORT).show());
    }

    private void bindHeader(View view, Reservation reservation) {
        TextView title = view.findViewById(R.id.tvBannerTitle);
        ImageView icon = view.findViewById(R.id.imgStatusIcon);
        int color;
        
        switch (reservation.getStatus()) {
            case Reservation.PENDING:
                title.setText("Reserva Pendiente");
                color = R.color.hg_orange;
                icon.setImageResource(R.drawable.ic_info);
                break;
            case Reservation.COMPLETED:
                title.setText("Estadía Completada");
                color = R.color.hg_blue;
                icon.setImageResource(R.drawable.ic_check_circle);
                break;
            default:
                title.setText("Reserva Confirmada");
                color = R.color.hg_green;
                icon.setImageResource(R.drawable.ic_check_circle);
                break;
        }
        
        view.findViewById(R.id.bannerStatus).setBackgroundColor(ContextCompat.getColor(requireContext(), color));
        ((TextView) view.findViewById(R.id.tvConfirmationCode))
                .setText("Código: " + reservation.getCode());
    }
}
