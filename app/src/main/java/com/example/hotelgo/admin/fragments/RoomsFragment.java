package com.example.hotelgo.admin.fragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.hotelgo.R;
import com.example.hotelgo.adapter.RoomAdapter;
import com.example.hotelgo.model.Room;

import java.util.Arrays;
import java.util.List;

public class RoomsFragment extends Fragment {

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

        List<Room> rooms = Arrays.asList(
                new Room("Hab. 101", "Doble Superior", "S/ 280", "available"),
                new Room("Hab. 102", "Doble Superior", "S/ 280", "occupied"),
                new Room("Hab. 201", "Suite Imperial", "S/ 450", "available"),
                new Room("Hab. 203", "Simple", "S/ 150", "maintenance"),
                new Room("Hab. 301", "Deluxe Vista", "S/ 380", "available"),
                new Room("Hab. 305", "Suite Junior", "S/ 350", "occupied")
        );

        RecyclerView rvRooms = view.findViewById(R.id.rvRooms);
        rvRooms.setLayoutManager(new LinearLayoutManager(requireContext()));
        adapter = new RoomAdapter(rooms, requireContext(), room ->
                new AlertDialog.Builder(requireContext())
                        .setTitle(room.getNumero())
                        .setMessage(room.getTipo() + " • " + room.getPrecio() + " / noche"
                                + "\n\nAquí se mostrará el detalle completo de la habitación (historial, tarifa, notas de mantenimiento).")
                        .setPositiveButton("Cerrar", null)
                        .show());
        rvRooms.setAdapter(adapter);

        view.findViewById(R.id.chipAll).setOnClickListener(v -> { selectChip(view, R.id.chipAll); adapter.filtrar("all"); });
        view.findViewById(R.id.chipAvailable).setOnClickListener(v -> { selectChip(view, R.id.chipAvailable); adapter.filtrar("available"); });
        view.findViewById(R.id.chipOccupied).setOnClickListener(v -> { selectChip(view, R.id.chipOccupied); adapter.filtrar("occupied"); });
        view.findViewById(R.id.chipMaintenance).setOnClickListener(v -> { selectChip(view, R.id.chipMaintenance); adapter.filtrar("maintenance"); });

        EditText etSearch = view.findViewById(R.id.etSearchRoom);
        etSearch.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                Toast.makeText(requireContext(), "Buscando \"" + etSearch.getText() + "\"…", Toast.LENGTH_SHORT).show();
                return true;
            }
            return false;
        });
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
