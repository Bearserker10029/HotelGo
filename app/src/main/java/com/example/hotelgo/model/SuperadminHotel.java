package com.example.hotelgo.model;

public class SuperadminHotel {
    private int id;
    private String nombre;
    private String ciudad;
    private int habitaciones;
    private double valoracion;
    private String estado;
    // transient: Gson no lo guarda en el caché; los ids de R.drawable cambian entre compilaciones
    private transient int imageRes;

    // Métricas del mes que se muestran en el detalle del hotel
    private int reservasMes;
    private int ocupacion;
    private double ingresoMes;

    public SuperadminHotel(int id, String nombre, String ciudad, int habitaciones, double valoracion, String estado,
                           int imageRes, int reservasMes, int ocupacion, double ingresoMes) {
        this.id = id;
        this.nombre = nombre;
        this.ciudad = ciudad;
        this.habitaciones = habitaciones;
        this.valoracion = valoracion;
        this.estado = estado;
        this.imageRes = imageRes;
        this.reservasMes = reservasMes;
        this.ocupacion = ocupacion;
        this.ingresoMes = ingresoMes;
    }

    public int getId() { return id; }
    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public String getCiudad() { return ciudad; }
    public int getHabitaciones() { return habitaciones; }
    public double getValoracion() { return valoracion; }
    public String getEstado() { return estado; }
    public int getImageRes() { return imageRes; }
    public void setImageRes(int imageRes) { this.imageRes = imageRes; }
    public int getReservasMes() { return reservasMes; }
    public int getOcupacion() { return ocupacion; }
    public double getIngresoMes() { return ingresoMes; }
}
