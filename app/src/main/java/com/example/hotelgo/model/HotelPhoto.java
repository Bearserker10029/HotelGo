package com.example.hotelgo.model;

/** Foto del hotel o sus instalaciones: un recurso de ejemplo o una imagen elegida por el admin. */
public class HotelPhoto {
    private final int resId;
    private final String uri;
    private final String caption;

    public HotelPhoto(int resId, String caption) {
        this.resId = resId;
        this.uri = null;
        this.caption = caption;
    }

    public HotelPhoto(String uri, String caption) {
        this.resId = 0;
        this.uri = uri;
        this.caption = caption;
    }

    public boolean isLocal() { return uri != null; }
    public int getResId() { return resId; }
    public String getUri() { return uri; }
    public String getCaption() { return caption; }
}
