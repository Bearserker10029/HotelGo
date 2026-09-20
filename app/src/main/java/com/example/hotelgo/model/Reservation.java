package com.example.hotelgo.model;

public class Reservation {
    private String hotel;
    private String habitacion;
    private String fechaCheckin;
    private String fechaCheckout;
    private String estado;
    private String precio;

    public Reservation(String hotel, String habitacion, String fechaCheckin, String fechaCheckout, String estado, String precio) {
        this.hotel = hotel;
        this.habitacion = habitacion;
        this.fechaCheckin = fechaCheckin;
        this.fechaCheckout = fechaCheckout;
        this.estado = estado;
        this.precio = precio;
    }

    public String getHotel() { return hotel; }
    public String getHabitacion() { return habitacion; }
    public String getFechaCheckin() { return fechaCheckin; }
    public String getFechaCheckout() { return fechaCheckout; }
    public String getEstado() { return estado; }
    public String getPrecio() { return precio; }
}
