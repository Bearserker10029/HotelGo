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
    private String imageUrl;  // foto por URL https; si falta o no carga se muestra el degradado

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

    public String getNumero() { return numero; }
    public String getTipo() { return tipo; }
    public String getPrecio() { return precio; }
    public String getEstado() { return estado; }

    // No se guarda: sale de las reservas (colección "ocupacion") cada vez que cambian
    private transient boolean occupiedToday;   // reserva CONFIRMADA en curso hoy
    private transient boolean reservedToday;   // reserva PENDIENTE de confirmar para hoy
    public void setOccupiedToday(boolean occupiedToday) { this.occupiedToday = occupiedToday; }
    public void setReservedToday(boolean reservedToday) { this.reservedToday = reservedToday; }

    /**
     * Lo que ve el admin: "maintenance" si el hotel la puso en mantenimiento; "occupied" si hoy tiene una
     * reserva (pendiente o confirmada) en curso; si no, "available". El estado guardado solo importa para el
     * mantenimiento: antes una habitación reservada seguía saliendo como disponible.
     */
    public String getEstadoEfectivo() {
        if ("maintenance".equals(estado)) return "maintenance";
        if (occupiedToday) return "occupied";
        return reservedToday ? "reserved" : "available";
    }

    /** Filtro del admin: "Ocupadas" incluye las reservadas pendientes de confirmar (no se pueden alquilar). */
    public boolean coincideConFiltro(String filtro) {
        String efectivo = getEstadoEfectivo();
        if (filtro == null || filtro.equals("all")) return true;
        if (filtro.equals("occupied")) return efectivo.equals("occupied") || efectivo.equals("reserved");
        return efectivo.equals(filtro);
    }
    public void setEstado(String estado) { this.estado = estado; }
    public int getAdultos() { return adultos; }
    public int getNinos() { return ninos; }
    public int getArea() { return area; }
    public int getHotelId() { return hotelId; }
    public void setHotelId(int hotelId) { this.hotelId = hotelId; }
    public void setClientData(int id, String name, double price, int guests, String beds) {
        this.id = id;
        this.name = name;
        this.pricePerNight = price;
        this.guests = guests;
        this.beds = beds;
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
    public String getImageUrl() { return imageUrl; }
    public void setImageUrl(String imageUrl) { this.imageUrl = imageUrl; }
}
