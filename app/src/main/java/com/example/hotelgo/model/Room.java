package com.example.hotelgo.model;

public class Room {
    // Admin fields
    private String numero;
    private String tipo;
    private String precio;
    private String estado;
    private int adultos;
    private int ninos;
    private int area;
    private int hotelId;

    // Client fields
    private int id;
    private String name;
    private double pricePerNight;
    private int guests;
    private String beds;
    private int imageRes;
    private String imageName; // nombre del recurso local de la foto
    private String imageUrl;  // foto en S3; si falta o no carga se usa imageRes

    // Constructor sin args para la deserialización con Gson (caché local Lab 5)
    private Room() {
    }

    // Admin constructor
    public Room(String numero, String tipo, String precio, String estado) {
        this.numero = numero;
        this.tipo = tipo;
        this.precio = precio;
        this.estado = estado;
    }

    // Admin constructor con capacidad y tamaño
    public Room(String numero, String tipo, String precio, String estado, int adultos, int ninos, int area) {
        this(numero, tipo, precio, estado);
        this.adultos = adultos;
        this.ninos = ninos;
        this.area = area;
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
    public void setEstado(String estado) { this.estado = estado; }
    public int getAdultos() { return adultos; }
    public int getNinos() { return ninos; }
    public int getArea() { return area; }
    public int getHotelId() { return hotelId; }
    public void setHotelId(int hotelId) { this.hotelId = hotelId; }
    public void setClientData(int id, String name, double price, int guests, String beds, int imageRes) {
        this.id = id;
        this.name = name;
        this.pricePerNight = price;
        this.guests = guests;
        this.beds = beds;
        this.imageRes = imageRes;
    }

    /** Ej. "2 adultos y 1 niño". */
    public String getCapacidad() {
        String texto = adultos + (adultos == 1 ? " adulto" : " adultos");
        if (ninos > 0) texto += " y " + ninos + (ninos == 1 ? " niño" : " niños");
        return texto;
    }

    public int getId() { return id; }
    public String getName() { return name; }
    public double getPricePerNight() { return pricePerNight; }
    public int getGuests() { return guests; }
    public String getBeds() { return beds; }
    public int getImageRes() { return imageRes; }
    public void setImageRes(int imageRes) { this.imageRes = imageRes; }
    public String getImageName() { return imageName; }
    public void setImageName(String imageName) { this.imageName = imageName; }
    public String getImageUrl() { return imageUrl; }
    public void setImageUrl(String imageUrl) { this.imageUrl = imageUrl; }
}
