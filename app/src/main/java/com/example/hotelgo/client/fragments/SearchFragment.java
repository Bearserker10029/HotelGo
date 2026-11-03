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
import com.example.hotelgo.adapter.HotelAdapter;
import com.example.hotelgo.client.HotelSearchBinder;
import com.example.hotelgo.data.HotelRepository;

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

        TextView tvCount = view.findViewById(R.id.tvResultsCount);
        TextView tvTitle = view.findViewById(R.id.tvSearchTitle);

        RecyclerView rv = view.findViewById(R.id.rvSearchResults);
        rv.setLayoutManager(new LinearLayoutManager(requireContext()));
        HotelAdapter adapter = new HotelAdapter(HotelRepository.getSearchResults(), R.layout.item_hotel_result, hotel -> {
            Bundle args = new Bundle();
            args.putInt(HotelDetailFragment.ARG_HOTEL_ID, hotel.getId());
            Navigation.findNavController(view).navigate(R.id.action_searchFragment_to_hotelDetailFragment, args);
        });
        rv.setAdapter(adapter);

        HotelSearchBinder.bind(view, (resultados, activo, ciudad) -> {
            adapter.setItems(resultados);
            tvCount.setText(resultados.size() + (resultados.size() == 1 ? " ALOJAMIENTO ENCONTRADO" : " ALOJAMIENTOS ENCONTRADOS"));
            tvTitle.setText(ciudad != null ? ciudad + ", Perú" : "Perú");
        });
    }
}
