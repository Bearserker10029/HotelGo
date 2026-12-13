package com.example.hotelgo.firestore;

import java.util.ArrayList;
import java.util.List;

/** Documento de la colección "servicios": un servicio de un hotel. Id del documento = "{hotelId}_{id}". */
public class ServicioDto {

    private int hotelId;
    private int id;
    private String nombre;
    private String descripcion;
    private double precio;
    private boolean pagado;
    /** Clave del ícono elegido por el admin (wifi, comida, spa…). */
    private String icono;
    /** URIs de las imágenes que eligió el admin en su celular (no se pueden abrir desde otros celulares). */
    private List<String> imagenes = new ArrayList<>();
    private long actualizadoEn;
    /** true = disponible; false = deshabilitado por el hotel (los documentos sin el campo cuentan como disponibles). */
    private boolean disponible = true;

    public ServicioDto() {
    }

    public int getHotelId() { return hotelId; }
    public void setHotelId(int hotelId) { this.hotelId = hotelId; }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }

    public String getDescripcion() { return descripcion; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }

    public double getPrecio() { return precio; }
    public void setPrecio(double precio) { this.precio = precio; }

    public String getIcono() { return icono; }
    public void setIcono(String icono) { this.icono = icono; }

    public boolean isPagado() { return pagado; }
    public void setPagado(boolean pagado) { this.pagado = pagado; }

    public List<String> getImagenes() { return imagenes; }
    public void setImagenes(List<String> imagenes) { this.imagenes = imagenes; }

    public long getActualizadoEn() { return actualizadoEn; }
    public void setActualizadoEn(long actualizadoEn) { this.actualizadoEn = actualizadoEn; }

    /** Un documento sin el campo nuevo cuenta como disponible. */
    public boolean isDisponible() { return disponible; }
    public void setDisponible(boolean disponible) { this.disponible = disponible; }
}
