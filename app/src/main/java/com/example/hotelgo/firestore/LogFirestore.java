package com.example.hotelgo.firestore;

import android.util.Log;

import com.example.hotelgo.model.SuperadminLog;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;

/**
 * Colección "logs" del superadmin: cada acción se agrega con add() (id autogenerado) y la pestaña Logs los lee
 * con get() ordenados por fecha, del más reciente al más antiguo (orderBy, diapositiva 51).
 */
public final class LogFirestore {

    private static final String TAG = "msg-test";
    public static final String COLECCION = "logs";
    /** Los logs de Firestore usan ids locales desde aquí para no chocar con los de ejemplo (1-10). */
    public static final int FIRST_LOCAL_ID = 1000;

    public interface OnLogs {
        void onResultado(List<SuperadminLog> logs);
    }

    private LogFirestore() {
    }

    public static void agregar(String accion, String tipo, String descripcion, String modulo) {
        LogDto log = new LogDto();
        log.setUsuario("Superadmin");
        log.setAccion(accion);
        log.setTipo(tipo);
        log.setDescripcion(descripcion);
        log.setModulo(modulo);
        log.setCreadoEn(System.currentTimeMillis());

        FirebaseFirestore.getInstance().collection(COLECCION)
                .add(log)
                .addOnSuccessListener(ref -> Log.d(TAG, "Log guardado con id " + ref.getId() + ": " + accion))
                .addOnFailureListener(e -> Log.e(TAG, "No se pudo guardar el log", e));
    }

    /** get() de la colección ordenada por creadoEn descendente, convertida al modelo que usa la lista. */
    public static void obtener(OnLogs onLogs) {
        FirebaseFirestore.getInstance().collection(COLECCION)
                .orderBy("creadoEn", Query.Direction.DESCENDING)
                .get()
                .addOnCompleteListener(task -> {
                    List<SuperadminLog> logs = new ArrayList<>();
                    if (task.isSuccessful()) {
                        int localId = FIRST_LOCAL_ID;
                        for (QueryDocumentSnapshot document : task.getResult()) {
                            LogDto dto = document.toObject(LogDto.class);
                            logs.add(new SuperadminLog(localId++, dto.getUsuario(), tiempoRelativo(dto.getCreadoEn()),
                                    dto.getAccion(), dto.getTipo(), dto.getDescripcion(),
                                    fecha(dto.getCreadoEn()), dto.getModulo()));
                        }
                        Log.d(TAG, logs.size() + " logs leídos de Firestore");
                    } else {
                        Log.d(TAG, "Error getting documents: ", task.getException());
                    }
                    onLogs.onResultado(logs);
                });
    }

    private static String tiempoRelativo(long millis) {
        long minutos = (System.currentTimeMillis() - millis) / 60_000;
        if (minutos < 1) return "Ahora";
        if (minutos < 60) return "Hace " + minutos + " min";
        if (minutos < 24 * 60) return "Hace " + (minutos / 60) + "h";
        return "Hace " + (minutos / (24 * 60)) + " días";
    }

    private static String fecha(long millis) {
        SimpleDateFormat formato = new SimpleDateFormat("dd MMM yyyy - HH:mm '(PET)'", new Locale("es", "PE"));
        formato.setTimeZone(TimeZone.getTimeZone("America/Lima"));
        return formato.format(new Date(millis));
    }
}
