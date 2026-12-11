package com.example.hotelgo.firestore;

import android.util.Log;

import androidx.annotation.NonNull;

import com.example.hotelgo.model.AiMessage;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.SetOptions;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Conversación del cliente con el asistente IA, separada del chat con el hotel.
 * <pre>
 * chats_ia/{uid}               → clienteUid, ultimoMensaje, ultimoEmisor, actualizadoEn
 * chats_ia/{uid}/mensajes/{id} → emisor, texto, fecha, hotelIds
 * </pre>
 */
public final class ChatIaFirestore {

    public static final String COLECCION = "chats_ia";
    private static final String SUBCOLECCION = "mensajes";
    private static final String TAG = "ChatIaFirestore";

    public interface OnMensajes {
        void onMensajes(@NonNull List<AiMessage> mensajes);
        void onError();
    }

    private ChatIaFirestore() {}

    private static DocumentReference chat(String uid) {
        return FirebaseFirestore.getInstance().collection(COLECCION).document(uid);
    }

    public static void enviar(String uid, String emisor, String texto, List<Integer> hotelIds) {
        long now = System.currentTimeMillis();
        Map<String, Object> mensaje = new HashMap<>();
        mensaje.put("emisor", emisor);
        mensaje.put("texto", texto);
        mensaje.put("fecha", now);
        mensaje.put("hotelIds", hotelIds);

        Map<String, Object> resumen = new HashMap<>();
        resumen.put("clienteUid", uid);
        resumen.put("ultimoMensaje", texto);
        resumen.put("ultimoEmisor", emisor);
        resumen.put("actualizadoEn", now);

        chat(uid).set(resumen, SetOptions.merge())
                .addOnFailureListener(e -> Log.e(TAG, "No se pudo actualizar la conversación IA", e));
        chat(uid).collection(SUBCOLECCION).document().set(mensaje)
                .addOnFailureListener(e -> Log.e(TAG, "No se pudo guardar el mensaje IA", e));
    }

    /** Escucha la conversación completa en orden de fecha. Quitar el registro en onStop. */
    public static ListenerRegistration escuchar(String uid, OnMensajes listener) {
        return chat(uid).collection(SUBCOLECCION).orderBy("fecha", Query.Direction.ASCENDING)
                .addSnapshotListener((snapshot, error) -> {
                    if (error != null || snapshot == null) {
                        Log.w(TAG, "No se pudo leer la conversación IA", error);
                        listener.onError();
                        return;
                    }
                    List<AiMessage> mensajes = new ArrayList<>();
                    for (DocumentSnapshot doc : snapshot.getDocuments()) {
                        mensajes.add(fromData(doc.getId(), doc.getData()));
                    }
                    listener.onMensajes(mensajes);
                });
    }

    /** Tolera documentos incompletos o con tipos inesperados. */
    public static AiMessage fromData(String id, Map<String, Object> data) {
        if (data == null) data = new HashMap<>();
        Object emisor = data.get("emisor");
        Object texto = data.get("texto");
        Object fecha = data.get("fecha");
        List<Integer> ids = new ArrayList<>();
        if (data.get("hotelIds") instanceof List) {
            for (Object value : (List<?>) data.get("hotelIds")) {
                if (value instanceof Number) ids.add(((Number) value).intValue());
            }
        }
        return new AiMessage(id, emisor instanceof String ? (String) emisor : null,
                texto instanceof String ? (String) texto : null,
                fecha instanceof Number ? ((Number) fecha).longValue() : 0L, ids);
    }
}
