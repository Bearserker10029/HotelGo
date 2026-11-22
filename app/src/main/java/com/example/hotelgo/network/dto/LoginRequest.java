package com.example.hotelgo.network.dto;

/** Cuerpo de POST api/auth/login: la misma cuenta (correo y contrasena) con la que el taxista entra a la web. */
public class LoginRequest {
    public final String correo;
    public final String password;

    public LoginRequest(String correo, String password) {
        this.correo = correo;
        this.password = password;
    }
}
