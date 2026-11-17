package com.example.hotelgo.client.fragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.hotelgo.R;
import com.example.hotelgo.adapter.ReservationAdapter;
import com.example.hotelgo.data.ReservationRepository;
import com.example.hotelgo.model.Reservation;

import java.util.ArrayList;
import java.util.List;

/** Una pestaña del ViewPager de Mis Reservas: lista las reservas de un grupo (próximas, completadas, canceladas). */
public class ReservationsPageFragment extends Fragment {

    public static final int TAB_UPCOMING = 0;
    public static final int TAB_COMPLETED = 1;
    public static final int TAB_CANCELLED = 2;
    public static final int TAB_COUNT = 3;

    private static final String ARG_TAB = "tab";
    private static final String ARG_HIGHLIGHT_ID = "highlightId";

    private RecyclerView rvReservations;
    private TextView tvEmpty;

    public static ReservationsPageFragment newInstance(int tab) {
        return newInstance(tab, -1);
    }

    /** highlightId: reserva recién confirmada que se muestra primero y resaltada (-1 si ninguna). */
    public static ReservationsPageFragment newInstance(int tab, int highlightId) {
        ReservationsPageFragment fragment = new ReservationsPageFragment();
        Bundle args = new Bundle();
        args.putInt(ARG_TAB, tab);
        args.putInt(ARG_HIGHLIGHT_ID, highlightId);
        fragment.setArguments(args);
        return fragment;
    }

    /** Reservas que corresponden a una pestaña. */
    public static List<Reservation> reservationsFor(int tab) {
        switch (tab) {
            case TAB_COMPLETED:
                return ReservationRepository.getByStatus(Reservation.COMPLETED);
            case TAB_CANCELLED:
                return ReservationRepository.getByStatus(Reservation.CANCELLED);
            default:
                return ReservationRepository.get(false);
        }
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.client_reservations_page, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        rvReservations = view.findViewById(R.id.rvReservations);
        tvEmpty = view.findViewById(R.id.tvNoReservations);
        rvReservations.setLayoutManager(new LinearLayoutManager(requireContext()));
    }

    /** El hotel cambió el estado de una reserva desde su celular: la lista se repinta sola. */
    private final Runnable onRemoteChange = () -> {
        View view = getView();
        if (view != null) view.post(() -> { if (isResumed()) showReservations(); });
    };

    @Override
    public void onResume() {
        super.onResume();
        // Se recarga al volver del detalle: una reserva pudo cancelarse o completarse
        showReservations();
        ReservationRepository.addListener(onRemoteChange);
    }

    @Override
    public void onPause() {
        super.onPause();
        ReservationRepository.removeListener(onRemoteChange);
    }

    private void showReservations() {
        int tab = requireArguments().getInt(ARG_TAB, TAB_UPCOMING);
        List<Reservation> reservations = new ArrayList<>(reservationsFor(tab));

        // La reserva recién confirmada va primero para que se vea de inmediato cuál fue
        int highlightId = tab == TAB_UPCOMING ? requireArguments().getInt(ARG_HIGHLIGHT_ID, -1) : -1;
        for (int i = 0; i < reservations.size(); i++) {
            if (reservations.get(i).getId() == highlightId) {
                reservations.add(0, reservations.remove(i));
                break;
            }
        }

        tvEmpty.setText(emptyMessage(tab));
        tvEmpty.setVisibility(reservations.isEmpty() ? View.VISIBLE : View.GONE);
        rvReservations.setVisibility(reservations.isEmpty() ? View.GONE : View.VISIBLE);

        rvReservations.setAdapter(new ReservationAdapter(reservations, reservation -> {
            Bundle args = new Bundle();
            args.putInt(ReservationDetailFragment.ARG_RESERVATION_ID, reservation.getId());
            Navigation.findNavController(requireView())
                    .navigate(R.id.action_reservationsFragment_to_reservationDetailFragment, args);
        }, highlightId));
        rvReservations.scrollToPosition(0);
    }

    private static String emptyMessage(int tab) {
        switch (tab) {
            case TAB_COMPLETED:
                return "Aún no tienes estadías completadas.";
            case TAB_CANCELLED:
                return "No has cancelado ninguna reserva.";
            default:
                return "No tienes reservas próximas. ¡Explora hoteles y reserva tu próxima estadía!";
        }
    }
}
