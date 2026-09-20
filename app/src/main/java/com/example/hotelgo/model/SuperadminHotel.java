package com.example.hotelgo.model;

public class SuperadminHotel {
    private String nombre;
    private String ciudad;
    private String tipo;
    private String estado;
    private String ingresos;

    public SuperadminHotel(String nombre, String ciudad, String tipo, String estado, String ingresos) {
        this.nombre = nombre;
        this.ciudad = ciudad;
        this.tipo = tipo;
        this.estado = estado;
        this.ingresos = ingresos;
    }

    public String getNombre() { return nombre; }
    public String getCiudad() { return ciudad; }
    public String getTipo() { return tipo; }
    public String getEstado() { return estado; }
    public String getIngresos() { return ingresos; }
}
