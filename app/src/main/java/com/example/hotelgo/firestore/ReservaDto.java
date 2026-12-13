package com.example.hotelgo.firestore;

/**
 * Documento de la colección "reservas" en Cloud Firestore (Clase 9.2, diapositiva 33).
 * Reglas para que Firestore pueda convertirlo con set() y toObject():
 * - constructor vacío público (toObject crea el objeto con él y luego llama a los setters)
 * - getters y setters públicos: el nombre del getter define el nombre del campo ("getCodigo" → "codigo")
 * - solo tipos que Firestore entiende (String, números, boolean, listas, mapas); las fechas van como texto
 */
public class ReservaDto {

    private String codigo;
    private int hotelId;
    private String hotel;
    private int habitacionId;
    /** Todas las habitaciones de la reserva (la primera es habitacionId). Reservas antiguas: vacío. */
    private java.util.List<Integer> habitacionIds = new java.util.ArrayList<>();
    private String huespedes;
    private String estado;
    private String checkIn;   // "yyyy-MM-dd"
    private String checkOut;
    private int noches;
    private long actualizadoEn;
    private String clienteUid; // dueño de la reserva: las reglas solo dejan leerla a él (y al hotel)
    // Lo que el hotel y el superadmin necesitan ver sin pedírselo al cliente
    private String habitacion;
    private String huesped;
    private String telefono;
    private String emergenciaNombre;
    private String emergenciaTelefono;
    private double total;
    private java.util.List<String> servicios = new java.util.ArrayList<>();

    /** Momento (ms) en que el hotel registró el check-in al escanear el QR del cliente; 0 si aún no. */
    private long checkinEn;

    public long getCheckinEn() { return checkinEn; }
    public void setCheckinEn(long checkinEn) { this.checkinEn = checkinEn; }

    private int ninos;
    private int mascotas;
    private boolean necesitaAccesible;

    public ReservaDto() {
    }

    public int getNinos() { return ninos; }
    public void setNinos(int ninos) { this.ninos = ninos; }

    public int getMascotas() { return mascotas; }
    public void setMascotas(int mascotas) { this.mascotas = mascotas; }

    public boolean isNecesitaAccesible() { return necesitaAccesible; }
    public void setNecesitaAccesible(boolean necesitaAccesible) { this.necesitaAccesible = necesitaAccesible; }

    public String getHabitacion() { return habitacion; }
    public void setHabitacion(String habitacion) { this.habitacion = habitacion; }

    public String getHuesped() { return huesped; }
    public void setHuesped(String huesped) { this.huesped = huesped; }

    public String getEmergenciaNombre() { return emergenciaNombre; }
    public void setEmergenciaNombre(String value) { this.emergenciaNombre = value; }
    public String getEmergenciaTelefono() { return emergenciaTelefono; }
    public void setEmergenciaTelefono(String value) { this.emergenciaTelefono = value; }
    public String getTelefono() { return telefono; }
    public void setTelefono(String telefono) { this.telefono = telefono; }

    public double getTotal() { return total; }
    public void setTotal(double total) { this.total = total; }

    public java.util.List<String> getServicios() { return servicios; }
    public void setServicios(java.util.List<String> servicios) {
        this.servicios = servicios != null ? servicios : new java.util.ArrayList<>();
    }

    public String getClienteUid() { return clienteUid; }
    public void setClienteUid(String clienteUid) { this.clienteUid = clienteUid; }

    public String getCodigo() { return codigo; }
    public void setCodigo(String codigo) { this.codigo = codigo; }

    public int getHotelId() { return hotelId; }
    public void setHotelId(int hotelId) { this.hotelId = hotelId; }

    public String getHotel() { return hotel; }
    public void setHotel(String hotel) { this.hotel = hotel; }

    public java.util.List<Integer> getHabitacionIds() { return habitacionIds; }
    public void setHabitacionIds(java.util.List<Integer> ids) {
        this.habitacionIds = ids != null ? ids : new java.util.ArrayList<>();
    }

    /** Las habitaciones de la reserva, incluso si es una reserva antigua de una sola habitación. */
    public java.util.List<Integer> idsDeHabitaciones() {
        if (!habitacionIds.isEmpty()) return habitacionIds;
        return java.util.Collections.singletonList(habitacionId);
    }

    public int getHabitacionId() { return habitacionId; }
    public void setHabitacionId(int habitacionId) { this.habitacionId = habitacionId; }

    public String getHuespedes() { return huespedes; }
    public void setHuespedes(String huespedes) { this.huespedes = huespedes; }

    public String getEstado() { return estado; }
    public void setEstado(String estado) { this.estado = estado; }

    public String getCheckIn() { return checkIn; }
    public void setCheckIn(String checkIn) { this.checkIn = checkIn; }

    public String getCheckOut() { return checkOut; }
    public void setCheckOut(String checkOut) { this.checkOut = checkOut; }

    public int getNoches() { return noches; }
    public void setNoches(int noches) { this.noches = noches; }

    public long getActualizadoEn() { return actualizadoEn; }
    public void setActualizadoEn(long actualizadoEn) { this.actualizadoEn = actualizadoEn; }
}
