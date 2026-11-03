package com.example.hotelgo.admin.viewmodel;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.example.hotelgo.data.CheckoutChargeRepository;
import com.example.hotelgo.data.DashboardRepository;
import com.example.hotelgo.data.RoomRepository;
import com.example.hotelgo.model.ActivityItem;
import com.example.hotelgo.model.PendingCheckout;
import com.example.hotelgo.model.Room;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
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
    private final MutableLiveData<List<PendingCheckout>> alertasCheckout = new MutableLiveData<>();
    private final MutableLiveData<Map<String, Integer>> ocupacionPorTipo = new MutableLiveData<>();
    private final MutableLiveData<List<Float>> ingresosPorMes = new MutableLiveData<>();

    // FIX: sobreviven a los cambios de pestaña (scope de activity) para no repetir las animaciones
    private boolean barChartAnimated = false;
    private boolean lineChartAnimated = false;

    public LiveData<Boolean> getLoading() { return loading; }
    public LiveData<DashboardStats> getStats() { return stats; }
    public LiveData<List<ActivityItem>> getActividades() { return actividades; }

    /** Checkouts hechos por clientes desde la app que esperan el cobro del admin. */
    public LiveData<List<PendingCheckout>> getAlertasCheckout() { return alertasCheckout; }

    /** Habitaciones del inventario admin agrupadas por tipo (para el BarChart de ocupación). */
    public LiveData<Map<String, Integer>> getOcupacionPorTipo() { return ocupacionPorTipo; }

    /** Ingresos mock de los últimos 6 meses (Ene..Jun) para el LineChart. */
    public LiveData<List<Float>> getIngresosPorMes() { return ingresosPorMes; }

    public boolean isBarChartAnimated() { return barChartAnimated; }
    public void setBarChartAnimated(boolean animated) { this.barChartAnimated = animated; }
    public boolean isLineChartAnimated() { return lineChartAnimated; }
    public void setLineChartAnimated(boolean animated) { this.lineChartAnimated = animated; }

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

            List<ActivityItem> lista = DashboardRepository.getRecentActivity();

            Map<String, Integer> porTipo = new LinkedHashMap<>();
            for (String tipo : RoomRepository.ADMIN_ROOM_TYPES) porTipo.put(tipo, 0);
            for (Room room : RoomRepository.getAdminRooms()) {
                Integer n = porTipo.get(room.getTipo());
                porTipo.put(room.getTipo(), n == null ? 1 : n + 1);
            }

            List<Float> ingresos = new ArrayList<>();
            float[] mock = {3240f, 3680f, 4150f, 3890f, 4420f, 4280f};
            for (float m : mock) ingresos.add(m);

            stats.postValue(datos);
            actividades.postValue(lista);
            alertasCheckout.postValue(CheckoutChargeRepository.getAppAlerts());
            ocupacionPorTipo.postValue(porTipo);
            ingresosPorMes.postValue(ingresos);
            loading.postValue(false);
        });
    }

    /** Lab 6: el listener de Firestore llamó; se vuelve a publicar la lista de alertas (hilo principal). */
    public void publicarAlertas() {
        alertasCheckout.setValue(CheckoutChargeRepository.getAppAlerts());
    }

    @Override
    protected void onCleared() {
        executor.shutdown();
        super.onCleared();
    }
}