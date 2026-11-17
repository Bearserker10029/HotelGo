package com.example.hotelgo.auth;

import android.app.Activity;
import android.util.Log;

import com.example.hotelgo.push.PushRegistrar;
import com.firebase.ui.auth.AuthUI;

/** Cierre de sesión común a los 4 roles (Clase 10, diapositiva 43). */
public final class Sesion {

    private Sesion() {
    }

    /**
     * AuthUI.signOut() cierra la sesión de Firebase y también la de Google en el dispositivo; así el próximo
     * ingreso vuelve a pedir la cuenta. Al terminar se abre el login limpiando la pila: Atrás ya no vuelve
     * a la pantalla del rol.
     */
    public static void cerrar(Activity activity) {
        // Primero se quita este celular de la cuenta (necesita la sesion aun abierta) para que no siga
        // recibiendo los avisos de quien acaba de salir; si falla, igual se cierra la sesion
        PushRegistrar.quitar(activity, () -> AuthUI.getInstance()
                .signOut(activity)
                .addOnCompleteListener(task -> {
                    Log.d("msg-test", "logout exitoso");
                    LoginActivity.open(activity);
                    activity.finish();
                }));
    }
}
