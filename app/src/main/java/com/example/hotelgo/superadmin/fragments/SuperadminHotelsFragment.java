package com.example.hotelgo.superadmin.fragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.hotelgo.R;
import com.example.hotelgo.adapter.SuperadminHotelAdapter;
import com.example.hotelgo.data.SuperadminHotelRepository;
import com.example.hotelgo.model.SuperadminHotel;
import com.example.hotelgo.superadmin.ChipFilter;
import com.example.hotelgo.superadmin.SuperadminSession;

import java.util.List;

public class SuperadminHotelsFragment extends Fragment {

    // Estado de cada chip, en el orden del layout: Todos, Activos, Pendientes, Suspendidos
    private static final String[] ESTADOS = {null, "Activo", "Pendiente", "Suspendido"};

    private int chipSeleccionado = 0;
    private RecyclerView rvHotels;
    private EditText etSearch;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.superadmin_hotels, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        view.findViewById(R.id.fabAddHotel).setOnClickListener(v ->
                Navigation.findNavController(v).navigate(R.id.action_hotels_to_addHotel));

        rvHotels = view.findViewById(R.id.rvHotels);
        rvHotels.setLayoutManager(new LinearLayoutManager(requireContext()));
        etSearch = view.findViewById(R.id.etSearch);

        // En onViewCreated antes de ChipFilter.bindChips:
        chipSeleccionado = SuperadminSession.getLastHotelFilter(requireContext());

        ChipFilter.bindChips(view.findViewById(R.id.layoutFilterChips), chipSeleccionado, index -> {
            chipSeleccionado = index;
            SuperadminSession.saveLastHotelFilter(requireContext(), index);
            mostrarHoteles();
        });
        ChipFilter.bindSearch(etSearch, this::mostrarHoteles);
        mostrarHoteles();
    }

    private void mostrarHoteles() {
        // Obtenemos la lista filtrada desde el repositorio
        List<SuperadminHotel> hoteles =
                SuperadminHotelRepository.filter(etSearch.getText().toString(), ESTADOS[chipSeleccionado]);
        rvHotels.setAdapter(new SuperadminHotelAdapter(hoteles, requireContext(), hotel ->
                Navigation.findNavController(requireView()).navigate(R.id.action_hotels_to_hotelDetails,
                        SuperadminHotelDetailsFragment.args(hotel.getId()))));
        ChipFilter.showEmpty(rvHotels, requireView().findViewById(R.id.tvEmpty), hoteles.size(),
                "Ningún hotel coincide con la búsqueda.");
    }
}
