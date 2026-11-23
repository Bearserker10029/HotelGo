package com.example.hotelgo.admin.fragments;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.Navigation;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.hotelgo.R;
import com.example.hotelgo.admin.AdminHeader;
import com.example.hotelgo.adapter.RoomAdapter;
import com.example.hotelgo.admin.AdminSession;
import com.example.hotelgo.admin.viewmodel.AdminRoomsViewModel;
import com.google.android.material.floatingactionbutton.FloatingActionButton;

import java.util.Collections;

public class RoomsFragment extends Fragment {

    private AdminRoomsViewModel viewModel;
    private RoomAdapter adapter;

    public RoomsFragment() {}

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        return inflater.inflate(R.layout.admin_rooms, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        AdminHeader.bind(view, "Habitaciones");

        viewModel = new ViewModelProvider(this).get(AdminRoomsViewModel.class);

        RecyclerView rvRooms = view.findViewById(R.id.rvRooms);
        rvRooms.setLayoutManager(new LinearLayoutManager(requireContext()));
        adapter = new RoomAdapter(Collections.emptyList(), requireContext(), room -> {
            Bundle args = new Bundle();
            args.putString(AdminRoomDetailFragment.ARG_ROOM_ID, room.getNumero());
            Navigation.findNavController(view)
                    .navigate(R.id.action_adminRoomsFragment_to_adminRoomDetailFragment, args);
        });
        rvRooms.setAdapter(adapter);

        // LiveData: lista filtrada (estado + búsqueda) calculada en el ViewModel
        viewModel.getVisibles().observe(getViewLifecycleOwner(), lista -> {
            adapter.setItems(lista);
            boolean vacia = lista == null || lista.isEmpty();
            rvRooms.setVisibility(vacia ? View.GONE : View.VISIBLE);
            view.findViewById(R.id.tvEmpty).setVisibility(vacia ? View.VISIBLE : View.GONE);
        });

        // NUEVO: FAB "+ Nueva habitación" (misma navegación que el botón del encabezado)
        FloatingActionButton fabAddRoom = view.findViewById(R.id.fabAddRoom);
        fabAddRoom.setOnClickListener(v ->
                Navigation.findNavController(v)
                        .navigate(R.id.action_adminRoomsFragment_to_adminRoomFormFragment));

        view.findViewById(R.id.chipAll).setOnClickListener(v -> { selectChip(view, R.id.chipAll); viewModel.setEstado("all"); persistFilter("all"); });
        view.findViewById(R.id.chipAvailable).setOnClickListener(v -> { selectChip(view, R.id.chipAvailable); viewModel.setEstado("available"); persistFilter("available"); });
        view.findViewById(R.id.chipOccupied).setOnClickListener(v -> { selectChip(view, R.id.chipOccupied); viewModel.setEstado("occupied"); persistFilter("occupied"); });
        view.findViewById(R.id.chipMaintenance).setOnClickListener(v -> { selectChip(view, R.id.chipMaintenance); viewModel.setEstado("maintenance"); persistFilter("maintenance"); });

        // Restaurar el último filtro usado en el panel admin (SharedPreferences)
        String lastFilter = AdminSession.getLastRoomsFilter(requireContext());
        viewModel.setEstado(lastFilter);
        selectChip(view, chipIdFor(lastFilter));

        // Buscador en vivo: filtra por número o tipo de habitación
        EditText etSearch = view.findViewById(R.id.etSearchRoom);
        etSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                viewModel.setQuery(s == null ? "" : s.toString());
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });
    }

    // La ocupación de hoy llega de Firestore después de abrir la pantalla: se vuelve a leer cuando cambie
    private final Runnable alCambiarInventario = () -> {
        if (isAdded() && getContext() != null) viewModel.cargarDatos(requireContext().getApplicationContext());
    };

    @Override
    public void onResume() {
        super.onResume();
        // Vuelve a leer el inventario por si se registró una habitación nueva
        viewModel.cargarDatos(requireContext().getApplicationContext());
        com.example.hotelgo.data.RoomRepository.addListener(alCambiarInventario);
    }

    @Override
    public void onPause() {
        super.onPause();
        com.example.hotelgo.data.RoomRepository.removeListener(alCambiarInventario);
    }

    private void persistFilter(String estado) {
        AdminSession.setLastRoomsFilter(requireContext(), estado);
    }

    private static int chipIdFor(String estado) {
        switch (estado) {
            case "available": return R.id.chipAvailable;
            case "occupied": return R.id.chipOccupied;
            case "maintenance": return R.id.chipMaintenance;
            default: return R.id.chipAll;
        }
    }

    private void selectChip(View root, int selectedId) {
        int[] chipIds = {R.id.chipAll, R.id.chipAvailable, R.id.chipOccupied, R.id.chipMaintenance};
        for (int id : chipIds) {
            TextView chip = root.findViewById(id);
            boolean isSelected = id == selectedId;
            chip.setBackgroundResource(isSelected ? R.drawable.bg_chip_active : R.drawable.bg_chip_inactive);
            chip.setTextColor(ContextCompat.getColor(requireContext(),
                    isSelected ? R.color.hg_ink : R.color.hg_gold_dark));
        }
    }
}