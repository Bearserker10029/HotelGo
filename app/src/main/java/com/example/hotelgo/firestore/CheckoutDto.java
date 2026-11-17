package com.example.hotelgo.firestore;

/** Documento de la colección "checkouts": un checkout hecho por el cliente, pendiente o ya cobrado. */
public class CheckoutDto {

    private String codigoReserva;
    private String huesped;
    private String habitacion;
    private double montoEstadia;
    private String tarjeta;
    private int calificacion;
    private String observaciones;
    private boolean cobrado;
    private long creadoEn;
    // Para que cada admin vea solo los checkouts de su hotel y el cliente reciba el aviso de su cobro
    private int hotelId;
    private String hotel;
    private String clienteUid;
    private java.util.List<CargoDto> cargos = new java.util.ArrayList<>();
    private long cobradoEn;

    public CheckoutDto() {
    }

    public int getHotelId() { return hotelId; }
    public void setHotelId(int hotelId) { this.hotelId = hotelId; }

    public String getHotel() { return hotel; }
    public void setHotel(String hotel) { this.hotel = hotel; }

    public String getClienteUid() { return clienteUid; }
    public void setClienteUid(String clienteUid) { this.clienteUid = clienteUid; }

    public java.util.List<CargoDto> getCargos() { return cargos; }
    public void setCargos(java.util.List<CargoDto> cargos) {
        this.cargos = cargos != null ? cargos : new java.util.ArrayList<>();
    }

    public long getCobradoEn() { return cobradoEn; }
    public void setCobradoEn(long cobradoEn) { this.cobradoEn = cobradoEn; }

    public String getCodigoReserva() { return codigoReserva; }
    public void setCodigoReserva(String codigoReserva) { this.codigoReserva = codigoReserva; }

    public String getHuesped() { return huesped; }
    public void setHuesped(String huesped) { this.huesped = huesped; }

    public String getHabitacion() { return habitacion; }
    public void setHabitacion(String habitacion) { this.habitacion = habitacion; }

    public double getMontoEstadia() { return montoEstadia; }
    public void setMontoEstadia(double montoEstadia) { this.montoEstadia = montoEstadia; }

    public String getTarjeta() { return tarjeta; }
    public void setTarjeta(String tarjeta) { this.tarjeta = tarjeta; }

    public int getCalificacion() { return calificacion; }
    public void setCalificacion(int calificacion) { this.calificacion = calificacion; }

    public String getObservaciones() { return observaciones; }
    public void setObservaciones(String observaciones) { this.observaciones = observaciones; }

    public boolean isCobrado() { return cobrado; }
    public void setCobrado(boolean cobrado) { this.cobrado = cobrado; }

    public long getCreadoEn() { return creadoEn; }
    public void setCreadoEn(long creadoEn) { this.creadoEn = creadoEn; }
}
