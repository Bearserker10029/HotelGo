package com.example.hotelgo.model;

public class Amenity {
    private String name;
    private int iconRes;

    public Amenity(String name, int iconRes) {
        this.name = name;
        this.iconRes = iconRes;
    }

    public String getName() { return name; }
    public int getIconRes() { return iconRes; }
}
