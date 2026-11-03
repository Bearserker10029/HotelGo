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

    public CheckoutDto() {
    }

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
