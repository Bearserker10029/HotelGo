package com.example.hotelgo.admin.viewmodel;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.example.hotelgo.adapter.TimelineAdapter;
import com.example.hotelgo.data.BookingRepository;
import com.example.hotelgo.data.CheckoutChargeRepository;
import com.example.hotelgo.model.Booking;
import com.example.hotelgo.model.ExtraCharge;
import com.example.hotelgo.model.PendingCheckout;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Detalle de reserva del admin (host con pestañas): carga la {@link Booking}
 * y deriva de ella los cargos extra (buscando el checkout con el mismo código
 * de reserva) y el timeline de estados. Los 3 fragments hijos lo comparten
 * pidiéndolo con scope de parent fragment (mismo NavBackStackEntry que el host).
 */
public class AdminReservationDetailViewModel extends ViewModel {

    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    private final MutableLiveData<Boolean> loading = new MutableLiveData<>(false);
    private final MutableLiveData<Booking> booking = new MutableLiveData<>();
    private final MutableLiveData<List<ExtraCharge>> cargos = new MutableLiveData<>(new ArrayList<>());
    private final MutableLiveData<List<TimelineAdapter.TimelineStep>> timeline = new MutableLiveData<>(new ArrayList<>());

    public LiveData<Boolean> getLoading() { return loading; }
    public LiveData<Booking> getBooking() { return booking; }
    public LiveData<List<ExtraCharge>> getCargos() { return cargos; }
    public LiveData<List<TimelineAdapter.TimelineStep>> getTimeline() { return timeline; }

    /** Simula la consulta de la reserva y sus datos relacionados. */
    public void cargar(int bookingId) {
        if (Boolean.TRUE.equals(loading.getValue())) return;
        loading.setValue(true);

        executor.execute(() -> {
            try {
                Thread.sleep(400); // latencia simulada de red / base de datos
            } catch (InterruptedException ignored) {
                Thread.currentThread().interrupt();
            }

            Booking b = BookingRepository.findById(bookingId);
            booking.postValue(b);
            cargos.postValue(buscarCargos(b));
            timeline.postValue(construirTimeline(b));
            loading.postValue(false);
        });
    }

    /**
     * Los cargos extra viven en el checkout con el mismo código de reserva
     * (modelo mock); si no hay checkout asociado, la lista queda vacía.
     */
    private static List<ExtraCharge> buscarCargos(Booking b) {
        List<ExtraCharge> vacia = new ArrayList<>();
        if (b == null || b.getCodigo() == null) return vacia;
        for (PendingCheckout checkout : CheckoutChargeRepository.getAll()) {
            if (b.getCodigo().equals(checkout.getReservationCode())) {
                return new ArrayList<>(checkout.getExtraCharges());
            }
        }
        return vacia;
    }

    /** Pasos mock coherentes con el estado y las fechas de la reserva. */
    private static List<TimelineAdapter.TimelineStep> construirTimeline(Booking b) {
        List<TimelineAdapter.TimelineStep> steps = new ArrayList<>();
        if (b == null) return steps;

        if (BookingRepository.CANCELLED.equals(b.getEstado())) {
            steps.add(new TimelineAdapter.TimelineStep("Reserva creada",
                    "Código " + b.getCodigo(), true));
            steps.add(new TimelineAdapter.TimelineStep("Reserva cancelada",
                    b.getFechaCheckout(), true));
            steps.add(new TimelineAdapter.TimelineStep("Reembolso procesado", null, false));
            return steps;
        }

        boolean confirmada = !BookingRepository.PENDING.equals(b.getEstado());
        steps.add(new TimelineAdapter.TimelineStep("Reserva creada",
                "Código " + b.getCodigo(), true));
        steps.add(new TimelineAdapter.TimelineStep("Reserva confirmada",
                confirmada ? "Aprobada por recepción" : "Esperando confirmación", confirmada));
        steps.add(new TimelineAdapter.TimelineStep("Check-in",
                confirmada ? b.getFechaCheckin() : "Programado: " + b.getFechaCheckin(), false));
        steps.add(new TimelineAdapter.TimelineStep("Check-out / Completada",
                b.getFechaCheckout(), false));
        return steps;
    }

    @Override
    protected void onCleared() {
        executor.shutdown();
        super.onCleared();
    }
}
