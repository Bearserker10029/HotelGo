package com.example.hotelgo;

import android.app.Application;

import com.example.hotelgo.push.AppForeground;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Pool de hilos creado una sola vez para toda la app (Room no permite consultas en el UI Thread). */
public class ApplicationThreads extends Application {
    public ExecutorService executorService = Executors.newFixedThreadPool(4);

    @Override
    public void onCreate() {
        super.onCreate();
        AppForeground.register(this); // el push solo se muestra con la app en segundo plano
        // App Check protege las llamadas a Gemini; el proveedor depende del tipo de build
        if (!com.google.firebase.FirebaseApp.getApps(this).isEmpty()) {
            com.example.hotelgo.ai.AppCheckInstaller.install();
        }
    }
}
