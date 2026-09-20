package com.example.hotelgo.model;

public class ExtraService {
    public static final int ID_TAXI = 1;

    private int id;
    private String name;
    private String price;
    private int iconRes;

    public ExtraService(int id, String name, String price, int iconRes) {
        this.id = id;
        this.name = name;
        this.price = price;
        this.iconRes = iconRes;
    }

    public int getId() { return id; }
    public String getName() { return name; }
    public String getPrice() { return price; }
    public int getIconRes() { return iconRes; }
}
