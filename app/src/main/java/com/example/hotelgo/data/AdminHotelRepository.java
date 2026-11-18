package com.example.hotelgo.data;

import android.content.Context;

import com.example.hotelgo.R;
import com.example.hotelgo.model.Hotel;
import com.example.hotelgo.model.HotelPhoto;
import com.example.hotelgo.model.HotelService;
import com.example.hotelgo.model.NearbyPlace;
import com.example.hotelgo.storage.StorageHelper;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

/** Información administrada por el hotel. Las listas vacías se llenan con datos guardados por el usuario. */
public final class AdminHotelRepository {
    public static final int MIN_PHOTOS = 4;
    private static String address = "";
    private static double latitude;
    private static double longitude;
    private static final List<NearbyPlace> places = new ArrayList<>();
    private static final List<HotelPhoto> photos = new ArrayList<>();
    private static final List<HotelService> services = new ArrayList<>();
    private static int nextServiceId = 1;
    private static boolean locationLoaded;
    private static boolean servicesLoaded;
    private static final String PREFS_LOCATION = "admin_hotel_ubicacion";
    private static final String KEY_ADDRESS = "direccion";
    private static final String KEY_LAT = "latitud";
    private static final String KEY_LNG = "longitud";

    private AdminHotelRepository() {}

    /** Nombre del hotel que el superadmin asignó a este admin; null mientras no se sepa. */
    private static volatile String assignedHotelName;

    public static void setAssignedHotelName(String name) { assignedHotelName = name; }

    /**
     * El hotel de ESTE administrador. Antes era siempre el primero de la lista, así que todos los admins
     * veían el mismo hotel. Si ya se sabe cuál le asignaron pero aún no llegó de Firestore, devuelve null.
     */
    @androidx.annotation.Nullable
    public static Hotel getHotel() {
        String name = assignedHotelName;
        return name != null ? HotelRepository.findByName(name) : null;
    }

    /** Id del hotel de este admin, o 0 si todavía no se conoce. */
    public static int getHotelId() {
        Hotel hotel = getHotel();
        return hotel != null ? hotel.getId() : 0;
    }
    /**
     * La ubicación sale del hotel que el superadmin le asignó a este admin (hoteles/{id} en Firestore). Lo guardado
     * en el celular es solo un respaldo: antes se mostraba siempre eso, y en un celular nuevo salía vacío y en (0, 0),
     * en pleno océano.
     */
    public static synchronized String getAddress() {
        Hotel hotel = getHotel();
        if (hotel != null && !hotel.getAddress().trim().isEmpty()) return hotel.getAddress();
        return address;
    }

    public static synchronized double getLatitude() {
        Hotel hotel = getHotel();
        if (hotel != null && (hotel.getLatitude() != 0 || hotel.getLongitude() != 0)) return hotel.getLatitude();
        return latitude;
    }

    public static synchronized double getLongitude() {
        Hotel hotel = getHotel();
        if (hotel != null && (hotel.getLatitude() != 0 || hotel.getLongitude() != 0)) return hotel.getLongitude();
        return longitude;
    }

    public static synchronized void initLocation(Context context) {
        if (locationLoaded) return;
        locationLoaded = true;
        android.content.SharedPreferences prefs = context.getApplicationContext()
                .getSharedPreferences(PREFS_LOCATION, Context.MODE_PRIVATE);
        address = prefs.getString(KEY_ADDRESS, "");
        latitude = Double.longBitsToDouble(prefs.getLong(KEY_LAT, 0));
        longitude = Double.longBitsToDouble(prefs.getLong(KEY_LNG, 0));
    }

    public static synchronized void setLocation(Context context, String newAddress, double lat, double lng) {
        address = newAddress;
        latitude = lat;
        longitude = lng;
        context.getApplicationContext().getSharedPreferences(PREFS_LOCATION, Context.MODE_PRIVATE).edit()
                .putString(KEY_ADDRESS, newAddress)
                .putLong(KEY_LAT, Double.doubleToRawLongBits(lat))
                .putLong(KEY_LNG, Double.doubleToRawLongBits(lng))
                .apply();
        // También en hoteles/{id}: el cliente usa esta ubicación para el mapa y para calcular los aeropuertos
        // del taxi. Antes solo quedaba en el celular del admin.
        Hotel hotel = getHotel();
        if (hotel != null) {
            com.google.firebase.firestore.FirebaseFirestore.getInstance().collection("hoteles")
                    .document(String.valueOf(hotel.getId()))
                    .update("direccion", newAddress, "latitud", lat, "longitud", lng)
                    .addOnFailureListener(e -> android.util.Log.e("AdminHotelRepository",
                            "No se pudo guardar la ubicación del hotel en Firestore", e));
        }
    }

    public static synchronized List<NearbyPlace> getPlaces() { return new ArrayList<>(places); }
    public static synchronized void addPlace(NearbyPlace place) { places.add(place); }
    public static synchronized void removePlace(NearbyPlace place) { places.remove(place); }
    public static synchronized List<HotelPhoto> getPhotos() { return new ArrayList<>(photos); }
    public static synchronized void addPhoto(HotelPhoto photo) { photos.add(photo); }
    public static synchronized void removePhoto(HotelPhoto photo) { photos.remove(photo); }

    private static Context prefsContext;

    public static synchronized void initServices(Context context) {
        prefsContext = context.getApplicationContext();
        if (servicesLoaded) return;
        servicesLoaded = true;
        HotelService[] cached = StorageHelper.leerJsonInterno(context.getApplicationContext(),
                StorageHelper.SERVICIOS_CACHE, HotelService[].class);
        if (cached != null) {
            services.addAll(Arrays.asList(cached));
            for (HotelService service : services) {
                service.setIconRes(iconFor(service.getName()));
                nextServiceId = Math.max(nextServiceId, service.getId() + 1);
            }
        }
    }

    public static int iconFor(String name) {
        return com.example.hotelgo.model.ServiceIcon.drawableFor(null, name);
    }

    private static int iconForOld(String name) {
        String value = name == null ? "" : name.toLowerCase(java.util.Locale.ROOT);
        if (value.contains("wifi")) return R.drawable.ic_wifi;
        if (value.contains("taxi") || value.contains("transfer")) return R.drawable.ic_taxi;
        if (value.contains("tour")) return R.drawable.ic_mountain;
        if (value.contains("spa")) return R.drawable.ic_spa;
        if (value.contains("piscina")) return R.drawable.ic_pool;
        if (value.contains("almuerzo") || value.contains("buffet") || value.contains("desayuno")
                || value.contains("cuarto")) return R.drawable.ic_restaurant;
        return R.drawable.ic_gift;
    }

    /** Servicios del hotel de este admin (de Firestore). Sin hotel conocido, los que había en el celular. */
    public static synchronized List<HotelService> getServices() {
        int hotelId = getHotelId();
        if (hotelId != 0) return HotelServiceRepository.getForHotel(hotelId);
        return new ArrayList<>(services);
    }
    public static synchronized HotelService findService(int id) {
        for (HotelService service : getServices()) if (service.getId() == id) return service;
        return null;
    }

    /** Crea el servicio en memoria con el siguiente id libre; no se guarda hasta llamar a {@link #saveService}. */
    public static synchronized HotelService addService(String name, String description, double price, boolean paid) {
        int hotelId = getHotelId();
        int id = hotelId != 0 ? HotelServiceRepository.nextId(hotelId) : nextServiceId++;
        return new HotelService(id, name, description, price, paid, iconFor(name), 0);
    }

    /** Guarda (crea o edita) el servicio en Firestore para que los clientes lo vean. */
    public static void saveService(HotelService service) {
        int hotelId = getHotelId();
        if (hotelId != 0) HotelServiceRepository.guardar(hotelId, service);
    }

    /**
     * Una sola vez por hotel: los servicios que el admin había creado antes de que existiera la sincronización
     * (solo estaban en su celular) se suben a Firestore para que los clientes puedan verlos.
     */
    public static synchronized void migrarServiciosLocales() {
        int hotelId = getHotelId();
        if (hotelId == 0 || services.isEmpty() || prefsContext == null) return;
        android.content.SharedPreferences prefs = prefsContext.getSharedPreferences(PREFS_LOCATION, Context.MODE_PRIVATE);
        String clave = "servicios_migrados_" + hotelId;
        if (prefs.getBoolean(clave, false)) return;
        if (!HotelServiceRepository.getForHotel(hotelId).isEmpty()) {
            prefs.edit().putBoolean(clave, true).apply(); // ya hay servicios en Firestore: no se pisan
            return;
        }
        int id = 1;
        for (HotelService local : services) {
            HotelService copia = new HotelService(id++, local.getName(), local.getDescription(), local.getPrice(),
                    local.isPaid(), local.getIconRes(), 0);
            copia.getImageUris().addAll(local.getImageUris());
            HotelServiceRepository.guardar(hotelId, copia);
        }
        prefs.edit().putBoolean(clave, true).apply();
    }
    public static synchronized List<HotelService> getRevenueReport() {
        List<HotelService> report = new ArrayList<>();
        for (HotelService service : services) if (service.isPaid()) report.add(service);
        report.sort(Comparator.comparingDouble(HotelService::getRevenue));
        return report;
    }
}
