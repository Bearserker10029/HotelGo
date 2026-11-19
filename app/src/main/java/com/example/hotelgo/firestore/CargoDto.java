package com.example.hotelgo.firestore;

/**
 * Cobro adicional (daños) dentro de checkouts/{codigoReserva}.cargos. El plan exige registrar monto, motivo
 * y observación; va en Firestore para que el cliente y el superadmin lo vean, no solo el celular del admin.
 */
public class CargoDto {

    private double monto;
    private String motivo;
    private String observacion;

    public CargoDto() {
    }

    public CargoDto(double monto, String motivo, String observacion) {
        this.monto = monto;
        this.motivo = motivo;
        this.observacion = observacion;
    }

    public double getMonto() { return monto; }
    public void setMonto(double monto) { this.monto = monto; }

    public String getMotivo() { return motivo; }
    public void setMotivo(String motivo) { this.motivo = motivo; }

    public String getObservacion() { return observacion; }
    public void setObservacion(String observacion) { this.observacion = observacion; }
}
