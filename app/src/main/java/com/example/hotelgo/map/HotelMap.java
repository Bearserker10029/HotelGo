package com.example.hotelgo.map;

import android.graphics.Color;
import android.os.Bundle;
import android.view.MotionEvent;
import android.view.ViewParent;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.DefaultLifecycleObserver;
import androidx.lifecycle.LifecycleOwner;

import org.maplibre.android.camera.CameraUpdateFactory;
import org.maplibre.android.geometry.LatLng;
import org.maplibre.android.geometry.LatLngBounds;
import org.maplibre.android.maps.MapLibreMap;
import org.maplibre.android.maps.MapView;
import org.maplibre.android.maps.Style;
import org.maplibre.android.style.layers.CircleLayer;
import org.maplibre.android.style.layers.LineLayer;
import org.maplibre.android.style.layers.PropertyFactory;
import org.maplibre.android.style.sources.GeoJsonSource;
import org.maplibre.geojson.Feature;
import org.maplibre.geojson.FeatureCollection;
import org.maplibre.geojson.LineString;
import org.maplibre.geojson.Point;

import java.util.ArrayList;
import java.util.List;

/**
 * Envoltorio sencillo sobre MapLibre para los mapas de HotelGo: maneja el ciclo de vida del MapView,
 * carga el estilo y dibuja marcadores y rutas con capas GeoJSON (la API de Marker está obsoleta).
 * Las capas se apilan en el orden en que se agregan: primero las líneas y después los marcadores.
 */
public final class HotelMap {

    /** Se llama cuando el mapa y su estilo ya están cargados y se puede dibujar. */
    public interface OnReady {
        void onReady(HotelMap map);
    }

    public interface OnTap {
        void onTap(double latitude, double longitude);
    }

    private final MapView mapView;
    private MapLibreMap map;
    private Style style;
    private boolean destroyed;

    private HotelMap(MapView mapView) {
        this.mapView = mapView;
    }

    /**
     * Enlaza el MapView al ciclo de vida de la vista del fragment (se destruye con ella) y carga el mapa.
     *
     * @param onReady se ejecuta en el hilo principal cuando el estilo terminó de cargar.
     */
    public static HotelMap attach(@NonNull MapView mapView, @NonNull LifecycleOwner viewLifecycleOwner,
                                  @Nullable Bundle savedInstanceState, @NonNull OnReady onReady) {
        MapConfig.init(mapView.getContext());
        HotelMap hotelMap = new HotelMap(mapView);

        mapView.onCreate(savedInstanceState);
        viewLifecycleOwner.getLifecycle().addObserver(hotelMap.new Forwarder());

        mapView.getMapAsync(maplibreMap -> {
            if (hotelMap.destroyed) return;
            hotelMap.map = maplibreMap;
            maplibreMap.setStyle(MapConfig.STYLE_URL, loaded -> {
                if (hotelMap.destroyed) return;
                hotelMap.style = loaded;
                onReady.onReady(hotelMap);
            });
        });
        return hotelMap;
    }

    /** Reenvía el ciclo de vida de la vista al MapView (MapLibre lo exige para renderizar y liberar memoria). */
    private final class Forwarder implements DefaultLifecycleObserver {
        @Override
        public void onStart(@NonNull LifecycleOwner owner) {
            mapView.onStart();
        }

        @Override
        public void onResume(@NonNull LifecycleOwner owner) {
            mapView.onResume();
        }

        @Override
        public void onPause(@NonNull LifecycleOwner owner) {
            mapView.onPause();
        }

        @Override
        public void onStop(@NonNull LifecycleOwner owner) {
            mapView.onStop();
        }

        @Override
        public void onDestroy(@NonNull LifecycleOwner owner) {
            destroyed = true;
            map = null;
            style = null;
            mapView.onDestroy();
        }
    }

    // ---- Interacción ----

    /** false = mapa solo de lectura (sin mover ni acercar), para vistas previas dentro de pantallas con scroll. */
    public void setGesturesEnabled(boolean enabled) {
        if (map != null) map.getUiSettings().setAllGesturesEnabled(enabled);
    }

    /** El toque en el mapa (no el arrastre) entrega la coordenada tocada. */
    public void setOnTap(OnTap listener) {
        if (map == null) return;
        map.addOnMapClickListener(latLng -> {
            listener.onTap(latLng.getLatitude(), latLng.getLongitude());
            return true;
        });
    }

    /**
     * Permite arrastrar el mapa dentro de un ScrollView o ViewPager: mientras el dedo está sobre el mapa,
     * el contenedor no le quita el gesto. Sin esto el scroll de la pantalla se come el arrastre.
     */
    public static void claimTouchesFromParent(MapView mapView) {
        mapView.setOnTouchListener((v, event) -> {
            ViewParent parent = v.getParent();
            if (parent != null) {
                boolean hold = event.getActionMasked() != MotionEvent.ACTION_UP
                        && event.getActionMasked() != MotionEvent.ACTION_CANCEL;
                parent.requestDisallowInterceptTouchEvent(hold);
            }
            return false;
        });
    }

    // ---- Dibujo ----

    /** Marcador circular; si ya existe con ese id solo cambia su posición. */
    public void setPoint(String id, int color, float radiusDp, double latitude, double longitude) {
        if (style == null) return;
        Feature feature = Feature.fromGeometry(Point.fromLngLat(longitude, latitude));
        GeoJsonSource source = style.getSourceAs(id);
        if (source != null) {
            source.setGeoJson(feature);
            return;
        }
        style.addSource(new GeoJsonSource(id, feature));
        style.addLayer(new CircleLayer(id + "-layer", id).withProperties(
                PropertyFactory.circleRadius(radiusDp),
                PropertyFactory.circleColor(color),
                PropertyFactory.circleStrokeColor(Color.WHITE),
                PropertyFactory.circleStrokeWidth(3f)));
    }

    /** Oculta un marcador sin borrar su capa (se vuelve a mostrar con setPoint). */
    public void hidePoint(String id) {
        if (style == null) return;
        GeoJsonSource source = style.getSourceAs(id);
        if (source != null) source.setGeoJson(FeatureCollection.fromFeatures(new ArrayList<>()));
    }

    /** Línea (ruta) entre varios puntos, opcionalmente punteada. */
    public void setLine(String id, int color, float widthDp, boolean dashed, List<LatLng> points) {
        if (style == null || points.size() < 2) return;
        List<Point> path = new ArrayList<>();
        for (LatLng p : points) path.add(Point.fromLngLat(p.getLongitude(), p.getLatitude()));
        Feature feature = Feature.fromGeometry(LineString.fromLngLats(path));

        GeoJsonSource source = style.getSourceAs(id);
        if (source != null) {
            source.setGeoJson(feature);
            return;
        }
        style.addSource(new GeoJsonSource(id, feature));
        LineLayer layer = new LineLayer(id + "-layer", id).withProperties(
                PropertyFactory.lineColor(color),
                PropertyFactory.lineWidth(widthDp),
                PropertyFactory.lineCap(org.maplibre.android.style.layers.Property.LINE_CAP_ROUND));
        if (dashed) layer.setProperties(PropertyFactory.lineDasharray(new Float[]{2f, 2f}));
        style.addLayer(layer);
    }

    // ---- Cámara ----

    public void moveTo(double latitude, double longitude, double zoom) {
        if (map != null) {
            map.moveCamera(CameraUpdateFactory.newLatLngZoom(new LatLng(latitude, longitude), zoom));
        }
    }

    /** Encuadra todos los puntos con un margen en píxeles. Con un solo punto (o dos casi iguales) acerca a él. */
    public void fit(List<LatLng> points, int paddingPx, boolean animated) {
        if (map == null || points.isEmpty()) return;
        LatLngBounds.Builder builder = new LatLngBounds.Builder();
        for (LatLng p : points) builder.include(p);

        boolean singlePoint = points.size() == 1;
        if (!singlePoint) {
            LatLng first = points.get(0);
            singlePoint = true;
            for (LatLng p : points) {
                if (Math.abs(p.getLatitude() - first.getLatitude()) > 1e-5
                        || Math.abs(p.getLongitude() - first.getLongitude()) > 1e-5) {
                    singlePoint = false;
                    break;
                }
            }
        }
        if (singlePoint) {
            LatLng p = points.get(0);
            map.moveCamera(CameraUpdateFactory.newLatLngZoom(p, 14));
            return;
        }
        if (animated) {
            map.animateCamera(CameraUpdateFactory.newLatLngBounds(builder.build(), paddingPx), 800);
        } else {
            map.moveCamera(CameraUpdateFactory.newLatLngBounds(builder.build(), paddingPx));
        }
    }
}
