package com.example.hotelgo.model;

public class Room {
    private String numero;
    private String tipo;
    private String precio;
    private String estado;

    public Room(String numero, String tipo, String precio, String estado) {
        this.numero = numero;
        this.tipo = tipo;
        this.precio = precio;
        this.estado = estado;
    }

    public String getNumero() { return numero; }
    public String getTipo() { return tipo; }
    public String getPrecio() { return precio; }
    public String getEstado() { return estado; }
}
