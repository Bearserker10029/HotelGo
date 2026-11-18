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

    private HotelRepository() {}

    public static synchronized void init(Context context) {
        if (appContext != null) return;
        appContext = context.getApplicationContext();
        Hotel[] cached = StorageHelper.leerJsonInterno(appContext, FILE, Hotel[].class);
        if (cached != null) {
            for (Hotel hotel : cached) {
                hotel.setImageRes(resolveImage(hotel.getImageName()));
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

    /** Servicios publicados por el admin (hoteles/{id}.servicios); null si el hotel aún no publicó su lista. */
    static List<com.example.hotelgo.model.HotelService> servicesFromDto(
            List<com.example.hotelgo.firestore.ServicioDto> dtos) {
        if (dtos == null) return null;
        List<com.example.hotelgo.model.HotelService> result = new ArrayList<>();
        for (com.example.hotelgo.firestore.ServicioDto s : dtos) {
            if (s.getNombre() == null || s.getNombre().trim().isEmpty()) continue;
            result.add(new com.example.hotelgo.model.HotelService(s.getId(), s.getNombre(),
                    s.getDescripcion() != null ? s.getDescripcion() : "", s.getPrecio(), s.isConCosto(),
                    AdminHotelRepository.iconFor(s.getNombre()), 0));
        }
        return result;
    }

    static Hotel fromDto(HotelDto dto) {
        Hotel hotel = new Hotel(dto.getId(), dto.getNombre(), dto.getCiudad(), (float) dto.getValoracion(),
                dto.getResenas(), dto.getDireccion(), dto.getDescripcion(), resolveImage(dto.getImagen()),
                dto.getLatitud(), dto.getLongitud());
        hotel.setImageName(dto.getImagen());
        hotel.setImageUrl(dto.getImagenUrl());
        hotel.setPetsAllowed(dto.isAdmiteMascotas());
        hotel.setChildrenAllowed(dto.isAdmiteNinos());
        hotel.setAccessible(dto.isAptoDiscapacidad());
        hotel.setTaxiPetsAllowed(dto.isTaxiAdmiteMascotas());
        hotel.setTaxiChildrenAllowed(dto.isTaxiAdmiteNinos());
        hotel.setTaxiAccessible(dto.isTaxiAptoDiscapacidad());
        hotel.setTaxiMinAmount(dto.getTaxiMontoMinimo());
        hotel.setServices(servicesFromDto(dto.getServicios()));
        return hotel;
    }

    private static int resolveImage(String name) {
        if (appContext == null || name == null || name.trim().isEmpty()) return 0;
        return appContext.getResources().getIdentifier(name, "drawable", appContext.getPackageName());
    }

    public static synchronized List<Hotel> getFeatured() {
        List<Hotel> featured = new ArrayList<>(hotels);
        featured.sort((a, b) -> Float.compare(b.getRating(), a.getRating()));
        return new ArrayList<>(featured.subList(0, Math.min(6, featured.size())));
    }

    public static synchronized List<Hotel> getSearchResults() { return new ArrayList<>(hotels); }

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
