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

/**
 * Información del hotel que gestiona el administrador: ubicación, lugares históricos
 * cercanos, fotos (mínimo 4) y servicios ofrecidos.
 */
public class AdminHotelRepository {

    public static final int MIN_PHOTOS = 4;

    private static final int HOTEL_ID = 1;

    private static String address = "Calle Palacio 123, Centro Histórico, Cusco";
    private static double latitude = -13.5147;
    private static double longitude = -71.9754;

    private static final List<NearbyPlace> places = new ArrayList<>();
    private static final List<HotelPhoto> photos = new ArrayList<>();
    private static final List<HotelService> services = new ArrayList<>();
    private static int nextServiceId = 10;

    static {
        places.add(new NearbyPlace("Plaza de Armas del Cusco", "Centro histórico y Catedral", "350 m"));
        places.add(new NearbyPlace("Qorikancha", "Templo inca del Sol y convento de Santo Domingo", "700 m"));
        places.add(new NearbyPlace("Piedra de los 12 Ángulos", "Muro inca en la calle Hatun Rumiyoc", "450 m"));
        places.add(new NearbyPlace("Sacsayhuamán", "Complejo arqueológico inca", "2.1 km"));
        places.add(new NearbyPlace("Mercado de San Pedro", "Mercado tradicional con productos locales", "900 m"));
        places.add(new NearbyPlace("Barrio de San Blas", "Barrio de artesanos y miradores", "1.1 km"));

        photos.add(new HotelPhoto(R.drawable.hotel_kuntur_wasi, "Fachada"));
        photos.add(new HotelPhoto(R.drawable.room_doble_superior, "Doble Superior"));
        photos.add(new HotelPhoto(R.drawable.room_suite_imperial, "Suite"));
        photos.add(new HotelPhoto(R.drawable.room_simple, "Habitación Simple"));
        photos.add(new HotelPhoto(R.drawable.hotel_palacio_inka, "Patio colonial"));
        photos.add(new HotelPhoto(R.drawable.hotel_mirador_apus, "Terraza con vista"));

        services.add(new HotelService(1, "Wifi", "Internet de alta velocidad en todo el hotel", 0, false, R.drawable.ic_wifi, 0));
        services.add(new HotelService(2, "Desayuno buffet", "Productos locales de 6:30 a 10:00", 35, true, R.drawable.ic_restaurant, 96));
        services.add(new HotelService(3, "Servicio al cuarto", "Carta disponible las 24 horas", 45, true, R.drawable.ic_restaurant, 58));
        services.add(new HotelService(4, "Spa andino", "Masajes con piedras calientes y muña", 120, true, R.drawable.ic_spa, 21));
        services.add(new HotelService(5, "Lavandería", "Lavado y planchado en el día", 25, true, R.drawable.ic_document, 44));
        services.add(new HotelService(6, "Tour Valle Sagrado", "Salida 7:00, incluye almuerzo", 180, true, R.drawable.ic_mountain, 12));
        services.add(new HotelService(7, "Transfer al aeropuerto", "Taxi privado con conductor verificado", 45, true, R.drawable.ic_taxi, 63));
        services.add(new HotelService(8, "Piscina climatizada", "Acceso libre de 8:00 a 20:00", 0, false, R.drawable.ic_pool, 0));
    }

    public static Hotel getHotel() {
        return HotelRepository.findById(HOTEL_ID);
    }

    // ---- Ubicación ----
    public static synchronized String getAddress() { return address; }
    public static synchronized double getLatitude() { return latitude; }
    public static synchronized double getLongitude() { return longitude; }

    private static final String PREFS_LOCATION = "admin_hotel_ubicacion";
    private static final String KEY_ADDRESS = "direccion";
    private static final String KEY_LAT = "latitud";
    private static final String KEY_LNG = "longitud";
    private static boolean locationLoaded = false;

    /** Lab 5: restaura la ubicación guardada (SharedPreferences no guarda double: se usan los bits en un long). */
    public static synchronized void initLocation(Context context) {
        if (locationLoaded) return;
        locationLoaded = true;
        android.content.SharedPreferences prefs = context.getApplicationContext()
                .getSharedPreferences(PREFS_LOCATION, Context.MODE_PRIVATE);
        if (!prefs.contains(KEY_ADDRESS)) return;
        address = prefs.getString(KEY_ADDRESS, address);
        latitude = Double.longBitsToDouble(prefs.getLong(KEY_LAT, Double.doubleToRawLongBits(latitude)));
        longitude = Double.longBitsToDouble(prefs.getLong(KEY_LNG, Double.doubleToRawLongBits(longitude)));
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
    }

    // ---- Lugares históricos cercanos ----
    public static synchronized List<NearbyPlace> getPlaces() { return new ArrayList<>(places); }
    public static synchronized void addPlace(NearbyPlace place) { places.add(place); }
    public static synchronized void removePlace(NearbyPlace place) { places.remove(place); }

    // ---- Fotos ----
    public static synchronized List<HotelPhoto> getPhotos() { return new ArrayList<>(photos); }
    public static synchronized void addPhoto(HotelPhoto photo) { photos.add(photo); }
    public static synchronized void removePhoto(HotelPhoto photo) { photos.remove(photo); }

    // ---- Servicios ----
    private static boolean servicesLoaded = false;

    /**
     * Lab 5: carga los servicios desde el caché local (una sola vez por proceso). Antes la lista
     * arrancaba siempre con la semilla: editar un servicio creado en otra sesión no lo encontraba
     * (findService devolvía null y se creaba un duplicado), nextServiceId se repetía y el reporte
     * de ingresos no incluía los servicios nuevos. Si no hay caché, la semilla se guarda como inicial.
     */
    public static synchronized void initServices(Context context) {
        if (servicesLoaded) return;
        servicesLoaded = true;

        Context appContext = context.getApplicationContext();
        HotelService[] cached = StorageHelper.leerJsonInterno(appContext, StorageHelper.SERVICIOS_CACHE, HotelService[].class);
        if (cached != null) {
            // El ícono no viaja en el JSON: se toma de la semilla por id, o el de "regalo" para los nuevos
            for (HotelService s : cached) {
                HotelService seed = findService(s.getId());
                s.setIconRes(seed != null ? seed.getIconRes() : R.drawable.ic_gift);
            }
            services.clear();
            services.addAll(Arrays.asList(cached));
            // Los ids nuevos continúan después del mayor id cacheado (nunca por debajo del valor inicial)
            for (HotelService s : services) nextServiceId = Math.max(nextServiceId, s.getId() + 1);
        } else {
            StorageHelper.guardarJsonInterno(appContext, StorageHelper.SERVICIOS_CACHE, services);
        }
    }

    public static synchronized List<HotelService> getServices() { return new ArrayList<>(services); }

    public static synchronized HotelService findService(int id) {
        for (HotelService s : services) {
            if (s.getId() == id) return s;
        }
        return null;
    }

    public static synchronized HotelService addService(String name, String description, double price, boolean paid) {
        HotelService service = new HotelService(nextServiceId++, name, description, price, paid, R.drawable.ic_gift, 0);
        services.add(service);
        return service;
    }

    /** Reporte: ingresos por servicios adicionales (con costo), de menor a mayor. */
    public static synchronized List<HotelService> getRevenueReport() {
        List<HotelService> report = new ArrayList<>();
        for (HotelService s : services) {
            if (s.isPaid()) report.add(s);
        }
        report.sort(Comparator.comparingDouble(HotelService::getRevenue));
        return report;
    }
}
