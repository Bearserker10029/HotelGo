package com.example.hotelgo.data;

import android.content.Context;
import android.util.Log;
import android.widget.Toast;

import com.example.hotelgo.firestore.LugarCercanoDto;
import com.example.hotelgo.model.NearbyPlace;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.FirebaseFirestoreException;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Lugares históricos cercanos a cada hotel, en Firestore (colección "lugares_cercanos"); igual patrón que
 * {@link HotelServiceRepository} y {@link HotelPhotoRepository}. Antes vivían solo en memoria del admin y
 * ningún cliente los veía.
 */
public final class NearbyPlaceRepository {

    private static final String TAG = "msg-test";
    public static final String COLECCION = "lugares_cercanos";

    private static final Map<Integer, List<NearbyPlace>> porHotel = new HashMap<>();
    private static final List<Runnable> listeners = new CopyOnWriteArrayList<>();
    private static boolean iniciado;
    private static com.google.firebase.firestore.ListenerRegistration registro;
    private static Context appContext;
    private static boolean avisoLecturaMostrado;

    private NearbyPlaceRepository() {
    }

    public static synchronized void init(Context context) {
        appContext = context.getApplicationContext();
        if (iniciado) return;
        iniciado = true;
        registro = FirebaseFirestore.getInstance().collection(COLECCION).addSnapshotListener((snapshot, error) -> {
            if (error != null || snapshot == null) {
                if (error != null) {
                    Log.e(TAG, "No se pudieron leer los lugares cercanos", error);
                    if (!avisoLecturaMostrado) {
                        avisoLecturaMostrado = true;
                        aviso("No se pueden leer los lugares cercanos: " + motivo(error));
                    }
                }
                return;
            }
            Map<Integer, List<NearbyPlace>> nuevo = new HashMap<>();
            for (LugarCercanoDto dto : snapshot.toObjects(LugarCercanoDto.class)) {
                List<NearbyPlace> lista = nuevo.get(dto.getHotelId());
                if (lista == null) {
                    lista = new ArrayList<>();
                    nuevo.put(dto.getHotelId(), lista);
                }
                lista.add(new NearbyPlace(dto.getId(), dto.getNombre(), dto.getDescripcion(), dto.getDistancia()));
            }
            synchronized (NearbyPlaceRepository.class) {
                porHotel.clear();
                porHotel.putAll(nuevo);
            }
            for (Runnable listener : listeners) listener.run();
        });
    }

    /**
     * Deja de escuchar Firestore (al cerrar sesión las reglas exigen estar autenticado: el listener recibía
     * PERMISSION_DENIED) y permite volver a empezar con la próxima cuenta.
     */
    public static synchronized void detener() {
        if (registro != null) registro.remove();
        registro = null;
        iniciado = false;
        avisoLecturaMostrado = false;
    }

    public static void addListener(Runnable listener) { listeners.add(listener); }
    public static void removeListener(Runnable listener) { listeners.remove(listener); }

    public static synchronized List<NearbyPlace> getForHotel(int hotelId) {
        List<NearbyPlace> lista = porHotel.get(hotelId);
        List<NearbyPlace> copia = lista == null ? new ArrayList<>() : new ArrayList<>(lista);
        copia.sort(Comparator.comparingInt(NearbyPlace::getId));
        return copia;
    }

    private static int nextId(int hotelId) {
        int max = 0;
        for (NearbyPlace p : getForHotel(hotelId)) max = Math.max(max, p.getId());
        return max + 1;
    }

    public static void agregar(int hotelId, String nombre, String descripcion, String distancia) {
        LugarCercanoDto dto = new LugarCercanoDto();
        dto.setHotelId(hotelId);
        dto.setId(nextId(hotelId));
        dto.setNombre(nombre);
        dto.setDescripcion(descripcion);
        dto.setDistancia(distancia);
        dto.setActualizadoEn(System.currentTimeMillis());
        FirebaseFirestore.getInstance().collection(COLECCION)
                .document(hotelId + "_" + dto.getId())
                .set(dto)
                .addOnFailureListener(e -> {
                    Log.e(TAG, "No se pudo guardar el lugar cercano del hotel " + hotelId, e);
                    aviso("No se pudo guardar el lugar: " + motivo(e));
                });
    }

    public static void eliminar(int hotelId, int placeId) {
        FirebaseFirestore.getInstance().collection(COLECCION)
                .document(hotelId + "_" + placeId)
                .delete()
                .addOnFailureListener(e -> {
                    Log.e(TAG, "No se pudo eliminar el lugar " + placeId + " del hotel " + hotelId, e);
                    aviso("No se pudo eliminar el lugar: " + motivo(e));
                });
    }

    private static String motivo(Exception e) {
        if (e instanceof FirebaseFirestoreException
                && ((FirebaseFirestoreException) e).getCode() == FirebaseFirestoreException.Code.PERMISSION_DENIED) {
            return "Firestore no lo permite. Publica las reglas nuevas (colección lugares_cercanos).";
        }
        return "revisa tu conexión e inténtalo de nuevo.";
    }

    private static void aviso(String mensaje) {
        if (appContext == null) return;
        Toast.makeText(appContext, mensaje, Toast.LENGTH_LONG).show();
    }
}
