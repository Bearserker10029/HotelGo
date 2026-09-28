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

    // Datos del detalle del evento
    private String description;
    private String dateTime;
    private String module;

    public SuperadminLog(int id, String userName, String time, String action, String type,
                         String description, String dateTime, String module) {
        this.id = id;
        this.userName = userName;
        this.time = time;
        this.action = action;
        this.type = type;
        this.description = description;
        this.dateTime = dateTime;
        this.module = module;
    }

    /** Título del detalle según el tipo de evento. */
    public String getTypeLabel() {
        switch (type) {
            case TYPE_SUCCESS: return "Evento exitoso";
            case TYPE_WARNING: return "Cambio registrado";
            case TYPE_ERROR: return "Error del Sistema";
            default: return "Evento del sistema";
        }
    }

    public int getId() { return id; }
    public String getUserName() { return userName; }
    public String getTime() { return time; }
    public String getAction() { return action; }
    public String getType() { return type; }
    public String getDescription() { return description; }
    public String getDateTime() { return dateTime; }
    public String getModule() { return module; }
}
