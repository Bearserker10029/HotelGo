package com.example.hotelgo.auth;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.util.Log;

import androidx.annotation.NonNull;

import com.google.firebase.FirebaseApp;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthUserCollisionException;

import java.security.SecureRandom;

/**
 * Alta de la cuenta de un administrador de hotel con una contraseña temporal. El superadmin la crea en una
 * instancia SECUNDARIA de Firebase Auth: así su propia sesión no se cierra ni se reemplaza por la del admin.
 * La clave temporal se entrega por correo (ver {@link #intentCorreo}) con el aviso de cambiarla pronto; al
 * primer ingreso la app se lo vuelve a pedir (LoginActivity) hasta que la cambie.
 */
public final class AdminProvisioner {

    private static final String TAG = "msg-test";
    private static final String APP_SECUNDARIA = "aprovisionamiento";
    private static final String MAYUS = "ABCDEFGHJKLMNPQRSTUVWXYZ";
    private static final String MINUS = "abcdefghijkmnopqrstuvwxyz";
    private static final String DIGITOS = "23456789";
    private static final SecureRandom RANDOM = new SecureRandom();

    public interface Resultado {
        /** La cuenta de Firebase quedó creada con esa clave temporal. */
        void creada();

        /** Ese correo ya tenía cuenta en Firebase: no se le asignó clave temporal (entra con la suya). */
        void yaExistia();

        void error(Exception e);
    }

    private AdminProvisioner() {
    }

    /** 10 caracteres con mayúscula, minúscula y número (sin letras que se confundan: 0/O, 1/l/I). */
    public static String claveTemporal() {
        String todos = MAYUS + MINUS + DIGITOS;
        char[] clave = new char[10];
        clave[0] = MAYUS.charAt(RANDOM.nextInt(MAYUS.length()));
        clave[1] = MINUS.charAt(RANDOM.nextInt(MINUS.length()));
        clave[2] = DIGITOS.charAt(RANDOM.nextInt(DIGITOS.length()));
        for (int i = 3; i < clave.length; i++) clave[i] = todos.charAt(RANDOM.nextInt(todos.length()));
        for (int i = clave.length - 1; i > 0; i--) { // mezcla para que las 3 primeras no sean predecibles
            int j = RANDOM.nextInt(i + 1);
            char tmp = clave[i];
            clave[i] = clave[j];
            clave[j] = tmp;
        }
        return new String(clave);
    }

    public static void crearCuenta(Context context, String correo, String clave, @NonNull Resultado resultado) {
        FirebaseAuth auth;
        try {
            auth = FirebaseAuth.getInstance(appSecundaria(context));
        } catch (Exception e) {
            resultado.error(e);
            return;
        }
        auth.createUserWithEmailAndPassword(correo, clave).addOnCompleteListener(task -> {
            if (task.isSuccessful()) {
                auth.signOut(); // la sesión del admin no se queda abierta en este celular
                Log.d(TAG, "Cuenta de administrador creada para " + correo);
                resultado.creada();
            } else if (task.getException() instanceof FirebaseAuthUserCollisionException) {
                resultado.yaExistia();
            } else {
                Log.e(TAG, "No se pudo crear la cuenta del administrador", task.getException());
                resultado.error(task.getException());
            }
        });
    }

    private static FirebaseApp appSecundaria(Context context) {
        for (FirebaseApp app : FirebaseApp.getApps(context)) {
            if (APP_SECUNDARIA.equals(app.getName())) return app;
        }
        return FirebaseApp.initializeApp(context.getApplicationContext(),
                FirebaseApp.getInstance().getOptions(), APP_SECUNDARIA);
    }

    /** Correo listo para enviar al nuevo administrador: su cuenta, la clave temporal y el aviso de cambiarla. */
    public static Intent intentCorreo(String nombre, String correo, String clave, String hotel) {
        String cuerpo = "Hola " + nombre + ",\n\n"
                + "El superadministrador de HotelGo creó tu cuenta de administrador"
                + (hotel != null ? " para el hotel " + hotel : "") + ".\n\n"
                + "Usuario: " + correo + "\n"
                + "Contraseña temporal: " + clave + "\n\n"
                + "Ingresa a la app HotelGo con correo y contraseña. Te pediremos confirmar tu correo con un "
                + "enlace que te llegará al entrar.\n\n"
                + "IMPORTANTE: es una contraseña temporal. Cámbiala a la brevedad desde la app "
                + "(la app te lo pedirá al ingresar).\n\n"
                + "— Equipo HotelGo";
        return new Intent(Intent.ACTION_SENDTO)
                .setData(Uri.parse("mailto:"))
                .putExtra(Intent.EXTRA_EMAIL, new String[]{correo})
                .putExtra(Intent.EXTRA_SUBJECT, "Tu cuenta de administrador en HotelGo (contraseña temporal)")
                .putExtra(Intent.EXTRA_TEXT, cuerpo);
    }
}
