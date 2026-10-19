package com.example.hotelgo.model;

public class User {
    private int id;
    private String nombre;
    private String email;
    private String rol;
    private boolean activo;

    // Datos del detalle del usuario (Superadmin)
    private String hotelAsignado; // solo para "Admin Hotel"; null en otros roles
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
    public String getEmail() { return email; }
    public String getRol() { return rol; }
    public boolean isActivo() { return activo; }
    public void setActivo(boolean activo) { this.activo = activo; }
    public String getHotelAsignado() { return hotelAsignado; }
    public void setHotelAsignado(String hotelAsignado) {
        this.hotelAsignado = hotelAsignado;
    }
    public String getFechaRegistro() { return fechaRegistro; }
    public String getUltimoLogin() { return ultimoLogin; }
}
