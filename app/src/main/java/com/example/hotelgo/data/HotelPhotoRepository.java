package com.example.hotelgo.data;

import android.content.Context;
import android.util.Log;
import android.widget.Toast;

import com.example.hotelgo.firestore.FotoHotelDto;
import com.example.hotelgo.model.HotelPhoto;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.FirebaseFirestoreException;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Fotos del hotel en Firestore (colección "fotos_hotel"), igual que los servicios: el admin las agrega y los
 * clientes las ven. Antes vivían solo en memoria del admin (ni se guardaban en el celular), así que se
 * perdían al cerrar la app y ningún cliente las veía.
 */
public final class HotelPhotoRepository {

    private static final String TAG = "msg-test";
    public static final String COLECCION = "fotos_hotel";

    private static final Map<Integer, List<HotelPhoto>> porHotel = new HashMap<>();
    private static final List<Runnable> listeners = new CopyOnWriteArrayList<>();
    private static boolean iniciado;
    private static com.google.firebase.firestore.ListenerRegistration registro;
    private static Context appContext;
    private static boolean avisoLecturaMostrado;

    private HotelPhotoRepository() {
    }

    public static synchronized void init(Context context) {
        appContext = context.getApplicationContext();
        if (iniciado) return;
        iniciado = true;
        registro = FirebaseFirestore.getInstance().collection(COLECCION).addSnapshotListener((snapshot, error) -> {
            if (error != null || snapshot == null) {
                if (error != null) {
                    Log.e(TAG, "No se pudieron leer las fotos del hotel", error);
                    if (!avisoLecturaMostrado) {
                        avisoLecturaMostrado = true;
                        aviso("No se pueden leer las fotos del hotel: " + motivo(error));
                    }
                }
                return;
            }
            Map<Integer, List<HotelPhoto>> nuevo = new HashMap<>();
            for (FotoHotelDto dto : snapshot.toObjects(FotoHotelDto.class)) {
                List<HotelPhoto> lista = nuevo.get(dto.getHotelId());
                if (lista == null) {
                    lista = new ArrayList<>();
                    nuevo.put(dto.getHotelId(), lista);
                }
                lista.add(new HotelPhoto(dto.getId(), dto.getUri(), dto.getCaption()));
            }
            synchronized (HotelPhotoRepository.class) {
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

    /** Fotos de ese hotel, ordenadas por id (el orden en que se agregaron). */
    public static synchronized List<HotelPhoto> getForHotel(int hotelId) {
        List<HotelPhoto> lista = porHotel.get(hotelId);
        List<HotelPhoto> copia = lista == null ? new ArrayList<>() : new ArrayList<>(lista);
        copia.sort(Comparator.comparingInt(HotelPhoto::getId));
        return copia;
    }

    /** Último id entregado: Firestore aún no devolvió la foto anterior cuando se agrega la siguiente. */
    private static final java.util.Map<Integer, Integer> lastIds = new java.util.HashMap<>();

    private static int nextId(int hotelId) {
        int max = lastIds.containsKey(hotelId) ? lastIds.get(hotelId) : 0;
        for (HotelPhoto f : getForHotel(hotelId)) max = Math.max(max, f.getId());
        lastIds.put(hotelId, max + 1);
        return max + 1;
    }

    /** Agrega la foto (id nuevo) con set(); no confirma nada hasta que Firestore responda. */
    public static void agregar(int hotelId, String uri, String caption) {
        FotoHotelDto dto = new FotoHotelDto();
        dto.setHotelId(hotelId);
        dto.setId(nextId(hotelId));
        dto.setUri(uri);
        dto.setCaption(caption);
        dto.setActualizadoEn(System.currentTimeMillis());
        FirebaseFirestore.getInstance().collection(COLECCION)
                .document(hotelId + "_" + dto.getId())
                .set(dto)
                .addOnFailureListener(e -> {
                    Log.e(TAG, "No se pudo guardar la foto del hotel " + hotelId, e);
                    aviso("No se pudo guardar la foto: " + motivo(e));
                });
    }

    public static void eliminar(int hotelId, int fotoId) {
        FirebaseFirestore.getInstance().collection(COLECCION)
                .document(hotelId + "_" + fotoId)
                .delete()
                .addOnFailureListener(e -> {
                    Log.e(TAG, "No se pudo eliminar la foto " + fotoId + " del hotel " + hotelId, e);
                    aviso("No se pudo eliminar la foto: " + motivo(e));
                });
    }

    private static String motivo(Exception e) {
        if (e instanceof FirebaseFirestoreException
                && ((FirebaseFirestoreException) e).getCode() == FirebaseFirestoreException.Code.PERMISSION_DENIED) {
            return "Firestore no lo permite. Publica las reglas nuevas (colección fotos_hotel).";
        }
        return "revisa tu conexión e inténtalo de nuevo.";
    }

    private static void aviso(String mensaje) {
        if (appContext == null) return;
        Toast.makeText(appContext, mensaje, Toast.LENGTH_LONG).show();
    }
}
