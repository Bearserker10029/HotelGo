package com.example.hotelgo.admin.viewmodel;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.example.hotelgo.model.Booking;

import java.util.ArrayList;
import java.util.Arrays;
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

            List<Booking> lista = Arrays.asList(
                    new Booking(1, "Rodrigo Huamán", "Doble Superior", "Oct 15", "Oct 18", "confirmed"),
                    new Booking(2, "María Gutiérrez", "Suite Imperial", "Oct 22", "Oct 25", "pending"),
                    new Booking(3, "Luis Paredes", "Simple", "Oct 16", "Oct 19", "cancelled"),
                    new Booking(4, "Ana Torres", "Deluxe Vista", "Nov 01", "Nov 04", "confirmed"),
                    new Booking(5, "Carlos Flores", "Doble Superior", "Nov 10", "Nov 13", "pending"),
                    new Booking(6, "Jorge Mendoza", "Suite Imperial", "Oct 20", "Oct 23", "confirmed"),
                    new Booking(7, "Patricia Ramos", "Simple", "Oct 21", "Oct 22", "cancelled")
            );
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
