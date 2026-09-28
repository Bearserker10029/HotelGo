package com.example.hotelgo.admin.viewmodel;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.example.hotelgo.data.CheckinRepository;
import com.example.hotelgo.model.CheckinGuest;

import java.util.ArrayList;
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

            List<CheckinGuest> listaLlegadas = CheckinRepository.getArrivals();

            // Las salidas salen de los checkouts pendientes de cobro
            List<CheckinGuest> listaSalidas = CheckinRepository.getDepartures();

            llegadas.postValue(listaLlegadas);
            salidas.postValue(listaSalidas);
        });
    }

    /** Registra el check-in de una llegada. Las salidas se cierran desde la pantalla de cobro. */
    public void confirmar(int id) {
        executor.execute(() -> {
            CheckinRepository.registerArrival(id);
            llegadas.postValue(CheckinRepository.getArrivals());
        });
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
