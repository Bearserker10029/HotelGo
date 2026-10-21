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

import com.example.hotelgo.R;
import com.example.hotelgo.admin.viewmodel.AdminRoomFormViewModel;

/** Paso 2 del wizard: precio base, persona extra e impuestos. */
public class AdminRoomFormPricingFragment extends Fragment implements StepValidator {

    private AdminRoomFormViewModel viewModel;
    private EditText etBase;
    private EditText etExtra;
    private EditText etTaxes;
    private TextView tvSummary;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.admin_room_form_step2, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        // Mismo ViewModel que el formulario contenedor (los pasos son fragments hijos del ViewPager2)
        viewModel = new ViewModelProvider(requireParentFragment()).get(AdminRoomFormViewModel.class);

        etBase = view.findViewById(R.id.etPriceBase);
        etExtra = view.findViewById(R.id.etPriceExtra);
        etTaxes = view.findViewById(R.id.etTaxes);
        tvSummary = view.findViewById(R.id.tvPricingSummary);

        etBase.setText(viewModel.getPrecioBase() > 0 ? String.valueOf(viewModel.getPrecioBase()) : "");
        etExtra.setText(viewModel.getPrecioNocheExtra() > 0 ? String.valueOf(viewModel.getPrecioNocheExtra()) : "");
        etTaxes.setText(String.valueOf(viewModel.getImpuestos()));

        TextWatcher watcher = new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) { refresh(); }
            @Override public void afterTextChanged(Editable s) {}
        };
        etBase.addTextChangedListener(watcher);
        etExtra.addTextChangedListener(watcher);
        etTaxes.addTextChangedListener(watcher);
        refresh();
    }

    @Override
    public boolean validate() {
        int base = parseInt(etBase);
        int extra = parseInt(etExtra);
        int taxes = parseInt(etTaxes);

        if (base <= 0) {
            etBase.setError("Precio mayor a 0");
            return false;
        }
        if (extra < 0) {
            etExtra.setError("No puede ser negativo");
            return false;
        }
        if (taxes < 0 || taxes > 30) {
            etTaxes.setError("Entre 0 y 30%");
            return false;
        }

        viewModel.setPrecioBase(base);
        viewModel.setPrecioNocheExtra(extra);
        viewModel.setImpuestos(taxes);
        etBase.setError(null);
        etExtra.setError(null);
        etTaxes.setError(null);
        return true;
    }

    private void refresh() {
        int base = parseInt(etBase);
        int taxes = parseInt(etTaxes);
        double total = base * (1 + taxes / 100.0);
        tvSummary.setText(base > 0
                ? "Tarifa noche: S/ " + base + " + " + taxes + "% imp. = S/ " + Math.round(total)
                : "Tarifa por noche");
    }

    private static int parseInt(EditText field) {
        try {
            return Integer.parseInt(field.getText().toString().trim());
        } catch (NumberFormatException e) {
            return 0;
        }
    }
}
