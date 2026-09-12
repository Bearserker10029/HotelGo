package com.example.hotelgo.client.fragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;

import com.example.hotelgo.R;
import com.google.android.material.bottomnavigation.BottomNavigationView;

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

        View.OnClickListener openHotelDetail = v ->
                Navigation.findNavController(v).navigate(R.id.action_homeFragment_to_hotelDetailFragment);
        view.findViewById(R.id.cardHotel1).setOnClickListener(openHotelDetail);
        view.findViewById(R.id.cardHotel2).setOnClickListener(openHotelDetail);
        view.findViewById(R.id.cardHotel3).setOnClickListener(openHotelDetail);

        view.findViewById(R.id.btnAvatarHome).setOnClickListener(v -> {
            BottomNavigationView bottomNav = requireActivity().findViewById(R.id.bottomNavClient);
            bottomNav.setSelectedItemId(R.id.profileFragment);
        });
    }
}
