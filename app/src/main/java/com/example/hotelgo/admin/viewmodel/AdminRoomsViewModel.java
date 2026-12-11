package com.example.hotelgo.admin.viewmodel;

import android.content.Context;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.example.hotelgo.data.RoomRepository;
import com.example.hotelgo.model.Room;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Habitaciones del admin: lista cargada en hilo de fondo (primero desde el
 * caché JSON local; si no existe, desde la data estática que además se guarda
 * en caché), con filtro por estado + búsqueda por número combinados vía MediatorLiveData.
 */
public class AdminRoomsViewModel extends ViewModel {

    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    private final MutableLiveData<List<Room>> rooms = new MutableLiveData<>(new ArrayList<>());
    private final MutableLiveData<String> estado = new MutableLiveData<>("all");
    private final MutableLiveData<String> query = new MutableLiveData<>("");

    private final MediatorLiveData<List<Room>> visibles = new MediatorLiveData<>();

    public AdminRoomsViewModel() {
        visibles.addSource(rooms, r -> recalcular());
        visibles.addSource(estado, e -> recalcular());
        visibles.addSource(query, q -> recalcular());
    }

    public LiveData<List<Room>> getVisibles() { return visibles; }

    public void setEstado(String nuevoEstado) { estado.setValue(nuevoEstado); }

    public void setQuery(String nuevaQuery) {
        query.setValue(nuevaQuery == null ? "" : nuevaQuery);
    }

    /** Simula la consulta de habitaciones al servidor en segundo plano. */
    public void cargarDatos(Context appContext) {
        executor.execute(() -> {
            try {
                Thread.sleep(700); // latencia simulada
            } catch (InterruptedException ignored) {
                Thread.currentThread().interrupt();
            }

            // Lab 5: el repositorio ya fue hidratado desde el caché local (idempotente: es un
            // respaldo por si esta pantalla se abre sin pasar por AdminActivity).
            // TODO(Lab6-Firebase) reemplazar por Firebase
            RoomRepository.initAdminRooms(appContext);
            rooms.postValue(RoomRepository.getAdminRooms());
        });
    }

    private void recalcular() {
        List<Room> base = rooms.getValue();
        if (base == null) return;

        String est = estado.getValue() == null ? "all" : estado.getValue();
        String q = query.getValue() == null ? "" : query.getValue().trim().toLowerCase(Locale.ROOT);

        List<Room> resultado = new ArrayList<>();
        for (Room r : base) {
            boolean pasaEstado = est.equals("all") || r.coincideConFiltro(est);
            boolean pasaQuery = q.isEmpty()
                    || contiene(r.getNumero(), q)
                    || contiene(r.getTipo(), q)
                    || contiene(r.getName(), q);
            if (pasaEstado && pasaQuery) resultado.add(r);
        }
        visibles.setValue(resultado);
    }

    private static boolean contiene(String valor, String query) {
        return valor != null && valor.toLowerCase(Locale.ROOT).contains(query);
    }

    @Override
    protected void onCleared() {
        executor.shutdown();
        super.onCleared();
    }
}
