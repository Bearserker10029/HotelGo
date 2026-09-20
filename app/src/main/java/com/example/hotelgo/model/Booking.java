package com.example.hotelgo.model;

public class Booking {
    private int id;
    private String huesped;
    private String habitacion;
    private String fechaCheckin;
    private String fechaCheckout;
    private String estado;

    public Booking(int id, String huesped, String habitacion, String fechaCheckin, String fechaCheckout, String estado) {
        this.id = id;
        this.huesped = huesped;
        this.habitacion = habitacion;
        this.fechaCheckin = fechaCheckin;
        this.fechaCheckout = fechaCheckout;
        this.estado = estado;
    }

    public int getId() { return id; }
    public String getHuesped() { return huesped; }
    public String getHabitacion() { return habitacion; }
    public String getFechaCheckin() { return fechaCheckin; }
    public String getFechaCheckout() { return fechaCheckout; }
    public String getEstado() { return estado; }
}
