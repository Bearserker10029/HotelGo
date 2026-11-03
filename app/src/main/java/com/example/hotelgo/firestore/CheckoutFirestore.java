package com.example.hotelgo.firestore;

import android.util.Log;

import com.example.hotelgo.model.PendingCheckout;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.QueryDocumentSnapshot;

/**
 * Colección "checkouts" (Clase 9.2, diapositivas 48-50). El cliente la escribe con set() al hacer checkout y
 * el admin la escucha en tiempo real con addSnapshotListener(): la alerta de cobro le llega sola, aunque el
 * cliente esté en otro celular.
 */
public final class CheckoutFirestore {

    private static final String TAG = "msg-test";
    public static final String COLECCION = "checkouts";

    /** Lo que recibe la pantalla cada vez que la colección cambia. */
    public interface OnCambio {
        void onCheckout(String id, CheckoutDto checkout);
    }

    private CheckoutFirestore() {
    }

    /** set() con el código de reserva como id: al cobrar se vuelve a guardar el mismo documento. */
    public static void guardar(PendingCheckout checkout) {
        CheckoutDto dto = new CheckoutDto();
        dto.setCodigoReserva(checkout.getReservationCode());
        dto.setHuesped(checkout.getGuestName());
        dto.setHabitacion(checkout.getRoomLabel());
        dto.setMontoEstadia(checkout.getStayAmount());
        dto.setTarjeta(checkout.getCardLabel());
        dto.setCalificacion(checkout.getRating());
        dto.setObservaciones(checkout.getObservations());
        dto.setCobrado(checkout.isCharged());
        dto.setCreadoEn(System.currentTimeMillis());

        FirebaseFirestore.getInstance().collection(COLECCION)
                .document(checkout.getReservationCode())
                .set(dto)
                .addOnSuccessListener(unused -> Log.d(TAG, "Checkout " + checkout.getReservationCode()
                        + " guardado (cobrado=" + checkout.isCharged() + ")"))
                .addOnFailureListener(e -> Log.e(TAG, "No se pudo guardar el checkout", e));
    }

    /**
     * addSnapshotListener() sobre la colección (diapositiva 48): Firestore abre una conexión y vuelve a llamar
     * a este bloque cada vez que se agrega, cambia o borra un documento. La primera llamada trae todo lo que
     * ya existe. Devuelve el registro para poder quitar el listener en onStop (diapositiva 49).
     */
    public static ListenerRegistration escuchar(OnCambio onCambio) {
        return FirebaseFirestore.getInstance().collection(COLECCION)
                .addSnapshotListener((snapshot, error) -> {
                    if (error != null) {
                        Log.w(TAG, "Listen failed.", error);
                        return;
                    }
                    if (snapshot == null) return;
                    for (QueryDocumentSnapshot doc : snapshot) {
                        CheckoutDto checkout = doc.toObject(CheckoutDto.class); // toObject(): del documento al DTO
                        Log.d(TAG, "ID: " + doc.getId() + " cobrado=" + checkout.isCobrado()); // getId(), diapositiva 50
                        onCambio.onCheckout(doc.getId(), checkout);
                    }
                });
    }
}
