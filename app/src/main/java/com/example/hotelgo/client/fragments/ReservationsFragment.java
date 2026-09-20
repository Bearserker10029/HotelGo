package com.example.hotelgo.client.fragments;

import android.graphics.Typeface;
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
import com.example.hotelgo.adapter.ReservationAdapter;
import com.example.hotelgo.model.Reservation;

import java.util.Arrays;
import java.util.List;

public class ReservationsFragment extends Fragment {

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                              @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.client_reservations, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        view.findViewById(R.id.btnNotifications).setOnClickListener(v ->
                Toast.makeText(requireContext(), "No tienes notificaciones nuevas", Toast.LENGTH_SHORT).show());

        TextView tabUpcoming = view.findViewById(R.id.tabUpcoming);
        TextView tabPast = view.findViewById(R.id.tabPast);
        tabUpcoming.setOnClickListener(v -> selectTab(tabUpcoming, tabPast));
        tabPast.setOnClickListener(v -> selectTab(tabPast, tabUpcoming));

        List<Reservation> reservas = Arrays.asList(
                new Reservation("Kuntur Wasi Boutique", "Doble Superior", "15 Oct", "18 Oct", "confirmed", "S/ 840"),
                new Reservation("Casa Andina Select", "Suite Imperial", "02 Nov", "05 Nov", "pending", "S/ 585"),
                new Reservation("Máncora Beach House", "Cabaña Playa", "10 Ago", "14 Ago", "completed", "S/ 1,280")
        );

        RecyclerView rvReservations = view.findViewById(R.id.rvReservations);
        rvReservations.setLayoutManager(new LinearLayoutManager(requireContext()));
        rvReservations.setAdapter(new ReservationAdapter(reservas, requireContext(), reservation ->
                Navigation.findNavController(view).navigate(R.id.action_reservationsFragment_to_reservationDetailFragment)));
    }

    private void selectTab(TextView selected, TextView other) {
        selected.setBackgroundResource(R.drawable.bg_segment_active);
        selected.setTextColor(ContextCompat.getColor(requireContext(), R.color.hg_ink));
        selected.setTypeface(null, Typeface.BOLD);

        other.setBackgroundResource(0);
        other.setTextColor(ContextCompat.getColor(requireContext(), R.color.hg_orange));
        other.setTypeface(null, Typeface.NORMAL);
    }
}
