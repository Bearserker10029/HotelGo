package com.example.hotelgo.network;

import androidx.annotation.NonNull;

import java.io.IOException;

import okhttp3.Interceptor;
import okhttp3.Request;
import okhttp3.Response;

/**
 * Agrega {@code Authorization: Bearer <ID token de Firebase>} a cada llamada. Si el servidor responde 401
 * (token vencido o revocado) pide un token nuevo y reintenta una sola vez.
 */
public class AuthInterceptor implements Interceptor {

    private final TokenProvider tokens;

    public AuthInterceptor(TokenProvider tokens) {
        this.tokens = tokens;
    }

    @NonNull
    @Override
    public Response intercept(@NonNull Chain chain) throws IOException {
        Request original = chain.request();
        String token = tokens.obtener(false);
        Response respuesta = chain.proceed(conToken(original, token));

        if (respuesta.code() == 401 && token != null) {
            respuesta.close();
            String nuevo = tokens.obtener(true);
            return chain.proceed(conToken(original, nuevo != null ? nuevo : token));
        }
        return respuesta;
    }

    private static Request conToken(Request request, String token) {
        if (token == null || token.isEmpty()) {
            return request;
        }
        return request.newBuilder().header("Authorization", "Bearer " + token).build();
    }
}
