package com.example.hotelgo.admin.viewmodel;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.example.hotelgo.admin.AdminStats;
import com.example.hotelgo.data.AdminHotelRepository;
import com.example.hotelgo.data.BookingRepository;
import com.example.hotelgo.data.CheckoutChargeRepository;
import com.example.hotelgo.data.DashboardRepository;
import com.example.hotelgo.data.ReviewRepository;
import com.example.hotelgo.data.RoomRepository;
import com.example.hotelgo.model.ActivityItem;
import com.example.hotelgo.model.Booking;
import com.example.hotelgo.model.PendingCheckout;
import com.example.hotelgo.model.Room;

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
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

            RoomRepository.refreshOccupancy(); // por si cambió el día desde la última vez
            List<Room> rooms = RoomRepository.getAdminRooms();
            List<Booking> bookings = BookingRepository.getAll();
            LocalDate today = LocalDate.now();

            int occupiedToday = 0;
            for (Room room : rooms) if ("occupied".equals(room.getEstadoEfectivo())) occupiedToday++;
            double occupancyPct = rooms.isEmpty() ? 0 : Math.min(100, occupiedToday * 100.0 / rooms.size());

            double incomeToday = 0;
            int checkinsHoy = 0;
            int checkoutsHoy = 0;
            for (Booking b : bookings) {
                boolean cuenta = BookingRepository.CONFIRMED.equals(b.getEstado())
                        || BookingRepository.COMPLETED.equals(b.getEstado());
                if (!cuenta) continue;
                LocalDate in = parseIso(b.getFechaCheckinIso());
                LocalDate out = parseIso(b.getFechaCheckoutIso());
                if (today.equals(in)) {
                    incomeToday += b.getTotal();
                    checkinsHoy++;
                }
                if (today.equals(out)) checkoutsHoy++;
            }

            DashboardStats datos = new DashboardStats(String.format(Locale.US, "%.0f%%", occupancyPct),
                    String.format(Locale.US, "S/ %,.2f", incomeToday), checkinsHoy, checkoutsHoy);

            List<ActivityItem> lista = DashboardRepository.getRecentActivity();

            // Habitaciones OCUPADAS hoy por tipo (antes era el inventario total: un hotel lleno y uno vacío
            // se veían exactamente igual en este gráfico).
            Map<String, Integer> porTipo = new LinkedHashMap<>();
            for (String tipo : RoomRepository.ADMIN_ROOM_TYPES) porTipo.put(tipo, 0);
            for (Room room : rooms) {
                if (!"occupied".equals(room.getEstadoEfectivo())) continue;
                Integer n = porTipo.get(room.getTipo());
                porTipo.put(room.getTipo(), n == null ? 1 : n + 1);
            }

            // Ingresos reales de los últimos 6 meses (antes siempre vacío)
            int hotelId = AdminHotelRepository.getHotelId();
            List<AdminStats.Month> meses = AdminStats.compute(bookings, rooms.size(),
                    hotelId != 0 ? ReviewRepository.getReviews(hotelId) : new ArrayList<>(), YearMonth.now(), 6);
            List<Float> ingresos = new ArrayList<>();
            for (AdminStats.Month mes : meses) ingresos.add((float) mes.income);

            stats.postValue(datos);
            actividades.postValue(lista);
            alertasCheckout.postValue(CheckoutChargeRepository.getAppAlerts());
            ocupacionPorTipo.postValue(porTipo);
            ingresosPorMes.postValue(ingresos);
            loading.postValue(false);
        });
    }

    private static LocalDate parseIso(String iso) {
        if (iso == null) return null;
        try {
            return LocalDate.parse(iso);
        } catch (DateTimeParseException e) {
            return null;
        }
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