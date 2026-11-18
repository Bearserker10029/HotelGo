package com.example.hotelgo.firestore;

/**
 * Servicio adicional de un hotel (wifi, desayuno, spa…), guardado dentro del documento hoteles/{id} en el campo
 * "servicios". Lo publica el admin del hotel y lo leen los clientes al reservar.
 */
public class ServicioDto {
    private int id;
    private String nombre;
    private String descripcion;
    private double precio;
    private boolean conCosto;

    public ServicioDto() {
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public String getDescripcion() { return descripcion; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }
    public double getPrecio() { return precio; }
    public void setPrecio(double precio) { this.precio = precio; }
    public boolean isConCosto() { return conCosto; }
    public void setConCosto(boolean conCosto) { this.conCosto = conCosto; }
}
