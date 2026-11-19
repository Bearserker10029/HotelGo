package com.example.hotelgo.client.fragments;

import android.os.Bundle;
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

import com.example.hotelgo.R;
import com.example.hotelgo.data.AddressRepository;

public class SavedAddressesFragment extends Fragment {
    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle state) {
        return inflater.inflate(R.layout.client_addresses, container, false);
    }
    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle state) {
        super.onViewCreated(view, state);
        view.findViewById(R.id.btnAddAddress).setOnClickListener(v -> showAddAddress());
        render();
    }
    private void render() {
        View view = getView();
        if (view == null) return;
        LinearLayout container = view.findViewById(R.id.containerAddresses);
        container.removeAllViews();
        if (AddressRepository.getAll().isEmpty()) {
            container.addView(text("No tienes direcciones guardadas", false));
        }
        for (String address : AddressRepository.getAll()) {
            TextView row = text(address, true);
            row.setOnLongClickListener(v -> {
                new AlertDialog.Builder(requireContext()).setTitle("Eliminar dirección")
                        .setMessage(address)
                        .setNegativeButton("Cancelar", null)
                        .setPositiveButton("Eliminar", (d, w) -> { AddressRepository.remove(address); render(); })
                        .show();
                return true;
            });
            container.addView(row);
        }
    }
    private TextView text(String value, boolean card) {
        TextView view = new TextView(requireContext());
        view.setText(value);
        view.setTextColor(getResources().getColor(card ? R.color.hg_ink : R.color.hg_gray));
        view.setTextSize(15);
        int pad = Math.round(16 * getResources().getDisplayMetrics().density);
        view.setPadding(pad, pad, pad, pad);
        if (card) {
            view.setBackgroundResource(R.drawable.bg_card);
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT);
            params.bottomMargin = Math.round(12 * getResources().getDisplayMetrics().density);
            view.setLayoutParams(params);
        }
        return view;
    }
    private void showAddAddress() {
        EditText input = new EditText(requireContext());
        input.setHint("Dirección y referencia");
        int pad = Math.round(20 * getResources().getDisplayMetrics().density);
        input.setPadding(pad, 0, pad, 0);
        new AlertDialog.Builder(requireContext()).setTitle("Nueva dirección").setView(input)
                .setNegativeButton("Cancelar", null)
                .setPositiveButton("Guardar", (d, w) -> {
                    String address = input.getText().toString().trim();
                    if (address.length() < 5) {
                        Toast.makeText(requireContext(), "Ingresa una dirección válida", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    AddressRepository.add(address);
                    render();
                }).show();
    }
}
