package com.example.hotelgo.map;


import android.animation.ValueAnimator;
import android.content.Context;
import android.view.animation.LinearInterpolator;

import androidx.core.content.ContextCompat;

import com.example.hotelgo.R;
import com.example.hotelgo.model.Airport;
import com.example.hotelgo.model.Hotel;
import com.example.hotelgo.model.TaxiService;

import org.maplibre.android.geometry.LatLng;

import java.util.Arrays;

/**
 * Dibuja el recorrido hotel → aeropuerto y mueve el taxi según el estado del servicio.
 * La posición del taxi es SIMULADA hasta que la API REST de taxistas entregue la ubicación real
 * (TODO(Lab6-API)); la ruta es una línea recta aproximada, no una ruta por calles.
 */
public final class TaxiMapController {

    private static final String ID_ROUTE = "route";
    private static final String ID_HOTEL = "hotel";
    private static final String ID_AIRPORT = "airport";
    private static final String ID_TAXI = "taxi";

    /** Desfase (grados, ~2 km) desde el que el taxi "viene" hacia el hotel. */
    private static final double APPROACH_LAT = -0.014;
    private static final double APPROACH_LNG = -0.016;

    private static final long TRIP_DURATION_MS = 25_000;
    private static final long FRAME_INTERVAL_MS = 60;

    private final HotelMap map;
    private final LatLng hotel;
    private final LatLng airport;
    private final int colorTaxi;

    private LatLng taxiPosition;
    private String lastStatus;
    private ValueAnimator animator;

    public TaxiMapController(Context context, HotelMap map, Hotel hotel, Airport airport) {
        this.map = map;
        this.hotel = new LatLng(hotel.getLatitude(), hotel.getLongitude());
        this.airport = airport.hasLocation()
                ? new LatLng(airport.getLatitude(), airport.getLongitude())
                : this.hotel;
        this.colorTaxi = ContextCompat.getColor(context, R.color.hg_orange);

        // Orden de dibujo: ruta, luego hotel y aeropuerto, y al final el taxi (queda encima)
        map.setLine(ID_ROUTE, ContextCompat.getColor(context, R.color.hg_gold), 4f, true,
                Arrays.asList(this.hotel, this.airport));
        map.setPoint(ID_HOTEL, ContextCompat.getColor(context, R.color.hg_gold_dark), 9f,
                this.hotel.getLatitude(), this.hotel.getLongitude());
        map.setPoint(ID_AIRPORT, ContextCompat.getColor(context, R.color.hg_ink), 9f,
                this.airport.getLatitude(), this.airport.getLongitude());
        map.fit(Arrays.asList(this.hotel, this.airport), 140, false);
    }

    /** Reubica al taxi según el estado. Si el estado no cambió no hace nada (la animación sigue su curso). */
    public void update(String status, boolean hasDriver) {
        if (status.equals(lastStatus)) return;
        lastStatus = status;
        stopAnimation();

        if (!hasDriver || TaxiService.SOLICITADO.equals(status)) {
            map.hidePoint(ID_TAXI);
            taxiPosition = null;
            map.fit(Arrays.asList(hotel, airport), 140, true);
            return;
        }

        switch (status) {
            case TaxiService.ASIGNADO:
                place(offsetFromHotel(1.0));
                map.fit(Arrays.asList(taxiPosition, hotel), 110, true);
                break;
            case TaxiService.EN_CAMINO:
                moveTo(offsetFromHotel(0.2), 3_000);
                map.fit(Arrays.asList(offsetFromHotel(1.0), hotel), 110, true);
                break;
            case TaxiService.EN_TRASLADO:
                place(hotel);
                moveTo(pointAlongRoute(0.9), TRIP_DURATION_MS);
                map.fit(Arrays.asList(hotel, airport), 140, true);
                break;
            default: // FINALIZADO
                place(airport);
                map.fit(Arrays.asList(hotel, airport), 140, true);
                break;
        }
    }

    /**
     * Posición REAL del taxista informada por la API. Reemplaza a la animación simulada: mientras haya
     * ubicación real el taxi se dibuja exactamente donde está.
     */
    public void showAt(double latitude, double longitude) {
        stopAnimation();
        boolean primera = taxiPosition == null || !"REAL".equals(lastStatus);
        lastStatus = "REAL";
        place(new LatLng(latitude, longitude));
        if (primera) {
            map.fit(Arrays.asList(taxiPosition, hotel, airport), 110, true);
        }
    }

    /** Cancela la animación en curso (al destruirse la vista). */
    public void stop() {
        stopAnimation();
    }

    private void place(LatLng position) {
        taxiPosition = position;
        map.setPoint(ID_TAXI, colorTaxi, 11f, position.getLatitude(), position.getLongitude());
    }

    private void moveTo(LatLng target, long durationMs) {
        if (taxiPosition == null) place(offsetFromHotel(1.0));
        final LatLng from = taxiPosition;

        animator = ValueAnimator.ofFloat(0f, 1f);
        animator.setDuration(durationMs);
        animator.setInterpolator(new LinearInterpolator());
        final long[] lastDraw = {0};
        animator.addUpdateListener(a -> {
            long now = System.currentTimeMillis();
            float t = (float) a.getAnimatedValue();
            // Se limita a ~16 actualizaciones por segundo: basta para que se vea fluido y ahorra batería
            if (t < 1f && now - lastDraw[0] < FRAME_INTERVAL_MS) return;
            lastDraw[0] = now;
            place(new LatLng(
                    from.getLatitude() + (target.getLatitude() - from.getLatitude()) * t,
                    from.getLongitude() + (target.getLongitude() - from.getLongitude()) * t));
        });
        animator.start();
    }

    private void stopAnimation() {
        if (animator != null) {
            animator.cancel();
            animator = null;
        }
    }

    private LatLng offsetFromHotel(double factor) {
        return new LatLng(hotel.getLatitude() + APPROACH_LAT * factor, hotel.getLongitude() + APPROACH_LNG * factor);
    }

    private LatLng pointAlongRoute(double fraction) {
        return new LatLng(
                hotel.getLatitude() + (airport.getLatitude() - hotel.getLatitude()) * fraction,
                hotel.getLongitude() + (airport.getLongitude() - hotel.getLongitude()) * fraction);
    }
}
