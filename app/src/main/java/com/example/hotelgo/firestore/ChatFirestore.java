package com.example.hotelgo.firestore;

import android.util.Log;

import com.example.hotelgo.model.ChatMessage;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.util.HashMap;
import java.util.Map;

/**
 * Chat cliente ↔ hotel en Cloud Firestore.
 * <pre>
 * chats/{codigoReserva}              → ChatDto (quién atiende: bot o humano)
 * chats/{codigoReserva}/mensajes/{id} → MensajeDto
 * </pre>
 * El cliente y el admin escuchan la misma conversación con addSnapshotListener(), así que los mensajes
 * llegan en tiempo real aunque estén en celulares distintos.
 */
public final class ChatFirestore {

    private static final String TAG = "msg-test";
    public static final String COLECCION = "chats";
    private static final String SUBCOLECCION = "mensajes";

    /** Un mensaje del servidor (llega una vez por cada mensaje nuevo, y todos al abrir el chat). */
    public interface OnMensaje {
        void onMensaje(ChatMessage mensaje);
    }

    /** El estado de la conversación cambió (quién atiende, si requiere atención). */
    public interface OnEstado {
        void onEstado(String codigo, ChatDto chat);
    }

    private ChatFirestore() {
    }

    private static DocumentReference chat(String codigo) {
        return FirebaseFirestore.getInstance().collection(COLECCION).document(codigo);
    }

    /** Id nuevo para un mensaje: se genera antes de guardarlo para poder reconocerlo cuando Firestore lo devuelva. */
    public static String nuevoId(String codigo) {
        return chat(codigo).collection(SUBCOLECCION).document().getId();
    }

    /** set() del mensaje con su id y actualización del resumen de la conversación (merge: no pisa el estado). */
    public static void enviar(String codigo, ChatMessage mensaje, String huesped, int hotelId,
                              @androidx.annotation.Nullable String clienteUid) {
        MensajeDto dto = new MensajeDto();
        dto.setEmisor(mensaje.getSender());
        dto.setTexto(mensaje.getText());
        dto.setFecha(mensaje.getTimestamp());

        chat(codigo).collection(SUBCOLECCION).document(mensaje.getId()).set(dto)
                .addOnSuccessListener(unused -> Log.d(TAG, "Mensaje " + mensaje.getSender() + " guardado en chats/" + codigo))
                .addOnFailureListener(e -> Log.e(TAG, "No se pudo guardar el mensaje del chat " + codigo, e));

        Map<String, Object> resumen = new HashMap<>();
        resumen.put("ultimoMensaje", mensaje.getText());
        resumen.put("ultimoEmisor", mensaje.getSender());
        resumen.put("actualizadoEn", mensaje.getTimestamp());
        if (huesped != null) {
            resumen.put("huesped", huesped);
            // Quien escribe como huésped es el dueño de la reserva: las reglas le dejan leer solo sus chats
            com.google.firebase.auth.FirebaseUser user = com.google.firebase.auth.FirebaseAuth.getInstance().getCurrentUser();
            if (user != null) resumen.put("clienteUid", user.getUid());
        }
        // El hotel de la reserva: cada admin escucha solo los chats de su hotel
        if (hotelId > 0) resumen.put("hotelId", hotelId);
        // Cuando escribe el hotel, el cliente dueño de la reserva se sabe por la reserva: así su celular puede avisarle
        // la respuesta aunque él todavía no haya escrito nada en ese chat
        if (clienteUid != null) resumen.put("clienteUid", clienteUid);
        chat(codigo).set(resumen, com.google.firebase.firestore.SetOptions.merge());
    }

    /** Escucha los chats de este cliente (para avisarle cuando el hotel responde y no tiene el chat abierto). */
    public static ListenerRegistration escucharChatsDelCliente(String uid, OnEstado onEstado) {
        return FirebaseFirestore.getInstance().collection(COLECCION).whereEqualTo("clienteUid", uid)
                .addSnapshotListener((snapshot, error) -> {
                    if (error != null) {
                        Log.w(TAG, "Listen de los chats del cliente falló", error);
                        return;
                    }
                    if (snapshot == null) return;
                    for (QueryDocumentSnapshot doc : snapshot) {
                        onEstado.onEstado(doc.getId(), doc.toObject(ChatDto.class));
                    }
                });
    }

    /** Cambia quién atiende la conversación. */
    public static void actualizarEstado(String codigo, String estado, boolean requiereAtencion) {
        Map<String, Object> datos = new HashMap<>();
        datos.put("estado", estado);
        datos.put("requiereAtencion", requiereAtencion);
        datos.put("actualizadoEn", System.currentTimeMillis());
        chat(codigo).set(datos, com.google.firebase.firestore.SetOptions.merge())
                .addOnSuccessListener(unused -> Log.d(TAG, "Chat " + codigo + " → estado=" + estado
                        + ", requiereAtencion=" + requiereAtencion))
                .addOnFailureListener(e -> Log.e(TAG, "No se pudo actualizar el estado del chat " + codigo, e));
    }

    /** Escucha los mensajes de una reserva en orden de fecha. Devolver el registro para quitarlo en onStop. */
    public static ListenerRegistration escucharMensajes(String codigo, OnMensaje onMensaje) {
        return chat(codigo).collection(SUBCOLECCION).orderBy("fecha", Query.Direction.ASCENDING)
                .addSnapshotListener((snapshot, error) -> {
                    if (error != null) {
                        Log.w(TAG, "Listen de mensajes falló", error);
                        return;
                    }
                    if (snapshot == null) return;
                    for (QueryDocumentSnapshot doc : snapshot) {
                        MensajeDto dto = doc.toObject(MensajeDto.class);
                        onMensaje.onMensaje(new ChatMessage(doc.getId(), dto.getEmisor(), dto.getTexto(), dto.getFecha()));
                    }
                });
    }

    /** Escucha el estado de una sola conversación (el cliente lo usa para saber si atiende el bot o una persona). */
    public static ListenerRegistration escucharEstado(String codigo, OnEstado onEstado) {
        return chat(codigo).addSnapshotListener((doc, error) -> {
            if (error != null) {
                Log.w(TAG, "Listen del estado falló", error);
                return;
            }
            if (doc == null || !doc.exists()) return;
            ChatDto dto = doc.toObject(ChatDto.class);
            if (dto != null) onEstado.onEstado(doc.getId(), dto);
        });
    }

    /**
     * Escucha las conversaciones del hotel (el admin: lista de Mensajes y avisos de "requiere atención").
     * Antes escuchaba los chats de todos los hoteles.
     */
    public static ListenerRegistration escucharChats(int hotelId, OnEstado onEstado) {
        return FirebaseFirestore.getInstance().collection(COLECCION).whereEqualTo("hotelId", hotelId)
                .addSnapshotListener((snapshot, error) -> {
                    if (error != null) {
                        Log.w(TAG, "Listen de chats falló", error);
                        return;
                    }
                    if (snapshot == null) return;
                    for (QueryDocumentSnapshot doc : snapshot) {
                        onEstado.onEstado(doc.getId(), doc.toObject(ChatDto.class));
                    }
                });
    }
}
