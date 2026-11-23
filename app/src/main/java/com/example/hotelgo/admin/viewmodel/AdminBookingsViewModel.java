package com.example.hotelgo.admin.viewmodel;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.hotelgo.admin.AdminSession;
import com.example.hotelgo.data.BookingRepository;
import com.example.hotelgo.data.CheckoutChargeRepository;
import com.example.hotelgo.model.Booking;
import com.example.hotelgo.model.PendingCheckout;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Reservas del admin: lista estática cargada en hilo de fondo,
 * con filtro por estado + búsqueda + rango de fechas combinados vía MediatorLiveData.
 *
 * Las fechas del rango y las de cada reserva se comparan en ISO "yyyy-MM-dd"
 * (String.compareTo es cronológicamente correcto con ese formato).
 */
public class AdminBookingsViewModel extends AndroidViewModel {

    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    private final MutableLiveData<List<Booking>> bookings = new MutableLiveData<>(new ArrayList<>());
    private final MutableLiveData<String> estado = new MutableLiveData<>("all");
    private final MutableLiveData<String> query = new MutableLiveData<>("");

    // Rango de fechas en ISO "yyyy-MM-dd"; null = sin filtro de fechas
    private final MutableLiveData<String> fechaInicio = new MutableLiveData<>(null);
    private final MutableLiveData<String> fechaFin = new MutableLiveData<>(null);

    private final MediatorLiveData<List<Booking>> visibles = new MediatorLiveData<>();

    // NUEVO: número de checkouts pendientes + id de la primera reserva lista para cobrar
    private final MediatorLiveData<Integer> pendientesCheckout = new MediatorLiveData<>();
    private int primeraPendienteId = -1;

    public AdminBookingsViewModel(@NonNull Application application) {
        super(application);

        estado.setValue(AdminSession.getBookingsEstado(application));
        fechaInicio.setValue(AdminSession.getBookingsFechaIni(application));
        fechaFin.setValue(AdminSession.getBookingsFechaFin(application));

        visibles.addSource(bookings, b -> recalcular());
        visibles.addSource(estado, e -> recalcular());
        visibles.addSource(query, q -> recalcular());
        visibles.addSource(fechaInicio, f -> recalcular());
        visibles.addSource(fechaFin, f -> recalcular());

        // NUEVO: el badge del FAB se recalcula cada vez que llegan reservas
        pendientesCheckout.addSource(bookings, b -> recalcularPendientesCheckout());

        // Las reservas llegan en tiempo real de Firestore: cada cambio vuelve a publicar la lista
        BookingRepository.addListener(onBookingsChanged);
        cargarDatos();
    }

    private final Runnable onBookingsChanged = this::cargarDatos;

    public LiveData<List<Booking>> getVisibles() { return visibles; }

    /** NUEVO: cantidad de reservas confirmadas cuya estadía ya terminó (checkout pendiente). */
    public LiveData<Integer> getPendientesCheckout() { return pendientesCheckout; }

    /** NUEVO: id de la primera reserva con checkout pendiente; -1 si no hay ninguna. */
    public int getPrimeraPendienteId() { return primeraPendienteId; }

    /** Valor actual del tab */
    public String getEstadoActual() {
        String e = estado.getValue();
        return e == null ? "all" : e;
    }

    public String getFechaInicioActual() { return fechaInicio.getValue(); }
    public String getFechaFinActual()   { return fechaFin.getValue(); }

    public void setEstado(String nuevoEstado) {
        String valor = nuevoEstado == null ? "all" : nuevoEstado;
        estado.setValue(valor);
        AdminSession.saveBookingsEstado(getApplication(), valor);
    }

    public void setQuery(String nuevaQuery) {
        query.setValue(nuevaQuery == null ? "" : nuevaQuery);
    }

    /** @param inicio ISO "yyyy-MM-dd" o null */
    /** @param fin    ISO "yyyy-MM-dd" o null */
    public void setRangoFechas(String inicio, String fin) {
        fechaInicio.setValue(inicio);
        fechaFin.setValue(fin);
        AdminSession.saveBookingsRangoFechas(getApplication(), inicio, fin);
    }

    public void limpiarRango() {
        fechaInicio.setValue(null);
        fechaFin.setValue(null);
        AdminSession.saveBookingsRangoFechas(getApplication(), null, null);
    }

    /** Publica las reservas del hotel (las mantiene al día el listener de Firestore de BookingRepository). */
    public void cargarDatos() {
        executor.execute(() -> bookings.postValue(BookingRepository.getAll()));
    }

    private void recalcular() {
        List<Booking> base = bookings.getValue();
        if (base == null) return;

        String est = estado.getValue() == null ? "all" : estado.getValue();
        String q = query.getValue() == null ? "" : query.getValue().trim().toLowerCase(Locale.ROOT);
        String ini = fechaInicio.getValue();
        String fin = fechaFin.getValue();

        List<Booking> resultado = new ArrayList<>();
        for (Booking b : base) {
            boolean pasaEstado = est.equals("all") || est.equals(b.getEstado());
            boolean pasaQuery = q.isEmpty()
                    || contiene(b.getHuesped(), q)
                    || contiene(b.getHabitacion(), q)
                    || contiene(b.getCodigo(), q);

            // Solapamiento con el rango [ini, fin]; si la reserva no tiene ISO, no pasa el filtro
            boolean pasaFecha = ini == null || fin == null;
            if (!pasaFecha) {
                String ci = b.getFechaCheckinIso();
                String co = b.getFechaCheckoutIso();
                pasaFecha = ci != null && co != null
                        && ci.compareTo(fin) <= 0
                        && co.compareTo(ini) >= 0;
            }

            if (pasaEstado && pasaQuery && pasaFecha) resultado.add(b);
        }
        visibles.setValue(resultado);
    }

    private static boolean contiene(String valor, String query) {
        return valor != null && valor.toLowerCase(Locale.ROOT).contains(query);
    }

    /**
     * NUEVO: "alerta de checkout" del plan de proyecto.
     * Usa CheckoutChargeRepository (misma fuente que el dashboard): checkouts que el
     * cliente hizo desde la app y que el admin aún no cobra. Guarda el id del primero
     * para que el FAB navegue directo a la pantalla de cobro.
     */
    private void recalcularPendientesCheckout() {
        List<PendingCheckout> alertas = CheckoutChargeRepository.getAppAlerts();
        primeraPendienteId = alertas.isEmpty() ? -1 : alertas.get(0).getId();
        pendientesCheckout.setValue(alertas.size());
    }

    @Override
    protected void onCleared() {
        BookingRepository.removeListener(onBookingsChanged);
        executor.shutdown();
        super.onCleared();
    }
}