package com.example.hotelgo.firestore;

/** Documento de la colección "viajes": un traslado hotel → aeropuerto pedido por un huésped. */
public class ViajeDto {

    private String codigo;
    private String huesped;
    private int hotelId;
    private String hotel;
    private String aeropuertoCodigo;
    private String aeropuerto;
    private String estado; // SOLICITADO, ASIGNADO, FINALIZADO
    private long creadoEn;

    public ViajeDto() {
    }

    public String getCodigo() { return codigo; }
    public void setCodigo(String codigo) { this.codigo = codigo; }

    public String getHuesped() { return huesped; }
    public void setHuesped(String huesped) { this.huesped = huesped; }

    public int getHotelId() { return hotelId; }
    public void setHotelId(int hotelId) { this.hotelId = hotelId; }

    public String getHotel() { return hotel; }
    public void setHotel(String hotel) { this.hotel = hotel; }

    public String getAeropuertoCodigo() { return aeropuertoCodigo; }
    public void setAeropuertoCodigo(String aeropuertoCodigo) { this.aeropuertoCodigo = aeropuertoCodigo; }

    public String getAeropuerto() { return aeropuerto; }
    public void setAeropuerto(String aeropuerto) { this.aeropuerto = aeropuerto; }

    public String getEstado() { return estado; }
    public void setEstado(String estado) { this.estado = estado; }

    public long getCreadoEn() { return creadoEn; }
    public void setCreadoEn(long creadoEn) { this.creadoEn = creadoEn; }
}
