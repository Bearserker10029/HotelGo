package com.example.hotelgo.model;

public class PaymentMethod {
    private int id;
    private String name;
    private String lastDigits;
    private int iconRes;

    public PaymentMethod(int id, String name, String lastDigits, int iconRes) {
        this.id = id;
        this.name = name;
        this.lastDigits = lastDigits;
        this.iconRes = iconRes;
    }

    public int getId() { return id; }
    public String getName() { return name; }
    public String getLastDigits() { return lastDigits; }
    public int getIconRes() { return iconRes; }
}
