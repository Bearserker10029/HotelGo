package com.example.hotelgo.firestore;

/** Documento completo de la colección "hoteles". */
public class HotelDto {
    private int id;
    private String nombre;
    private String ciudad;
    private int habitaciones;
    private double valoracion;
    private String estado;
    private int reservasMes;
    private int ocupacion;
    private double ingresoMes;
    private int resenas;
    private String direccion;
    private String descripcion;
    /** Foto del hotel por URL https. Si falta o no carga, se muestra el degradado. */
    private String imagenUrl;
    private double latitud;
    private double longitud;
    private boolean admiteMascotas;
    private boolean admiteNinos;
    private boolean aptoDiscapacidad;
    private boolean taxiAdmiteMascotas;
    private boolean taxiAdmiteNinos;
    private boolean taxiAptoDiscapacidad;
    private double taxiMontoMinimo;
    private Boolean trasladoIda;
    private Boolean trasladoVuelta;
    private String telefono;
    private String cadena;
    private String sede;
    /** Temporadas con tarifa especial (recargo sobre la tarifa base); las edita el admin del hotel. */
    private java.util.List<com.example.hotelgo.model.Season> temporadas = new java.util.ArrayList<>();

    public java.util.List<com.example.hotelgo.model.Season> getTemporadas() { return temporadas; }
    public void setTemporadas(java.util.List<com.example.hotelgo.model.Season> v) {
        temporadas = v != null ? v : new java.util.ArrayList<>();
    }

    public HotelDto() {}
    public String getCadena() { return cadena; }
    public void setCadena(String v) { cadena = v; }
    public String getSede() { return sede; }
    public void setSede(String v) { sede = v; }
    public String getTelefono() { return telefono; }
    public void setTelefono(String v) { telefono = v; }
    public int getId() { return id; }
    public void setId(int v) { id = v; }
    public String getNombre() { return nombre; }
    public void setNombre(String v) { nombre = v; }
    public String getCiudad() { return ciudad; }
    public void setCiudad(String v) { ciudad = v; }
    public int getHabitaciones() { return habitaciones; }
    public void setHabitaciones(int v) { habitaciones = v; }
    public double getValoracion() { return valoracion; }
    public void setValoracion(double v) { valoracion = v; }
    public String getEstado() { return estado; }
    public void setEstado(String v) { estado = v; }
    public int getReservasMes() { return reservasMes; }
    public void setReservasMes(int v) { reservasMes = v; }
    public int getOcupacion() { return ocupacion; }
    public void setOcupacion(int v) { ocupacion = v; }
    public double getIngresoMes() { return ingresoMes; }
    public void setIngresoMes(double v) { ingresoMes = v; }
    public int getResenas() { return resenas; }
    public void setResenas(int v) { resenas = v; }
    public String getDireccion() { return direccion; }
    public void setDireccion(String v) { direccion = v; }
    public String getDescripcion() { return descripcion; }
    public void setDescripcion(String v) { descripcion = v; }
    public String getImagenUrl() { return imagenUrl; }
    public void setImagenUrl(String v) { imagenUrl = v; }
    public double getLatitud() { return latitud; }
    public void setLatitud(double v) { latitud = v; }
    public double getLongitud() { return longitud; }
    public void setLongitud(double v) { longitud = v; }
    public boolean isAdmiteMascotas() { return admiteMascotas; }
    public void setAdmiteMascotas(boolean v) { admiteMascotas = v; }
    public boolean isAdmiteNinos() { return admiteNinos; }
    public void setAdmiteNinos(boolean v) { admiteNinos = v; }
    public boolean isAptoDiscapacidad() { return aptoDiscapacidad; }
    public void setAptoDiscapacidad(boolean v) { aptoDiscapacidad = v; }
    public boolean isTaxiAdmiteMascotas() { return taxiAdmiteMascotas; }
    public void setTaxiAdmiteMascotas(boolean v) { taxiAdmiteMascotas = v; }
    public boolean isTaxiAdmiteNinos() { return taxiAdmiteNinos; }
    public void setTaxiAdmiteNinos(boolean v) { taxiAdmiteNinos = v; }
    public boolean isTaxiAptoDiscapacidad() { return taxiAptoDiscapacidad; }
    public void setTaxiAptoDiscapacidad(boolean v) { taxiAptoDiscapacidad = v; }
    private double trasladoPrecio;
    public double getTrasladoPrecio() { return trasladoPrecio; }
    public void setTrasladoPrecio(double v) { trasladoPrecio = v; }
    public Boolean getTrasladoIda() { return trasladoIda; }
    public void setTrasladoIda(Boolean v) { trasladoIda = v; }
    public Boolean getTrasladoVuelta() { return trasladoVuelta; }
    public void setTrasladoVuelta(Boolean v) { trasladoVuelta = v; }
    public double getTaxiMontoMinimo() { return taxiMontoMinimo; }
    public void setTaxiMontoMinimo(double v) { taxiMontoMinimo = v; }
}
