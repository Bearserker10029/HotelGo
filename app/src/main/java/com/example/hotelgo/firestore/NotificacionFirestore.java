package com.example.hotelgo.firestore;

import android.util.Log;

import com.example.hotelgo.model.AppNotification;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;

/**
 * Colección "notificaciones" del cliente (Clase 9.2, diapositivas 39-40): se guarda con add(), así Firestore
 * genera un id distinto por cada una. Importa el contenido de la lista, no el id: dos notificaciones con el
 * mismo texto (p. ej. dos cobros) deben quedar como dos documentos.
 */
public final class NotificacionFirestore {

    private static final String TAG = "msg-test";
    public static final String COLECCION = "notificaciones";

    private NotificacionFirestore() {
    }

    public static void agregar(AppNotification notification) {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) return; // sin sesión no hay dueño que asignarle: las reglas la rechazarían igual
        NotificacionDto dto = new NotificacionDto();
        dto.setUid(user.getUid());
        dto.setTipo(notification.getType());
        dto.setTitulo(notification.getTitle());
        dto.setMensaje(notification.getMessage());
        dto.setLeida(notification.isRead());
        dto.setCodigoReserva(notification.getReservationCode());
        dto.setCreadaEn(notification.getCreatedAt());

        FirebaseFirestore db = FirebaseFirestore.getInstance();
        db.collection(COLECCION)
                .add(dto) // add() sobre la colección: Firestore inventa el id del documento
                .addOnSuccessListener(documentReference ->
                        Log.d(TAG, "Notificación guardada con id autogenerado: " + documentReference.getId()))
                .addOnFailureListener(e -> Log.e(TAG, "No se pudo guardar la notificación", e));
    }
}
