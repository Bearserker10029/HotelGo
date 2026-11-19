package com.example.hotelgo.model;

public class Amenity {
    private String name;
    private int iconRes;

    private String detail = "";

    public Amenity(String name, int iconRes) {
        this.name = name;
        this.iconRes = iconRes;
    }

    public Amenity(String name, String detail, int iconRes) {
        this(name, iconRes);
        this.detail = detail == null ? "" : detail;
    }

    /** Segunda línea: "Incluido" o "Adicional · S/ 20.00". */
    public String getDetail() { return detail; }

    public String getName() { return name; }
    public int getIconRes() { return iconRes; }
}
