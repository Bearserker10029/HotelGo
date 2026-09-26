package com.example.hotelgo.admin.viewmodel;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.example.hotelgo.data.BookingRepository;
import com.example.hotelgo.model.Booking;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Reservas del admin: lista estática cargada en hilo de fondo,
 * con filtro por estado + búsqueda combinados vía MediatorLiveData.
 */
public class AdminBookingsViewModel extends ViewModel {

    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    private final MutableLiveData<List<Booking>> bookings = new MutableLiveData<>(new ArrayList<>());
    private final MutableLiveData<String> estado = new MutableLiveData<>("all");
    private final MutableLiveData<String> query = new MutableLiveData<>("");

    private final MediatorLiveData<List<Booking>> visibles = new MediatorLiveData<>();

    public AdminBookingsViewModel() {
        visibles.addSource(bookings, b -> recalcular());
        visibles.addSource(estado, e -> recalcular());
        visibles.addSource(query, q -> recalcular());
        cargarDatos();
    }

    public LiveData<List<Booking>> getVisibles() { return visibles; }

    public void setEstado(String nuevoEstado) { estado.setValue(nuevoEstado); }

    public void setQuery(String nuevaQuery) {
        query.setValue(nuevaQuery == null ? "" : nuevaQuery);
    }

    /** Simula la consulta de reservas al servidor en segundo plano. */
    public void cargarDatos() {
        executor.execute(() -> {
            try {
                Thread.sleep(700); // latencia simulada
            } catch (InterruptedException ignored) {
                Thread.currentThread().interrupt();
            }

            List<Booking> lista = BookingRepository.getAll();
            bookings.postValue(lista);
        });
    }

    private void recalcular() {
        List<Booking> base = bookings.getValue();
        if (base == null) return;

        String est = estado.getValue() == null ? "all" : estado.getValue();
        String q = query.getValue() == null ? "" : query.getValue().toLowerCase(Locale.ROOT);

        List<Booking> resultado = new ArrayList<>();
        for (Booking b : base) {
            boolean pasaEstado = est.equals("all") || b.getEstado().equals(est);
            boolean pasaQuery = q.isEmpty()
                    || b.getHuesped().toLowerCase(Locale.ROOT).contains(q)
                    || b.getHabitacion().toLowerCase(Locale.ROOT).contains(q);
            if (pasaEstado && pasaQuery) resultado.add(b);
        }
        visibles.setValue(resultado);
    }

    @Override
    protected void onCleared() {
        executor.shutdown();
        super.onCleared();
    }
}
