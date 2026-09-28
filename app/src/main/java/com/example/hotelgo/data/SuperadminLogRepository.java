package com.example.hotelgo.data;

import com.example.hotelgo.model.SuperadminLog;
import java.util.Arrays;
import java.util.List;

public class SuperadminLogRepository {

    private static final List<SuperadminLog> logs = Arrays.asList(
            new SuperadminLog(1, "Carmen Solís", "Hace 5 min", "Inicio de sesión exitoso", SuperadminLog.TYPE_SUCCESS),
            new SuperadminLog(2, "Rodrigo Huamán", "Hace 22 min", "Actualizó tarifa Suite Deluxe", SuperadminLog.TYPE_WARNING),
            new SuperadminLog(3, "Superadmin", "Hace 45 min", "Registró el hotel Sunrise Lima", SuperadminLog.TYPE_SYSTEM),
            new SuperadminLog(4, "Sistema", "Hace 1h", "Error de conexión API pagos", SuperadminLog.TYPE_ERROR),
            new SuperadminLog(5, "Carlos Quispe", "Hace 2h", "Inicio de sesión exitoso", SuperadminLog.TYPE_SUCCESS),
            new SuperadminLog(6, "Lucía Fernández", "Hace 3h", "Modificó reserva #4821", SuperadminLog.TYPE_WARNING)
    );

    public static List<SuperadminLog> getLogs() {
        return logs;
    }
}