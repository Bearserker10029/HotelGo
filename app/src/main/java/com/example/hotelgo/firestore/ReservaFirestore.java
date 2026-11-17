package com.example.hotelgo.firestore;

import android.util.Log;

import androidx.annotation.Nullable;

import com.example.hotelgo.data.HotelRepository;
import com.example.hotelgo.model.Reservation;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.WriteBatch;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Colección "reservas" del cliente (Clase 9.2, diapositiva 34): se guarda con set() usando el código de la
 * reserva como id del documento. Así, guardar de nuevo la misma reserva (checkout, cancelación) actualiza
 * ese documento en lugar de crear otro.
 *
 * Para que una habitación no se reserve dos veces en fechas que se cruzan (aunque sean clientes distintos),
 * cada noche ocupada es un documento de "ocupacion" con id h{hotel}_r{habitacion}_{fecha}. La reserva se crea
 * en una transacción junto con sus noches: si alguna noche ya existe, no se escribe nada. Así no hace falta
 * leer reservas de otros clientes (que no son suyas) para saber si la habitación está libre.
 */
public final class ReservaFirestore {

    private static final String TAG = "msg-test";
    public static final String COLECCION = "reservas";
    public static final String COLECCION_OCUPACION = "ocupacion";

    /** Resultado de intentar crear la reserva. */
    public enum Resultado { CREADA, HABITACION_OCUPADA, CODIGO_REPETIDO }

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
        dto.setClienteUid(uidActual());
        return dto;
    }

    @Nullable
    private static String uidActual() {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        return user != null ? user.getUid() : null;
    }

    /** Id del documento de una noche ocupada de una habitación. */
    static String idOcupacion(int hotelId, int habitacionId, LocalDate noche) {
        return "h" + hotelId + "_r" + habitacionId + "_" + noche;
    }

    /** Las noches de la estadía: desde el check-in hasta el día anterior al check-out. */
    static List<LocalDate> noches(LocalDate checkIn, LocalDate checkOut) {
        List<LocalDate> result = new ArrayList<>();
        for (LocalDate d = checkIn; d.isBefore(checkOut); d = d.plusDays(1)) result.add(d);
        return result;
    }

    /**
     * Crea reservas/{codigo} y ocupa sus noches en una sola transacción. Falla (sin escribir nada) si la
     * habitación ya está ocupada alguna de esas noches o si el código ya existe. Necesita conexión: sin red
     * no se puede comprobar la disponibilidad y termina en alError.
     */
    public static void crear(Reservation r, Consumer<Resultado> alTerminar, Consumer<Exception> alError) {
        FirebaseFirestore db = FirebaseFirestore.getInstance();
        DocumentReference reservaRef = db.collection(COLECCION).document(r.getCode());
        List<DocumentReference> nochesRefs = new ArrayList<>();
        List<LocalDate> noches = noches(r.getCheckInDate(), r.getCheckOutDate());
        for (LocalDate noche : noches) {
            nochesRefs.add(db.collection(COLECCION_OCUPACION)
                    .document(idOcupacion(r.getHotelId(), r.getRoomId(), noche)));
        }
        ReservaDto dto = toDto(r);

        db.runTransaction(tx -> {
            // En una transacción todas las lecturas van antes que las escrituras
            if (tx.get(reservaRef).exists()) return Resultado.CODIGO_REPETIDO;
            for (DocumentReference ref : nochesRefs) {
                if (tx.get(ref).exists()) return Resultado.HABITACION_OCUPADA;
            }
            tx.set(reservaRef, dto);
            for (int i = 0; i < nochesRefs.size(); i++) {
                Map<String, Object> noche = new HashMap<>();
                noche.put("hotelId", r.getHotelId());
                noche.put("habitacionId", r.getRoomId());
                noche.put("fecha", noches.get(i).toString());
                noche.put("reservaCodigo", r.getCode());
                noche.put("clienteUid", dto.getClienteUid());
                tx.set(nochesRefs.get(i), noche);
            }
            return Resultado.CREADA;
        }).addOnSuccessListener(resultado -> {
            Log.d(TAG, "Reserva " + r.getCode() + ": " + resultado);
            alTerminar.accept(resultado);
        }).addOnFailureListener(e -> {
            Log.e(TAG, "No se pudo crear la reserva " + r.getCode(), e);
            alError.accept(e);
        });
    }

    /** Libera las noches de una reserva cancelada para que otro cliente pueda tomar la habitación. */
    public static void liberarNoches(Reservation r) {
        FirebaseFirestore db = FirebaseFirestore.getInstance();
        WriteBatch batch = db.batch();
        for (LocalDate noche : noches(r.getCheckInDate(), r.getCheckOutDate())) {
            batch.delete(db.collection(COLECCION_OCUPACION)
                    .document(idOcupacion(r.getHotelId(), r.getRoomId(), noche)));
        }
        batch.commit()
                .addOnSuccessListener(unused -> Log.d(TAG, "Noches de " + r.getCode() + " liberadas"))
                .addOnFailureListener(e -> Log.e(TAG, "No se pudieron liberar las noches de " + r.getCode(), e));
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
