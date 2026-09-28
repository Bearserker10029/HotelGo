package com.example.hotelgo.model;

public class SuperadminLog {
    public static final String TYPE_SUCCESS = "SUCCESS"; // Verde
    public static final String TYPE_WARNING = "WARNING"; // Dorado
    public static final String TYPE_ERROR = "ERROR";     // Rojo
    public static final String TYPE_SYSTEM = "SYSTEM";   // Azul

    private int id;
    private String userName;
    private String time;
    private String action;
    private String type;

    public SuperadminLog(int id, String userName, String time, String action, String type) {
        this.id = id;
        this.userName = userName;
        this.time = time;
        this.action = action;
        this.type = type;
    }

    public int getId() { return id; }
    public String getUserName() { return userName; }
    public String getTime() { return time; }
    public String getAction() { return action; }
    public String getType() { return type; }
}