package com.example.hotelgo.auth;

import android.app.Activity;
import android.util.Log;
import android.widget.Toast;

import com.example.hotelgo.firestore.CuentaDto;
import com.example.hotelgo.firestore.CuentaFirestore;
import com.example.hotelgo.firestore.UsuarioDto;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

/**
 * Segunda capa de seguridad para las Activities de rol (Cliente, Admin, Taxista, Superadmin): aunque ya
 * quedaron con android:exported="false", esto no basta por sí solo (alguien podría volver a exportarlas, o
 * un fragment podría navegar a una de ellas sin pasar por LoginActivity). El límite real de los datos lo
 * imponen las reglas de Firestore (cada colección exige sesión, rol y dueño); este guard es solo para que la
 * interfaz no quede abierta mostrando pantallas a las que la cuenta ya no tiene derecho.
 *
 * No bloquea el primer dibujo de la pantalla (las lecturas reales de datos fallarán igual por las reglas si
 * la cuenta no es válida); si la cuenta no tiene sesión, no existe, cambió de rol, fue suspendida o -en el
 * caso de un administrador- el superadmin lo eliminó o suspendió, expulsa a LoginActivity.
 */
public final class SessionGuard {

    private static final String TAG = "SessionGuard";

    private SessionGuard() {
    }

    public static void verificar(Activity activity, String rolEsperado) {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) {
            expulsar(activity, null);
            return;
        }
        CuentaFirestore.obtener(user.getUid(), new CuentaFirestore.OnCuenta() {
            @Override
            public void onResultado(CuentaDto cuenta) {
                if (activity.isFinishing() || activity.isDestroyed()) return;
                if (cuenta == null || !rolEsperado.equals(cuenta.getRol())) {
                    expulsar(activity, "Tu cuenta no tiene acceso a esta sección.");
                } else if (!cuenta.estaActiva()) {
                    expulsar(activity, "Tu cuenta está suspendida. Comunícate con el superadministrador.");
                } else if (CuentaFirestore.ROL_ADMIN.equals(rolEsperado)) {
                    revisarAdminVigente(activity, cuenta.getUsuarioId());
                }
            }

            @Override
            public void onError(Exception e) {
                // Un error de red no expulsa: las reglas de Firestore son el límite real sobre los datos.
                Log.w(TAG, "No se pudo verificar la cuenta/rol de " + rolEsperado, e);
            }
        });
    }

    private static void revisarAdminVigente(Activity activity, int usuarioId) {
        CuentaFirestore.obtenerAdmin(usuarioId, new CuentaFirestore.OnAdmin() {
            @Override
            public void onResultado(UsuarioDto admin) {
                if (activity.isFinishing() || activity.isDestroyed()) return;
                if (admin == null) {
                    expulsar(activity, "Tu cuenta de administrador fue eliminada por el superadministrador.");
                } else if (!admin.isActivo()) {
                    expulsar(activity, "Tu cuenta de administrador está suspendida. Comunícate con el "
                            + "superadministrador.");
                }
            }

            @Override
            public void onError(Exception e) {
                Log.w(TAG, "No se pudo verificar el administrador vinculado", e);
            }
        });
    }

    private static void expulsar(Activity activity, String mensaje) {
        if (mensaje != null) Toast.makeText(activity, mensaje, Toast.LENGTH_LONG).show();
        LoginActivity.open(activity);
        activity.finish();
    }
}
