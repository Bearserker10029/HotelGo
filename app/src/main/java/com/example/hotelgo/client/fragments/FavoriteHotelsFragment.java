package com.example.hotelgo.client.fragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.hotelgo.R;
import com.example.hotelgo.adapter.HotelAdapter;
import com.example.hotelgo.data.FavoritesRepository;
import com.example.hotelgo.data.HotelRepository;
import com.example.hotelgo.data.RoomRepository;
import com.example.hotelgo.model.Hotel;

import java.util.ArrayList;
import java.util.List;

/** Pestaña "Favoritos" del perfil: lista de los hoteles que el cliente guardó con el marcador del detalle. */
public class FavoriteHotelsFragment extends Fragment {

    private final Runnable refresh = this::render;
    private HotelAdapter adapter;
    private TextView empty;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle state) {
        return inflater.inflate(R.layout.client_favorites, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle state) {
        super.onViewCreated(view, state);
        empty = view.findViewById(R.id.tvFavoritesEmpty);
        RecyclerView list = view.findViewById(R.id.rvFavorites);
        list.setLayoutManager(new LinearLayoutManager(requireContext()));
        adapter = new HotelAdapter(new ArrayList<>(), R.layout.item_hotel_result, hotel -> {
            Bundle args = new Bundle();
            args.putInt(HotelDetailFragment.ARG_HOTEL_ID, hotel.getId());
            Navigation.findNavController(view).navigate(R.id.hotelDetailFragment, args);
        });
        adapter.setOnHotelLongClick(this::confirmRemove);
        list.setAdapter(adapter);
        render();
    }

    @Override
    public void onResume() {
        super.onResume();
        HotelRepository.addListener(refresh);
        RoomRepository.addListener(refresh);
        render(); // el marcador del detalle pudo cambiar mientras esta pestaña estaba oculta
    }

    @Override
    public void onPause() {
        HotelRepository.removeListener(refresh);
        RoomRepository.removeListener(refresh);
        super.onPause();
    }

    private void render() {
        if (getView() == null || !isAdded()) return;
        List<Hotel> favorites = new ArrayList<>();
        for (int id : FavoritesRepository.getIds(requireContext())) {
            Hotel hotel = HotelRepository.findById(id);
            if (hotel != null) favorites.add(hotel);
        }
        adapter.setItems(favorites);
        empty.setVisibility(favorites.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private void confirmRemove(Hotel hotel) {
        new AlertDialog.Builder(requireContext())
                .setTitle("Quitar de favoritos")
                .setMessage(hotel.getName())
                .setNegativeButton("Cancelar", null)
                .setPositiveButton("Quitar", (d, w) -> {
                    FavoritesRepository.remove(requireContext(), hotel.getId());
                    Toast.makeText(requireContext(), "Quitado de favoritos", Toast.LENGTH_SHORT).show();
                    render();
                })
                .show();
    }
}
