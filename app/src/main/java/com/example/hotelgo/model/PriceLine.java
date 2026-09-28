package com.example.hotelgo.model;

public class PriceLine {
    private String label;
    private String value;

    public PriceLine(String label, String value) {
        this.label = label;
        this.value = value;
    }

    public String getLabel() { return label; }
    public String getValue() { return value; }
}
