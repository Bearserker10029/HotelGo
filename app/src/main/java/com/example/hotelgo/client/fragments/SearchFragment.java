package com.example.hotelgo.client.fragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.hotelgo.R;
import com.example.hotelgo.client.adapters.HotelAdapter;
import com.example.hotelgo.client.data.HotelRepository;
import com.example.hotelgo.client.model.Hotel;

import java.util.List;

public class SearchFragment extends Fragment {

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                              @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.client_search, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        view.findViewById(R.id.btnBack).setOnClickListener(v ->
                Navigation.findNavController(v).navigateUp());

        List<Hotel> results = HotelRepository.getSearchResults();
        ((TextView) view.findViewById(R.id.tvResultsCount))
                .setText(results.size() + " ALOJAMIENTOS ENCONTRADOS");

        RecyclerView rv = view.findViewById(R.id.rvSearchResults);
        rv.setLayoutManager(new LinearLayoutManager(requireContext()));
        rv.setAdapter(new HotelAdapter(results, R.layout.item_hotel_result, hotel -> {
            Bundle args = new Bundle();
            args.putInt(HotelDetailFragment.ARG_HOTEL_ID, hotel.getId());
            Navigation.findNavController(view).navigate(R.id.action_searchFragment_to_hotelDetailFragment, args);
        }));
    }
}
