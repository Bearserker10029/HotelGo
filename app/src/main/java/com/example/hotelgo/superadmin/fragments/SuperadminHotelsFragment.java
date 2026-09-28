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
import com.example.hotelgo.data.SuperadminHotelRepository;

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

        RecyclerView rvHotels = view.findViewById(R.id.rvHotels);
        rvHotels.setLayoutManager(new LinearLayoutManager(requireContext()));

        // Obtenemos la lista desde el repositorio
        rvHotels.setAdapter(new SuperadminHotelAdapter(SuperadminHotelRepository.getHotels(), requireContext(), hotel ->
                Navigation.findNavController(view).navigate(R.id.action_hotels_to_hotelDetails,
                        SuperadminHotelDetailsFragment.args(hotel.getId()))));
    }
}