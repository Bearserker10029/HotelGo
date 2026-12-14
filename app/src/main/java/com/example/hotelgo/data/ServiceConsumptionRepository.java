package com.example.hotelgo.data;

import com.example.hotelgo.firestore.ConsumoServicioDto;
import com.example.hotelgo.firestore.ConsumoServicioFirestore;
import com.example.hotelgo.model.HotelService;
import com.google.firebase.firestore.ListenerRegistration;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Consumos de servicios adicionales de pago (colección "consumos_servicio"), base real del reporte de
 * ingresos por servicio (antes salía de un contador que nunca se incrementaba, así que siempre mostraba
 * S/ 0.00).
 */
public final class ServiceConsumptionRepository {

    private static final Map<Integer, List<ConsumoServicioDto>> porHotel = new HashMap<>();
    private static final List<Runnable> listeners = new CopyOnWriteArrayList<>();
    private static ListenerRegistration registration;
    private static int listeningHotelId;

    private ServiceConsumptionRepository() {
    }

    /** Empieza a escuchar los consumos del hotel. Idempotente para el mismo hotel. */
    public static synchronized void listen(int hotelId) {
        if (hotelId == 0 || (registration != null && listeningHotelId == hotelId)) return;
        stop();
        listeningHotelId = hotelId;
        registration = ConsumoServicioFirestore.escucharDelHotel(hotelId, lista -> {
            synchronized (ServiceConsumptionRepository.class) {
                porHotel.put(hotelId, lista);
            }
            for (Runnable listener : listeners) listener.run();
        });
    }

    public static synchronized void stop() {
        if (registration != null) registration.remove();
        registration = null;
        listeningHotelId = 0;
    }

    public static void addListener(Runnable listener) { listeners.add(listener); }
    public static void removeListener(Runnable listener) { listeners.remove(listener); }

    /** Todos los pedidos del hotel que se está escuchando. */
    public static synchronized List<ConsumoServicioDto> getRequests(int hotelId) {
        List<ConsumoServicioDto> lista = porHotel.get(hotelId);
        return lista == null ? new ArrayList<>() : new ArrayList<>(lista);
    }

    /** Ingresos por servicio adicional de ese hotel, de menor a mayor ingreso total (Sección 6). */
    public static synchronized List<HotelService> getRevenueReport(int hotelId) {
        List<ConsumoServicioDto> consumos = porHotel.get(hotelId);
        Map<Integer, double[]> totales = new HashMap<>(); // [0] = ingreso acumulado, [1] = unidades pedidas
        Map<Integer, String> nombres = new HashMap<>();
        if (consumos != null) {
            for (ConsumoServicioDto c : consumos) {
                if (c.getPrecio() <= 0) continue; // los gratuitos se piden y entregan, pero no son ingreso
                double[] acumulado = totales.computeIfAbsent(c.getServiceId(), k -> new double[2]);
                acumulado[0] += c.getPrecio() * c.getCantidad();
                acumulado[1] += c.getCantidad();
                nombres.putIfAbsent(c.getServiceId(), c.getNombreServicio());
            }
        }
        List<HotelService> reporte = new ArrayList<>();
        for (Map.Entry<Integer, double[]> entrada : totales.entrySet()) {
            int serviceId = entrada.getKey();
            int unidades = (int) entrada.getValue()[1];
            double ingreso = entrada.getValue()[0];
            // precio = ingreso / unidades: así HotelService.getRevenue() (price * timesUsed) reconstruye el
            // ingreso real aunque el precio del servicio haya cambiado entre un consumo y otro
            double precioPromedio = unidades > 0 ? ingreso / unidades : 0;
            String nombre = nombres.get(serviceId);
            reporte.add(new HotelService(serviceId, nombre, "", precioPromedio, true,
                    AdminHotelRepository.iconFor(nombre), unidades));
        }
        reporte.sort(Comparator.comparingDouble(HotelService::getRevenue));
        return reporte;
    }
}
