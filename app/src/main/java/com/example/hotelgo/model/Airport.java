package com.example.hotelgo.model;

public class Airport {
    private int id;
    private String name;
    private String code;
    private String distance;

    public Airport(int id, String name, String code, String distance) {
        this.id = id;
        this.name = name;
        this.code = code;
        this.distance = distance;
    }

    public int getId() { return id; }
    public String getName() { return name; }
    public String getCode() { return code; }
    public String getDistance() { return distance; }
}
