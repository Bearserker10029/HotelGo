package com.example.hotelgo.firestore;

import android.content.Context;
import android.util.Log;

import com.example.hotelgo.data.HotelRepository;
import com.example.hotelgo.data.TaxiRepository;
import com.example.hotelgo.model.Airport;
import com.example.hotelgo.model.Hotel;
import com.example.hotelgo.model.TaxiService;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.util.ArrayList;
import java.util.List;

/**
 * Colección "viajes" (Clase 9.2, diapositiva 47). El cliente crea el viaje al pedir un taxi y el taxista lee
 * los disponibles con get(): una sola consulta cada vez que abre Inicio, sin quedarse escuchando.
 */
public final class ViajeFirestore {

    private static final String TAG = "msg-test";
    public static final String COLECCION = "viajes";

    private static final String PREFS = "viajes_firestore";
    private static final String KEY_SEMILLA = "semilla_subida";

    public interface OnViajes {
        void onResultado(List<TaxiService> viajes);
    }

    private ViajeFirestore() {
    }

    /** set() con el código del viaje como id. */
    public static void guardar(TaxiService viaje) {
        ViajeDto dto = new ViajeDto();
        dto.setCodigo(viaje.getCode());
        dto.setHuesped(viaje.getGuestName());
        dto.setHotelId(viaje.getHotel().getId());
        dto.setHotel(viaje.getHotel().getName());
        dto.setAeropuertoCodigo(viaje.getAirport().getCode());
        dto.setAeropuerto(viaje.getAirport().getName());
        dto.setEstado(viaje.getStatus());
        dto.setCreadoEn(System.currentTimeMillis());

        FirebaseFirestore.getInstance().collection(COLECCION)
                .document(viaje.getCode())
                .set(dto)
                .addOnSuccessListener(unused -> Log.d(TAG, "Viaje " + viaje.getCode() + " guardado (" + viaje.getStatus() + ")"))
                .addOnFailureListener(e -> Log.e(TAG, "No se pudo guardar el viaje " + viaje.getCode(), e));
    }

    /**
     * update(): cambia solo el campo "estado" del documento sin reescribir los demás
     * (set() reemplazaría el documento entero y aquí solo tenemos el código).
     */
    public static void actualizarEstado(String codigo, String estado) {
        FirebaseFirestore.getInstance().collection(COLECCION)
                .document(codigo)
                .update("estado", estado)
                .addOnSuccessListener(unused -> Log.d(TAG, "Viaje " + codigo + " → " + estado))
                .addOnFailureListener(e -> Log.e(TAG, "No se pudo actualizar el viaje " + codigo, e));
    }

    /**
     * get() sobre la colección (diapositiva 47), filtrando con whereEqualTo (diapositiva 51): trae una vez los
     * viajes que aún nadie aceptó y los recorre con QueryDocumentSnapshot + toObject().
     */
    public static void obtenerDisponibles(OnViajes onViajes) {
        FirebaseFirestore.getInstance().collection(COLECCION)
                .whereEqualTo("estado", TaxiService.SOLICITADO)
                .get()
                .addOnCompleteListener(task -> {
                    List<TaxiService> viajes = new ArrayList<>();
                    if (task.isSuccessful()) {
                        for (QueryDocumentSnapshot document : task.getResult()) {
                            ViajeDto dto = document.toObject(ViajeDto.class);
                            Log.d(TAG, "Viaje disponible: " + document.getId() + " • " + dto.getHuesped());
                            viajes.add(toTaxiService(dto));
                        }
                    } else {
                        Log.d(TAG, "Error getting documents: ", task.getException());
                    }
                    onViajes.onResultado(viajes);
                });
    }

    /** Del documento al modelo que usa la lista del taxista. */
    private static TaxiService toTaxiService(ViajeDto dto) {
        Hotel hotel = HotelRepository.findById(dto.getHotelId());
        Airport airport = null;
        for (Airport a : TaxiRepository.getAirports(dto.getHotelId())) {
            if (a.getCode().equals(dto.getAeropuertoCodigo())) airport = a;
        }
        if (airport == null) airport = TaxiRepository.getAirports(dto.getHotelId()).get(0);
        TaxiService viaje = new TaxiService(dto.getCodigo(), hotel, airport);
        viaje.setGuestName(dto.getHuesped());
        return viaje;
    }

    /**
     * Sube una sola vez (por instalación) los viajes de ejemplo que están por aceptar, para que la colección
     * tenga datos aunque ningún cliente haya pedido taxi todavía.
     */
    public static void subirSemillaSiFalta(Context context) {
        android.content.SharedPreferences prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        if (prefs.getBoolean(KEY_SEMILLA, false)) return;
        for (TaxiService t : TaxiRepository.getHotelServices()) {
            if (TaxiService.SOLICITADO.equals(t.getStatus())) guardar(t);
        }
        prefs.edit().putBoolean(KEY_SEMILLA, true).apply();
    }
}
