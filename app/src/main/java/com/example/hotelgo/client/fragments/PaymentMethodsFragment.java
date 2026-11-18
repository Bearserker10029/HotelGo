package com.example.hotelgo.client.fragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.hotelgo.R;
import com.example.hotelgo.adapter.PaymentMethodAdapter;
import com.example.hotelgo.data.PaymentRepository;
import com.example.hotelgo.payment.AddCardDialog;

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
        AddCardDialog.show(requireContext(), this::render);
    }
}
