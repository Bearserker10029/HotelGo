package com.example.hotelgo.data;

import android.content.Context;

import com.example.hotelgo.R;
import com.example.hotelgo.model.PaymentMethod;
import com.example.hotelgo.storage.StorageHelper;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Tarjetas simuladas guardadas localmente; nunca almacena número completo, fecha ni CVV. */
public final class PaymentRepository {
    private static final String FILE = "metodos_pago_cliente.json";
    private static final List<PaymentMethod> methods = new ArrayList<>();
    private static Context appContext;
    private PaymentRepository() {}

    public static synchronized void init(Context context) {
        if (appContext != null) return;
        appContext = context.getApplicationContext();
        PaymentMethod[] saved = StorageHelper.leerJsonInterno(appContext, FILE, PaymentMethod[].class);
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

    public static synchronized void remove(PaymentMethod method) {
        methods.remove(method);
        persist();
    }

    private static void persist() {
        if (appContext != null) StorageHelper.guardarJsonInterno(appContext, FILE, methods);
    }
}
