package com.example.hotelgo.firestore;

/** Documento de la colección "hoteles" (id del documento = id del hotel). La foto no se guarda: es local. */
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

    public HotelDto() {
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }

    public String getCiudad() { return ciudad; }
    public void setCiudad(String ciudad) { this.ciudad = ciudad; }

    public int getHabitaciones() { return habitaciones; }
    public void setHabitaciones(int habitaciones) { this.habitaciones = habitaciones; }

    public double getValoracion() { return valoracion; }
    public void setValoracion(double valoracion) { this.valoracion = valoracion; }

    public String getEstado() { return estado; }
    public void setEstado(String estado) { this.estado = estado; }

    public int getReservasMes() { return reservasMes; }
    public void setReservasMes(int reservasMes) { this.reservasMes = reservasMes; }

    public int getOcupacion() { return ocupacion; }
    public void setOcupacion(int ocupacion) { this.ocupacion = ocupacion; }

    public double getIngresoMes() { return ingresoMes; }
    public void setIngresoMes(double ingresoMes) { this.ingresoMes = ingresoMes; }
}
