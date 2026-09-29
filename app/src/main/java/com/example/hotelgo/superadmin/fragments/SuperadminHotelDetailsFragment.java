package com.example.hotelgo.superadmin.fragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.hotelgo.R;
import com.example.hotelgo.adapter.SuperadminReservationAdapter;
import com.example.hotelgo.data.SuperadminHotelRepository;
import com.example.hotelgo.data.SuperadminReservationRepository;
import com.example.hotelgo.model.SuperadminHotel;
import com.example.hotelgo.model.SuperadminReservation;
import com.example.hotelgo.superadmin.ChipFilter;

import java.util.List;
import java.util.Locale;

public class SuperadminHotelDetailsFragment extends Fragment {

    public static final String ARG_HOTEL_ID = "hotelId";

    // Estado de cada chip, en el orden del layout: Todas, Confirmadas, Pendientes, Canceladas
    private static final String[] ESTADOS = {
            null,
            SuperadminReservation.STATUS_CONFIRMED,
            SuperadminReservation.STATUS_PENDING,
            SuperadminReservation.STATUS_CANCELLED
    };

    private int hotelId;
    private int chipSeleccionado = 0;
    private RecyclerView rvReservations;
    private EditText etSearch;

    public static Bundle args(int hotelId) {
        Bundle args = new Bundle();
        args.putInt(ARG_HOTEL_ID, hotelId);
        return args;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.superadmin_hotel_details, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        // Hotel tocado en la lista
        hotelId = getArguments() != null ? getArguments().getInt(ARG_HOTEL_ID, 1) : 1;
        SuperadminHotel hotel = SuperadminHotelRepository.findById(hotelId);

        ((TextView) view.findViewById(R.id.tvHotelName)).setText(hotel.getNombre());
        String valoracion = hotel.getValoracion() > 0
                ? String.format(Locale.US, "%.1f★", hotel.getValoracion())
                : "Sin valoraciones";
        ((TextView) view.findViewById(R.id.tvHotelSubtitle)).setText(
                hotel.getCiudad() + " • " + hotel.getHabitaciones() + " hab. • " + valoracion);
        ((TextView) view.findViewById(R.id.tvStatReservas)).setText(String.valueOf(hotel.getReservasMes()));
        ((TextView) view.findViewById(R.id.tvStatOcupacion)).setText(hotel.getOcupacion() + "%");
        ((TextView) view.findViewById(R.id.tvStatIngreso)).setText(
                String.format(Locale.US, "S/ %,.0f", hotel.getIngresoMes()));

        // Volver a la lista de hoteles
        view.findViewById(R.id.btnBack).setOnClickListener(v ->
                Navigation.findNavController(v).navigateUp());

        // Acción del botón flotante "Extraer Reporte"
        view.findViewById(R.id.btnExtractReport).setOnClickListener(v ->
                Toast.makeText(requireContext(), "Generando reporte de reservas de " + hotel.getNombre() + "...",
                        Toast.LENGTH_SHORT).show());

        // Configuración del RecyclerView de reservas (solo las de este hotel)
        rvReservations = view.findViewById(R.id.rvSuperadminReservations);
        rvReservations.setLayoutManager(new LinearLayoutManager(requireContext()));
        etSearch = view.findViewById(R.id.etSearch);

        // Chips Todas / Confirmadas / Pendientes / Canceladas y buscador por huésped o código
        ChipFilter.bindChips(view.findViewById(R.id.layoutFilterChips), chipSeleccionado, index -> {
            chipSeleccionado = index;
            mostrarReservas();
        });
        ChipFilter.bindSearch(etSearch, this::mostrarReservas);
        mostrarReservas();
    }

    private void mostrarReservas() {
        List<SuperadminReservation> reservas = SuperadminReservationRepository.filter(hotelId,
                etSearch.getText().toString(), ESTADOS[chipSeleccionado]);
        rvReservations.setAdapter(new SuperadminReservationAdapter(
                reservas,
                requireContext(),
                reservation -> Toast.makeText(requireContext(), "Reserva: " + reservation.getReservationCode(), Toast.LENGTH_SHORT).show()
        ));
        // Distingue "el hotel no tiene reservas" de "el filtro no encontró nada"
        boolean sinReservas = SuperadminReservationRepository.getByHotel(hotelId).isEmpty();
        ChipFilter.showEmpty(rvReservations, requireView().findViewById(R.id.tvEmpty), reservas.size(),
                sinReservas ? "Este hotel aún no tiene reservas." : "Ninguna reserva coincide con el filtro.");
    }
}
