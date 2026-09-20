package com.example.hotelgo.model;

public class Room {
    // Admin fields
    private String numero;
    private String tipo;
    private String precio;
    private String estado;

    // Client fields
    private int id;
    private String name;
    private double pricePerNight;
    private int guests;
    private String beds;
    private int imageRes;

    // Admin constructor
    public Room(String numero, String tipo, String precio, String estado) {
        this.numero = numero;
        this.tipo = tipo;
        this.precio = precio;
        this.estado = estado;
    }

    // Client constructor
    public Room(int id, String name, double pricePerNight, int guests, String beds, int imageRes) {
        this.id = id;
        this.name = name;
        this.pricePerNight = pricePerNight;
        this.guests = guests;
        this.beds = beds;
        this.imageRes = imageRes;
    }

    public String getNumero() { return numero; }
    public String getTipo() { return tipo; }
    public String getPrecio() { return precio; }
    public String getEstado() { return estado; }

    public int getId() { return id; }
    public String getName() { return name; }
    public double getPricePerNight() { return pricePerNight; }
    public int getGuests() { return guests; }
    public String getBeds() { return beds; }
    public int getImageRes() { return imageRes; }
}
