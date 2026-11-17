package com.example.hotelgo.network.dto;

/** Cuerpo de POST /api/dispositivos: el token FCM de este celular. */
public class DispositivoRequest {
    public String fcmToken;
    public String plataforma = "ANDROID";

    public DispositivoRequest() {
    }

    public DispositivoRequest(String fcmToken) {
        this.fcmToken = fcmToken;
    }
}
