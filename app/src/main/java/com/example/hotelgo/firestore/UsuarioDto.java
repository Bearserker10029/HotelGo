package com.example.hotelgo.firestore;

/** Documento de la colección "usuarios" (el mismo nombre de clase que usa la diapositiva 33). */
public class UsuarioDto {

    private int id;
    private String nombre;
    private String correo;
    private String rol;
    private boolean activo;
    private String hotelAsignado; // solo administradores
    private int hotelAsignadoId; // id estable de hoteles/{id}; 0 = sin hotel, fuente de verdad sobre hotelAsignado de hotel
    private String fechaRegistro;
    private String ultimoLogin;
    private boolean claveTemporal; // el admin aún no cambia la contraseña temporal

    public UsuarioDto() {
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }

    public String getCorreo() { return correo; }
    public void setCorreo(String correo) { this.correo = correo; }

    public String getRol() { return rol; }
    public void setRol(String rol) { this.rol = rol; }

    public boolean isActivo() { return activo; }
    public void setActivo(boolean activo) { this.activo = activo; }

    public String getHotelAsignado() { return hotelAsignado; }
    public void setHotelAsignado(String hotelAsignado) { this.hotelAsignado = hotelAsignado; }

    public int getHotelAsignadoId() { return hotelAsignadoId; }
    public void setHotelAsignadoId(int hotelAsignadoId) { this.hotelAsignadoId = hotelAsignadoId; }

    public String getFechaRegistro() { return fechaRegistro; }
    public void setFechaRegistro(String fechaRegistro) { this.fechaRegistro = fechaRegistro; }

    public boolean isClaveTemporal() { return claveTemporal; }
    public void setClaveTemporal(boolean claveTemporal) { this.claveTemporal = claveTemporal; }

    public String getUltimoLogin() { return ultimoLogin; }
    public void setUltimoLogin(String ultimoLogin) { this.ultimoLogin = ultimoLogin; }
}
