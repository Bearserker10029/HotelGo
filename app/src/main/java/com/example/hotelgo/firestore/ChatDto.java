package com.example.hotelgo.firestore;

/**
 * Documento de la colección "chats" (id = código de la reserva). Guarda quién está atendiendo la
 * conversación: el asistente virtual ("bot") o el encargado de oficina ("humano").
 */
public class ChatDto {

    public static final String ESTADO_BOT = "bot";
    public static final String ESTADO_HUMANO = "humano";

    private String estado = ESTADO_BOT;
    /** true cuando el bot derivó la consulta y el encargado todavía no responde. */
    private boolean requiereAtencion;
    private String huesped;
    private String ultimoMensaje;
    private String ultimoEmisor;
    private long actualizadoEn;
    private int hotelId;
    private String clienteUid;

    public int getHotelId() { return hotelId; }
    public void setHotelId(int hotelId) { this.hotelId = hotelId; }

    public String getClienteUid() { return clienteUid; }
    public void setClienteUid(String clienteUid) { this.clienteUid = clienteUid; }

    public ChatDto() {
    }

    public String getEstado() { return estado; }
    public void setEstado(String estado) { this.estado = estado; }

    public boolean isRequiereAtencion() { return requiereAtencion; }
    public void setRequiereAtencion(boolean requiereAtencion) { this.requiereAtencion = requiereAtencion; }

    public String getHuesped() { return huesped; }
    public void setHuesped(String huesped) { this.huesped = huesped; }

    public String getUltimoMensaje() { return ultimoMensaje; }
    public void setUltimoMensaje(String ultimoMensaje) { this.ultimoMensaje = ultimoMensaje; }

    public String getUltimoEmisor() { return ultimoEmisor; }
    public void setUltimoEmisor(String ultimoEmisor) { this.ultimoEmisor = ultimoEmisor; }

    public long getActualizadoEn() { return actualizadoEn; }
    public void setActualizadoEn(long actualizadoEn) { this.actualizadoEn = actualizadoEn; }
}
