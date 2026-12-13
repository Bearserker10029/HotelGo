package com.example.hotelgo.client.fragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.hotelgo.R;
import com.example.hotelgo.adapter.HotelAdapter;
import com.example.hotelgo.data.HotelRepository;
import com.example.hotelgo.data.ProfileRepository;
import com.example.hotelgo.data.ReservationRepository;
import com.example.hotelgo.data.RoomRepository;
import com.example.hotelgo.model.Hotel;
import com.example.hotelgo.model.Reservation;
import com.google.android.material.bottomnavigation.BottomNavigationView;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Inicio del cliente: saludo, el botón que lleva a Buscar (donde se eligen fechas y huéspedes), la próxima
 * estadía del cliente y los hoteles mejor calificados. La búsqueda con filtros vive solo en la pestaña Buscar.
 */
public class HomeFragment extends Fragment {

    /** Cuántos hoteles se muestran en Inicio: los mejor calificados. */
    private static final int MAX_FEATURED = 4;

    private HotelAdapter adapter;
    private Runnable alCambiarDatos;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                              @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.client_home, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        // Saludo con el nombre que el cliente tiene en su perfil
        ((TextView) view.findViewById(R.id.tvGreeting)).setText("Hola, "
                + ProfileRepository.get(requireContext(), ProfileRepository.ROLE_CLIENT).getFirstName() + " 👋");

        com.example.hotelgo.profile.ProfileAvatar.apply(view.findViewById(R.id.imgAvatarHome),
                ProfileRepository.ROLE_CLIENT);
        view.findViewById(R.id.btnAvatarHome).setOnClickListener(v -> goToTab(R.id.profileFragment));

        // Buscar ya no es una pestaña: se accede mediante su action desde Inicio.
        view.findViewById(R.id.btnSearchAndBook).setOnClickListener(v ->
                Navigation.findNavController(v).navigate(R.id.action_homeFragment_to_searchFragment));
        view.findViewById(R.id.cardSearchCta).setOnClickListener(v ->
                Navigation.findNavController(v).navigate(R.id.action_homeFragment_to_searchFragment));
        view.findViewById(R.id.tvSeeAll).setOnClickListener(v ->
                Navigation.findNavController(v).navigate(R.id.action_homeFragment_to_searchFragment));

        RecyclerView rv = view.findViewById(R.id.rvHotels);
        rv.setLayoutManager(new LinearLayoutManager(requireContext()));
        adapter = new HotelAdapter(new ArrayList<>(), R.layout.item_hotel_featured, hotel -> {
            Bundle args = new Bundle();
            args.putInt(HotelDetailFragment.ARG_HOTEL_ID, hotel.getId());
            Navigation.findNavController(view).navigate(R.id.action_homeFragment_to_hotelDetailFragment, args);
        });
        rv.setAdapter(adapter);

        refrescar();

        // Los hoteles, las habitaciones y las reservas llegan de Firestore después de abrir la pantalla
        alCambiarDatos = () -> {
            if (isAdded() && getActivity() != null) requireActivity().runOnUiThread(this::refrescar);
        };
        HotelRepository.addListener(alCambiarDatos);
        RoomRepository.addListener(alCambiarDatos);
        ReservationRepository.addListener(alCambiarDatos);
    }

    @Override
    public void onResume() {
        super.onResume();
        if (getView() != null) refrescar();
    }

    private void goToTab(int destinationId) {
        BottomNavigationView bottomNav = requireActivity().findViewById(R.id.bottomNavClient);
        bottomNav.setSelectedItemId(destinationId);
    }

    private void refrescar() {
        View view = getView();
        if (view == null) return;

        List<Hotel> featured = HotelRepository.getFeatured();
        if (featured.size() > MAX_FEATURED) featured = new ArrayList<>(featured.subList(0, MAX_FEATURED));
        adapter.setItems(featured);
        view.findViewById(R.id.tvHomeEmpty).setVisibility(featured.isEmpty() ? View.VISIBLE : View.GONE);

        pintarProximaEstadia(view);
    }

    /** La reserva activa (pendiente o confirmada) que termina más pronto, si hay una. */
    @Nullable
    private static Reservation proximaEstadia() {
        LocalDate hoy = LocalDate.now(java.time.ZoneId.of("America/Lima"));
        Reservation mejor = null;
        for (Reservation r : ReservationRepository.getAll()) {
            if (!r.isActive() || r.getCheckOutDate().isBefore(hoy)) continue;
            if (mejor == null || r.getCheckInDate().isBefore(mejor.getCheckInDate())) mejor = r;
        }
        return mejor;
    }

    private void pintarProximaEstadia(View view) {
        View card = view.findViewById(R.id.cardNextStay);
        Reservation reserva = proximaEstadia();
        if (reserva == null) {
            card.setVisibility(View.GONE);
            return;
        }
        Hotel hotel = HotelRepository.findById(reserva.getHotelId());
        ((TextView) view.findViewById(R.id.tvNextStayHotel)).setText(hotel != null ? hotel.getName() : "Tu reserva");
        ((TextView) view.findViewById(R.id.tvNextStayInfo)).setText(reserva.getDateRange() + " • " + reserva.getGuests());
        // Con el check-in ya hecho no es la "próxima": el huésped está en ella
        ((TextView) view.findViewById(R.id.tvNextStayLabel))
                .setText(reserva.isCheckedIn() ? "TU ESTADÍA ACTUAL" : "TU PRÓXIMA ESTADÍA");
        TextView estado = view.findViewById(R.id.tvNextStayStatus);
        estado.setText(reserva.getStatusLabel() + " • " + reserva.getCode());
        estado.setTextColor(ContextCompat.getColor(requireContext(),
                Reservation.PENDING.equals(reserva.getStatus()) ? R.color.hg_gold_dark : R.color.hg_green));
        card.setVisibility(View.VISIBLE);
        card.setOnClickListener(v -> {
            Bundle args = new Bundle();
            args.putInt(ReservationDetailFragment.ARG_RESERVATION_ID, reserva.getId());
            Navigation.findNavController(v).navigate(R.id.reservationDetailFragment, args);
        });
    }

    @Override
    public void onDestroyView() {
        if (alCambiarDatos != null) {
            HotelRepository.removeListener(alCambiarDatos);
            RoomRepository.removeListener(alCambiarDatos);
            ReservationRepository.removeListener(alCambiarDatos);
            alCambiarDatos = null;
        }
        super.onDestroyView();
    }
}
