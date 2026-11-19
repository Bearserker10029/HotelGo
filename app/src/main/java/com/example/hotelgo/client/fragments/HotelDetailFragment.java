package com.example.hotelgo.client.fragments;

import android.content.res.ColorStateList;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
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
import com.example.hotelgo.data.AvailabilityRepository;
import com.example.hotelgo.data.FavoritesRepository;
import com.example.hotelgo.data.HotelRepository;
import com.example.hotelgo.data.ReviewRepository;
import com.example.hotelgo.data.RoomRepository;
import com.example.hotelgo.model.Amenity;
import com.example.hotelgo.model.Hotel;
import com.example.hotelgo.model.Review;
import com.example.hotelgo.model.Room;

import com.example.hotelgo.map.HotelMap;
import com.example.hotelgo.map.MapConfig;

import org.maplibre.android.geometry.LatLng;
import org.maplibre.android.maps.MapView;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class HotelDetailFragment extends Fragment {
    public static final String ARG_HOTEL_ID = "hotelId";

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        MapConfig.init(requireContext()); // MapView exige MapLibre inicializado ANTES de inflar el layout
        return inflater.inflate(R.layout.client_hotel_detail, container, false);
    }

    private static boolean hasRealLocation(Hotel h) {
        // Algunos hoteles sembrados tienen 0 o valores casi nulos: no son una ubicación real
        return Math.abs(h.getLatitude()) > 1 || Math.abs(h.getLongitude()) > 1;
    }

    private static double distanceKm(Hotel a, Hotel b) {
        double r = 6371;
        double dLat = Math.toRadians(b.getLatitude() - a.getLatitude());
        double dLng = Math.toRadians(b.getLongitude() - a.getLongitude());
        double h = Math.sin(dLat / 2) * Math.sin(dLat / 2) + Math.cos(Math.toRadians(a.getLatitude()))
                * Math.cos(Math.toRadians(b.getLatitude())) * Math.sin(dLng / 2) * Math.sin(dLng / 2);
        return 2 * r * Math.asin(Math.sqrt(h));
    }

    /** Mapa con este hotel y los hoteles con ubicación real a menos de 100 km, del más cercano al más lejano. */
    private void bindNearby(View view, Hotel hotel, @Nullable Bundle savedInstanceState) {
        if (!hasRealLocation(hotel)) {
            // Sin ubicación real no hay mapa: se quita la sección entera (el MapView nunca llega a iniciarse)
            View section = view.findViewById(R.id.sectionNearby);
            ((ViewGroup) section.getParent()).removeView(section);
            return;
        }
        List<Hotel> nearby = new ArrayList<>();
        for (Hotel other : HotelRepository.getSearchResults()) {
            if (other.getId() != hotel.getId() && hasRealLocation(other) && distanceKm(hotel, other) <= 100) {
                nearby.add(other);
            }
        }
        nearby.sort((x, y) -> Double.compare(distanceKm(hotel, x), distanceKm(hotel, y)));
        if (nearby.size() > 5) nearby = new ArrayList<>(nearby.subList(0, 5));
        List<Hotel> shown = nearby;

        view.findViewById(R.id.sectionNearby).setVisibility(View.VISIBLE);
        MapView mapView = view.findViewById(R.id.mapNearby);
        HotelMap.claimTouchesFromParent(mapView);
        HotelMap.attach(mapView, getViewLifecycleOwner(), savedInstanceState, map -> {
            List<LatLng> points = new ArrayList<>();
            map.setPoint("este-hotel", ContextCompat.getColor(requireContext(), R.color.hg_gold_dark), 11f,
                    hotel.getLatitude(), hotel.getLongitude());
            points.add(new LatLng(hotel.getLatitude(), hotel.getLongitude()));
            for (Hotel other : shown) {
                map.setPoint("cerca-" + other.getId(), ContextCompat.getColor(requireContext(), R.color.hg_orange), 8f,
                        other.getLatitude(), other.getLongitude());
                points.add(new LatLng(other.getLatitude(), other.getLongitude()));
            }
            map.fit(points, 80, false);
        });

        LinearLayout list = view.findViewById(R.id.containerNearby);
        list.removeAllViews();
        for (Hotel other : shown) {
            TextView row = new TextView(requireContext());
            row.setText(String.format(Locale.US, "%s · a %.1f km", other.getName(), distanceKm(hotel, other)));
            row.setTextColor(ContextCompat.getColor(requireContext(), R.color.hg_orange));
            row.setTextSize(14);
            row.setPadding(0, 10, 0, 10);
            row.setOnClickListener(v -> {
                Bundle args = new Bundle();
                args.putInt(ARG_HOTEL_ID, other.getId());
                Navigation.findNavController(v).navigate(R.id.hotelDetailFragment, args);
            });
            list.addView(row);
        }
        if (shown.isEmpty()) {
            TextView none = new TextView(requireContext());
            none.setText("No hay otros hoteles de HotelGo cerca de este.");
            none.setTextColor(ContextCompat.getColor(requireContext(), R.color.hg_gray));
            none.setTextSize(13);
            list.addView(none);
        }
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
        ImageLoader.show((ImageView) view.findViewById(R.id.imgHotelHero), hotel.getImageUrl(), ImageLoader.MAX_PX_GRANDE);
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

        bindNearby(view, hotel, savedInstanceState);

        detailHotel = hotel;
        renderRooms(view);
        // La ocupación de las fechas y las habitaciones llegan de Firestore: se vuelve a dibujar cuando lleguen
        onRoomsChanged = () -> { if (isAdded() && getView() != null) renderRooms(getView()); };
        com.example.hotelgo.client.SearchCriteria.addListener(onRoomsChanged);
        AvailabilityRepository.addListener(onRoomsChanged);
        RoomRepository.addListener(onRoomsChanged);
        com.example.hotelgo.data.HotelServiceRepository.addListener(onRoomsChanged);
        // Temporadas con tarifa especial que publicó el hotel (Fiestas Patrias, Inti Raymi...)
        TextView tvSeasons = view.findViewById(R.id.tvDetailSeasons);
        StringBuilder seasonsText = new StringBuilder();
        for (com.example.hotelgo.model.Season season : hotel.getSeasons()) {
            if (season.getRecargoPct() <= 0) continue;
            if (seasonsText.length() > 0) seasonsText.append("\n");
            seasonsText.append(String.format(Locale.US, "• %s (%s): +%d%% sobre la tarifa base",
                    season.getNombre(), season.rangeLabel(), season.getRecargoPct()));
        }
        tvSeasons.setVisibility(seasonsText.length() > 0 ? View.VISIBLE : View.GONE);
        if (seasonsText.length() > 0) tvSeasons.setText("Temporadas con tarifa especial\n" + seasonsText);

        List<Amenity> amenities = AmenityRepository.getForHotel(hotel.getId());
        RecyclerView rvAmenities = view.findViewById(R.id.rvAmenities);
        rvAmenities.setLayoutManager(new GridLayoutManager(requireContext(), 2));
        rvAmenities.setAdapter(new AmenityAdapter(amenities));

        // Fotos del hotel y lugares históricos cercanos que registró el admin (llegan de Firestore, por hotelId)
        RecyclerView rvHotelPhotos = view.findViewById(R.id.rvHotelPhotos);
        rvHotelPhotos.setLayoutManager(new LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false));
        RecyclerView rvNearbyPlaces = view.findViewById(R.id.rvNearbyPlaces);
        rvNearbyPlaces.setLayoutManager(new LinearLayoutManager(requireContext()));
        onHotelExtrasChanged = () -> {
            if (!isAdded() || getView() == null) return;
            List<com.example.hotelgo.model.HotelPhoto> photos =
                    com.example.hotelgo.data.HotelPhotoRepository.getForHotel(hotel.getId());
            view.findViewById(R.id.sectionHotelPhotos).setVisibility(photos.isEmpty() ? View.GONE : View.VISIBLE);
            rvHotelPhotos.setAdapter(new com.example.hotelgo.adapter.HotelPhotoAdapter(photos, null));

            List<com.example.hotelgo.model.NearbyPlace> places =
                    com.example.hotelgo.data.NearbyPlaceRepository.getForHotel(hotel.getId());
            view.findViewById(R.id.sectionNearbyPlaces).setVisibility(places.isEmpty() ? View.GONE : View.VISIBLE);
            rvNearbyPlaces.setAdapter(new com.example.hotelgo.adapter.NearbyPlaceAdapter(places, null));
        };
        onHotelExtrasChanged.run();
        com.example.hotelgo.data.HotelPhotoRepository.addListener(onHotelExtrasChanged);
        com.example.hotelgo.data.NearbyPlaceRepository.addListener(onHotelExtrasChanged);

        view.findViewById(R.id.btnBack).setOnClickListener(v -> Navigation.findNavController(v).navigateUp());
        ImageView bookmark = view.findViewById(R.id.ivBookmark);
        paintBookmark(bookmark, FavoritesRepository.isFavorite(requireContext(), hotel.getId()));
        view.findViewById(R.id.btnBookmark).setOnClickListener(v -> {
            boolean favorite = FavoritesRepository.toggle(requireContext(), hotel.getId());
            paintBookmark(bookmark, favorite);
            Toast.makeText(requireContext(), favorite ? "Guardado en favoritos" : "Quitado de favoritos", Toast.LENGTH_SHORT).show();
        });
        view.findViewById(R.id.btnViewAllRooms).setOnClickListener(v -> openRoomSelection(view, hotel));

        RecyclerView rvReviews = view.findViewById(R.id.rvReviewsPreview);
        rvReviews.setLayoutManager(new LinearLayoutManager(requireContext()));
        // Las reseñas llegan de Firestore (con foto y respuesta del hotel): se redibuja cuando cambian
        reviewsListener = () -> {
            if (getView() == null || !isAdded()) return;
            List<Review> latest = ReviewRepository.getReviews(hotel.getId());
            rvReviews.setAdapter(new ReviewAdapter(latest.subList(0, Math.min(2, latest.size()))));
        };
        reviewsListener.run();
        ReviewRepository.addListener(reviewsListener);
        View.OnClickListener openReviews = v -> {
            Bundle reviewArgs = new Bundle();
            reviewArgs.putInt(ARG_HOTEL_ID, hotel.getId());
            Navigation.findNavController(v).navigate(R.id.action_hotelDetailFragment_to_hotelReviewsFragment, reviewArgs);
        };
        view.findViewById(R.id.btnViewAllReviews).setOnClickListener(openReviews);
        view.findViewById(R.id.tvDetailReviews).setOnClickListener(openReviews);
    }

    private Runnable reviewsListener;
    private Runnable onHotelExtrasChanged;

    @Override
    public void onDestroyView() {
        if (reviewsListener != null) ReviewRepository.removeListener(reviewsListener);
        reviewsListener = null;
        if (onHotelExtrasChanged != null) {
            com.example.hotelgo.data.HotelPhotoRepository.removeListener(onHotelExtrasChanged);
            com.example.hotelgo.data.NearbyPlaceRepository.removeListener(onHotelExtrasChanged);
            onHotelExtrasChanged = null;
        }
        if (onRoomsChanged != null) {
            com.example.hotelgo.client.SearchCriteria.removeListener(onRoomsChanged);
            AvailabilityRepository.removeListener(onRoomsChanged);
            RoomRepository.removeListener(onRoomsChanged);
            com.example.hotelgo.data.HotelServiceRepository.removeListener(onRoomsChanged);
        }
        super.onDestroyView();
    }

    private static String policy(String label, boolean allowed) { return label + ": " + (allowed ? "Sí" : "No"); }

    private Hotel detailHotel;
    private Runnable onRoomsChanged;

    /**
     * Habitaciones y precios. Con fechas elegidas solo se muestran las que están libres esas noches y caben los
     * huéspedes (lo mismo que "Ver habitaciones disponibles"); sin fechas, todas las del hotel.
     */
    private void renderRooms(View view) {
        Hotel hotel = detailHotel;
        if (hotel == null) return;
        boolean withDates = com.example.hotelgo.client.SearchCriteria.hasDates();
        // Sin fechas elegidas se muestran las libres esta noche; con fechas, las libres todas esas noches
        java.time.LocalDate from = withDates ? com.example.hotelgo.client.SearchCriteria.getCheckIn()
                : java.time.LocalDate.now(java.time.ZoneId.of("America/Lima"));
        java.time.LocalDate to = withDates ? com.example.hotelgo.client.SearchCriteria.getCheckOut() : from.plusDays(1);
        int guests = 0; // se pueden combinar varias habitaciones
        AvailabilityRepository.request(from, to);
        List<Room> rooms = AvailabilityRepository.isReady(from, to)
                ? AvailabilityRepository.freeRooms(hotel.getId(), guests)
                : RoomRepository.getRooms(hotel.getId()); // mientras llega la ocupación
        TextView range = view.findViewById(R.id.tvDetailPriceRange);
        range.setText(rooms.isEmpty() && AvailabilityRepository.isReady(from, to)
                ? (withDates ? "Sin habitaciones libres para tus fechas" : "Sin habitaciones libres por ahora")
                : priceRange(rooms));
        RecyclerView rvRooms = view.findViewById(R.id.rvRoomsPreview);
        rvRooms.setLayoutManager(new LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false));
        rvRooms.setAdapter(new RoomPreviewAdapter(rooms, room -> openRoomSelection(view, hotel)));
        view.findViewById(R.id.btnViewAllRooms).setEnabled(!rooms.isEmpty());
        view.findViewById(R.id.btnViewAllRooms).setAlpha(rooms.isEmpty() ? .5f : 1f);

        // Los servicios también llegan de Firestore después de abrir la pantalla
        RecyclerView rvAmenities = view.findViewById(R.id.rvAmenities);
        rvAmenities.setLayoutManager(new GridLayoutManager(requireContext(), 2));
        rvAmenities.setAdapter(new AmenityAdapter(AmenityRepository.getForHotel(hotel.getId())));
    }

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
