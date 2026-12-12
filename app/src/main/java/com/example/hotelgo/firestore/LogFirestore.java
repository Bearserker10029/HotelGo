package com.example.hotelgo.firestore;

import android.util.Log;

import com.example.hotelgo.model.SuperadminLog;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import com.google.firebase.firestore.QuerySnapshot;
import com.google.firebase.firestore.Source;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;

/**
 * Colección "logs": cada acción de CUALQUIER rol (superadmin, admin de hotel, cliente y taxista) se agrega con
 * add() (id autogenerado) y la pestaña Logs del superadmin los lee con get() ordenados por fecha, del más
 * reciente al más antiguo. Todas las horas se muestran en hora de Perú (America/Lima).
 */
public final class LogFirestore {

    private static final String TAG = "msg-test";
    public static final String COLECCION = "logs";
    public static final String ZONA_PERU = "America/Lima";
    /** Los logs de Firestore usan ids locales desde aquí para no chocar con los de ejemplo (1-10). */
    public static final int FIRST_LOCAL_ID = 1000;

    public interface OnLogs {
        void onResultado(List<SuperadminLog> logs);
    }

    private LogFirestore() {
    }

    /** Acción del superadmin (compatibilidad con las pantallas que ya registraban logs). */
    public static void agregar(String accion, String tipo, String descripcion, String modulo) {
        delUsuarioActual(CuentaFirestore.ROL_SUPERADMIN, accion, tipo, descripcion, modulo);
    }

    /** Registra una acción de {@code rol} usando el nombre (o correo) de la cuenta que tiene la sesión abierta. */
    public static void delUsuarioActual(String rol, String accion, String tipo, String descripcion, String modulo) {
        registrar(rol, nombreActual(rol), accion, tipo, descripcion, modulo);
    }

    /** Acción normal de un rol (evento exitoso, punto verde). */
    public static void evento(String rol, String accion, String descripcion, String modulo) {
        delUsuarioActual(rol, accion, SuperadminLog.TYPE_SUCCESS, descripcion, modulo);
    }

    public static void registrar(String rol, String usuario, String accion, String tipo, String descripcion,
                                 String modulo) {
        LogDto log = new LogDto();
        log.setUsuario(usuario);
        log.setRol(rol);
        log.setAccion(accion);
        log.setTipo(tipo);
        log.setDescripcion(descripcion);
        log.setModulo(modulo);
        log.setCreadoEn(System.currentTimeMillis());
        FirebaseUser actual = FirebaseAuth.getInstance().getCurrentUser();
        log.setUid(actual != null ? actual.getUid() : null);

        FirebaseFirestore.getInstance().collection(COLECCION)
                .add(log)
                .addOnSuccessListener(ref -> Log.d(TAG, "Log guardado con id " + ref.getId() + ": " + accion))
                .addOnFailureListener(e -> Log.e(TAG, "No se pudo guardar el log", e));
    }

    private static String nombreActual(String rol) {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user != null) {
            String nombre = user.getDisplayName();
            if (nombre != null && !nombre.trim().isEmpty()) return nombre.trim();
            if (user.getEmail() != null && !user.getEmail().isEmpty()) return user.getEmail();
        }
        return CuentaFirestore.ROL_SUPERADMIN.equals(rol) ? "Superadmin" : "Usuario";
    }

    /** Solo se leen los logs más recientes: traer toda la colección hacía lenta la pantalla. */
    public static final int LIMITE = 100;

    /**
     * Lee los últimos {@link #LIMITE} logs (más recientes primero). Primero responde con la caché local de
     * Firestore, que es inmediata, y después con el servidor; por eso {@code onLogs} puede llamarse dos veces.
     */
    public static void obtener(OnLogs onLogs) {
        Query consulta = FirebaseFirestore.getInstance().collection(COLECCION)
                .orderBy("creadoEn", Query.Direction.DESCENDING)
                .limit(LIMITE);
        consulta.get(Source.CACHE).addOnSuccessListener(r -> {
            if (!r.isEmpty()) onLogs.onResultado(convertir(r));
        });
        consulta.get(Source.SERVER).addOnCompleteListener(task -> {
            if (task.isSuccessful()) {
                List<SuperadminLog> logs = convertir(task.getResult());
                Log.d(TAG, logs.size() + " logs leídos de Firestore");
                onLogs.onResultado(logs);
            } else {
                Log.d(TAG, "Error getting documents: ", task.getException());
            }
        });
    }

    private static List<SuperadminLog> convertir(QuerySnapshot result) {
        List<SuperadminLog> logs = new ArrayList<>();
        int localId = FIRST_LOCAL_ID;
        for (QueryDocumentSnapshot document : result) {
            LogDto dto = document.toObject(LogDto.class);
            logs.add(new SuperadminLog(localId++, dto.getUsuario(), horaPeru(dto.getCreadoEn()),
                    dto.getAccion(), dto.getTipo(), dto.getDescripcion(),
                    fecha(dto.getCreadoEn()), dto.getModulo(), dto.getRol()));
        }
        return logs;
    }

    /** Hora corta en Perú para la lista: "17 nov, 14:32". */
    static String horaPeru(long millis) {
        return formato("dd MMM, HH:mm", millis);
    }

    /** Fecha completa en Perú para el detalle. */
    static String fecha(long millis) {
        return formato("dd MMM yyyy - HH:mm:ss '(hora de Perú)'", millis);
    }

    private static String formato(String patron, long millis) {
        SimpleDateFormat formato = new SimpleDateFormat(patron, new Locale("es", "PE"));
        formato.setTimeZone(TimeZone.getTimeZone(ZONA_PERU));
        return formato.format(new Date(millis));
    }
}
