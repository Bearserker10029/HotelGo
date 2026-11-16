package com.example.hotelgo.network.dto;

public class FirebaseLoginResponse {
    public String message;
    /** true si el Superadmin ya aprobo al taxista en la web. */
    public boolean habilitado;
    public String estado;
    public Long taxistaId;
    public String rol;
    public String nombres;
    public String apellidos;
    public String correo;
    public TaxistaDto perfil;
}
