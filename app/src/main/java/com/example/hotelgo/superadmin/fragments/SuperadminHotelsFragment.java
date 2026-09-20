package com.example.hotelgo.superadmin.fragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.hotelgo.R;
import com.example.hotelgo.adapter.SuperadminHotelAdapter;
import com.example.hotelgo.model.SuperadminHotel;

import java.util.Arrays;
import java.util.List;

public class SuperadminHotelsFragment extends Fragment {

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.superadmin_hotels, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        view.findViewById(R.id.fabAddHotel).setOnClickListener(v ->
                Navigation.findNavController(v).navigate(R.id.action_hotels_to_addHotel));

        List<SuperadminHotel> hoteles = Arrays.asList(
                new SuperadminHotel("Kuntur Wasi Boutique", "Cusco", "Boutique", "active", "S/ 45,200"),
                new SuperadminHotel("Casa Andina Select", "Miraflores", "Select", "active", "S/ 128,500"),
                new SuperadminHotel("Hotel Colca Lodge", "Arequipa", "Resort", "pending", "S/ 0"),
                new SuperadminHotel("Máncora Beach House", "Máncora", "Playa", "active", "S/ 67,300"),
                new SuperadminHotel("Palacio Inka", "Cusco", "Lujo", "active", "S/ 215,800"),
                new SuperadminHotel("Tierra Viva Piura", "Piura", "Estándar", "suspended", "S/ 12,100")
        );

        RecyclerView rvHotels = view.findViewById(R.id.rvHotels);
        rvHotels.setLayoutManager(new LinearLayoutManager(requireContext()));
        rvHotels.setAdapter(new SuperadminHotelAdapter(hoteles, requireContext(), hotel ->
                Navigation.findNavController(view).navigate(R.id.action_hotels_to_hotelDetails)));
    }
}
