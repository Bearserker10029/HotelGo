package com.example.hotelgo.util;

import android.util.Log;

import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.QuerySnapshot;

/**
 * TEMPORAL: rellena de una sola vez el campo imagenUrl de los hoteles y habitaciones que no lo tienen, con fotos
 * libres de Pexels. Solo escribe donde falta (idempotente), así que no pisa fotos que ya existan. Se quita cuando
 * Firestore ya tenga todas las URLs.
 */
public final class FotosSemilla {

    private static final String TAG = "msg-test";

    private static final int[] HOTELES = {
            5764230, 35172686, 32740215, 29000353, 10571080, 5726117, 338504, 5318066, 6146178, 4223678,
            17264519, 31080809, 16113867, 36199038};
    private static final int[] HABITACIONES = {
            19988067, 6782567, 7031718, 30769149, 30835932};
    private static final int[] HABITACIONES_LUJO = {
            18285946, 34672504, 16975987};

    private FotosSemilla() {
    }

    private static String url(int id) {
        return "https://images.pexels.com/photos/" + id + "/pexels-photo-" + id + ".jpeg?auto=compress&cs=tinysrgb&w=1024";
    }

    private static boolean sinFoto(DocumentSnapshot doc) {
        String actual = doc.getString("imagenUrl");
        return actual == null || actual.isEmpty();
    }

    public static void hoteles(QuerySnapshot snapshot) {
        for (DocumentSnapshot doc : snapshot.getDocuments()) {
            if (!sinFoto(doc)) continue;
            Long id = doc.getLong("id");
            int indice = id == null ? Math.abs(doc.getId().hashCode()) : (int) (id - 1);
            doc.getReference().update("imagenUrl", url(HOTELES[Math.floorMod(indice, HOTELES.length)]))
                    .addOnFailureListener(e -> Log.w(TAG, "Foto no guardada en hoteles/" + doc.getId(), e));
        }
    }

    public static void habitaciones(QuerySnapshot snapshot) {
        for (DocumentSnapshot doc : snapshot.getDocuments()) {
            if (!sinFoto(doc)) continue;
            String tipo = doc.getString("tipo") == null ? "" : doc.getString("tipo").toLowerCase();
            boolean lujo = tipo.contains("suite") || tipo.contains("lux") || tipo.contains("deluxe") || tipo.contains("superior");
            int[] pool = lujo ? HABITACIONES_LUJO : HABITACIONES;
            int elegido = pool[Math.floorMod(doc.getId().hashCode(), pool.length)];
            doc.getReference().update("imagenUrl", url(elegido))
                    .addOnFailureListener(e -> Log.w(TAG, "Foto no guardada en habitaciones/" + doc.getId(), e));
        }
    }
}
