package com.example.hotelgo.network.dto;

/**
 * Respuesta de POST api/auth/login para un taxista. Si esta HABILITADO trae {@code firebaseToken}: un Custom Token
 * que la app canjea con FirebaseAuth.signInWithCustomToken (asi hay una sola contrasena, la de la web).
 */
public class LoginResponse {
    public String message;
    public String rol;
    public Long taxistaId;
    public String nombres;
    public String apellidos;
    public String correo;
    /** true si el Superadmin ya aprobo al taxista. */
    public boolean habilitado;
    /** PENDIENTE, HABILITADO o DESHABILITADO. */
    public String estado;
    /** Solo si el taxista esta HABILITADO y el servidor tiene Firebase Admin configurado. */
    public String firebaseToken;
    public String firebaseUid;
}
