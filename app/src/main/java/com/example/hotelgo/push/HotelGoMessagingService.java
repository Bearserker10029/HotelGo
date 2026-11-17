package com.example.hotelgo.push;

import androidx.annotation.NonNull;

import com.google.firebase.messaging.FirebaseMessagingService;
import com.google.firebase.messaging.RemoteMessage;

/** Recibe los push de FCM (mensajes de datos enviados por la Lambda notificar-fcm). */
public class HotelGoMessagingService extends FirebaseMessagingService {

    @Override
    public void onNewToken(@NonNull String token) {
        // FCM rota el token de vez en cuando: se vuelve a asociar a la cuenta si hay sesion iniciada
        PushRegistrar.registrar(getApplicationContext(), token);
    }

    @Override
    public void onMessageReceived(@NonNull RemoteMessage message) {
        PushRouter.mostrar(getApplicationContext(), message.getData(), AppForeground.isInForeground());
    }
}
