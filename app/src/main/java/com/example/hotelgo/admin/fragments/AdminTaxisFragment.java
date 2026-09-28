package com.example.hotelgo.admin.fragments;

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
import com.example.hotelgo.adapter.AdminTaxiAdapter;
import com.example.hotelgo.admin.AdminUi;
import com.example.hotelgo.data.TaxiRepository;

/** El admin ve si el huésped ya tiene taxista asignado, si está en camino o si llegó al destino. */
public class AdminTaxisFragment extends Fragment {

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                              @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.admin_list_screen, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        AdminUi.bindTopBar(view, "Taxis al aeropuerto", "Servicio gratuito para huéspedes");

        TextView note = view.findViewById(R.id.tvListNote);
        note.setVisibility(View.VISIBLE);
        note.setText("Los datos del taxista y su estado vienen del sistema de gestión de taxistas (API REST).");

        RecyclerView rv = view.findViewById(R.id.rvList);
        rv.setLayoutManager(new LinearLayoutManager(requireContext()));
        rv.setAdapter(new AdminTaxiAdapter(TaxiRepository.getHotelServices()));
    }
}
