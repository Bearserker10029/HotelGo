package com.example.hotelgo.firestore;

import android.util.Log;

import com.example.hotelgo.model.SuperadminHotel;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.List;

/**
 * Colección "hoteles" (Clase 9.2, diapositivas 44-45): el superadmin guarda los hoteles con set() y el detalle
 * de un hotel se lee con get() de UN documento y toObject().
 */
public final class HotelFirestore {

    private static final String TAG = "msg-test";
    public static final String COLECCION = "hoteles";

    public interface OnHotel {
        /** @param hotel null si el documento no existe o falló la lectura */
        void onResultado(HotelDto hotel);
    }

    private HotelFirestore() {
    }

    /**
     * Guarda solo los campos que maneja el superadmin, con merge. Antes era set() del documento entero: cada
     * vez que el superadmin abría la app se borraban la dirección, la ubicación, las fotos, las políticas y el
     * monto mínimo del taxi que registró el admin del hotel.
     */
    public static void guardar(SuperadminHotel h) {
        java.util.Map<String, Object> datos = new java.util.HashMap<>();
        datos.put("id", h.getId());
        datos.put("nombre", h.getNombre());
        datos.put("ciudad", h.getCiudad());
        datos.put("habitaciones", h.getHabitaciones());
        datos.put("valoracion", h.getValoracion());
        datos.put("estado", h.getEstado());
        datos.put("reservasMes", h.getReservasMes());
        datos.put("ocupacion", h.getOcupacion());
        datos.put("ingresoMes", h.getIngresoMes());
        datos.put("cadena", h.getCadena());
        datos.put("sede", h.getSede());

        FirebaseFirestore.getInstance().collection(COLECCION)
                .document(String.valueOf(h.getId())) // el id del documento siempre es texto
                .set(datos, com.google.firebase.firestore.SetOptions.merge())
                .addOnSuccessListener(unused -> Log.d(TAG, "Hotel " + h.getId() + " guardado"))
                .addOnFailureListener(e -> Log.e(TAG, "No se pudo guardar el hotel " + h.getId(), e));
    }

    public static void guardarTodos(List<SuperadminHotel> hoteles) {
        for (SuperadminHotel h : hoteles) guardar(h);
    }

    /** get() de un documento (diapositiva 44) y toObject() para pasarlo al DTO (diapositiva 45). */
    public static void obtener(int id, OnHotel onHotel) {
        FirebaseFirestore.getInstance().collection(COLECCION)
                .document(String.valueOf(id))
                .get()
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        DocumentSnapshot document = task.getResult();
                        if (document.exists()) {
                            HotelDto hotel = document.toObject(HotelDto.class);
                            Log.d(TAG, "Hotel leído de Firestore: " + (hotel != null ? hotel.getNombre() : "null"));
                            onHotel.onResultado(hotel);
                        } else {
                            Log.d(TAG, "No such document: hoteles/" + id);
                            onHotel.onResultado(null);
                        }
                    } else {
                        Log.d(TAG, "get failed with ", task.getException());
                        onHotel.onResultado(null);
                    }
                });
    }
}
