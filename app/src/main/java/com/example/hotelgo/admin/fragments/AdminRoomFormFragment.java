package com.example.hotelgo.admin.fragments;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;

import com.example.hotelgo.R;
import com.example.hotelgo.admin.AdminUi;
import com.example.hotelgo.data.RoomRepository;
import com.example.hotelgo.model.Room;

/** Registro de una habitación: tipo, capacidad (adultos y niños), tamaño en m² y precio. */
public class AdminRoomFormFragment extends Fragment {

    private static final int MAX_ADULTS = 6;
    private static final int MAX_CHILDREN = 4;

    private String selectedType = RoomRepository.ADMIN_ROOM_TYPES[0];
    private int adults = 2;
    private int children = 0;

    private TextView[] typeChips;
    private TextView tvSummary;
    private EditText etArea;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                              @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.admin_room_form, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        AdminUi.bindTopBar(view, "Nueva habitación", "Inventario del hotel");

        EditText etNumber = view.findViewById(R.id.etRoomNumber);
        EditText etPrice = view.findViewById(R.id.etRoomPrice);
        etArea = view.findViewById(R.id.etRoomArea);
        tvSummary = view.findViewById(R.id.tvRoomSummary);

        // Chips de tipo de habitación (estándar, económica, lux, …)
        LinearLayout typesContainer = view.findViewById(R.id.layoutRoomTypes);
        typeChips = new TextView[RoomRepository.ADMIN_ROOM_TYPES.length];
        for (int i = 0; i < typeChips.length; i++) {
            TextView chip = (TextView) LayoutInflater.from(requireContext())
                    .inflate(R.layout.item_filter_chip, typesContainer, false);
            String type = RoomRepository.ADMIN_ROOM_TYPES[i];
            chip.setText(type);
            chip.setOnClickListener(v -> {
                selectedType = type;
                refresh();
            });
            typesContainer.addView(chip);
            typeChips[i] = chip;
        }

        bindStepper(view.findViewById(R.id.stepperAdults), "Adultos", "13 años a más", true);
        bindStepper(view.findViewById(R.id.stepperChildren), "Niños", "Hasta 12 años", false);

        etArea.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) { refresh(); }
            @Override public void afterTextChanged(Editable s) {}
        });
        refresh();

        view.findViewById(R.id.btnSaveRoom).setOnClickListener(v -> {
            String number = etNumber.getText().toString().trim();
            int area = parseInt(etArea);
            int price = parseInt(etPrice);

            if (number.isEmpty()) {
                etNumber.setError("Ingresa el número");
                return;
            }
            String label = "Hab. " + number;
            if (RoomRepository.existsAdminRoom(label)) {
                etNumber.setError("Ya existe la habitación " + number);
                return;
            }
            if (area < 8) {
                etArea.setError("Mínimo 8 m²");
                return;
            }
            if (price <= 0) {
                etPrice.setError("Precio mayor a 0");
                return;
            }

            RoomRepository.addAdminRoom(new Room(label, selectedType, "S/ " + price, "available", adults, children, area));
            Toast.makeText(requireContext(), label + " registrada", Toast.LENGTH_SHORT).show();
            Navigation.findNavController(v).navigateUp();
        });
    }

    private void bindStepper(View stepper, String label, String hint, boolean isAdults) {
        ((TextView) stepper.findViewById(R.id.tvStepperLabel)).setText(label);
        ((TextView) stepper.findViewById(R.id.tvStepperHint)).setText(hint);
        TextView value = stepper.findViewById(R.id.tvStepperValue);
        value.setText(String.valueOf(isAdults ? adults : children));

        stepper.findViewById(R.id.btnStepperMinus).setOnClickListener(v -> {
            if (isAdults && adults > 1) adults--;
            if (!isAdults && children > 0) children--;
            value.setText(String.valueOf(isAdults ? adults : children));
            refresh();
        });
        stepper.findViewById(R.id.btnStepperPlus).setOnClickListener(v -> {
            if (isAdults && adults < MAX_ADULTS) adults++;
            if (!isAdults && children < MAX_CHILDREN) children++;
            value.setText(String.valueOf(isAdults ? adults : children));
            refresh();
        });
    }

    private void refresh() {
        for (TextView chip : typeChips) {
            boolean active = chip.getText().toString().equals(selectedType);
            chip.setBackgroundResource(active ? R.drawable.bg_chip_active : R.drawable.bg_chip_inactive);
            chip.setTextColor(ContextCompat.getColor(requireContext(), active ? R.color.hg_ink : R.color.hg_gray_nav));
        }
        Room preview = new Room("", selectedType, "", "", adults, children, parseInt(etArea));
        int area = preview.getArea();
        tvSummary.setText(selectedType + " • " + preview.getCapacidad() + (area > 0 ? " • " + area + " m²" : ""));
    }

    private static int parseInt(EditText field) {
        try {
            return Integer.parseInt(field.getText().toString().trim());
        } catch (NumberFormatException e) {
            return 0;
        }
    }
}
