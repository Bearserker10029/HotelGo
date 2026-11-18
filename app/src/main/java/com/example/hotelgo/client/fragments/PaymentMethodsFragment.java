package com.example.hotelgo.client.fragments;

import android.os.Bundle;
import android.text.InputType;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.hotelgo.R;
import com.example.hotelgo.adapter.PaymentMethodAdapter;
import com.example.hotelgo.data.PaymentRepository;
import com.example.hotelgo.util.CardExpiryFormatter;

import java.time.YearMonth;

public class PaymentMethodsFragment extends Fragment {
    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle state) {
        return inflater.inflate(R.layout.client_saved_list, container, false);
    }
    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle state) {
        super.onViewCreated(view, state);
        ((TextView) view.findViewById(R.id.tvSavedTitle)).setText("Métodos de pago");
        ((TextView) view.findViewById(R.id.btnAddSaved)).setText("Agregar tarjeta");
        view.findViewById(R.id.btnAddSaved).setOnClickListener(v -> showAddCard());
        render();
    }
    @Override public void onResume() { super.onResume(); if (getView() != null) render(); }
    private void render() {
        View view = getView();
        if (view == null) return;
        RecyclerView list = view.findViewById(R.id.rvPayment);
        list.setLayoutManager(new LinearLayoutManager(requireContext()));
        list.setAdapter(new PaymentMethodAdapter(PaymentRepository.getMethods()));
        TextView empty = view.findViewById(R.id.tvSavedEmpty);
        empty.setText("No tienes tarjetas guardadas. Agrega una para poder reservar.");
        empty.setVisibility(PaymentRepository.getMethods().isEmpty() ? View.VISIBLE : View.GONE);
    }
    private void showAddCard() {
        LinearLayout fields = new LinearLayout(requireContext());
        fields.setOrientation(LinearLayout.VERTICAL);
        int padding = Math.round(20 * getResources().getDisplayMetrics().density);
        fields.setPadding(padding, 0, padding, 0);
        EditText number = field("Número de tarjeta", InputType.TYPE_CLASS_NUMBER);
        EditText expiry = field("Vencimiento (MM/AA)", InputType.TYPE_CLASS_NUMBER);
        CardExpiryFormatter.attach(expiry); // la "/" aparece sola al escribir el mes
        EditText cvv = field("CVV", InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_VARIATION_PASSWORD);
        fields.addView(number);
        fields.addView(expiry);
        fields.addView(cvv);
        new AlertDialog.Builder(requireContext())
                .setTitle("Nueva tarjeta")
                .setMessage("Es una simulación. Solo guardaremos la marca y los últimos 4 dígitos.")
                .setView(fields)
                .setNegativeButton("Cancelar", null)
                .setPositiveButton("Guardar", (dialog, which) -> {
                    String digits = number.getText().toString().replaceAll("\\D", "");
                    if (digits.length() < 12 || digits.length() > 19) {
                        Toast.makeText(requireContext(), "Revisa el número de tarjeta", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    String expiryError = CardExpiryFormatter.validate(expiry.getText().toString(), YearMonth.now());
                    if (expiryError != null) {
                        Toast.makeText(requireContext(), expiryError, Toast.LENGTH_SHORT).show();
                        return;
                    }
                    PaymentRepository.add(digits);
                    render();
                }).show();
    }
    private EditText field(String hint, int inputType) {
        EditText field = new EditText(requireContext());
        field.setHint(hint);
        field.setInputType(inputType);
        field.setSingleLine(true);
        return field;
    }
}
