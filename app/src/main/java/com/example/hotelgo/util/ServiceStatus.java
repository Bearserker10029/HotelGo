package com.example.hotelgo.util;

import com.example.hotelgo.firestore.ConsumoServicioDto;

/** Texto del estado de un pedido de servicio, igual para hotel y huésped. */
public final class ServiceStatus {

    private ServiceStatus() {
    }

    public static String label(String estado) {
        if (ConsumoServicioDto.ENTREGADO.equals(estado)) return "Entregado";
        if (ConsumoServicioDto.CONFIRMADO.equals(estado)) return "Confirmado por el hotel";
        return "Pedido, esperando confirmación";
    }
}
