package com.example.hotelgo.data;

import android.content.Context;

import com.example.hotelgo.firestore.CheckoutDto;
import com.example.hotelgo.model.ExtraCharge;
import com.example.hotelgo.model.PendingCheckout;
import com.example.hotelgo.storage.StorageHelper;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Salidas del día pendientes de cobro. Cuando el cliente hace checkout desde la app se
 * agrega aquí y el admin recibe la alerta; al cobrar se registra cada cargo adicional.
 * Se guarda en un JSON interno (Lab 5): sin esto, tras cerrar la app la notificación de un checkout
 * apuntaba a un id que ya no existía y el cobro se hacía sobre otro huésped.
 * TODO(Lab6-Firebase): la lista se reemplazará por persistencia en Firebase.
 */
public class CheckoutChargeRepository {

    private static final List<PendingCheckout> checkouts = new ArrayList<>();
    private static int nextId = 100;
    /** Un solo hilo: las escrituras se guardan en el orden en que ocurrieron. */
    private static final ExecutorService writer = Executors.newSingleThreadExecutor();
    private static Context appContext;


    /** Restaura los checkouts guardados (o guarda la semilla la primera vez). Idempotente. */
    public static synchronized void init(Context context) {
        if (appContext != null) return;
        appContext = context.getApplicationContext();
        PendingCheckout[] saved = StorageHelper.leerJsonInterno(appContext, StorageHelper.CHECKOUTS_CACHE,
                PendingCheckout[].class);
        if (saved != null && saved.length > 0) {
            checkouts.clear();
            checkouts.addAll(Arrays.asList(saved));
            for (PendingCheckout c : checkouts) nextId = Math.max(nextId, c.getId() + 1);
        } else {
            persist();
        }
    }

    /** Al cerrar sesión: el siguiente administrador no debe ver los cobros de otro hotel. */
    public static synchronized void reset() {
        checkouts.clear();
        pendientes.clear();
        nextId = 100;
        persist();
        appContext = null;
    }

    public static synchronized List<PendingCheckout> getAll() {
        return new ArrayList<>(checkouts);
    }

    public static synchronized PendingCheckout findById(int id) {
        for (PendingCheckout c : checkouts) {
            if (c.getId() == id) return c;
        }
        return null; // p. ej. una notificación vieja: mejor avisar que cobrar a otro huésped
    }

    /** Checkouts hechos por el cliente desde la app que aún no se cobran (alerta del dashboard). */
    public static synchronized List<PendingCheckout> getAppAlerts() {
        List<PendingCheckout> result = new ArrayList<>();
        for (PendingCheckout c : checkouts) {
            if (c.isFromApp() && !c.isCharged()) result.add(c);
        }
        return result;
    }

    /**
     * Lab 6: aplica un checkout que llegó por el listener de Firestore. Si viene de otro celular y no está en
     * la lista local se agrega; si ya está, solo se actualiza si se cobró. Devuelve true si algo cambió.
     */
    public static synchronized boolean syncFromFirestore(CheckoutDto dto) {
        boolean cambio = syncInterno(dto);
        if (cambio) for (Runnable listener : listeners) listener.run();
        return cambio;
    }

    private static final java.util.List<Runnable> listeners = new java.util.concurrent.CopyOnWriteArrayList<>();
    public static void addListener(Runnable listener) { listeners.add(listener); }
    public static void removeListener(Runnable listener) { listeners.remove(listener); }

    /** Pasa los cargos adicionales y las fechas del checkout de Firestore al objeto local (si aún no los tiene). */
    private static boolean copiarDatos(PendingCheckout c, CheckoutDto dto) {
        boolean cambio = false;
        if (dto.isCobrado() && !c.isCharged()) {
            c.setCharged(true);
            cambio = true;
        }
        if (c.getCreatedAt() == 0 && dto.getCreadoEn() > 0) {
            c.setCreatedAt(dto.getCreadoEn());
            cambio = true;
        }
        if (c.getChargedAt() == 0 && dto.getCobradoEn() > 0) {
            c.setChargedAt(dto.getCobradoEn());
            cambio = true;
        }
        if (c.getExtraCharges().isEmpty() && dto.getCargos() != null && !dto.getCargos().isEmpty()) {
            for (com.example.hotelgo.firestore.CargoDto cargo : dto.getCargos()) {
                c.getExtraCharges().add(new ExtraCharge(cargo.getMonto(), cargo.getMotivo(), cargo.getObservacion()));
            }
            cambio = true;
        }
        return cambio;
    }

    private static boolean syncInterno(CheckoutDto dto) {
        for (PendingCheckout c : checkouts) {
            if (c.isFromApp() && c.getReservationCode().equals(dto.getCodigoReserva())) {
                boolean cambio = copiarDatos(c, dto);
                cambio |= restaurarCargos(c);
                if (cambio) persist();
                return cambio;
            }
        }
        PendingCheckout nuevo = new PendingCheckout(nextId++, dto.getHuesped(), dto.getHabitacion(),
                dto.getCodigoReserva(), dto.getMontoEstadia(), dto.getTarjeta(), true,
                dto.getCalificacion(), dto.getObservaciones());
        nuevo.setCharged(dto.isCobrado());
        copiarDatos(nuevo, dto);
        restaurarCargos(nuevo);
        checkouts.add(0, nuevo);
        persist();
        return true;
    }

    /** El checkout de una reserva (los que llegan de Firestore se identifican por el código). */
    public static synchronized PendingCheckout findByCode(String code) {
        for (PendingCheckout c : checkouts) if (c.isFromApp() && c.getReservationCode().equals(code)) return c;
        return null;
    }

    /** Llamado desde el checkout del cliente. */
    public static synchronized PendingCheckout addFromApp(String guestName, String roomLabel, String code,
                                                          double stayAmount, String card, int rating, String observations) {
        PendingCheckout checkout = new PendingCheckout(nextId++, guestName, roomLabel, code, stayAmount, card,
                true, rating, observations);
        checkout.setCreatedAt(System.currentTimeMillis());
        checkouts.add(0, checkout);
        persist();
        return checkout;
    }

    public static synchronized void addExtraCharge(int checkoutId, ExtraCharge charge) {
        PendingCheckout c = findById(checkoutId);
        if (c == null) return;
        c.getExtraCharges().add(charge);
        persist();
        subirCargos();
    }

    public static synchronized void removeExtraCharge(int checkoutId, ExtraCharge charge) {
        PendingCheckout c = findById(checkoutId);
        if (c == null) return;
        c.getExtraCharges().remove(charge);
        persist();
        subirCargos();
    }

    public static synchronized void markCharged(int checkoutId) {
        PendingCheckout c = findById(checkoutId);
        if (c == null) return;
        c.setCharged(true);
        c.setChargedAt(System.currentTimeMillis());
        persist();
        subirCargos();
        for (Runnable listener : listeners) listener.run();
    }

    /** Cargos preparados y aún sin cobrar, por código de reserva, tal como están en la nube. */
    private static final java.util.Map<String, List<ExtraCharge>> pendientes = new java.util.HashMap<>();

    private static void subirCargos() {
        if (appContext == null) return; // init aún no se llamó (solo en pruebas)
        pendientes.clear();
        for (PendingCheckout c : checkouts) {
            if (c.isFromApp() && !c.isCharged() && !c.getExtraCharges().isEmpty()) {
                pendientes.put(c.getReservationCode(), new ArrayList<>(c.getExtraCharges()));
            }
        }
        PrefsSync.save(PrefsSync.CHARGES, StorageHelper.toJson(pendientes));
    }

    static synchronized void sync(Object value) {
        if (!(value instanceof String)) {
            for (PendingCheckout c : checkouts) {
                if (c.isFromApp() && !c.isCharged() && !c.getExtraCharges().isEmpty()) {
                    subirCargos();
                    return;
                }
            }
            return;
        }
        java.util.Map<String, List<ExtraCharge>> remote = new com.google.gson.Gson().fromJson((String) value,
                new com.google.gson.reflect.TypeToken<java.util.Map<String, List<ExtraCharge>>>() {}.getType());
        pendientes.clear();
        if (remote != null) pendientes.putAll(remote);
        boolean cambio = false;
        for (PendingCheckout c : checkouts) cambio |= restaurarCargos(c);
        if (cambio) {
            persist();
            for (Runnable listener : listeners) listener.run();
        }
    }

    private static boolean restaurarCargos(PendingCheckout c) {
        List<ExtraCharge> cargos = c.isFromApp() ? pendientes.get(c.getReservationCode()) : null;
        if (cargos == null || c.isCharged() || !c.getExtraCharges().isEmpty()) return false;
        c.getExtraCharges().addAll(cargos);
        return true;
    }

    /** Se copia la lista en el hilo que llama; solo la escritura del archivo va en segundo plano. */
    private static void persist() {
        if (appContext == null) return; // init aún no se llamó (solo en pruebas)
        Context context = appContext;
        String json = StorageHelper.toJson(checkouts);
        writer.execute(() -> StorageHelper.guardarTextoInterno(context, StorageHelper.CHECKOUTS_CACHE, json));
    }
}
