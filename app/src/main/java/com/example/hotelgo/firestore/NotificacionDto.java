package com.example.hotelgo.firestore;

/**
 * Documento de la colección "notificaciones" (Clase 9.2, diapositivas 39-40). No lleva campo de id:
 * el id lo genera Firestore con add() y se lee con getId() del documento.
 */
public class NotificacionDto {

    private String uid; // dueño de la notificación (uid de Firebase Authentication)
    private String tipo;
    private String titulo;
    private String mensaje;
    private boolean leida;
    private String codigoReserva; // null si no se refiere a una reserva
    private long creadaEn;

    public NotificacionDto() {
    }

    public String getUid() { return uid; }
    public void setUid(String uid) { this.uid = uid; }

    public String getTipo() { return tipo; }
    public void setTipo(String tipo) { this.tipo = tipo; }

    public String getTitulo() { return titulo; }
    public void setTitulo(String titulo) { this.titulo = titulo; }

    public String getMensaje() { return mensaje; }
    public void setMensaje(String mensaje) { this.mensaje = mensaje; }

    /** boolean: Firestore usa el getter "isLeida" y guarda el campo como "leida". */
    public boolean isLeida() { return leida; }
    public void setLeida(boolean leida) { this.leida = leida; }

    public String getCodigoReserva() { return codigoReserva; }
    public void setCodigoReserva(String codigoReserva) { this.codigoReserva = codigoReserva; }

    public long getCreadaEn() { return creadaEn; }
    public void setCreadaEn(long creadaEn) { this.creadaEn = creadaEn; }
}
