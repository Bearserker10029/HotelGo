package com.example.hotelgo.data;

import com.example.hotelgo.model.ExtraCharge;
import com.example.hotelgo.model.PendingCheckout;

import java.util.ArrayList;
import java.util.List;

/**
 * Salidas del día pendientes de cobro. Cuando el cliente hace checkout desde la app se
 * agrega aquí y el admin recibe la alerta; al cobrar se registra cada cargo adicional.
 * TODO(Lab6-Firebase): la lista estática se reemplazará por persistencia en Firebase.
 */
public class CheckoutChargeRepository {

    private static final List<PendingCheckout> checkouts = new ArrayList<>();
    private static int nextId = 100;

    static {
        checkouts.add(new PendingCheckout(1, "Ana Castillo", "Hab. 202 • Deluxe Vista", "HG-40014", 1345.20,
                "Mastercard •••• 5555", true, 4,
                "Muy buena atención. La ducha tardaba en calentar por las mañanas."));
        checkouts.add(new PendingCheckout(2, "Roberto Díaz", "Hab. 103 • Simple", "HG-40021", 283.20,
                "Visa •••• 1881", false, 0, null));
        checkouts.add(new PendingCheckout(3, "Camila Torres", "Hab. 108 • Estándar", "HG-40035", 590.40,
                "Visa •••• 9012", false, 0, null));
    }

    public static synchronized List<PendingCheckout> getAll() {
        return new ArrayList<>(checkouts);
    }

    public static synchronized PendingCheckout findById(int id) {
        for (PendingCheckout c : checkouts) {
            if (c.getId() == id) return c;
        }
        return checkouts.get(0);
    }

    /** Checkouts hechos por el cliente desde la app que aún no se cobran (alerta del dashboard). */
    public static synchronized List<PendingCheckout> getAppAlerts() {
        List<PendingCheckout> result = new ArrayList<>();
        for (PendingCheckout c : checkouts) {
            if (c.isFromApp() && !c.isCharged()) result.add(c);
        }
        return result;
    }

    /** Llamado desde el checkout del cliente. */
    public static synchronized PendingCheckout addFromApp(String guestName, String roomLabel, String code,
                                                          double stayAmount, String card, int rating, String observations) {
        PendingCheckout checkout = new PendingCheckout(nextId++, guestName, roomLabel, code, stayAmount, card,
                true, rating, observations);
        checkouts.add(0, checkout);
        return checkout;
    }

    public static synchronized void addExtraCharge(int checkoutId, ExtraCharge charge) {
        findById(checkoutId).getExtraCharges().add(charge);
    }

    public static synchronized void removeExtraCharge(int checkoutId, ExtraCharge charge) {
        findById(checkoutId).getExtraCharges().remove(charge);
    }

    public static synchronized void markCharged(int checkoutId) {
        findById(checkoutId).setCharged(true);
    }
}
