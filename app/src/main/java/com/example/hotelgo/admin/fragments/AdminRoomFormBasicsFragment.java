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
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.hotelgo.R;
import com.example.hotelgo.adapter.TypeChipAdapter;
import com.example.hotelgo.admin.viewmodel.AdminRoomFormViewModel;
import com.example.hotelgo.data.RoomRepository;
import com.example.hotelgo.model.Room;

import java.util.Arrays;

/** Paso 1 del wizard: número, tipo, capacidad y tamaño de la habitación. */
public class AdminRoomFormBasicsFragment extends Fragment implements StepValidator {

    private static final int MAX_ADULTS = 6;
    private static final int MAX_CHILDREN = 4;

    private AdminRoomFormViewModel viewModel;
    private TypeChipAdapter typeAdapter;
    private EditText etNumber;
    private EditText etArea;
    private TextView tvSummary;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.admin_room_form_step1, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        // Mismo ViewModel que el formulario contenedor (los pasos son fragments hijos del ViewPager2)
        viewModel = new ViewModelProvider(requireParentFragment()).get(AdminRoomFormViewModel.class);

        etNumber = view.findViewById(R.id.etRoomNumber);
        etArea = view.findViewById(R.id.etRoomArea);
        tvSummary = view.findViewById(R.id.tvRoomSummary);
        etNumber.setText(viewModel.getNumero());
        etArea.setText(viewModel.getArea() > 0 ? String.valueOf(viewModel.getArea()) : "");

        RecyclerView rvTypes = view.findViewById(R.id.rvRoomTypes);
        rvTypes.setLayoutManager(new LinearLayoutManager(requireContext(), RecyclerView.HORIZONTAL, false));
        typeAdapter = new TypeChipAdapter(Arrays.asList(RoomRepository.ADMIN_ROOM_TYPES),
                viewModel.getTipo(), type -> {
                    viewModel.setTipo(type);
                    refresh();
                });
        rvTypes.setAdapter(typeAdapter);

        bindStepper(view.findViewById(R.id.stepperAdults), "Adultos", "13 años a más", true);
        bindStepper(view.findViewById(R.id.stepperChildren), "Niños", "Hasta 12 años", false);

        TextWatcher watcher = new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) { refresh(); }
            @Override public void afterTextChanged(Editable s) {}
        };
        etNumber.addTextChangedListener(watcher);
        etArea.addTextChangedListener(watcher);
        refresh();
    }

    @Override
    public boolean validate() {
        String number = etNumber.getText().toString().trim();
        int area = parseInt(etArea);

        if (number.isEmpty()) {
            etNumber.setError("Ingresa el número");
            return false;
        }
        String label = "Hab. " + number;
        // En edición se permite conservar el propio número
        if (RoomRepository.existsAdminRoom(label) && !label.equalsIgnoreCase(viewModel.getRoomId())) {
            etNumber.setError("Ya existe la habitación " + number);
            return false;
        }
        if (area < 8) {
            etArea.setError("Mínimo 8 m²");
            return false;
        }

        viewModel.setNumero(number);
        viewModel.setArea(area);
        etNumber.setError(null);
        etArea.setError(null);
        return true;
    }

    private void bindStepper(View stepper, String label, String hint, boolean isAdults) {
        ((TextView) stepper.findViewById(R.id.tvStepperLabel)).setText(label);
        ((TextView) stepper.findViewById(R.id.tvStepperHint)).setText(hint);
        TextView value = stepper.findViewById(R.id.tvStepperValue);
        value.setText(String.valueOf(isAdults ? viewModel.getAdultos() : viewModel.getNinos()));

        stepper.findViewById(R.id.btnStepperMinus).setOnClickListener(v -> {
            if (isAdults && viewModel.getAdultos() > 1) viewModel.setAdultos(viewModel.getAdultos() - 1);
            if (!isAdults && viewModel.getNinos() > 0) viewModel.setNinos(viewModel.getNinos() - 1);
            value.setText(String.valueOf(isAdults ? viewModel.getAdultos() : viewModel.getNinos()));
            refresh();
        });
        stepper.findViewById(R.id.btnStepperPlus).setOnClickListener(v -> {
            if (isAdults && viewModel.getAdultos() < MAX_ADULTS) viewModel.setAdultos(viewModel.getAdultos() + 1);
            if (!isAdults && viewModel.getNinos() < MAX_CHILDREN) viewModel.setNinos(viewModel.getNinos() + 1);
            value.setText(String.valueOf(isAdults ? viewModel.getAdultos() : viewModel.getNinos()));
            refresh();
        });
    }

    private void refresh() {
        typeAdapter.setSelected(viewModel.getTipo());
        Room preview = new Room("", viewModel.getTipo(), "", "",
                viewModel.getAdultos(), viewModel.getNinos(), parseInt(etArea));
        int area = preview.getArea();
        tvSummary.setText(viewModel.getTipo() + " • " + preview.getCapacidad()
                + (area > 0 ? " • " + area + " m²" : ""));
    }

    private static int parseInt(EditText field) {
        try {
            return Integer.parseInt(field.getText().toString().trim());
        } catch (NumberFormatException e) {
            return 0;
        }
    }
}
