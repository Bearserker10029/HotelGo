package com.example.hotelgo.model;

import androidx.annotation.Nullable;

import com.example.hotelgo.R;

import java.text.Normalizer;
import java.util.Locale;

/**
 * Íconos que el admin puede elegir para un servicio. Cada uno tiene una clave estable (la que se guarda en
 * Firestore) porque los ids de R.drawable cambian entre compilaciones.
 */
public final class ServiceIcon {

    public static final class Option {
        public final String key;
        public final String label;
        public final int drawable;

        Option(String key, String label, int drawable) {
            this.key = key;
            this.label = label;
            this.drawable = drawable;
        }
    }

    public static final String DEFAULT_KEY = "gift";

    public static final Option[] OPTIONS = {
            new Option("wifi", "Wifi", R.drawable.ic_wifi),
            new Option("restaurant", "Comida", R.drawable.ic_restaurant),
            new Option("roomservice", "Al cuarto", R.drawable.ic_room_service_24),
            new Option("spa", "Spa", R.drawable.ic_spa),
            new Option("pool", "Piscina", R.drawable.ic_pool),
            new Option("tour", "Tours", R.drawable.ic_mountain),
            new Option("taxi", "Traslado", R.drawable.ic_taxi),
            new Option("plane", "Aeropuerto", R.drawable.ic_plane),
            new Option("bed", "Habitación", R.drawable.ic_bed),
            new Option("sun", "Terraza", R.drawable.ic_sun),
            new Option("crown", "Premium", R.drawable.ic_crown),
            new Option("gift", "Otro", R.drawable.ic_gift),
    };

    private ServiceIcon() {
    }

    /** El ícono elegido; si no hay uno (servicios antiguos) se sugiere según el nombre. */
    public static int drawableFor(@Nullable String key, @Nullable String name) {
        String efectiva = key != null && !key.isEmpty() ? key : suggestKey(name);
        for (Option option : OPTIONS) if (option.key.equals(efectiva)) return option.drawable;
        return R.drawable.ic_gift;
    }

    /** Clave sugerida a partir del nombre ("Parrilla" → comida, "Service de taxi" → traslado). */
    public static String suggestKey(@Nullable String name) {
        String value = name == null ? "" : Normalizer.normalize(name, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "").toLowerCase(Locale.ROOT);
        if (value.contains("wifi") || value.contains("internet")) return "wifi";
        if (value.contains("al aeropuerto")) return "plane";
        if (value.contains("taxi") || value.contains("transfer") || value.contains("traslado")) return "taxi";
        if (value.contains("aeropuerto")) return "plane";
        if (value.contains("tour") || value.contains("excursion")) return "tour";
        if (value.contains("spa") || value.contains("masaje")) return "spa";
        if (value.contains("piscina") || value.contains("pileta")) return "pool";
        if (value.contains("cuarto") || value.contains("lavander")) return "roomservice";
        if (value.contains("almuerzo") || value.contains("buffet") || value.contains("desayuno")
                || value.contains("cena") || value.contains("comida") || value.contains("restaurante")
                || value.contains("parrilla") || value.contains("bar")) return "restaurant";
        if (value.contains("terraza") || value.contains("solarium")) return "sun";
        return DEFAULT_KEY;
    }
}
