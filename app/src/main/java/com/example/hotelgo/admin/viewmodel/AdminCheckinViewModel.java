package com.example.hotelgo.admin.viewmodel;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.example.hotelgo.model.CheckinGuest;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Control diario de check-in / check-out del admin.
 * La lista de huéspedes se carga en un hilo de fondo y el registro
 * de entradas/salidas también se procesa fuera del hilo principal.
 */
public class AdminCheckinViewModel extends ViewModel {

    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    private final MutableLiveData<List<CheckinGuest>> llegadas = new MutableLiveData<>(new ArrayList<>());
    private final MutableLiveData<List<CheckinGuest>> salidas = new MutableLiveData<>(new ArrayList<>());

    public LiveData<List<CheckinGuest>> getLlegadas() { return llegadas; }
    public LiveData<List<CheckinGuest>> getSalidas() { return salidas; }

    public AdminCheckinViewModel() {
        cargarDatos();
    }

    /** Simula la consulta del registro diario en segundo plano. */
    public void cargarDatos() {
        executor.execute(() -> {
            try {
                Thread.sleep(500); // latencia simulada
            } catch (InterruptedException ignored) {
                Thread.currentThread().interrupt();
            }

            List<CheckinGuest> listaLlegadas = new ArrayList<>(Arrays.asList(
                    new CheckinGuest(1, "Jorge Mendoza", "Hab. 204 • ETA: 14:00", CheckinGuest.TIPO_CHECKIN),
                    new CheckinGuest(2, "Patricia Ramos", "Hab. 301 • ETA: 15:30", CheckinGuest.TIPO_CHECKIN),
                    new CheckinGuest(3, "Diego Flores", "Hab. 105 • ETA: 16:00", CheckinGuest.TIPO_CHECKIN)
            ));

            List<CheckinGuest> listaSalidas = new ArrayList<>(Arrays.asList(
                    new CheckinGuest(4, "Ana Castillo", "Hab. 202 • Límite: 11:00", CheckinGuest.TIPO_CHECKOUT),
                    new CheckinGuest(5, "Roberto Díaz", "Hab. 103 • Límite: 12:00", CheckinGuest.TIPO_CHECKOUT)
            ));

            llegadas.postValue(listaLlegadas);
            salidas.postValue(listaSalidas);
        });
    }

    /** Marca un huésped como registrado (id corresponde a llegada o salida). */
    public void confirmar(int id) {
        executor.execute(() -> {
            marcar(llegadas.getValue(), id);
            marcar(salidas.getValue(), id);
        });
    }

    private void marcar(List<CheckinGuest> lista, int id) {
        if (lista == null) return;
        for (CheckinGuest g : lista) {
            if (g.getId() == id) {
                g.marcarRegistrado();
                // Re-publica la misma lista para notificar a los observers
                if (lista == llegadas.getValue()) {
                    llegadas.postValue(new ArrayList<>(lista));
                } else {
                    salidas.postValue(new ArrayList<>(lista));
                }
                return;
            }
        }
    }

    public int pendientesLlegadas() {
        return contarPendientes(llegadas.getValue());
    }

    public int pendientesSalidas() {
        return contarPendientes(salidas.getValue());
    }

    private int contarPendientes(List<CheckinGuest> lista) {
        if (lista == null) return 0;
        int n = 0;
        for (CheckinGuest g : lista) if (!g.isRegistrado()) n++;
        return n;
    }

    @Override
    protected void onCleared() {
        executor.shutdown();
        super.onCleared();
    }
}
