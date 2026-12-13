package com.example.hotelgo.data;

import android.util.Log;

import com.example.hotelgo.firestore.ServicioDto;
import com.example.hotelgo.model.HotelService;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Servicios de cada hotel en Firestore (colección "servicios"). El admin los escribe y los clientes los leen:
 * antes vivían solo en el celular del admin, así que ningún cliente los veía.
 * El listener de Firestore incluye las escrituras propias pendientes, por eso la lista se actualiza al instante.
 */
public final class HotelServiceRepository {

    private static final String TAG = "msg-test";
    public static final String COLECCION = "servicios";

    private static final Map<Integer, List<HotelService>> porHotel = new HashMap<>();
    private static final List<Runnable> listeners = new CopyOnWriteArrayList<>();
    private static boolean iniciado;
    private static com.google.firebase.firestore.ListenerRegistration registro;

    private HotelServiceRepository() {
    }

    private static android.content.Context appContext;
    private static boolean avisoLecturaMostrado;

    public static synchronized void init(android.content.Context context) {
        appContext = context.getApplicationContext();
        if (iniciado) return;
        iniciado = true;
        registro = FirebaseFirestore.getInstance().collection(COLECCION).addSnapshotListener((snapshot, error) -> {
            if (error != null || snapshot == null) {
                if (error != null) {
                    Log.e(TAG, "No se pudieron leer los servicios", error);
                    if (!avisoLecturaMostrado) {
                        avisoLecturaMostrado = true;
                        aviso("No se pueden leer los servicios: " + motivo(error));
                    }
                }
                return;
            }
            Map<Integer, List<HotelService>> nuevo = new HashMap<>();
            for (ServicioDto dto : snapshot.toObjects(ServicioDto.class)) {
                HotelService servicio = new HotelService(dto.getId(), dto.getNombre(), dto.getDescripcion(),
                        dto.getPrecio(), dto.isPagado(),
                        com.example.hotelgo.model.ServiceIcon.drawableFor(dto.getIcono(), dto.getNombre()), 0);
                servicio.setIconKey(dto.getIcono());
                servicio.setAvailable(dto.isDisponible());
                if (dto.getImagenes() != null) servicio.getImageUris().addAll(dto.getImagenes());
                List<HotelService> lista = nuevo.get(dto.getHotelId());
                if (lista == null) {
                    lista = new ArrayList<>();
                    nuevo.put(dto.getHotelId(), lista);
                }
                lista.add(servicio);
            }
            synchronized (HotelServiceRepository.class) {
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

    /** Servicios visibles para el cliente: los habilitados, ordenados por id. */
    public static synchronized List<HotelService> getForHotel(int hotelId) {
        return filtered(hotelId, true);
    }

    /** Todos los servicios del hotel, incluidos los deshabilitados (pantallas del administrador). */
    public static synchronized List<HotelService> getAllForHotel(int hotelId) {
        return filtered(hotelId, false);
    }

    private static List<HotelService> filtered(int hotelId, boolean onlyAvailable) {
        List<HotelService> lista = porHotel.get(hotelId);
        List<HotelService> copia = new ArrayList<>();
        if (lista != null) {
            for (HotelService servicio : lista) {
                if (onlyAvailable && !servicio.isAvailable()) continue;
                copia.add(servicio);
            }
        }
        copia.sort(Comparator.comparingInt(HotelService::getId));
        return copia;
    }

    /**
     * Servicio de traslado habilitado de ese trayecto, o null si el hotel no lo creó (o lo deshabilitó).
     * Solo puede existir uno por tipo; si hubiera datos antiguos duplicados se usa el de menor id.
     */
    public static synchronized HotelService transferForHotel(int hotelId, boolean llegada) {
        String tipo = llegada ? HotelService.TIPO_LLEGADA : HotelService.TIPO_SALIDA;
        List<HotelService> lista = porHotel.get(hotelId);
        if (lista == null) return null;
        HotelService encontrado = null;
        for (HotelService servicio : lista) {
            if (!servicio.isAvailable() || !tipo.equals(servicio.getTipo())) continue;
            if (encontrado == null || servicio.getId() < encontrado.getId()) encontrado = servicio;
        }
        return encontrado;
    }

    /** Siguiente id libre dentro del hotel. */
    public static synchronized int nextId(int hotelId) {
        int max = 0;
        List<HotelService> todos = porHotel.get(hotelId);
        if (todos != null) for (HotelService s : todos) max = Math.max(max, s.getId());
        return max + 1;
    }

    /** Crea o reemplaza el servicio (set con id "{hotelId}_{id}": guardar dos veces no lo duplica). */
    public static void guardar(int hotelId, HotelService servicio) {
        ServicioDto dto = new ServicioDto();
        dto.setHotelId(hotelId);
        dto.setId(servicio.getId());
        dto.setNombre(servicio.getName());
        dto.setDescripcion(servicio.getDescription());
        dto.setPrecio(servicio.getPrice());
        dto.setPagado(servicio.isPaid());
        dto.setIcono(servicio.getIconKey());
        dto.setImagenes(new ArrayList<>(servicio.getImageUris()));
        dto.setDisponible(servicio.isAvailable());
        dto.setActualizadoEn(System.currentTimeMillis());
        FirebaseFirestore.getInstance().collection(COLECCION)
                .document(hotelId + "_" + servicio.getId())
                .set(dto)
                .addOnFailureListener(e -> {
                    Log.e(TAG, "No se pudo guardar el servicio " + servicio.getName(), e);
                    aviso("No se pudo guardar el servicio \"" + servicio.getName() + "\": " + motivo(e));
                });
    }

    /** Borra el servicio de Firestore. Las reservas que ya lo pidieron conservan su línea de cobro. */
    public static void eliminar(int hotelId, int servicioId) {
        FirebaseFirestore.getInstance().collection(COLECCION)
                .document(hotelId + "_" + servicioId)
                .delete()
                .addOnFailureListener(e -> {
                    Log.e(TAG, "No se pudo eliminar el servicio " + servicioId, e);
                    aviso("No se pudo eliminar el servicio: " + motivo(e));
                });
    }

    private static String motivo(Exception e) {
        if (e instanceof com.google.firebase.firestore.FirebaseFirestoreException
                && ((com.google.firebase.firestore.FirebaseFirestoreException) e).getCode()
                == com.google.firebase.firestore.FirebaseFirestoreException.Code.PERMISSION_DENIED) {
            return "Firestore no lo permite. Publica las reglas nuevas (colección servicios).";
        }
        return "revisa tu conexión e inténtalo de nuevo.";
    }

    private static void aviso(String mensaje) {
        if (appContext == null) return;
        android.widget.Toast.makeText(appContext, mensaje, android.widget.Toast.LENGTH_LONG).show();
    }
}
