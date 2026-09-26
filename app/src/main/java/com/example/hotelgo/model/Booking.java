package com.example.hotelgo.model;

public class Booking {
    private int id;
    private String huesped;
    private String habitacion;
    private String fechaCheckin;
    private String fechaCheckout;
    private String estado;

    // Datos extendidos para el detalle de la reserva
    private String codigo;
    private String huespedes;
    private String telefono;
    private double total;

    public Booking(int id, String huesped, String habitacion, String fechaCheckin, String fechaCheckout, String estado) {
        this.id = id;
        this.huesped = huesped;
        this.habitacion = habitacion;
        this.fechaCheckin = fechaCheckin;
        this.fechaCheckout = fechaCheckout;
        this.estado = estado;
        this.codigo = String.format(java.util.Locale.US, "HG-%05d", 40000 + id);
        this.huespedes = "2 Adultos";
        this.telefono = "987654321";
    }

    public Booking(int id, String huesped, String habitacion, String fechaCheckin, String fechaCheckout, String estado,
                   String codigo, String huespedes, String telefono, double total) {
        this(id, huesped, habitacion, fechaCheckin, fechaCheckout, estado);
        this.codigo = codigo;
        this.huespedes = huespedes;
        this.telefono = telefono;
        this.total = total;
    }

    public int getId() { return id; }
    public String getHuesped() { return huesped; }
    public String getHabitacion() { return habitacion; }
    public String getFechaCheckin() { return fechaCheckin; }
    public String getFechaCheckout() { return fechaCheckout; }
    public String getEstado() { return estado; }
    public void setEstado(String estado) { this.estado = estado; }
    public String getCodigo() { return codigo; }
    public String getHuespedes() { return huespedes; }
    public String getTelefono() { return telefono; }
    public double getTotal() { return total; }
}
