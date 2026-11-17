package com.example.hotelgo.client.fragments;

import android.content.res.ColorStateList;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.core.widget.ImageViewCompat;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.hotelgo.R;
import com.example.hotelgo.util.ImageLoader;
import com.example.hotelgo.adapter.AmenityAdapter;
import com.example.hotelgo.adapter.ReviewAdapter;
import com.example.hotelgo.adapter.RoomPreviewAdapter;
import com.example.hotelgo.data.AmenityRepository;
import com.example.hotelgo.data.FavoritesRepository;
import com.example.hotelgo.data.HotelRepository;
import com.example.hotelgo.data.ReviewRepository;
import com.example.hotelgo.data.RoomRepository;
import com.example.hotelgo.model.Amenity;
import com.example.hotelgo.model.Hotel;
import com.example.hotelgo.model.Review;
import com.example.hotelgo.model.Room;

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
        Hotel hotel = HotelRepository.findById(args != null ? args.getInt(ARG_HOTEL_ID, 0) : 0);
        if (hotel == null) {
            Toast.makeText(requireContext(), "El hotel ya no está disponible", Toast.LENGTH_SHORT).show();
            Navigation.findNavController(view).navigateUp();
            return;
        }
        ImageLoader.show((ImageView) view.findViewById(R.id.imgHotelHero), hotel.getImageUrl(), hotel.getImageRes(), ImageLoader.MAX_PX_GRANDE);
        ((TextView) view.findViewById(R.id.tvDetailName)).setText(hotel.getName());
        ((TextView) view.findViewById(R.id.tvDetailRating)).setText(String.format(Locale.US, "%.1f", hotel.getRating()));
        ((TextView) view.findViewById(R.id.tvDetailReviews)).setText("(" + hotel.getReviews() + " reseñas)");
        ((TextView) view.findViewById(R.id.tvDetailAddress)).setText(hotel.getAddress());
        ((TextView) view.findViewById(R.id.tvDetailDescription)).setText(hotel.getDescription());
        ((TextView) view.findViewById(R.id.tvHotelPolicies)).setText(
                policy("Mascotas", hotel.isPetsAllowed()) + "\n"
                        + policy("Niños", hotel.isChildrenAllowed()) + "\n"
                        + policy("Apto para personas con discapacidad", hotel.isAccessible()) + "\n"
                        + policy("Taxi con mascotas", hotel.isTaxiPetsAllowed()) + "\n"
                        + policy("Taxi con niños", hotel.isTaxiChildrenAllowed()) + "\n"
                        + policy("Taxi accesible", hotel.isTaxiAccessible()));

        List<Room> rooms = RoomRepository.getRooms(hotel.getId());
        ((TextView) view.findViewById(R.id.tvDetailPriceRange)).setText(priceRange(rooms));
        RecyclerView rvRooms = view.findViewById(R.id.rvRoomsPreview);
        rvRooms.setLayoutManager(new LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false));
        rvRooms.setAdapter(new RoomPreviewAdapter(rooms, room -> openRoomSelection(view, hotel)));
        view.findViewById(R.id.btnViewAllRooms).setEnabled(!rooms.isEmpty());
        view.findViewById(R.id.btnViewAllRooms).setAlpha(rooms.isEmpty() ? .5f : 1f);

        List<Amenity> amenities = AmenityRepository.getForHotel(hotel.getId());
        RecyclerView rvAmenities = view.findViewById(R.id.rvAmenities);
        rvAmenities.setLayoutManager(new GridLayoutManager(requireContext(), Math.max(1, Math.min(2, amenities.size()))));
        rvAmenities.setAdapter(new AmenityAdapter(amenities));

        view.findViewById(R.id.btnBack).setOnClickListener(v -> Navigation.findNavController(v).navigateUp());
        ImageView bookmark = view.findViewById(R.id.ivBookmark);
        paintBookmark(bookmark, FavoritesRepository.isFavorite(requireContext(), hotel.getId()));
        view.findViewById(R.id.btnBookmark).setOnClickListener(v -> {
            boolean favorite = FavoritesRepository.toggle(requireContext(), hotel.getId());
            paintBookmark(bookmark, favorite);
            Toast.makeText(requireContext(), favorite ? "Guardado en favoritos" : "Quitado de favoritos", Toast.LENGTH_SHORT).show();
        });
        view.findViewById(R.id.btnViewAllRooms).setOnClickListener(v -> openRoomSelection(view, hotel));

        List<Review> reviews = ReviewRepository.getReviews(hotel.getId());
        RecyclerView rvReviews = view.findViewById(R.id.rvReviewsPreview);
        rvReviews.setLayoutManager(new LinearLayoutManager(requireContext()));
        rvReviews.setAdapter(new ReviewAdapter(reviews.subList(0, Math.min(2, reviews.size()))));
        View.OnClickListener openReviews = v -> {
            Bundle reviewArgs = new Bundle();
            reviewArgs.putInt(ARG_HOTEL_ID, hotel.getId());
            Navigation.findNavController(v).navigate(R.id.action_hotelDetailFragment_to_hotelReviewsFragment, reviewArgs);
        };
        view.findViewById(R.id.btnViewAllReviews).setOnClickListener(openReviews);
        view.findViewById(R.id.tvDetailReviews).setOnClickListener(openReviews);
    }

    private static String policy(String label, boolean allowed) { return label + ": " + (allowed ? "Sí" : "No"); }

    public static String priceRange(List<Room> rooms) {
        if (rooms == null || rooms.isEmpty()) return "Precios no publicados";
        double min = Double.MAX_VALUE;
        double max = 0;
        for (Room room : rooms) {
            min = Math.min(min, room.getPricePerNight());
            max = Math.max(max, room.getPricePerNight());
        }
        return min == max
                ? String.format(Locale.US, "S/ %,.2f por noche", min)
                : String.format(Locale.US, "S/ %,.2f – S/ %,.2f por noche", min, max);
    }

    private void paintBookmark(ImageView icon, boolean favorite) {
        ImageViewCompat.setImageTintList(icon, ColorStateList.valueOf(ContextCompat.getColor(requireContext(),
                favorite ? R.color.hg_gold_light : android.R.color.white)));
    }

    private void openRoomSelection(View view, Hotel hotel) {
        if (RoomRepository.getRooms(hotel.getId()).isEmpty()) return;
        Bundle args = new Bundle();
        args.putInt(ARG_HOTEL_ID, hotel.getId());
        Navigation.findNavController(view).navigate(R.id.action_hotelDetailFragment_to_roomSelectionFragment, args);
    }
}
