package com.example.hotelgo.model;

/** Lugar histórico cercano al hotel. */
public class NearbyPlace {
    private final String name;
    private final String description;
    private final String distance;

    public NearbyPlace(String name, String description, String distance) {
        this.name = name;
        this.description = description;
        this.distance = distance;
    }

    public String getName() { return name; }
    public String getDescription() { return description; }
    public String getDistance() { return distance; }
}
