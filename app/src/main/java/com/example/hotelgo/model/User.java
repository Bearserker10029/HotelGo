package com.example.hotelgo.model;

public class User {
    private String nombre;
    private String email;
    private String rol;
    private boolean activo;

    public User(String nombre, String email, String rol, boolean activo) {
        this.nombre = nombre;
        this.email = email;
        this.rol = rol;
        this.activo = activo;
    }

    public String getNombre() { return nombre; }
    public String getEmail() { return email; }
    public String getRol() { return rol; }
    public boolean isActivo() { return activo; }
}
