package com.example.hotelgo.client.fragments;

import android.graphics.Typeface;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.hotelgo.R;
import com.example.hotelgo.adapter.ReservationAdapter;
import com.example.hotelgo.data.NotificationRepository;
import com.example.hotelgo.data.ReservationRepository;
import com.example.hotelgo.model.Reservation;

import java.util.List;

public class ReservationsFragment extends Fragment {

    private RecyclerView rvReservations;
    private View root;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                              @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.client_reservations, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        root = view;

        view.findViewById(R.id.btnNotifications).setOnClickListener(v ->
                Navigation.findNavController(v).navigate(R.id.action_reservationsFragment_to_notificationsFragment));

        TextView tvBadge = view.findViewById(R.id.tvNotifBadge);
        NotificationRepository.getUnreadCount().observe(getViewLifecycleOwner(), count -> {
            tvBadge.setVisibility(count > 0 ? View.VISIBLE : View.GONE);
            tvBadge.setText(count > 9 ? "9+" : String.valueOf(count));
        });

        ((TextView) view.findViewById(R.id.tvReservationsCount))
                .setText(ReservationRepository.count() + " reservas en total");

        rvReservations = view.findViewById(R.id.rvReservations);
        rvReservations.setLayoutManager(new LinearLayoutManager(requireContext()));
        showReservations(false);

        TextView tabUpcoming = view.findViewById(R.id.tabUpcoming);
        TextView tabPast = view.findViewById(R.id.tabPast);
        tabUpcoming.setOnClickListener(v -> {
            selectTab(tabUpcoming, tabPast);
            showReservations(false);
        });
        tabPast.setOnClickListener(v -> {
            selectTab(tabPast, tabUpcoming);
            showReservations(true);
        });
    }

    private void showReservations(boolean past) {
        List<Reservation> reservations = ReservationRepository.get(past);
        TextView tvEmpty = root.findViewById(R.id.tvNoReservations);
        tvEmpty.setText(past ? "Aún no tienes reservas pasadas."
                : "No tienes reservas próximas. ¡Explora hoteles y reserva tu próxima estadía!");
        tvEmpty.setVisibility(reservations.isEmpty() ? View.VISIBLE : View.GONE);
        rvReservations.setVisibility(reservations.isEmpty() ? View.GONE : View.VISIBLE);

        rvReservations.setAdapter(new ReservationAdapter(reservations, reservation -> {
            Bundle args = new Bundle();
            args.putInt(ReservationDetailFragment.ARG_RESERVATION_ID, reservation.getId());
            Navigation.findNavController(root)
                    .navigate(R.id.action_reservationsFragment_to_reservationDetailFragment, args);
        }));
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
