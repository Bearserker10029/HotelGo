package com.example.hotelgo.model;

public class Hotel {
    private int id;
    private String name;
    private float rating;
    private int reviews;
    private String address;
    private String description;
    private int imageRes;
    private double latitude;
    private double longitude;

    public Hotel(int id, String name, float rating, int reviews, String address, String description, int imageRes, double latitude, double longitude) {
        this.id = id;
        this.name = name;
        this.rating = rating;
        this.reviews = reviews;
        this.address = address;
        this.description = description;
        this.imageRes = imageRes;
        this.latitude = latitude;
        this.longitude = longitude;
    }

    public int getId() { return id; }
    public String getName() { return name; }
    public float getRating() { return rating; }
    public int getReviews() { return reviews; }
    public String getAddress() { return address; }
    public String getDescription() { return description; }
    public int getImageRes() { return imageRes; }
    public double getLatitude() { return latitude; }
    public double getLongitude() { return longitude; }
}
