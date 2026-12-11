package com.example.hotelgo.firestore;

import android.util.Log;

import com.example.hotelgo.model.ExtraCharge;
import com.example.hotelgo.model.PendingCheckout;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.util.ArrayList;
import java.util.List;

/**
 * Colección "checkouts" (Clase 9.2, diapositivas 48-50). El cliente la escribe con set() al hacer checkout y
 * el admin de ESE hotel la escucha en tiempo real con addSnapshotListener(): la alerta de cobro le llega sola,
 * aunque el cliente esté en otro celular. Al cobrar, el admin actualiza el mismo documento y el cliente, que
 * escucha sus checkouts, recibe la notificación del cobro y de cada cargo adicional.
 */
public final class CheckoutFirestore {

    private static final String TAG = "msg-test";
    public static final String COLECCION = "checkouts";

    /** Lo que recibe la pantalla cada vez que la colección cambia. */
    public interface OnCambio {
        void onCheckout(String id, CheckoutDto checkout);
    }

    /** Resultado de guardar el checkout o el cobro: la pantalla no debe confirmar nada antes de este callback. */
    public interface OnResultado {
        void onListo();
        void onError(Exception e);
    }

    private CheckoutFirestore() {
    }

    /** Cliente: set() con el código de reserva como id, con el hotel y el dueño para filtrar después. */
    public static void crearDesdeCliente(PendingCheckout checkout, int hotelId, String hotelNombre,
                                         OnResultado callback) {
        CheckoutDto dto = new CheckoutDto();
        dto.setCodigoReserva(checkout.getReservationCode());
        dto.setHuesped(checkout.getGuestName());
        dto.setHabitacion(checkout.getRoomLabel());
        dto.setMontoEstadia(checkout.getStayAmount());
        dto.setTarjeta(checkout.getCardLabel());
        dto.setCalificacion(checkout.getRating());
        dto.setObservaciones(checkout.getObservations());
        dto.setCobrado(false);
        dto.setCreadoEn(System.currentTimeMillis());
        dto.setHotelId(hotelId);
        dto.setHotel(hotelNombre);
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        dto.setClienteUid(user != null ? user.getUid() : null);

        FirebaseFirestore.getInstance().collection(COLECCION)
                .document(checkout.getReservationCode())
                .set(dto)
                .addOnSuccessListener(unused -> {
                    Log.d(TAG, "Checkout " + checkout.getReservationCode() + " guardado");
                    LogFirestore.evento(CuentaFirestore.ROL_CLIENTE, "Hizo checkout de " + checkout.getReservationCode(),
                            "Checkout en " + hotelNombre + " con valoración " + checkout.getRating() + ".", "Checkout");
                    callback.onListo();
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "No se pudo guardar el checkout", e);
                    callback.onError(e);
                });
    }

    /**
     * Admin: registra el cobro con update() (no set()): así no se borran el hotel, el dueño ni la valoración
     * que escribió el cliente. Los cargos adicionales quedan con monto, motivo y observación.
     */
    public static void registrarCobro(PendingCheckout checkout, OnResultado callback) {
        List<CargoDto> cargos = new ArrayList<>();
        for (ExtraCharge c : checkout.getExtraCharges()) {
            cargos.add(new CargoDto(c.getAmount(), c.getReason(), c.getObservation()));
        }
        FirebaseFirestore.getInstance().collection(COLECCION)
                .document(checkout.getReservationCode())
                .update("cobrado", true, "cargos", cargos, "cobradoEn", System.currentTimeMillis())
                .addOnSuccessListener(unused -> {
                    Log.d(TAG, "Cobro de " + checkout.getReservationCode() + " registrado");
                    LogFirestore.evento(CuentaFirestore.ROL_ADMIN, "Registró el cobro de " + checkout.getReservationCode(),
                            "Cobro de la reserva " + checkout.getReservationCode() + " con "
                                    + checkout.getExtraCharges().size() + " cargo(s) adicional(es).", "Checkout");
                    ConsumoServicioFirestore.marcarCobrados(checkout.getReservationCode(),
                            com.example.hotelgo.data.AdminHotelRepository.getHotelId());
                    callback.onListo();
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "No se pudo registrar el cobro", e);
                    callback.onError(e);
                });
    }

    /** Admin: solo los checkouts de su hotel (antes escuchaba los de todos los hoteles). */
    public static ListenerRegistration escucharDelHotel(int hotelId, OnCambio onCambio) {
        return escuchar(FirebaseFirestore.getInstance().collection(COLECCION).whereEqualTo("hotelId", hotelId),
                onCambio);
    }

    /** Cliente: sus checkouts, para enterarse cuando el hotel le cobra. */
    public static ListenerRegistration escucharDelCliente(String uid, OnCambio onCambio) {
        return escuchar(FirebaseFirestore.getInstance().collection(COLECCION).whereEqualTo("clienteUid", uid),
                onCambio);
    }

    /**
     * addSnapshotListener() (diapositiva 48): Firestore vuelve a llamar a este bloque cada vez que se agrega,
     * cambia o borra un documento. La primera llamada trae todo lo que ya existe. Devuelve el registro para
     * poder quitar el listener en onStop (diapositiva 49).
     */
    private static ListenerRegistration escuchar(Query query, OnCambio onCambio) {
        return query.addSnapshotListener((snapshot, error) -> {
            if (error != null) {
                Log.w(TAG, "Listen failed.", error);
                return;
            }
            if (snapshot == null) return;
            for (QueryDocumentSnapshot doc : snapshot) {
                CheckoutDto checkout = doc.toObject(CheckoutDto.class); // toObject(): del documento al DTO
                onCambio.onCheckout(doc.getId(), checkout);
            }
        });
    }
}
