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
import com.example.hotelgo.client.SearchCriteria;
import com.example.hotelgo.data.AvailabilityRepository;
import com.example.hotelgo.data.HotelRepository;

public class SearchResultsFragment extends Fragment {
    private final Runnable refreshCriteria = this::renderCriteria;
    private HotelAdapter adapter;
    private TextView count;
    private TextView empty;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle state) {
        return inflater.inflate(R.layout.client_search_results, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle state) {
        super.onViewCreated(view, state);
        TextView title = view.findViewById(R.id.tvSearchTitle);
        count = view.findViewById(R.id.tvResultsCount);
        empty = view.findViewById(R.id.tvSearchEmpty);
        RecyclerView results = view.findViewById(R.id.rvSearchResults);
        results.setLayoutManager(new LinearLayoutManager(requireContext()));
        adapter = new HotelAdapter(HotelRepository.getSearchResults(), R.layout.item_hotel_result, hotel -> {
            Bundle args = new Bundle();
            args.putInt(HotelDetailFragment.ARG_HOTEL_ID, hotel.getId());
            Navigation.findNavController(view).navigate(R.id.action_searchFragment_to_hotelDetailFragment, args);
        });
        results.setAdapter(adapter);
        HotelSearchBinder.bind(view, (hotels, active, city) -> {
            adapter.setItems(hotels);
            // Con fechas, la lista ya son solo los hoteles con habitaciones libres esas noches
            // Solo se afirma "con disponibilidad" cuando ya llegó la ocupación de esas fechas
            boolean confirmed = SearchCriteria.hasDates()
                    && AvailabilityRepository.isReady(SearchCriteria.getCheckIn(), SearchCriteria.getCheckOut());
            count.setText(hotels.size() + (confirmed
                    ? (hotels.size() == 1 ? " ALOJAMIENTO CON DISPONIBILIDAD" : " ALOJAMIENTOS CON DISPONIBILIDAD")
                    : (hotels.size() == 1 ? " ALOJAMIENTO ENCONTRADO" : " ALOJAMIENTOS ENCONTRADOS")));
            empty.setText(!HotelRepository.isSynced() && hotels.isEmpty() ? "Cargando alojamientos…" : confirmed
                    ? "Ningún hotel tiene habitaciones libres para " + SearchCriteria.datesLabel() + " y "
                      + SearchCriteria.guestsLabel() + ". Prueba con otras fechas."
                    : "No encontramos alojamientos con esos filtros.");
            title.setText(city != null ? city : "Alojamientos disponibles");
            empty.setVisibility(hotels.isEmpty() ? View.VISIBLE : View.GONE);
        });
        SearchCriteria.addListener(refreshCriteria);
        renderCriteria();
    }

    private void renderCriteria() {
        View view = getView();
        if (view != null) ((TextView) view.findViewById(R.id.tvSearchCriteria))
                .setText(SearchCriteria.datesLabel() + " • " + SearchCriteria.guestsLabel());
    }

    @Override public void onDestroyView() {
        SearchCriteria.removeListener(refreshCriteria);
        super.onDestroyView();
    }
}
