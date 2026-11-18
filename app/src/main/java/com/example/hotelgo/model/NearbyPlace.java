package com.example.hotelgo.model;

/** Lugar histórico cercano al hotel, persistido en Firestore (colección "lugares_cercanos") por hotelId. */
public class NearbyPlace {
    private final int id;
    private final String name;
    private final String description;
    private final String distance;

    /** Nuevo, todavía sin id de Firestore (se le asigna uno al guardarlo). */
    public NearbyPlace(String name, String description, String distance) {
        this(0, name, description, distance);
    }

    public NearbyPlace(int id, String name, String description, String distance) {
        this.id = id;
        this.name = name;
        this.description = description;
        this.distance = distance;
    }

    public int getId() { return id; }
    public String getName() { return name; }
    public String getDescription() { return description; }
    public String getDistance() { return distance; }
}
