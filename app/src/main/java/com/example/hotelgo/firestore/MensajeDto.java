package com.example.hotelgo.firestore;

/**
 * Documento de la subcolección "chats/{codigoReserva}/mensajes". Mismas reglas que los demás DTO:
 * constructor vacío, getters y setters públicos y solo tipos que Firestore entiende.
 */
public class MensajeDto {

    private String emisor;   // "client", "hotel" o "bot"
    private String texto;
    private long fecha;      // milisegundos desde 1970; sirve para ordenar la conversación

    public MensajeDto() {
    }

    public String getEmisor() { return emisor; }
    public void setEmisor(String emisor) { this.emisor = emisor; }

    public String getTexto() { return texto; }
    public void setTexto(String texto) { this.texto = texto; }

    public long getFecha() { return fecha; }
    public void setFecha(long fecha) { this.fecha = fecha; }
}
