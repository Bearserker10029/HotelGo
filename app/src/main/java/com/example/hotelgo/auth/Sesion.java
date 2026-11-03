package com.example.hotelgo.auth;

import android.app.Activity;
import android.util.Log;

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
        AuthUI.getInstance()
                .signOut(activity)
                .addOnCompleteListener(task -> {
                    Log.d("msg-test", "logout exitoso");
                    LoginActivity.open(activity);
                    activity.finish();
                });
    }
}
