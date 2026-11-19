package com.example.hotelgo.firestore;

/**
 * Documento de la colección "consumos_servicio": un servicio adicional de pago que pidió el cliente durante
 * su estadía. Es la base real del reporte de ingresos por servicios (antes ese reporte salía de un contador
 * que nunca se incrementaba).
 */
public class ConsumoServicioDto {
    private String reservationCode;
    private int hotelId;
    private int serviceId;
    private String nombreServicio;
    private double precio;
    private int cantidad;
    private String fecha; // "yyyy-MM-dd"
    private String estadoCobro; // PENDIENTE hasta el checkout; COBRADO cuando el hotel registra el cobro
    private String clienteUid;
    private long creadoEn;

    public static final String PENDIENTE = "pendiente";
    public static final String COBRADO = "cobrado";

    public ConsumoServicioDto() {
    }

    public String getReservationCode() { return reservationCode; }
    public void setReservationCode(String reservationCode) { this.reservationCode = reservationCode; }

    public int getHotelId() { return hotelId; }
    public void setHotelId(int hotelId) { this.hotelId = hotelId; }

    public int getServiceId() { return serviceId; }
    public void setServiceId(int serviceId) { this.serviceId = serviceId; }

    public String getNombreServicio() { return nombreServicio; }
    public void setNombreServicio(String nombreServicio) { this.nombreServicio = nombreServicio; }

    public double getPrecio() { return precio; }
    public void setPrecio(double precio) { this.precio = precio; }

    public int getCantidad() { return cantidad; }
    public void setCantidad(int cantidad) { this.cantidad = cantidad; }

    public String getFecha() { return fecha; }
    public void setFecha(String fecha) { this.fecha = fecha; }

    public String getEstadoCobro() { return estadoCobro; }
    public void setEstadoCobro(String estadoCobro) { this.estadoCobro = estadoCobro; }

    public String getClienteUid() { return clienteUid; }
    public void setClienteUid(String clienteUid) { this.clienteUid = clienteUid; }

    public long getCreadoEn() { return creadoEn; }
    public void setCreadoEn(long creadoEn) { this.creadoEn = creadoEn; }
}
