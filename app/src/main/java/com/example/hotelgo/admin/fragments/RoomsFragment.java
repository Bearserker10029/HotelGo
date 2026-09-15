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

import com.example.hotelgo.R;

import java.util.Arrays;
import java.util.List;

/**
 * Los 4 chips (Todas/Disponibles/Ocupadas/Mantenimiento) filtran de verdad
 * las 4 tarjetas mock, comparando el filtro elegido contra el
 * android:tag ("available" | "occupied" | "maintenance") de cada tarjeta.
 */
public class RoomsFragment extends Fragment {

    private List<View> chips;
    private List<View> roomCards;
    private String activeFilter = "all";

    public RoomsFragment() {
        // Required empty public constructor
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                              Bundle savedInstanceState) {
        return inflater.inflate(R.layout.admin_rooms, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        View chipAll = view.findViewById(R.id.chipAll);
        View chipAvailable = view.findViewById(R.id.chipAvailable);
        View chipOccupied = view.findViewById(R.id.chipOccupied);
        View chipMaintenance = view.findViewById(R.id.chipMaintenance);
        chips = Arrays.asList(chipAll, chipAvailable, chipOccupied, chipMaintenance);

        roomCards = Arrays.asList(
                view.findViewById(R.id.cardRoom101),
                view.findViewById(R.id.cardRoom102),
                view.findViewById(R.id.cardRoom201),
                view.findViewById(R.id.cardRoom203));

        chipAll.setOnClickListener(v -> selectFilter(chipAll, "all"));
        chipAvailable.setOnClickListener(v -> selectFilter(chipAvailable, "available"));
        chipOccupied.setOnClickListener(v -> selectFilter(chipOccupied, "occupied"));
        chipMaintenance.setOnClickListener(v -> selectFilter(chipMaintenance, "maintenance"));

        for (View card : roomCards) {
            card.setOnClickListener(this::showRoomDetails);
        }

        EditText etSearch = view.findViewById(R.id.etSearchRoom);
        etSearch.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                Toast.makeText(requireContext(), "Buscando \"" + etSearch.getText() + "\"…", Toast.LENGTH_SHORT).show();
                return true;
            }
            return false;
        });
    }

    private void selectFilter(View selectedChip, String filter) {
        activeFilter = filter;
        for (View chip : chips) {
            boolean isSelected = chip == selectedChip;
            chip.setBackgroundResource(isSelected ? R.drawable.bg_chip_active : R.drawable.bg_chip_inactive);
            ((TextView) chip).setTextColor(ContextCompat.getColor(requireContext(),
                    isSelected ? R.color.hg_ink : R.color.hg_gold_dark));
        }
        applyFilter();
    }

    private void applyFilter() {
        for (View card : roomCards) {
            boolean matches = activeFilter.equals("all") || activeFilter.equals(card.getTag());
            card.setVisibility(matches ? View.VISIBLE : View.GONE);
        }
    }

    private void showRoomDetails(View card) {
        TextView title = (TextView) ((ViewGroup) ((ViewGroup) card).getChildAt(1)).getChildAt(0);
        new AlertDialog.Builder(requireContext())
                .setTitle(title.getText())
                .setMessage("Aquí se mostrará el detalle completo de la habitación (historial, tarifa, notas de mantenimiento).")
                .setPositiveButton("Cerrar", null)
                .show();
    }
}
