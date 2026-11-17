package com.example.hotelgo.network;

import com.example.hotelgo.BuildConfig;

import java.util.concurrent.TimeUnit;

import okhttp3.OkHttpClient;
import okhttp3.logging.HttpLoggingInterceptor;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

/** Punto unico de acceso a la API de gestion de taxistas (web). La URL sale de BuildConfig.TAXI_API_BASE_URL. */
public final class ApiClient {

    private static volatile TaxiApi instancia;

    private ApiClient() {
    }

    public static TaxiApi get() {
        if (instancia == null) {
            synchronized (ApiClient.class) {
                if (instancia == null) {
                    instancia = crear(BuildConfig.TAXI_API_BASE_URL, new FirebaseTokenProvider(), BuildConfig.DEBUG);
                }
            }
        }
        return instancia;
    }

    public static TaxiApi taxiApi() {
        return get();
    }

    /** Visible para pruebas: permite apuntar a un servidor falso y a un TokenProvider simulado. */
    static TaxiApi crear(String baseUrl, TokenProvider tokens, boolean registrarEnLog) {
        OkHttpClient.Builder http = new OkHttpClient.Builder()
                .connectTimeout(15, TimeUnit.SECONDS)
                .readTimeout(20, TimeUnit.SECONDS)
                .writeTimeout(20, TimeUnit.SECONDS)
                .addInterceptor(new AuthInterceptor(tokens));

        if (registrarEnLog) {
            HttpLoggingInterceptor log = new HttpLoggingInterceptor();
            log.setLevel(HttpLoggingInterceptor.Level.BASIC);
            log.redactHeader("Authorization");
            http.addInterceptor(log);
        }

        String url = baseUrl.endsWith("/") ? baseUrl : baseUrl + "/";
        return new Retrofit.Builder()
                .baseUrl(url)
                .client(http.build())
                .addConverterFactory(GsonConverterFactory.create())
                .build()
                .create(TaxiApi.class);
    }
}
