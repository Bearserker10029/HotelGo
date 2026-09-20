package com.example.hotelgo.client.fragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.hotelgo.R;
import com.example.hotelgo.client.adapters.AmenityAdapter;
import com.example.hotelgo.client.adapters.RoomPreviewAdapter;
import com.example.hotelgo.client.data.AmenityRepository;
import com.example.hotelgo.client.data.HotelRepository;
import com.example.hotelgo.client.data.RoomRepository;
import com.example.hotelgo.client.model.Amenity;
import com.example.hotelgo.client.model.Hotel;

import java.util.List;
import java.util.Locale;

public class HotelDetailFragment extends Fragment {

    public static final String ARG_HOTEL_ID = "hotelId";

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                              @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.client_hotel_detail, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        Bundle args = getArguments();
        Hotel hotel = HotelRepository.findById(args != null ? args.getInt(ARG_HOTEL_ID, 1) : 1);
        ((ImageView) view.findViewById(R.id.imgHotelHero)).setImageResource(hotel.getImageRes());
        ((TextView) view.findViewById(R.id.tvDetailName)).setText(hotel.getName());
        ((TextView) view.findViewById(R.id.tvDetailRating)).setText(String.format(Locale.US, "%.1f", hotel.getRating()));
        ((TextView) view.findViewById(R.id.tvDetailReviews)).setText("(" + hotel.getReviews() + " reseñas)");
        ((TextView) view.findViewById(R.id.tvDetailAddress)).setText(hotel.getAddress());
        ((TextView) view.findViewById(R.id.tvDetailDescription)).setText(hotel.getDescription());

        List<Amenity> amenities = AmenityRepository.getForHotel(hotel.getId());
        RecyclerView rvAmenities = view.findViewById(R.id.rvAmenities);
        rvAmenities.setLayoutManager(new GridLayoutManager(requireContext(), Math.min(5, amenities.size())));
        rvAmenities.setAdapter(new AmenityAdapter(amenities));

        RecyclerView rvRooms = view.findViewById(R.id.rvRoomsPreview);
        rvRooms.setLayoutManager(new LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false));
        rvRooms.setAdapter(new RoomPreviewAdapter(RoomRepository.getRooms(hotel.getId()), room -> openRoomSelection(view, hotel)));

        view.findViewById(R.id.btnBack).setOnClickListener(v ->
                Navigation.findNavController(v).navigateUp());

        view.findViewById(R.id.btnBookmark).setOnClickListener(v ->
                Toast.makeText(requireContext(), "Guardado en favoritos", Toast.LENGTH_SHORT).show());

        view.findViewById(R.id.btnViewAllRooms).setOnClickListener(v -> openRoomSelection(view, hotel));
    }

    private void openRoomSelection(View view, Hotel hotel) {
        Bundle roomArgs = new Bundle();
        roomArgs.putInt(ARG_HOTEL_ID, hotel.getId());
        Navigation.findNavController(view).navigate(R.id.action_hotelDetailFragment_to_roomSelectionFragment, roomArgs);
    }
}
