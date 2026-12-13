package com.example.hotelgo.client;

import androidx.annotation.NonNull;

import com.example.hotelgo.data.AvailabilityRepository;
import com.example.hotelgo.data.RoomRepository;
import com.example.hotelgo.model.Hotel;
import com.example.hotelgo.model.Room;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.BiPredicate;
import java.util.function.IntFunction;

/** Reglas de filtrado y orden compartidas por el buscador manual y el asistente IA. */
public final class HotelSearch {

    /** Criterios de una búsqueda. */
    public static final class Query {
        public String location = "";
        public String city;
        public float minRating;
        public int sort = SearchCriteria.SORT_NONE;
        public int adults = 2;
        public int children;
        public boolean accessible;
        public int pets;
        /** true solo cuando hay fechas Y ya se conoce la ocupación de ese rango. */
        public boolean availabilityKnown;
    }

    private HotelSearch() {}

    /** La búsqueda con los criterios compartidos actuales. */
    @NonNull
    public static Query current() {
        Query q = new Query();
        q.location = SearchCriteria.getLocation();
        q.city = SearchCriteria.getCity();
        q.sort = SearchCriteria.getSort();
        q.adults = SearchCriteria.getAdults();
        q.children = SearchCriteria.getChildren();
        q.accessible = SearchCriteria.isAccessible();
        q.pets = SearchCriteria.getPets();
        q.availabilityKnown = SearchCriteria.hasDates()
                && AvailabilityRepository.isReady(SearchCriteria.getCheckIn(), SearchCriteria.getCheckOut());
        return q;
    }

    @NonNull
    public static List<Hotel> filter(List<Hotel> hotels, Query query) {
        return filter(hotels, query, RoomRepository::getRooms, AvailabilityRepository::isRoomFree);
    }

    @NonNull
    public static List<Hotel> filter(List<Hotel> hotels, Query query, IntFunction<List<Room>> roomsOf,
                                     BiPredicate<Integer, Integer> roomFree) {
        String text = normalize(query.location).trim();
        List<Hotel> result = new ArrayList<>();
        for (Hotel h : hotels) {
            if (!h.isVisibleParaCliente()) continue;
            if (h.getRating() < query.minRating) continue;
            if (query.city != null && !query.city.equals(h.getCity())) continue;
            if (!text.isEmpty() && !(normalize(h.getName()).contains(text)
                    || normalize(h.getCity()).contains(text)
                    || normalize(h.getAddress()).contains(text))) continue;
            if (query.children > 0 && !h.isChildrenAllowed()) continue;
            if (query.pets > 0 && !h.isPetsAllowed()) continue;
            if (query.accessible && !h.isAccessible()) continue;
            // La reserva permite combinar habitaciones: cuenta la capacidad sumada de las que sirven
            int capacity = 0;
            for (Room room : eligibleRooms(h, query, roomsOf, roomFree)) capacity += room.getGuests();
            if (capacity < query.adults + query.children) continue;
            result.add(h);
        }
        if (query.sort == SearchCriteria.SORT_BEST_RATED) {
            result.sort((a, b) -> Float.compare(b.getRating(), a.getRating()));
        } else if (query.sort != SearchCriteria.SORT_NONE) {
            boolean ascending = query.sort == SearchCriteria.SORT_PRICE_ASC;
            result.sort((a, b) -> {
                double pa = minPrice(eligibleRooms(a, query, roomsOf, roomFree));
                double pb = minPrice(eligibleRooms(b, query, roomsOf, roomFree));
                return ascending ? Double.compare(pa, pb) : Double.compare(pb, pa);
            });
        }
        return result;
    }

    private static List<Room> eligibleRooms(Hotel h, Query query, IntFunction<List<Room>> roomsOf,
                                            BiPredicate<Integer, Integer> roomFree) {
        List<Room> rooms = new ArrayList<>();
        for (Room room : roomsOf.apply(h.getId())) {
            if (!query.availabilityKnown || roomFree.test(h.getId(), room.getId())) rooms.add(room);
        }
        return rooms;
    }

    private static double minPrice(List<Room> rooms) {
        double min = Double.MAX_VALUE;
        for (Room room : rooms) min = Math.min(min, room.getPricePerNight());
        return min == Double.MAX_VALUE ? 0 : min;
    }

    /** Minúsculas y sin tildes: "cusco" encuentra "Cusco" y "peru" encuentra "Perú". */
    public static String normalize(String s) {
        String n = Normalizer.normalize(s == null ? "" : s, Normalizer.Form.NFD);
        return n.replaceAll("\\p{M}", "").toLowerCase(Locale.ROOT);
    }
}
