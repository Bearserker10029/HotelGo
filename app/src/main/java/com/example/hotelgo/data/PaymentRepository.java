package com.example.hotelgo.data;

import android.content.Context;

import com.example.hotelgo.R;
import com.example.hotelgo.model.PaymentMethod;
import com.example.hotelgo.storage.StorageHelper;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Tarjetas simuladas guardadas localmente; nunca almacena número completo, fecha ni CVV. */
public final class PaymentRepository {
    private static final List<PaymentMethod> methods = new ArrayList<>();
    private static Context appContext;
    private PaymentRepository() {}

    /** El archivo incluye el uid: antes era el mismo para cualquier cuenta de cliente en este celular. */
    private static String archivo() {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        return "metodos_pago_cliente_" + (user != null ? user.getUid() : "anonimo") + ".json";
    }

    public static synchronized void init(Context context) {
        if (appContext != null) return;
        appContext = context.getApplicationContext();
        PaymentMethod[] saved = StorageHelper.leerJsonInterno(appContext, archivo(), PaymentMethod[].class);
        if (saved != null) {
            methods.addAll(Arrays.asList(saved));
            for (PaymentMethod method : methods) method.setIconRes(R.drawable.ic_credit_card);
        }
    }

    public static synchronized List<PaymentMethod> getMethods() { return new ArrayList<>(methods); }

    public static synchronized PaymentMethod add(String number) {
        String digits = number == null ? "" : number.replaceAll("\\D", "");
        if (digits.length() < 12) return null;
        String brand = brandOf(digits);
        int id = 1;
        for (PaymentMethod method : methods) id = Math.max(id, method.getId() + 1);
        PaymentMethod method = new PaymentMethod(id, brand, "•••• " + digits.substring(digits.length() - 4), R.drawable.ic_credit_card);
        methods.add(method);
        persist();
        return method;
    }

    /** Marca según el inicio del número: Visa, Mastercard, American Express o "Tarjeta". */
    public static String brandOf(String digits) {
        if (digits.startsWith("4")) return "Visa";
        if (digits.matches("5[1-5].*") || digits.matches("2[2-7].*")) return "Mastercard";
        if (digits.matches("3[47].*")) return "American Express";
        return "Tarjeta";
    }

    public static synchronized boolean remove(PaymentMethod method) {
        if (method == null || methods.size() <= 1) return false;
        boolean removed = methods.remove(method);
        if (removed) persist();
        return removed;
    }

    private static void persist() {
        if (appContext != null) StorageHelper.guardarJsonInterno(appContext, archivo(), methods);
        upload();
    }

    /** Sube las tarjetas (marca y últimos 4) a Firestore. Sin tarjetas no hay nada que subir. */
    static synchronized void upload() {
        if (methods.isEmpty()) return;
        List<java.util.Map<String, Object>> data = new ArrayList<>();
        for (PaymentMethod method : methods) {
            java.util.Map<String, Object> card = new java.util.HashMap<>();
            card.put("id", method.getId());
            card.put("marca", method.getName());
            card.put("ultimos", method.getLastDigits());
            data.add(card);
        }
        PrefsSync.save(PrefsSync.CARDS, data);
    }

    /** Lo que hay en la nube pasa a ser lo del celular. */
    static synchronized void sync(Context context, Object value) {
        init(context);
        if (!(value instanceof List)) {
            upload();
            return;
        }
        List<?> cards = (List<?>) value;
        methods.clear();
        for (Object item : cards) {
            if (!(item instanceof java.util.Map)) continue;
            java.util.Map<?, ?> card = (java.util.Map<?, ?>) item;
            if (!(card.get("id") instanceof Number)) continue;
            methods.add(new PaymentMethod(((Number) card.get("id")).intValue(), String.valueOf(card.get("marca")),
                    String.valueOf(card.get("ultimos")), R.drawable.ic_credit_card));
        }
        StorageHelper.guardarJsonInterno(appContext, archivo(), methods);
    }

    /** Al cerrar sesión o cambiar de cuenta: nada de esta cuenta debe seguir en memoria para la siguiente. */
    public static synchronized void reset() {
        methods.clear();
        appContext = null;
    }
}
