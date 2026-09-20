package com.example.hotelgo.model;

public class Booking {
    private String huesped;
    private String habitacion;
    private String fechaCheckin;
    private String fechaCheckout;
    private String estado;

    public Booking(String huesped, String habitacion, String fechaCheckin, String fechaCheckout, String estado) {
        this.huesped = huesped;
        this.habitacion = habitacion;
        this.fechaCheckin = fechaCheckin;
        this.fechaCheckout = fechaCheckout;
        this.estado = estado;
    }

    public String getHuesped() { return huesped; }
    public String getHabitacion() { return habitacion; }
    public String getFechaCheckin() { return fechaCheckin; }
    public String getFechaCheckout() { return fechaCheckout; }
    public String getEstado() { return estado; }
}
