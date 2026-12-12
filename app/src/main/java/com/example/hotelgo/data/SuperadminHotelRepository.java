package com.example.hotelgo.data;

import android.content.Context;

import com.example.hotelgo.R;
import com.example.hotelgo.firestore.HotelDto;
import com.example.hotelgo.firestore.HotelFirestore;
import com.example.hotelgo.model.SuperadminHotel;
import com.example.hotelgo.storage.StorageHelper;
import com.example.hotelgo.superadmin.ChipFilter;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

public class SuperadminHotelRepository {

    // Lista mutable inicial en memoria
    private static List<SuperadminHotel> hoteles = new ArrayList<>();
    private static final List<Runnable> listeners = new CopyOnWriteArrayList<>();

    public static final int DEFAULT_IMAGE = R.drawable.hotel_casa_andina;

    private static boolean initialized = false;
    private static boolean listening = false;
    private static Context appContext;

    /** Carga la caché interna (solo respaldo mientras llega el primer snapshot de Firestore). Idempotente. */
    public static void init(Context context) {
        if (initialized) return;
        appContext = context.getApplicationContext();

        SuperadminHotel[] cache = StorageHelper.leerJsonInterno(context, StorageHelper.HOTELES_CACHE, SuperadminHotel[].class);
        if (cache != null && cache.length > 0) {
            // La foto no viaja en el JSON: se toma de la semilla por id, o una por defecto para los nuevos
            for (SuperadminHotel h : cache) {
                h.setImageRes(seedImageFor(h.getId()));
            }
            hoteles = new ArrayList<>(Arrays.asList(cache));
        }
        initialized = true;
    }

    public static void addListener(Runnable listener) { listeners.add(listener); }
    public static void removeListener(Runnable listener) { listeners.remove(listener); }
    private static void notifyChanged() { for (Runnable listener : listeners) listener.run(); }

    /**
     * Firestore es la fuente principal: cada cambio remoto (de este u otro celular del superadmin) reemplaza
     * la lista en memoria y el respaldo local. Antes la lista solo vivía en el caché interno y
     * SuperadminActivity la volvía a subir completa al abrir, pisando lo que hubiera cambiado en Firestore.
     */
    public static synchronized void listen() {
        if (listening) return;
        listening = true;
        FirebaseFirestore.getInstance().collection(HotelFirestore.COLECCION).addSnapshotListener((snapshot, error) -> {
            if (error != null || snapshot == null) return;
            List<SuperadminHotel> remoto = new ArrayList<>();
            for (HotelDto dto : snapshot.toObjects(HotelDto.class)) remoto.add(fromDto(dto));
            synchronized (SuperadminHotelRepository.class) {
                hoteles = remoto;
            }
            if (appContext != null) StorageHelper.guardarJsonInterno(appContext, StorageHelper.HOTELES_CACHE, remoto);
            notifyChanged();
        });
    }

    private static SuperadminHotel fromDto(HotelDto dto) {
        SuperadminHotel h = new SuperadminHotel(dto.getId(), dto.getNombre(), dto.getCiudad(), dto.getHabitaciones(),
                dto.getValoracion(), dto.getEstado() != null ? dto.getEstado() : "Activo",
                seedImageFor(dto.getId()), dto.getReservasMes(), dto.getOcupacion(), dto.getIngresoMes());
        h.setCadenaSede(dto.getCadena(), dto.getSede());
        h.setImageUrl(dto.getImagenUrl());
        return h;
    }

    private static int seedImageFor(int id) {
        for (SuperadminHotel h : hoteles) {
            if (h.getId() == id) return h.getImageRes();
        }
        return DEFAULT_IMAGE;
    }

    /** Siguiente id libre (no usa size()+1 para no repetir ids si algún día se eliminan hoteles). */
    public static int nextId() {
        int max = 0;
        for (SuperadminHotel h : hoteles) max = Math.max(max, h.getId());
        return max + 1;
    }

    public static List<SuperadminHotel> getHotels() {
        return hoteles;
    }

    /** Agrega un nuevo hotel a la lista y persiste inmediatamente en almacenamiento interno. */
    public static void addHotel(Context context, SuperadminHotel nuevoHotel) {
        hoteles.add(nuevoHotel);
        StorageHelper.guardarJsonInterno(context, StorageHelper.HOTELES_CACHE, hoteles);
        HotelFirestore.guardar(nuevoHotel); // Lab 6
    }

    /** ¿Otro hotel ya usa ese nombre? (sin distinguir mayúsculas; se excluye el hotel que se edita). */
    public static boolean nombreExiste(String nombre, int exceptId) {
        for (SuperadminHotel h : hoteles) {
            if (h.getId() != exceptId && h.getNombre().equalsIgnoreCase(nombre)) return true;
        }
        return false;
    }

    /** Cambia el nombre del hotel y lo guarda en el caché interno y en Firestore (set sobre hoteles/{id}). */
    public static void renombrar(Context context, SuperadminHotel hotel, String nuevoNombre) {
        hotel.setNombre(nuevoNombre);
        StorageHelper.guardarJsonInterno(context, StorageHelper.HOTELES_CACHE, hoteles);
        HotelFirestore.guardar(hotel);
    }

    /** Guarda la cadena y la sede del hotel (caché interno + Firestore). */
    public static void actualizarCadenaSede(Context context, SuperadminHotel hotel, String cadena, String sede) {
        hotel.setCadenaSede(cadena, sede);
        StorageHelper.guardarJsonInterno(context, StorageHelper.HOTELES_CACHE, hoteles);
        HotelFirestore.guardar(hotel);
    }

    /** Nombres de cadena ya usados, para no repetirlos con otra grafía. */
    public static List<String> cadenas() {
        List<String> r = new ArrayList<>();
        for (SuperadminHotel h : hoteles) if (!h.getCadena().isEmpty() && !r.contains(h.getCadena())) r.add(h.getCadena());
        return r;
    }

    /** Filtro por estado ("Activo", "Pendiente", "Suspendido"; null = todos) y por nombre o ciudad. */
    public static List<SuperadminHotel> filter(String query, String estado) {
        String q = ChipFilter.normalize(query);
        List<SuperadminHotel> result = new ArrayList<>();
        for (SuperadminHotel h : hoteles) {
            if ((estado == null || estado.equalsIgnoreCase(h.getEstado())) && ChipFilter.matches(q, h.getNombre(), h.getCiudad(), h.getCadena(), h.getSede())) {
                result.add(h);
            }
        }
        return result;
    }

    public static SuperadminHotel findById(int id) {
        for (SuperadminHotel h : hoteles) {
            if (h.getId() == id) return h;
        }
        return null;
    }

    /** Solo para la migración de administradores vinculados por nombre (documentos de antes de hotelAsignadoId). */
    public static SuperadminHotel findByName(String nombre) {
        if (nombre == null) return null;
        for (SuperadminHotel h : hoteles) {
            if (h.getNombre() != null && h.getNombre().equalsIgnoreCase(nombre.trim())) return h;
        }
        return null;
    }
}