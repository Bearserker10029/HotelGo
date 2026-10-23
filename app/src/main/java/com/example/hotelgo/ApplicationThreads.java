package com.example.hotelgo;

import android.app.Application;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Pool de hilos creado una sola vez para toda la app (Room no permite consultas en el UI Thread). */
public class ApplicationThreads extends Application {
    public ExecutorService executorService = Executors.newFixedThreadPool(4);
}
