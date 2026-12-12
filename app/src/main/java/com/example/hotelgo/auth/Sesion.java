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
        detenerListeners(); // antes del signOut: sin sesión Firestore rechaza estas lecturas
        PushRegistrar.quitar(activity, () -> AuthUI.getInstance()
                .signOut(activity)
                .addOnCompleteListener(task -> {
                    Log.d("msg-test", "logout exitoso");
                    limpiarDatosDeLaCuenta();
                    LoginActivity.open(activity);
                    activity.finish();
                }));
    }

    /**
     * Nada de lo que quedó en memoria o con listeners activos debe seguir ahí para la próxima cuenta que
     * entre en este celular. Antes, por ejemplo, las reservas, tarjetas, direcciones y notificaciones del
     * cliente que acababa de salir seguían en memoria (los repositorios solo cargan una vez por proceso) y
     * se mezclaban con las de la cuenta nueva hasta reiniciar la app.
     */
    public static void detenerListeners() {
        com.example.hotelgo.data.HotelServiceRepository.detener();
        com.example.hotelgo.data.HotelPhotoRepository.detener();
        com.example.hotelgo.data.NearbyPlaceRepository.detener();
        com.example.hotelgo.data.ReviewRepository.detener();
    }

    private static void limpiarDatosDeLaCuenta() {
        com.example.hotelgo.data.ReservationRepository.reset();
        com.example.hotelgo.data.PaymentRepository.reset();
        com.example.hotelgo.data.NotificationRepository.reset();
        com.example.hotelgo.data.AddressRepository.reset();
        com.example.hotelgo.data.CheckoutChargeRepository.reset();
    }
}
