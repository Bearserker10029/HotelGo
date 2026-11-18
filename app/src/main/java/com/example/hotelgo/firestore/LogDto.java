package com.example.hotelgo.firestore;

/** Documento de la colección "logs": una acción registrada. El id lo genera Firestore con add(). */
public class LogDto {

    private String usuario;
    private String accion;
    private String tipo;   // SuperadminLog.TYPE_*
    private String descripcion;
    private String modulo;
    private String rol;    // quién lo hizo: superadmin, admin, cliente o taxista (vacío = log antiguo del superadmin)
    private long creadoEn;
    private String uid;    // uid de Firebase Authentication de quien registró el evento (reglas: no se puede falsear)

    public String getUid() { return uid; }
    public void setUid(String uid) { this.uid = uid; }

    public LogDto() {
    }

    public String getUsuario() { return usuario; }
    public void setUsuario(String usuario) { this.usuario = usuario; }

    public String getAccion() { return accion; }
    public void setAccion(String accion) { this.accion = accion; }

    public String getTipo() { return tipo; }
    public void setTipo(String tipo) { this.tipo = tipo; }

    public String getDescripcion() { return descripcion; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }

    public String getModulo() { return modulo; }
    public void setModulo(String modulo) { this.modulo = modulo; }

    public String getRol() { return rol; }
    public void setRol(String rol) { this.rol = rol; }

    public long getCreadoEn() { return creadoEn; }
    public void setCreadoEn(long creadoEn) { this.creadoEn = creadoEn; }
}
