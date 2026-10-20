package com.example.hotelgo.map;

import android.content.Context;

import org.maplibre.android.MapLibre;

/** Configuración común de los mapas (MapLibre Native). */
public final class MapConfig {

    /**
     * Estilo de OpenFreeMap: mapa vectorial gratuito, sin clave ni registro y de uso libre.
     * MapLibre muestra solo la atribución que exige su licencia (OpenFreeMap, OpenMapTiles y OpenStreetMap).
     */
    public static final String STYLE_URL = "https://tiles.openfreemap.org/styles/liberty";

    private MapConfig() {
    }

    /** Inicializa MapLibre. Es idempotente: se puede llamar antes de cada MapView. */
    public static void init(Context context) {
        MapLibre.getInstance(context.getApplicationContext());
    }
}
