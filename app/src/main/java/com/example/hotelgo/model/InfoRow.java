package com.example.hotelgo.model;

public class InfoRow {
    private int iconRes;
    private String text;

    public InfoRow(int iconRes, String text) {
        this.iconRes = iconRes;
        this.text = text;
    }

    public int getIconRes() { return iconRes; }
    public String getText() { return text; }
}
