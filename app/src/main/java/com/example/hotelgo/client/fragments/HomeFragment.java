package com.example.hotelgo.client.fragments;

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
import com.example.hotelgo.adapter.HotelAdapter;
import com.example.hotelgo.model.Hotel;
import com.google.android.material.bottomnavigation.BottomNavigationView;

import java.util.Arrays;
import java.util.List;

public class HomeFragment extends Fragment {

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                              @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.client_home, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        view.findViewById(R.id.searchBarHome).setOnClickListener(v ->
                Navigation.findNavController(v).navigate(R.id.action_homeFragment_to_searchFragment));

        view.findViewById(R.id.btnAvatarHome).setOnClickListener(v -> {
            BottomNavigationView bottomNav = requireActivity().findViewById(R.id.bottomNavClient);
            bottomNav.setSelectedItemId(R.id.profileFragment);
        });

        List<Hotel> hoteles = Arrays.asList(
                new Hotel("Kuntur Wasi Boutique", "Cusco, Histórico", "S/ 280", 4.8f, R.drawable.hotel_kuntur_wasi),
                new Hotel("Casa Andina Select", "Miraflores, Lima", "S/ 195", 4.5f, R.drawable.hotel_casa_andina),
                new Hotel("Máncora Beach House", "Máncora, Piura", "S/ 320", 4.7f, R.drawable.hotel_mancora_beach),
                new Hotel("Palacio Inka", "Cusco, Centro", "S/ 480", 4.9f, R.drawable.hotel_kuntur_wasi),
                new Hotel("Mirador Apus", "Aguas Calientes", "S/ 260", 4.6f, R.drawable.hotel_casa_andina),
                new Hotel("Tierra Viva Cusco", "Cusco, San Blas", "S/ 210", 4.4f, R.drawable.hotel_mancora_beach)
        );

        RecyclerView rvHotels = view.findViewById(R.id.rvHotels);
        rvHotels.setLayoutManager(new LinearLayoutManager(requireContext()));
        rvHotels.setAdapter(new HotelAdapter(hoteles, requireContext(), hotel ->
                Navigation.findNavController(view).navigate(R.id.action_homeFragment_to_hotelDetailFragment)));
    }
}
