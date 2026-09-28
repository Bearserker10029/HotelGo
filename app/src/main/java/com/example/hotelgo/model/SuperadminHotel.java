package com.example.hotelgo.model;

public class SuperadminHotel {
    private String nombre;
    private String ciudad;
    private int habitaciones;
    private double valoracion;
    private String estado;
    private int imageRes; // Nueva variable para la foto

    public SuperadminHotel(String nombre, String ciudad, int habitaciones, double valoracion, String estado, int imageRes) {
        this.nombre = nombre;
        this.ciudad = ciudad;
        this.habitaciones = habitaciones;
        this.valoracion = valoracion;
        this.estado = estado;
        this.imageRes = imageRes;
    }

    public String getNombre() { return nombre; }
    public String getCiudad() { return ciudad; }
    public int getHabitaciones() { return habitaciones; }
    public double getValoracion() { return valoracion; }
    public String getEstado() { return estado; }
    public int getImageRes() { return imageRes; }
}