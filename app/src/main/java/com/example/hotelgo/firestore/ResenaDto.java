package com.example.hotelgo.firestore;

/**
 * Documento de la colección "resenas": la valoración que deja el cliente al hacer checkout. El id del documento es
 * el código de la reserva (una reseña por estadía). La foto viaja como imagen incrustada ("data:image/jpeg;base64,...")
 * ya reducida, así no hace falta Firebase Storage. {@code respuestaHotel} la escribe el hotel.
 */
public class ResenaDto {
    private String codigo;
    private int hotelId;
    private String autor;
    private int calificacion;
    private String comentario;
    private String estancia;
    private String fecha;
    private String foto;
    private String respuestaHotel;
    private String clienteUid;
    private long creadoEn;

    public ResenaDto() {
    }

    public String getCodigo() { return codigo; }
    public void setCodigo(String codigo) { this.codigo = codigo; }
    public int getHotelId() { return hotelId; }
    public void setHotelId(int hotelId) { this.hotelId = hotelId; }
    public String getAutor() { return autor; }
    public void setAutor(String autor) { this.autor = autor; }
    public int getCalificacion() { return calificacion; }
    public void setCalificacion(int calificacion) { this.calificacion = calificacion; }
    public String getComentario() { return comentario; }
    public void setComentario(String comentario) { this.comentario = comentario; }
    public String getEstancia() { return estancia; }
    public void setEstancia(String estancia) { this.estancia = estancia; }
    public String getFecha() { return fecha; }
    public void setFecha(String fecha) { this.fecha = fecha; }
    public String getFoto() { return foto; }
    public void setFoto(String foto) { this.foto = foto; }
    public String getRespuestaHotel() { return respuestaHotel; }
    public void setRespuestaHotel(String respuestaHotel) { this.respuestaHotel = respuestaHotel; }
    public String getClienteUid() { return clienteUid; }
    public void setClienteUid(String clienteUid) { this.clienteUid = clienteUid; }
    public long getCreadoEn() { return creadoEn; }
    public void setCreadoEn(long creadoEn) { this.creadoEn = creadoEn; }
}
