package com.example.hotelgo.admin.viewmodel;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.example.hotelgo.model.ActivityItem;

import java.util.Arrays;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Dashboard del admin: métricas y actividad reciente.
 * La "carga" de datos estáticos se ejecuta en un hilo de fondo
 * (ExecutorService) y se publica al hilo principal vía LiveData.
 */
public class AdminDashboardViewModel extends ViewModel {

    public static class DashboardStats {
        public final String ocupacion;
        public final String ingresosHoy;
        public final int checkinsHoy;
        public final int checkoutsHoy;

        public DashboardStats(String ocupacion, String ingresosHoy, int checkinsHoy, int checkoutsHoy) {
            this.ocupacion = ocupacion;
            this.ingresosHoy = ingresosHoy;
            this.checkinsHoy = checkinsHoy;
            this.checkoutsHoy = checkoutsHoy;
        }
    }

    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    private final MutableLiveData<Boolean> loading = new MutableLiveData<>(false);
    private final MutableLiveData<DashboardStats> stats = new MutableLiveData<>();
    private final MutableLiveData<List<ActivityItem>> actividades = new MutableLiveData<>();

    public LiveData<Boolean> getLoading() { return loading; }
    public LiveData<DashboardStats> getStats() { return stats; }
    public LiveData<List<ActivityItem>> getActividades() { return actividades; }

    public AdminDashboardViewModel() {
        cargarDatos();
    }

    /** Simula una consulta al servidor en segundo plano. */
    public void cargarDatos() {
        if (Boolean.TRUE.equals(loading.getValue())) return;
        loading.setValue(true);

        executor.execute(() -> {
            try {
                Thread.sleep(600); // latencia simulada de red / base de datos
            } catch (InterruptedException ignored) {
                Thread.currentThread().interrupt();
            }

            DashboardStats datos = new DashboardStats("78%", "S/ 4,280", 5, 3);

            List<ActivityItem> lista = Arrays.asList(
                    new ActivityItem(ActivityItem.TIPO_RESERVA, "Nueva reserva",
                            "María Gutiérrez, Suite Imperial, Oct 22-25", "Hace 5 min"),
                    new ActivityItem(ActivityItem.TIPO_CHECKIN, "Check-in",
                            "Jorge Mendoza, Hab. 204", "Hace 1h"),
                    new ActivityItem(ActivityItem.TIPO_CANCEL, "Cancelación",
                            "Ana Torres, Hab. 108", "Hace 3h"),
                    new ActivityItem(ActivityItem.TIPO_RESERVA, "Nueva reserva",
                            "Carlos Flores, Doble Superior, Nov 10-13", "Hace 4h"),
                    new ActivityItem(ActivityItem.TIPO_CHECKIN, "Check-out",
                            "Roberto Díaz, Hab. 103", "Hace 6h")
            );

            stats.postValue(datos);
            actividades.postValue(lista);
            loading.postValue(false);
        });
    }

    @Override
    protected void onCleared() {
        executor.shutdown();
        super.onCleared();
    }
}
