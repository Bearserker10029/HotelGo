package com.example.hotelgo.firestore;

import android.content.Context;
import android.util.Log;

import androidx.annotation.Nullable;

import com.example.hotelgo.data.HotelRepository;
import com.example.hotelgo.data.ProfileRepository;
import com.example.hotelgo.data.RoomRepository;
import com.example.hotelgo.model.Reservation;
import com.example.hotelgo.model.Room;
import com.example.hotelgo.model.UserProfile;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.Query;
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

    /**
     * Convierte el modelo de la app al documento que se guarda en Firestore. Con contexto agrega nombre y
     * teléfono del huésped (perfil del cliente): el hotel los necesita en su lista de reservas.
     */
    static ReservaDto toDto(@Nullable Context context, Reservation r) {
        ReservaDto dto = new ReservaDto();
        dto.setCodigo(r.getCode());
        dto.setHotelId(r.getHotelId());
        com.example.hotelgo.model.Hotel hotel = HotelRepository.findById(r.getHotelId());
        dto.setHotel(hotel != null ? hotel.getName() : "");
        dto.setHabitacionId(r.getRoomId());
        dto.setHabitacionIds(new ArrayList<>(r.getRoomIds()));
        dto.setHuespedes(r.getGuests());
        dto.setNinos(r.getChildren());
        dto.setMascotas(r.getPets());
        dto.setNecesitaAccesible(r.isAccessibleNeeded());
        dto.setEstado(r.getStatus());
        dto.setCheckIn(r.getCheckInDate().toString());   // LocalDate.toString() → "2026-11-02"
        dto.setCheckOut(r.getCheckOutDate().toString());
        dto.setNoches(r.getNights());
        dto.setActualizadoEn(System.currentTimeMillis());
        dto.setClienteUid(uidActual());
        dto.setHabitacion(RoomRepository.labelFor(r.getHotelId(), r.getRoomIds()));
        dto.setTotal(r.getTotal());
        dto.setServicios(r.getAdditionalServices());
        if (context != null) {
            UserProfile perfil = ProfileRepository.get(context, ProfileRepository.ROLE_CLIENT);
            dto.setHuesped(perfil.getFullName());
            dto.setTelefono(perfil.getPhone());
            dto.setEmergenciaNombre(ProfileRepository.emergencyName(context));
            dto.setEmergenciaTelefono(ProfileRepository.emergencyPhone(context));
        }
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
    public static void crear(Context context, Reservation r, Consumer<Resultado> alTerminar,
                             Consumer<Exception> alError) {
        FirebaseFirestore db = FirebaseFirestore.getInstance();
        DocumentReference reservaRef = db.collection(COLECCION).document(r.getCode());
        List<DocumentReference> nochesRefs = new ArrayList<>();
        List<Integer> nochesHabitacion = new ArrayList<>();
        List<LocalDate> nochesFecha = new ArrayList<>();
        // Una noche ocupada por cada habitación y cada noche de la estadía
        for (int habitacionId : r.getRoomIds()) {
            for (LocalDate noche : noches(r.getCheckInDate(), r.getCheckOutDate())) {
                nochesRefs.add(db.collection(COLECCION_OCUPACION)
                        .document(idOcupacion(r.getHotelId(), habitacionId, noche)));
                nochesHabitacion.add(habitacionId);
                nochesFecha.add(noche);
            }
        }
        ReservaDto dto = toDto(context, r);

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
                noche.put("habitacionId", nochesHabitacion.get(i));
                noche.put("fecha", nochesFecha.get(i).toString());
                noche.put("reservaCodigo", r.getCode());
                noche.put("clienteUid", dto.getClienteUid());
                tx.set(nochesRefs.get(i), noche);
            }
            return Resultado.CREADA;
        }).addOnSuccessListener(resultado -> {
            Log.d(TAG, "Reserva " + r.getCode() + ": " + resultado);
            if (resultado == Resultado.CREADA) {
                LogFirestore.evento(CuentaFirestore.ROL_CLIENTE, "Creó la reserva " + r.getCode(),
                        "Reserva " + r.getCode() + " del " + r.getCheckInDate() + " al " + r.getCheckOutDate() + ".",
                        "Reservas");
            }
            alTerminar.accept(resultado);
        }).addOnFailureListener(e -> {
            Log.e(TAG, "No se pudo crear la reserva " + r.getCode(), e);
            alError.accept(e);
        });
    }

    /** Libera las noches de una reserva cancelada para que otro cliente pueda tomar la habitación. */
    public static void liberarNoches(Reservation r) {
        liberarPorCodigo(r.getCode());
    }

    /**
     * Borra todas las noches ocupadas por una reserva buscándolas por su código. Es más seguro que borrar por id
     * en un solo lote: si alguna noche ya no existe, las reglas de Firestore rechazaban el lote entero y la
     * habitación se quedaba ocupada para los clientes aunque la reserva estuviera cancelada. Aquí cada noche se
     * borra por separado; se puede repetir sin problema.
     */
    public static void liberarPorCodigo(String codigo) {
        if (codigo == null || codigo.isEmpty()) return;
        FirebaseFirestore.getInstance().collection(COLECCION_OCUPACION)
                .whereEqualTo("reservaCodigo", codigo)
                .get()
                .addOnSuccessListener(result -> {
                    for (com.google.firebase.firestore.DocumentSnapshot noche : result.getDocuments()) {
                        noche.getReference().delete().addOnFailureListener(e ->
                                Log.e(TAG, "No se pudo liberar una noche de " + codigo, e));
                    }
                    Log.d(TAG, "Noches de " + codigo + " liberadas: " + result.size());
                })
                .addOnFailureListener(e -> Log.e(TAG, "No se pudieron buscar las noches de " + codigo, e));
    }

    private static void liberarNoches(int hotelId, int habitacionId, LocalDate checkIn, LocalDate checkOut,
                                      String codigo) {
        FirebaseFirestore db = FirebaseFirestore.getInstance();
        WriteBatch batch = db.batch();
        for (LocalDate noche : noches(checkIn, checkOut)) {
            batch.delete(db.collection(COLECCION_OCUPACION).document(idOcupacion(hotelId, habitacionId, noche)));
        }
        batch.commit()
                .addOnSuccessListener(unused -> Log.d(TAG, "Noches de " + codigo + " liberadas"))
                .addOnFailureListener(e -> Log.e(TAG, "No se pudieron liberar las noches de " + codigo, e));
    }

    /** set(): crea el documento reservas/{codigo} o lo reemplaza si ya existe. */
    public static void guardar(@Nullable Context context, Reservation reservation) {
        FirebaseFirestore db = FirebaseFirestore.getInstance();
        db.collection(COLECCION)
                .document(reservation.getCode())
                // mergeFields (sin checkinEn): el check-in lo escribe el hotel y un cambio de estado del cliente no debe borrarlo
                .set(toDto(context, reservation), com.google.firebase.firestore.SetOptions.mergeFields(
                        "codigo", "hotelId", "hotel", "habitacionId", "huespedes", "estado", "checkIn", "checkOut",
                        "noches", "actualizadoEn", "clienteUid", "habitacion", "huesped", "telefono", "total",
                        "servicios", "emergenciaNombre", "emergenciaTelefono"))
                .addOnSuccessListener(unused ->
                        Log.d(TAG, "Reserva " + reservation.getCode() + " guardada en Firestore"))
                .addOnFailureListener(e ->
                        Log.e(TAG, "No se pudo guardar la reserva " + reservation.getCode(), e));
    }

    /** El contacto recién guardado también llega a las reservas propias que siguen activas. */
    public static void actualizarContacto(String nombre, String telefono) {
        String uid = uidActual();
        if (uid == null) return;
        FirebaseFirestore.getInstance().collection(COLECCION).whereEqualTo("clienteUid", uid).get()
                .addOnSuccessListener(reservas -> {
                    for (com.google.firebase.firestore.DocumentSnapshot doc : reservas) {
                        String estado = doc.getString("estado");
                        if ("Cancelled".equals(estado) || "Completed".equals(estado)) continue;
                        doc.getReference().update("emergenciaNombre", nombre, "emergenciaTelefono", telefono)
                                .addOnFailureListener(e -> Log.w(TAG, "No se actualizó el contacto", e));
                    }
                })
                .addOnFailureListener(e -> Log.w(TAG, "No se leyeron las reservas para el contacto", e));
    }

    /** El hotel registró el check-in del huésped (escaneó su QR o lo confirmó a mano). */
    public static void registrarCheckin(String codigo) {
        long ahora = System.currentTimeMillis();
        FirebaseFirestore.getInstance().collection(COLECCION).document(codigo)
                .update("checkinEn", ahora, "actualizadoEn", ahora)
                .addOnSuccessListener(unused -> {
                    Log.d(TAG, "Check-in registrado: " + codigo);
                    LogFirestore.evento(CuentaFirestore.ROL_ADMIN, "Registró un check-in",
                            "Check-in de la reserva " + codigo + ".", "Reservas");
                })
                .addOnFailureListener(e -> Log.e(TAG, "No se pudo registrar el check-in de " + codigo, e));
    }

    /**
     * El cliente pidió un servicio adicional durante la estadía: solo cambian la lista de servicios y el total
     * (update en vez de set, para no pisar el estado si el hotel acaba de cambiarlo).
     */
    public static void actualizarServicios(String codigo, List<String> servicios, double total) {
        FirebaseFirestore.getInstance().collection(COLECCION).document(codigo)
                .update("servicios", servicios, "total", total, "actualizadoEn", System.currentTimeMillis())
                .addOnSuccessListener(unused -> Log.d(TAG, "Servicios de " + codigo + " actualizados"))
                .addOnFailureListener(e -> Log.e(TAG, "No se pudieron actualizar los servicios de " + codigo, e));
    }

    /**
     * Sube todas las reservas del cliente. Como cada una usa su código como id, ejecutarlo varias veces
     * no duplica nada: solo vuelve a escribir los mismos documentos.
     */
    public static void guardarTodas(Context context, List<Reservation> reservations) {
        for (Reservation r : reservations) {
            guardar(context, r);
        }
    }

    // ───────────── Lectura: cada rol escucha solo lo que le corresponde ─────────────

    /** Cliente: sus propias reservas (para enterarse si el hotel cambia el estado). */
    public static ListenerRegistration escucharDelCliente(String uid, Consumer<List<ReservaDto>> alCambiar) {
        return escuchar(FirebaseFirestore.getInstance().collection(COLECCION).whereEqualTo("clienteUid", uid),
                alCambiar);
    }

    /** Admin: las reservas de su hotel. */
    public static ListenerRegistration escucharDelHotel(int hotelId, Consumer<List<ReservaDto>> alCambiar) {
        return escuchar(FirebaseFirestore.getInstance().collection(COLECCION).whereEqualTo("hotelId", hotelId),
                alCambiar);
    }

    /** Superadmin: todas las reservas, para el reporte por hotel. */
    public static ListenerRegistration escucharTodas(Consumer<List<ReservaDto>> alCambiar) {
        return escuchar(FirebaseFirestore.getInstance().collection(COLECCION), alCambiar);
    }

    private static ListenerRegistration escuchar(Query query, Consumer<List<ReservaDto>> alCambiar) {
        return query.addSnapshotListener((snapshot, error) -> {
            if (error != null) {
                Log.w(TAG, "No se pudieron escuchar las reservas", error);
                return;
            }
            if (snapshot != null) alCambiar.accept(snapshot.toObjects(ReservaDto.class));
        });
    }

    /**
     * El hotel confirma o cancela una reserva: solo cambia el estado (no pisa los datos del huésped). Si la
     * cancela, libera las noches para que la habitación se pueda volver a reservar.
     */
    public static void cambiarEstadoDesdeHotel(ReservaDto reserva, String estado) {
        FirebaseFirestore.getInstance().collection(COLECCION).document(reserva.getCodigo())
                .update("estado", estado, "actualizadoEn", System.currentTimeMillis())
                .addOnSuccessListener(unused -> {
                    Log.d(TAG, "Reserva " + reserva.getCodigo() + " -> " + estado);
                    LogFirestore.evento(CuentaFirestore.ROL_ADMIN, "Cambió la reserva " + reserva.getCodigo(),
                            "La reserva " + reserva.getCodigo() + " pasó a " + estado + ".", "Reservas");
                })
                .addOnFailureListener(e -> Log.e(TAG, "No se pudo cambiar el estado de " + reserva.getCodigo(), e));
        if (Reservation.CANCELLED.equals(estado)) {
            liberarPorCodigo(reserva.getCodigo());
        }
    }
}
