package com.example.hotelgo.network;

import androidx.annotation.Nullable;

/** Entrega el ID token de Firebase del usuario con sesion. Se llama desde hilos de red, nunca desde el hilo principal. */
public interface TokenProvider {

    /**
     * @param forzarRefresco true para pedir un token nuevo a Firebase (se usa tras un 401)
     * @return el token, o null si no hay sesion o no se pudo obtener
     */
    @Nullable
    String obtener(boolean forzarRefresco);
}
