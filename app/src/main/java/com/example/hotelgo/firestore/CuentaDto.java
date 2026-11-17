package com.example.hotelgo.firestore;

/**
 * Documento de la colección "cuentas" (id del documento = uid de Firebase Authentication).
 * Firebase Auth solo sabe QUIÉN es el usuario (uid, correo, nombre); el ROL lo guardamos aquí.
 */
public class CuentaDto {

    private String correo;
    private String nombre;
    private String rol;          // CuentaFirestore.ROL_*
    private int usuarioId;       // solo admin: id del documento usuarios/{id} que creó el superadmin
    private long creadaEn;

    public CuentaDto() {
    }

    public String getCorreo() { return correo; }
    public void setCorreo(String correo) { this.correo = correo; }

    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }

    public String getRol() { return rol; }
    public void setRol(String rol) { this.rol = rol; }

    public int getUsuarioId() { return usuarioId; }
    public void setUsuarioId(int usuarioId) { this.usuarioId = usuarioId; }

    public long getCreadaEn() { return creadaEn; }
    public void setCreadaEn(long creadaEn) { this.creadaEn = creadaEn; }
}
