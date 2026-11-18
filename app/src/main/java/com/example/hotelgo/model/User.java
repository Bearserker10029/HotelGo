package com.example.hotelgo.model;

public class User {
    public static final String ROL_CLIENTE = "Cliente";
    public static final String ROL_ADMIN = "Admin Hotel";
    public static final String ROL_TAXISTA = "Taxista";

    private int id;
    private String nombre;
    private String email;
    private String rol;
    private boolean activo;

    // Datos del detalle del usuario (Superadmin)
    private String hotelAsignado; // solo para "Admin Hotel"; null en otros roles
    /** Id estable de hoteles/{id}; 0 = sin hotel. Es la fuente de verdad; hotelAsignado queda solo para mostrar. */
    private int hotelAsignadoId;
    private String fechaRegistro;
    private String ultimoLogin;

    public User(int id, String nombre, String email, String rol, boolean activo,
                String hotelAsignado, String fechaRegistro, String ultimoLogin) {
        this.id = id;
        this.nombre = nombre;
        this.email = email;
        this.rol = rol;
        this.activo = activo;
        this.hotelAsignado = hotelAsignado;
        this.fechaRegistro = fechaRegistro;
        this.ultimoLogin = ultimoLogin;
    }

    public int getId() { return id; }
    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getRol() { return rol; }
    public boolean isActivo() { return activo; }
    public void setActivo(boolean activo) { this.activo = activo; }
    public String getHotelAsignado() { return hotelAsignado; }
    public void setHotelAsignado(String hotelAsignado) {
        this.hotelAsignado = hotelAsignado;
    }
    public int getHotelAsignadoId() { return hotelAsignadoId; }
    public void setHotelAsignadoId(int hotelAsignadoId) { this.hotelAsignadoId = hotelAsignadoId; }
    public String getFechaRegistro() { return fechaRegistro; }
    public String getUltimoLogin() { return ultimoLogin; }

    /** Clientes: uid de Firebase (cuentas/{uid}). Taxistas: id en la web. Solo se llena para esos roles. */
    private String uid;
    private long taxistaId;
    public String getUid() { return uid; }
    public void setUid(String uid) { this.uid = uid; }
    public long getTaxistaId() { return taxistaId; }
    public void setTaxistaId(long taxistaId) { this.taxistaId = taxistaId; }

    /** true mientras el administrador no cambie la contraseña temporal que le asignó el superadmin. */
    private boolean claveTemporal;
    public boolean isClaveTemporal() { return claveTemporal; }
    public void setClaveTemporal(boolean claveTemporal) { this.claveTemporal = claveTemporal; }
}
