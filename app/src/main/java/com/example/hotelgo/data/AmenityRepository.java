package com.example.hotelgo.data;

import com.example.hotelgo.R;
import com.example.hotelgo.model.Amenity;

import java.util.ArrayList;
import java.util.List;

public class AmenityRepository {
    public static List<Amenity> getForHotel(int hotelId) {
        List<Amenity> amenities = new ArrayList<>();
        amenities.add(new Amenity("WiFi", R.drawable.ic_wifi));
        amenities.add(new Amenity("Piscina", R.drawable.ic_pool));
        amenities.add(new Amenity("Spa", R.drawable.ic_spa));
        amenities.add(new Amenity("Restaurante", R.drawable.ic_restaurant));
        return amenities;
    }
}
