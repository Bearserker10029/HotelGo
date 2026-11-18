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
    private String role; // superadmin, admin, cliente o taxista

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
        this.role = "superadmin";
    }

    public SuperadminLog(int id, String userName, String time, String action, String type,
                         String description, String dateTime, String module, String role) {
        this(id, userName, time, action, type, description, dateTime, module);
        this.role = role == null || role.isEmpty() ? "superadmin" : role;
    }

    public String getRole() { return role; }

    /** Nombre del rol para mostrar en la lista y en el detalle. */
    public String getRoleLabel() {
        switch (role) {
            case "admin": return "Admin hotel";
            case "cliente": return "Cliente";
            case "taxista": return "Taxista";
            default: return "Superadmin";
        }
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
