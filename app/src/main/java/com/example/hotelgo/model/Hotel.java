package com.example.hotelgo.model;

public class Hotel {
    private String nombre;
    private String ubicacion;
    private String precio;
    private float rating;
    private int imagenRes;

    public Hotel(String nombre, String ubicacion, String precio, float rating, int imagenRes) {
        this.nombre = nombre;
        this.ubicacion = ubicacion;
        this.precio = precio;
        this.rating = rating;
        this.imagenRes = imagenRes;
    }

    public String getNombre() { return nombre; }
    public String getUbicacion() { return ubicacion; }
    public String getPrecio() { return precio; }
    public float getRating() { return rating; }
    public int getImagenRes() { return imagenRes; }
}
