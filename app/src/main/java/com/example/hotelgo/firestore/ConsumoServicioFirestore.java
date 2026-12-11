package com.example.hotelgo.firestore;

import android.util.Log;

import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Colección "consumos_servicio": un documento por cada servicio de pago que el cliente pidió durante su
 * estadía. reservationCode + hotelId + serviceId + precio + cantidad + fecha + estadoCobro (Sección 6).
 */
public final class ConsumoServicioFirestore {

    private static final String TAG = "msg-test";
    public static final String COLECCION = "consumos_servicio";

    public interface OnResultado {
        void onListo();
        void onError(Exception e);
    }

    public interface OnConsumos {
        void onResultado(List<ConsumoServicioDto> consumos);
    }

    private ConsumoServicioFirestore() {
    }

    /** add(): un documento nuevo por cada vez que se pide el servicio (dos pedidos del mismo no se pisan). */
    public static void registrar(String reservationCode, int hotelId, int serviceId, String nombreServicio,
                                 double precio, int cantidad, String clienteUid, OnResultado callback) {
        ConsumoServicioDto dto = new ConsumoServicioDto();
        dto.setReservationCode(reservationCode);
        dto.setHotelId(hotelId);
        dto.setServiceId(serviceId);
        dto.setNombreServicio(nombreServicio);
        dto.setPrecio(precio);
        dto.setCantidad(cantidad);
        dto.setFecha(LocalDate.now().toString());
        dto.setEstadoCobro(ConsumoServicioDto.PENDIENTE);
        dto.setClienteUid(clienteUid);
        dto.setCreadoEn(System.currentTimeMillis());

        FirebaseFirestore.getInstance().collection(COLECCION)
                .add(dto)
                .addOnSuccessListener(ref -> {
                    Log.d(TAG, "Consumo de " + nombreServicio + " registrado para " + reservationCode);
                    callback.onListo();
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "No se pudo registrar el consumo de " + nombreServicio, e);
                    callback.onError(e);
                });
    }

    /** Marca COBRADO todos los consumos pendientes de esa reserva (al registrar el cobro del checkout). */
    public static void marcarCobrados(String reservationCode, int hotelId) {
        FirebaseFirestore.getInstance().collection(COLECCION)
                .whereEqualTo("hotelId", hotelId) // las reglas solo dejan leer los consumos del propio hotel
                .whereEqualTo("reservationCode", reservationCode)
                .whereEqualTo("estadoCobro", ConsumoServicioDto.PENDIENTE)
                .get()
                .addOnSuccessListener(result -> {
                    for (com.google.firebase.firestore.DocumentSnapshot doc : result.getDocuments()) {
                        doc.getReference().update("estadoCobro", ConsumoServicioDto.COBRADO)
                                .addOnFailureListener(e -> Log.e(TAG,
                                        "No se pudo marcar cobrado el consumo " + doc.getId(), e));
                    }
                })
                .addOnFailureListener(e -> Log.e(TAG,
                        "No se pudieron buscar los consumos de " + reservationCode, e));
    }

    /** Admin: todos los consumos de su hotel, para el reporte de ingresos por servicios. */
    public static ListenerRegistration escucharDelHotel(int hotelId, OnConsumos callback) {
        return FirebaseFirestore.getInstance().collection(COLECCION)
                .whereEqualTo("hotelId", hotelId)
                .addSnapshotListener((snapshot, error) -> {
                    if (error != null || snapshot == null) {
                        if (error != null) Log.e(TAG, "No se pudieron leer los consumos del hotel " + hotelId, error);
                        return;
                    }
                    List<ConsumoServicioDto> lista = new ArrayList<>(snapshot.toObjects(ConsumoServicioDto.class));
                    callback.onResultado(lista);
                });
    }
}
