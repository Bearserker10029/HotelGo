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

    static {
        checkouts.add(new PendingCheckout(1, "Ana Castillo", "Hab. 202 • Deluxe Vista", "HG-40014", 1345.20,
                "Mastercard •••• 5555", true, 4,
                "Muy buena atención. La ducha tardaba en calentar por las mañanas."));
        checkouts.add(new PendingCheckout(2, "Roberto Díaz", "Hab. 103 • Simple", "HG-40021", 283.20,
                "Visa •••• 1881", false, 0, null));
        checkouts.add(new PendingCheckout(3, "Camila Torres", "Hab. 108 • Estándar", "HG-40035", 590.40,
                "Visa •••• 9012", false, 0, null));
    }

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
        for (PendingCheckout c : checkouts) {
            if (c.isFromApp() && c.getReservationCode().equals(dto.getCodigoReserva())) {
                if (dto.isCobrado() && !c.isCharged()) {
                    c.setCharged(true);
                    persist();
                    return true;
                }
                return false;
            }
        }
        PendingCheckout nuevo = new PendingCheckout(nextId++, dto.getHuesped(), dto.getHabitacion(),
                dto.getCodigoReserva(), dto.getMontoEstadia(), dto.getTarjeta(), true,
                dto.getCalificacion(), dto.getObservaciones());
        nuevo.setCharged(dto.isCobrado());
        checkouts.add(0, nuevo);
        persist();
        return true;
    }

    /** Llamado desde el checkout del cliente. */
    public static synchronized PendingCheckout addFromApp(String guestName, String roomLabel, String code,
                                                          double stayAmount, String card, int rating, String observations) {
        PendingCheckout checkout = new PendingCheckout(nextId++, guestName, roomLabel, code, stayAmount, card,
                true, rating, observations);
        checkouts.add(0, checkout);
        persist();
        return checkout;
    }

    public static synchronized void addExtraCharge(int checkoutId, ExtraCharge charge) {
        PendingCheckout c = findById(checkoutId);
        if (c == null) return;
        c.getExtraCharges().add(charge);
        persist();
    }

    public static synchronized void removeExtraCharge(int checkoutId, ExtraCharge charge) {
        PendingCheckout c = findById(checkoutId);
        if (c == null) return;
        c.getExtraCharges().remove(charge);
        persist();
    }

    public static synchronized void markCharged(int checkoutId) {
        PendingCheckout c = findById(checkoutId);
        if (c == null) return;
        c.setCharged(true);
        persist();
    }

    /** Se copia la lista en el hilo que llama; solo la escritura del archivo va en segundo plano. */
    private static void persist() {
        if (appContext == null) return; // init aún no se llamó (solo en pruebas)
        Context context = appContext;
        String json = StorageHelper.toJson(checkouts);
        writer.execute(() -> StorageHelper.guardarTextoInterno(context, StorageHelper.CHECKOUTS_CACHE, json));
    }
}
