package com.example.hotelgo.client.fragments;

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
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.hotelgo.R;
import com.example.hotelgo.client.adapters.ExtraServiceAdapter;
import com.example.hotelgo.client.adapters.InfoRowAdapter;
import com.example.hotelgo.client.data.ExtraServiceRepository;
import com.example.hotelgo.client.data.HotelRepository;
import com.example.hotelgo.client.data.ReservationRepository;
import com.example.hotelgo.client.data.RoomRepository;
import com.example.hotelgo.client.model.ExtraService;
import com.example.hotelgo.client.model.Hotel;
import com.example.hotelgo.client.model.InfoRow;
import com.example.hotelgo.client.model.Reservation;
import com.example.hotelgo.client.model.Room;

import java.util.ArrayList;
import java.util.List;

public class ReservationDetailFragment extends Fragment {

    public static final String ARG_RESERVATION_ID = "reservationId";

    private Hotel hotel;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                              @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.client_reservation_detail, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        Bundle args = getArguments();
        Reservation reservation = ReservationRepository.findById(args != null ? args.getInt(ARG_RESERVATION_ID, 1) : 1);
        hotel = HotelRepository.findById(reservation.getHotelId());
        Room room = RoomRepository.findById(reservation.getHotelId(), reservation.getRoomId());

        bindHeader(view, reservation);

        ((TextView) view.findViewById(R.id.tvResHotelName)).setText(hotel.getName());
        ((TextView) view.findViewById(R.id.tvCheckInDate)).setText(reservation.getCheckIn());
        ((TextView) view.findViewById(R.id.tvCheckOutDate)).setText(reservation.getCheckOut());
        ((TextView) view.findViewById(R.id.tvMapHotel)).setText(hotel.getName());

        List<InfoRow> rows = new ArrayList<>();
        rows.add(new InfoRow(R.drawable.ic_bed, room.getName() + " • " + room.getBeds()));
        rows.add(new InfoRow(R.drawable.ic_person, reservation.getGuests()));
        RecyclerView rvInfo = view.findViewById(R.id.rvInfoRows);
        rvInfo.setLayoutManager(new LinearLayoutManager(requireContext()));
        rvInfo.setAdapter(new InfoRowAdapter(rows));

        RecyclerView rvServices = view.findViewById(R.id.rvServices);
        rvServices.setLayoutManager(new LinearLayoutManager(requireContext()));
        rvServices.setAdapter(new ExtraServiceAdapter(ExtraServiceRepository.getServices(), service -> {
            if (service.getId() == ExtraService.ID_TAXI) {
                Navigation.findNavController(view).navigate(R.id.action_reservationDetailFragment_to_requestTaxiFragment);
            } else {
                Toast.makeText(requireContext(), "Próximamente", Toast.LENGTH_SHORT).show();
            }
        }));

        view.findViewById(R.id.btnBack).setOnClickListener(v ->
                Navigation.findNavController(v).navigateUp());

        view.findViewById(R.id.mapPreview).setOnClickListener(v -> openInGoogleMaps());

        view.findViewById(R.id.btnContactHotel).setOnClickListener(v ->
                Navigation.findNavController(v).navigate(R.id.action_reservationDetailFragment_to_chatFragment));

        view.findViewById(R.id.btnCancelReservation).setOnClickListener(v ->
                Toast.makeText(requireContext(), "Próximamente", Toast.LENGTH_SHORT).show());
    }

    private void bindHeader(View view, Reservation reservation) {
        TextView title = view.findViewById(R.id.tvBannerTitle);
        int color;
        switch (reservation.getStatus()) {
            case PENDING:
                title.setText("Tu reserva está pendiente de confirmación");
                color = R.color.hg_orange;
                break;
            case COMPLETED:
                title.setText("Estadía completada");
                color = R.color.hg_blue;
                break;
            default:
                title.setText("¡Tu estadía está confirmada!");
                color = R.color.hg_green;
                break;
        }
        view.findViewById(R.id.bannerStatus).setBackgroundColor(ContextCompat.getColor(requireContext(), color));
        ((TextView) view.findViewById(R.id.tvConfirmationCode))
                .setText("Código de confirmación: " + reservation.getCode());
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
