package com.example.hotelgo.data;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Plantillas de mensajes del hotel para el chat. Vienen unas por defecto y el administrador puede agregar las
 * suyas (copia en el celular y en Firestore) y quitarlas con una pulsación larga.
 */
public final class QuickRepliesRepository {

    private static final String PREFS = "admin_respuestas_rapidas";
    private static final String KEY_CUSTOM = "personalizadas";
    /** Separador que no puede escribirse en un mensaje normal. */
    private static final String SEP = "\u001F";

    public static final List<String> DEFAULTS = Arrays.asList(
            "¡Hola! Gracias por escribirnos. ¿En qué podemos ayudarte?",
            "Tu reserva está confirmada. Te esperamos.",
            "El check-in es desde las 14:00 y el check-out hasta las 11:00.",
            "Podemos guardar tu equipaje sin costo antes o después de tu estadía.",
            "El desayuno se sirve de 6:30 a 10:00 en el restaurante.",
            "Con gusto coordinamos tu taxi al aeropuerto. ¿A qué hora lo necesitas?",
            "Gracias por tu estadía. ¡Esperamos verte pronto!");

    private QuickRepliesRepository() {
    }

    /** Las plantillas por defecto y después las propias del administrador. */
    public static List<String> getAll(Context context) {
        List<String> all = new ArrayList<>(DEFAULTS);
        all.addAll(getCustom(context));
        return all;
    }

    public static List<String> getCustom(Context context) {
        // Antes había una sola lista por celular: se usa hasta que la cuenta guarde la suya
        String raw = prefs(context).contains(KEY_CUSTOM) ? prefs(context).getString(KEY_CUSTOM, "")
                : context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_CUSTOM, "");
        List<String> list = new ArrayList<>();
        if (raw == null || raw.isEmpty()) return list;
        for (String item : raw.split(SEP)) if (!item.trim().isEmpty()) list.add(item);
        return list;
    }

    public static void add(Context context, String text) {
        String clean = text == null ? "" : text.trim().replace(SEP, " ");
        if (clean.isEmpty()) return;
        List<String> custom = getCustom(context);
        if (custom.contains(clean) || DEFAULTS.contains(clean)) return;
        custom.add(clean);
        save(context, custom);
    }

    /** Solo se pueden quitar las propias; las de fábrica siempre quedan. */
    public static void remove(Context context, String text) {
        List<String> custom = getCustom(context);
        if (custom.remove(text)) save(context, custom);
    }

    private static void save(Context context, List<String> custom) {
        prefs(context).edit().putString(KEY_CUSTOM, String.join(SEP, custom)).apply();
        PrefsSync.save(PrefsSync.REPLIES, custom);
    }

    static void sync(Context context, Object value) {
        if (!(value instanceof List)) {
            List<String> local = getCustom(context);
            if (!local.isEmpty()) save(context, local);
            return;
        }
        List<String> custom = new ArrayList<>();
        for (Object item : (List<?>) value) custom.add(String.valueOf(item));
        prefs(context).edit().putString(KEY_CUSTOM, String.join(SEP, custom)).apply();
    }

    private static SharedPreferences prefs(Context context) {
        com.google.firebase.auth.FirebaseUser user = com.google.firebase.auth.FirebaseAuth.getInstance().getCurrentUser();
        return context.getSharedPreferences(PREFS + "_" + (user != null ? user.getUid() : "anonimo"),
                Context.MODE_PRIVATE);
    }
}
