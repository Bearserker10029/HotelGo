package com.example.hotelgo.network;

import androidx.annotation.Nullable;

import com.google.android.gms.tasks.Tasks;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.GetTokenResult;

import java.util.concurrent.TimeUnit;

/** TokenProvider real: ID token de la sesion actual de Firebase Authentication. */
public class FirebaseTokenProvider implements TokenProvider {

    private static final long TIMEOUT_SEGUNDOS = 10;

    @Nullable
    @Override
    public String obtener(boolean forzarRefresco) {
        FirebaseUser usuario = FirebaseAuth.getInstance().getCurrentUser();
        if (usuario == null) {
            return null;
        }
        try {
            // Tasks.await bloquea: solo es valido en hilos de fondo (OkHttp ya corre en uno)
            GetTokenResult resultado = Tasks.await(usuario.getIdToken(forzarRefresco), TIMEOUT_SEGUNDOS, TimeUnit.SECONDS);
            return resultado.getToken();
        } catch (Exception e) {
            return null;
        }
    }
}
