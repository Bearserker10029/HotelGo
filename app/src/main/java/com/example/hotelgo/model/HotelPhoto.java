package com.example.hotelgo.model;

/** Foto del hotel o sus instalaciones, persistida en Firestore (colección "fotos_hotel") por hotelId. */
public class HotelPhoto {
    private final int id;
    private final String uri;
    private final String caption;

    /** Nueva, todavía sin id de Firestore (se le asigna uno al guardarla). */
    public HotelPhoto(String uri, String caption) {
        this(0, uri, caption);
    }

    public HotelPhoto(int id, String uri, String caption) {
        this.id = id;
        this.uri = uri;
        this.caption = caption;
    }

    public int getId() { return id; }
    public String getUri() { return uri; }
    public String getCaption() { return caption; }
}
