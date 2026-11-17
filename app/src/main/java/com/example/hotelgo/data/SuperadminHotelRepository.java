package com.example.hotelgo.data;

import android.content.Context;

import com.example.hotelgo.R;
import com.example.hotelgo.firestore.HotelFirestore;
import com.example.hotelgo.model.SuperadminHotel;
import com.example.hotelgo.storage.StorageHelper;
import com.example.hotelgo.superadmin.ChipFilter;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class SuperadminHotelRepository {

    // Lista mutable inicial en memoria
    private static List<SuperadminHotel> hoteles = new ArrayList<>();

    public static final int DEFAULT_IMAGE = R.drawable.hotel_casa_andina;

    private static boolean initialized = false;

    /** Inicializa la lista desde la caché interna si existe; de lo contrario, guarda la inicial. */
    public static void init(Context context) {
        if (initialized) return;

        SuperadminHotel[] cache = StorageHelper.leerJsonInterno(context, StorageHelper.HOTELES_CACHE, SuperadminHotel[].class);
        if (cache != null && cache.length > 0) {
            // La foto no viaja en el JSON: se toma de la semilla por id, o una por defecto para los nuevos
            for (SuperadminHotel h : cache) {
                h.setImageRes(seedImageFor(h.getId()));
            }
            hoteles = new ArrayList<>(Arrays.asList(cache));
        } else {
            StorageHelper.guardarJsonInterno(context, StorageHelper.HOTELES_CACHE, hoteles);
        }
        initialized = true;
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

    /** Filtro por estado ("Activo", "Pendiente", "Suspendido"; null = todos) y por nombre o ciudad. */
    public static List<SuperadminHotel> filter(String query, String estado) {
        String q = ChipFilter.normalize(query);
        List<SuperadminHotel> result = new ArrayList<>();
        for (SuperadminHotel h : hoteles) {
            if ((estado == null || estado.equalsIgnoreCase(h.getEstado())) && ChipFilter.matches(q, h.getNombre(), h.getCiudad())) {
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
}