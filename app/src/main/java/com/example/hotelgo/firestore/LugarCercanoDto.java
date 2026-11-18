package com.example.hotelgo.firestore;

/** Documento de la colección "lugares_cercanos" (id = "{hotelId}_{id}"): un lugar histórico del hotel. */
public class LugarCercanoDto {
    private int id;
    private int hotelId;
    private String nombre;
    private String descripcion;
    private String distancia;
    private long actualizadoEn;

    public LugarCercanoDto() {
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public int getHotelId() { return hotelId; }
    public void setHotelId(int hotelId) { this.hotelId = hotelId; }

    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }

    public String getDescripcion() { return descripcion; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }

    public String getDistancia() { return distancia; }
    public void setDistancia(String distancia) { this.distancia = distancia; }

    public long getActualizadoEn() { return actualizadoEn; }
    public void setActualizadoEn(long actualizadoEn) { this.actualizadoEn = actualizadoEn; }
}
