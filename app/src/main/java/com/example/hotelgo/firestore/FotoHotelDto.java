package com.example.hotelgo.firestore;

/**
 * Documento de la colección "fotos_hotel" (id = "{hotelId}_{id}"). Por ahora "uri" guarda lo único disponible
 * sin un proveedor de almacenamiento (la URI local que eligió el admin); cuando exista uno, pasará a ser una
 * URL descargable y se agregará aquí la ruta de almacenamiento ("storagePath") del archivo subido.
 */
public class FotoHotelDto {
    private int id;
    private int hotelId;
    private String uri;
    private String caption;
    private long actualizadoEn;

    public FotoHotelDto() {
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public int getHotelId() { return hotelId; }
    public void setHotelId(int hotelId) { this.hotelId = hotelId; }

    public String getUri() { return uri; }
    public void setUri(String uri) { this.uri = uri; }

    public String getCaption() { return caption; }
    public void setCaption(String caption) { this.caption = caption; }

    public long getActualizadoEn() { return actualizadoEn; }
    public void setActualizadoEn(long actualizadoEn) { this.actualizadoEn = actualizadoEn; }
}
