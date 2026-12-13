package com.example.hotelgo.model;

public class Booking {
    private int id;
    private String huesped;
    private String habitacion;
    private String fechaCheckin;
    private String fechaCheckout;
    private String estado;

    // Fechas en ISO "yyyy-MM-dd" para filtrar por rango (no dependen del formato de display)
    private String fechaCheckinIso;
    private String fechaCheckoutIso;

    // Datos extendidos para el detalle de la reserva
    private String codigo;
    private String huespedes;
    private String telefono;
    private String emergencyName;
    private String emergencyPhone;
    public String getEmergencyName() { return emergencyName; }
    public String getEmergencyPhone() { return emergencyPhone; }
    public void setEmergencyContact(String name, String phone) {
        this.emergencyName = name;
        this.emergencyPhone = phone;
    }
    private double total;

    /** Constructor legacy: solo guarda fechas de display; el filtro por rango queda deshabilitado. */
    public Booking(int id, String huesped, String habitacion, String fechaCheckin, String fechaCheckout, String estado) {
        this(id, huesped, habitacion, fechaCheckin, fechaCheckout, null, null, estado,
                String.format(java.util.Locale.US, "HG-%05d", 40000 + id), "2 Adultos", "987654321", 0);
    }

    public Booking(int id, String huesped, String habitacion, String fechaCheckin, String fechaCheckout,
                   String fechaCheckinIso, String fechaCheckoutIso, String estado,
                   String codigo, String huespedes, String telefono, double total) {
        this.id = id;
        this.huesped = huesped;
        this.habitacion = habitacion;
        this.fechaCheckin = fechaCheckin;
        this.fechaCheckout = fechaCheckout;
        this.fechaCheckinIso = fechaCheckinIso;
        this.fechaCheckoutIso = fechaCheckoutIso;
        this.estado = estado;
        this.codigo = codigo;
        this.huespedes = huespedes;
        this.telefono = telefono;
        this.total = total;
    }

    // Última vez que cambió la reserva (ms); sirve para ordenar la actividad reciente del dashboard
    private long actualizadoEn;
    public long getActualizadoEn() { return actualizadoEn; }
    public void setActualizadoEn(long actualizadoEn) { this.actualizadoEn = actualizadoEn; }

    // Momento en que se registró el check-in (ms); 0 = todavía no llegó
    private long checkinEn;
    public long getCheckinEn() { return checkinEn; }
    public void setCheckinEn(long checkinEn) { this.checkinEn = checkinEn; }

    // Habitación reservada (Room.getId()): el calendario de ocupación la usa para saber qué cuarto está ocupado
    private int roomId;
    public int getRoomId() { return roomId; }
    public void setRoomId(int roomId) { this.roomId = roomId; }

    /** Todas las habitaciones de la reserva (la primera es roomId). */
    private java.util.List<Integer> roomIds = new java.util.ArrayList<>();
    public java.util.List<Integer> getRoomIds() {
        if (roomIds.isEmpty()) return java.util.Collections.singletonList(roomId);
        return roomIds;
    }
    public void setRoomIds(java.util.List<Integer> ids) {
        roomIds = ids != null ? new java.util.ArrayList<>(ids) : new java.util.ArrayList<>();
    }

    public int getId() { return id; }
    public String getHuesped() { return huesped; }
    public String getHabitacion() { return habitacion; }
    public String getFechaCheckin() { return fechaCheckin; }
    public String getFechaCheckout() { return fechaCheckout; }
    public String getFechaCheckinIso() { return fechaCheckinIso; }
    public String getFechaCheckoutIso() { return fechaCheckoutIso; }
    public String getEstado() { return estado; }
    public void setEstado(String estado) { this.estado = estado; }
    public String getCodigo() { return codigo; }
    public String getHuespedes() { return huespedes; }
    public String getTelefono() { return telefono; }
    public double getTotal() { return total; }
}