package com.example.hotelgo.firestore;

/** Documento de la colección "habitaciones" del hotel (id del documento = número, p. ej. "Hab. 305"). */
public class HabitacionDto {

    private String numero;
    private String tipo;
    private double precioNoche;
    private String estado; // available, occupied, maintenance
    private int adultos;
    private int ninos;
    private int area;
    private long actualizadoEn;
    private int hotelId;
    /** Nombre del recurso local de la foto y su copia en S3 (https). */
    private String imagen;
    private String imagenUrl;

    public HabitacionDto() {
    }

    public String getNumero() { return numero; }
    public void setNumero(String numero) { this.numero = numero; }

    public String getTipo() { return tipo; }
    public void setTipo(String tipo) { this.tipo = tipo; }

    /** Número (no "S/ 280") para poder ordenar o filtrar por precio en Firestore. */
    public double getPrecioNoche() { return precioNoche; }
    public void setPrecioNoche(double precioNoche) { this.precioNoche = precioNoche; }

    public String getEstado() { return estado; }
    public void setEstado(String estado) { this.estado = estado; }

    public int getAdultos() { return adultos; }
    public void setAdultos(int adultos) { this.adultos = adultos; }

    public int getNinos() { return ninos; }
    public void setNinos(int ninos) { this.ninos = ninos; }

    public int getArea() { return area; }
    public void setArea(int area) { this.area = area; }

    public long getActualizadoEn() { return actualizadoEn; }
    public void setActualizadoEn(long actualizadoEn) { this.actualizadoEn = actualizadoEn; }
    public int getHotelId() { return hotelId; }
    public void setHotelId(int hotelId) { this.hotelId = hotelId; }

    public String getImagen() { return imagen; }
    public void setImagen(String imagen) { this.imagen = imagen; }
    public String getImagenUrl() { return imagenUrl; }
    public void setImagenUrl(String imagenUrl) { this.imagenUrl = imagenUrl; }
}
