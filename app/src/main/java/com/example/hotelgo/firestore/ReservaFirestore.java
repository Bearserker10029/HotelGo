package com.example.hotelgo.firestore;

import android.util.Log;

import com.example.hotelgo.data.HotelRepository;
import com.example.hotelgo.model.Reservation;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.List;

/**
 * Colección "reservas" del cliente (Clase 9.2, diapositiva 34): se guarda con set() usando el código de la
 * reserva como id del documento. Así, guardar de nuevo la misma reserva (checkout, cancelación) actualiza
 * ese documento en lugar de crear otro.
 */
public final class ReservaFirestore {

    private static final String TAG = "msg-test";
    public static final String COLECCION = "reservas";

    private ReservaFirestore() {
    }

    /** Convierte el modelo de la app al documento que se guarda en Firestore. */
    static ReservaDto toDto(Reservation r) {
        ReservaDto dto = new ReservaDto();
        dto.setCodigo(r.getCode());
        dto.setHotelId(r.getHotelId());
        com.example.hotelgo.model.Hotel hotel = HotelRepository.findById(r.getHotelId());
        dto.setHotel(hotel != null ? hotel.getName() : "");
        dto.setHabitacionId(r.getRoomId());
        dto.setHuespedes(r.getGuests());
        dto.setEstado(r.getStatus());
        dto.setCheckIn(r.getCheckInDate().toString());   // LocalDate.toString() → "2026-11-02"
        dto.setCheckOut(r.getCheckOutDate().toString());
        dto.setNoches(r.getNights());
        dto.setActualizadoEn(System.currentTimeMillis());
        return dto;
    }

    /** set(): crea el documento reservas/{codigo} o lo reemplaza si ya existe. */
    public static void guardar(Reservation reservation) {
        FirebaseFirestore db = FirebaseFirestore.getInstance();
        db.collection(COLECCION)
                .document(reservation.getCode())
                .set(toDto(reservation))
                .addOnSuccessListener(unused ->
                        Log.d(TAG, "Reserva " + reservation.getCode() + " guardada en Firestore"))
                .addOnFailureListener(e ->
                        Log.e(TAG, "No se pudo guardar la reserva " + reservation.getCode(), e));
    }

    /**
     * Sube todas las reservas del cliente. Como cada una usa su código como id, ejecutarlo varias veces
     * no duplica nada: solo vuelve a escribir los mismos documentos.
     */
    public static void guardarTodas(List<Reservation> reservations) {
        for (Reservation r : reservations) {
            guardar(r);
        }
    }
}
