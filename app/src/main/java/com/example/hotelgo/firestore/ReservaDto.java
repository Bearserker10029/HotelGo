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
    private String huespedes;
    private String estado;
    private String checkIn;   // "yyyy-MM-dd"
    private String checkOut;
    private int noches;
    private long actualizadoEn;
    private String clienteUid; // dueño de la reserva: las reglas solo dejan leerla a él (y al hotel)

    public ReservaDto() {
    }

    public String getClienteUid() { return clienteUid; }
    public void setClienteUid(String clienteUid) { this.clienteUid = clienteUid; }

    public String getCodigo() { return codigo; }
    public void setCodigo(String codigo) { this.codigo = codigo; }

    public int getHotelId() { return hotelId; }
    public void setHotelId(int hotelId) { this.hotelId = hotelId; }

    public String getHotel() { return hotel; }
    public void setHotel(String hotel) { this.hotel = hotel; }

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
