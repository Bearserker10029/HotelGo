package com.example.hotelgo.data;

import android.content.Context;

import com.example.hotelgo.firestore.HotelDto;
import com.example.hotelgo.model.Hotel;
import com.example.hotelgo.storage.StorageHelper;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/** Hoteles reales de Firestore con caché local; no contiene registros de demostración. */
public final class HotelRepository {
    private static final String FILE = "hoteles_cliente.json";
    private static final List<Hotel> hotels = new ArrayList<>();
    private static final List<Runnable> listeners = new CopyOnWriteArrayList<>();
    private static Context appContext;
    private static boolean synced;

    /** false mientras no haya llegado el catálogo (ni de la caché ni de Firestore). */
    public static synchronized boolean isSynced() { return synced || !hotels.isEmpty(); }

    private HotelRepository() {}

    public static synchronized void init(Context context) {
        if (appContext != null) return;
        appContext = context.getApplicationContext();
        Hotel[] cached = StorageHelper.leerJsonInterno(appContext, FILE, Hotel[].class);
        if (cached != null) {
            for (Hotel hotel : cached) {
                hotels.add(hotel);
            }
        }
        FirebaseFirestore.getInstance().collection("hoteles").addSnapshotListener((snapshot, error) -> {
            if (error != null || snapshot == null) return;
            List<Hotel> remote = new ArrayList<>();
            for (HotelDto dto : snapshot.toObjects(HotelDto.class)) remote.add(fromDto(dto));
            synchronized (HotelRepository.class) {
                hotels.clear();
                hotels.addAll(remote);
                synced = true;
            }
            StorageHelper.guardarJsonInterno(appContext, FILE, remote);
            notifyChanged();
        });
    }

    /** Solo para pruebas unitarias: carga hoteles sin Firestore. */
    @androidx.annotation.VisibleForTesting
    static synchronized void replaceAllForTest(List<Hotel> list) {
        hotels.clear();
        hotels.addAll(list);
    }

    public static void addListener(Runnable listener) { listeners.add(listener); }
    public static void removeListener(Runnable listener) { listeners.remove(listener); }
    private static void notifyChanged() { for (Runnable listener : listeners) listener.run(); }

    private static Hotel fromDto(HotelDto dto) {
        Hotel hotel = new Hotel(dto.getId(), dto.getNombre(), dto.getCiudad(), (float) dto.getValoracion(),
                dto.getResenas(), dto.getDireccion(), dto.getDescripcion(),
                dto.getLatitud(), dto.getLongitud());
        hotel.setImageUrl(dto.getImagenUrl());
        hotel.setPetsAllowed(dto.isAdmiteMascotas());
        hotel.setChildrenAllowed(dto.isAdmiteNinos());
        hotel.setAccessible(dto.isAptoDiscapacidad());
        hotel.setTaxiPetsAllowed(dto.isTaxiAdmiteMascotas());
        hotel.setTaxiChildrenAllowed(dto.isTaxiAdmiteNinos());
        hotel.setTaxiAccessible(dto.isTaxiAptoDiscapacidad());
        hotel.setTaxiMinAmount(dto.getTaxiMontoMinimo());
        hotel.setPhone(dto.getTelefono());
        hotel.setSeasons(dto.getTemporadas());
        hotel.setEstado(dto.getEstado());
        return hotel;
    }

    public static synchronized List<Hotel> getFeatured() {
        List<Hotel> featured = new ArrayList<>();
        for (Hotel h : hotels) if (h.isVisibleParaCliente()) featured.add(h);
        featured.sort((a, b) -> Float.compare(b.getRating(), a.getRating()));
        return new ArrayList<>(featured.subList(0, Math.min(6, featured.size())));
    }

    /** Solo hoteles activos: uno pendiente o suspendido por el superadmin no se puede buscar ni reservar. */
    public static synchronized List<Hotel> getSearchResults() {
        List<Hotel> visibles = new ArrayList<>();
        for (Hotel h : hotels) if (h.isVisibleParaCliente()) visibles.add(h);
        return visibles;
    }

    public static synchronized Hotel findById(int id) {
        for (Hotel h : hotels) if (h.getId() == id) return h;
        return null;
    }

    public static synchronized Hotel first() { return hotels.isEmpty() ? null : hotels.get(0); }

    /** El superadmin asigna el hotel al admin por nombre (usuarios/{id}.hotelAsignado). */
    @androidx.annotation.Nullable
    public static synchronized Hotel findByName(String name) {
        if (name == null) return null;
        String wanted = name.trim();
        for (Hotel h : hotels) if (h.getName() != null && h.getName().trim().equalsIgnoreCase(wanted)) return h;
        return null;
    }

    /** El admin cambia la descripción del hotel: se guarda en hoteles/{id}.descripcion y la ven los clientes. */
    public static void saveDescription(Hotel h, String description) {
        saveInfo(h, description, h != null ? h.getPhone() : "");
    }

    /** Descripción y teléfono de contacto: hoteles/{id}.descripcion y .telefono (los ve el cliente). */
    public static void saveInfo(Hotel h, String description, String phone) {
        if (h == null) return;
        h.setDescription(description);
        h.setPhone(phone);
        FirebaseFirestore.getInstance().collection("hoteles").document(String.valueOf(h.getId()))
                .update("descripcion", description, "telefono", phone)
                .addOnFailureListener(e -> android.util.Log.e("HotelRepository",
                        "No se pudo guardar la descripción del hotel " + h.getId(), e));
    }

    /** Guarda las temporadas con tarifa especial del hotel (update solo de ese campo). */
    public static void saveSeasons(Hotel h) {
        if (h == null) return;
        FirebaseFirestore.getInstance().collection("hoteles").document(String.valueOf(h.getId()))
                .update("temporadas", h.getSeasons());
        if (appContext != null) StorageHelper.guardarJsonInterno(appContext, FILE, getSearchResults());
        notifyChanged();
    }

    /** Guarda las políticas editadas por el hotel en el mismo documento. */
    public static void savePolicies(Hotel h) {
        if (h == null) return;
        FirebaseFirestore.getInstance().collection("hoteles").document(String.valueOf(h.getId()))
                .update("admiteMascotas", h.isPetsAllowed(),
                        "admiteNinos", h.isChildrenAllowed(),
                        "aptoDiscapacidad", h.isAccessible(),
                        "taxiAdmiteMascotas", h.isTaxiPetsAllowed(),
                        "taxiAdmiteNinos", h.isTaxiChildrenAllowed(),
                        "taxiAptoDiscapacidad", h.isTaxiAccessible(),
                        "taxiMontoMinimo", h.getTaxiMinAmount());
        if (appContext != null) StorageHelper.guardarJsonInterno(appContext, FILE, getSearchResults());
    }
}
