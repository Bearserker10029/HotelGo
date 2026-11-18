package com.example.hotelgo.model;

import java.util.List;

public class Hotel {
    private int id;
    private String name;
    private String city;
    private float rating;
    private int reviews;
    private String address;
    private String description;
    private transient int imageRes;
    private String imageName;
    private String imageUrl; // foto en S3; si falta o no carga se usa imageRes
    private double latitude;
    private double longitude;
    private boolean petsAllowed;
    private boolean childrenAllowed;
    private boolean accessible;
    private boolean taxiPetsAllowed;
    private boolean taxiChildrenAllowed;
    private boolean taxiAccessible;
    private double taxiMinAmount;
    private List<HotelService> services;

    public Hotel(int id, String name, String city, float rating, int reviews, String address, String description,
                 int imageRes, double latitude, double longitude) {
        this.id = id;
        this.name = name;
        this.city = city;
        this.rating = rating;
        this.reviews = reviews;
        this.address = address;
        this.description = description;
        this.imageRes = imageRes;
        this.latitude = latitude;
        this.longitude = longitude;
    }

    public int getId() { return id; }
    public String getName() { return name == null ? "" : name; }
    public String getCity() { return city == null ? "" : city; }
    public float getRating() { return rating; }
    public int getReviews() { return reviews; }
    public String getAddress() { return address == null ? "" : address; }
    public String getDescription() { return description == null ? "" : description; }
    public int getImageRes() { return imageRes; }
    public String getImageUrl() { return imageUrl; }
    public void setImageUrl(String imageUrl) { this.imageUrl = imageUrl; }
    public void setImageRes(int imageRes) { this.imageRes = imageRes; }
    public String getImageName() { return imageName; }
    public void setImageName(String imageName) { this.imageName = imageName; }
    public double getLatitude() { return latitude; }
    public double getLongitude() { return longitude; }
    public boolean isPetsAllowed() { return petsAllowed; }
    public void setPetsAllowed(boolean value) { petsAllowed = value; }
    public boolean isChildrenAllowed() { return childrenAllowed; }
    public void setChildrenAllowed(boolean value) { childrenAllowed = value; }
    public boolean isAccessible() { return accessible; }
    public void setAccessible(boolean value) { accessible = value; }
    public boolean isTaxiPetsAllowed() { return taxiPetsAllowed; }
    public void setTaxiPetsAllowed(boolean value) { taxiPetsAllowed = value; }
    public boolean isTaxiChildrenAllowed() { return taxiChildrenAllowed; }
    public void setTaxiChildrenAllowed(boolean value) { taxiChildrenAllowed = value; }
    public boolean isTaxiAccessible() { return taxiAccessible; }
    public void setTaxiAccessible(boolean value) { taxiAccessible = value; }
    public double getTaxiMinAmount() { return taxiMinAmount; }
    public void setTaxiMinAmount(double value) { taxiMinAmount = value; }

    /**
     * Servicios adicionales que el admin publicó para este hotel (los que el cliente puede sumar al reservar).
     * null = el hotel todavía no publicó su lista; una lista vacía = publicó que no ofrece ninguno.
     */
    public List<HotelService> getServices() { return services; }
    public void setServices(List<HotelService> services) { this.services = services; }
}
