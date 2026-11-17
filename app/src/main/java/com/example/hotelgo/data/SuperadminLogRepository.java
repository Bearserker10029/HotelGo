package com.example.hotelgo.data;

import com.example.hotelgo.model.SuperadminLog;
import com.example.hotelgo.superadmin.ChipFilter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class SuperadminLogRepository {

    public static final String CATEGORY_LOGIN = "LOGIN";
    public static final String CATEGORY_CHANGES = "CHANGES";
    public static final String CATEGORY_ERRORS = "ERRORS";

    private static final List<SuperadminLog> logs = Arrays.asList(
            new SuperadminLog(1, "Carmen Solís", "Hace 5 min", "Inicio de sesión exitoso", SuperadminLog.TYPE_SUCCESS,
                    "El administrador del hotel Kuntur Wasi Boutique inició sesión desde la app móvil.",
                    "27 Sep 2026 - 10:42 (PET)", "Autenticación"),
            new SuperadminLog(2, "Rodrigo Huamán", "Hace 22 min", "Actualizó tarifa Suite Deluxe", SuperadminLog.TYPE_WARNING,
                    "La tarifa por noche de la Suite Deluxe cambió de S/ 420.00 a S/ 450.00.",
                    "27 Sep 2026 - 10:25 (PET)", "Gestión de habitaciones"),
            new SuperadminLog(3, "Superadmin", "Hace 45 min", "Registró el hotel Sunrise Lima", SuperadminLog.TYPE_SYSTEM,
                    "Se registró el hotel Sunrise Lima y se le asignó un administrador pendiente de activación.",
                    "27 Sep 2026 - 10:02 (PET)", "Gestión de hoteles"),
            new SuperadminLog(4, "Sistema", "Hace 1h", "Error de conexión API pagos", SuperadminLog.TYPE_ERROR,
                    "El sistema no pudo establecer conexión con la pasarela de pagos al intentar procesar la reserva #4822. Timeout superado (3000ms).",
                    "27 Sep 2026 - 09:47 (PET)", "Payment Gateway API"),
            new SuperadminLog(5, "Carlos Quispe", "Hace 2h", "Inicio de sesión exitoso", SuperadminLog.TYPE_SUCCESS,
                    "El taxista inició sesión en la app móvil tras ser habilitado desde la web de gestión de taxistas.",
                    "27 Sep 2026 - 08:51 (PET)", "Autenticación"),
            new SuperadminLog(6, "Lucía Fernández", "Hace 3h", "Modificó reserva #4821", SuperadminLog.TYPE_WARNING,
                    "La cliente cambió las fechas de su reserva #4821 del 02–05 Oct al 03–06 Oct.",
                    "27 Sep 2026 - 07:30 (PET)", "Reservas"),
            new SuperadminLog(7, "Jorge Paredes", "Hace 4h", "Inicio de sesión exitoso", SuperadminLog.TYPE_SUCCESS,
                    "El administrador del hotel Libertador Lago Titicaca inició sesión desde la app móvil.",
                    "27 Sep 2026 - 06:12 (PET)", "Autenticación"),
            new SuperadminLog(8, "Sistema", "Hace 5h", "Fallo al enviar notificaciones", SuperadminLog.TYPE_ERROR,
                    "El servicio de notificaciones no respondió al enviar 14 avisos de check-in. Se reintentará automáticamente.",
                    "27 Sep 2026 - 05:40 (PET)", "Notification Service"),
            new SuperadminLog(9, "Superadmin", "Hace 6h", "Suspendió el hotel Inkaterra Selva", SuperadminLog.TYPE_SYSTEM,
                    "El hotel Inkaterra Selva fue suspendido por incumplir el mínimo de fotos requerido.",
                    "27 Sep 2026 - 04:55 (PET)", "Gestión de hoteles"),
            new SuperadminLog(10, "Rosa Huamán", "Hace 7h", "Actualizó su vehículo", SuperadminLog.TYPE_WARNING,
                    "La taxista cambió los datos de su vehículo: Kia Rio Rojo, placa A7K-903.",
                    "27 Sep 2026 - 03:30 (PET)", "Perfil de taxista")
    );

    /** Lab 6: logs leídos de Firestore (acciones reales del superadmin), más recientes primero. */
    private static List<SuperadminLog> remoteLogs = new ArrayList<>();

    public static synchronized void setRemoteLogs(List<SuperadminLog> nuevos) {
        remoteLogs = new ArrayList<>(nuevos);
    }

    private static synchronized List<SuperadminLog> allLogs() {
        List<SuperadminLog> all = new ArrayList<>(remoteLogs);
        all.addAll(logs);
        return all;
    }

    public static List<SuperadminLog> getLogs() {
        return allLogs();
    }

    /**
     * Filtro de logs. Categorías de los chips: LOGIN (inicios de sesión), CHANGES (cambios hechos
     * por usuarios o el sistema) y ERRORS; null = todos. El texto busca en usuario y acción.
     */
    public static List<SuperadminLog> filter(String query, String category) {
        String q = ChipFilter.normalize(query);
        List<SuperadminLog> result = new ArrayList<>();
        for (SuperadminLog log : allLogs()) {
            if (inCategory(log, category) && ChipFilter.matches(q, log.getUserName(), log.getAction())) {
                result.add(log);
            }
        }
        return result;
    }

    private static boolean inCategory(SuperadminLog log, String category) {
        if (category == null) return true;
        boolean isLogin = ChipFilter.normalize(log.getAction()).contains("inicio de sesion");
        switch (category) {
            case CATEGORY_LOGIN: return isLogin;
            case CATEGORY_ERRORS: return SuperadminLog.TYPE_ERROR.equals(log.getType());
            case CATEGORY_CHANGES: return !isLogin && !SuperadminLog.TYPE_ERROR.equals(log.getType());
            default: return true;
        }
    }

    public static SuperadminLog findById(int id) {
        for (SuperadminLog log : allLogs()) {
            if (log.getId() == id) return log;
        }
        return logs.get(0);
    }
}
