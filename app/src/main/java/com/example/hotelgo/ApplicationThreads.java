package com.example.hotelgo;

import android.app.Activity;
import android.app.Application;
import android.content.pm.ActivityInfo;
import android.os.Bundle;

import com.example.hotelgo.push.AppForeground;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Pool de hilos creado una sola vez para toda la app (Room no permite consultas en el UI Thread). */
public class ApplicationThreads extends Application {
    public ExecutorService executorService = Executors.newFixedThreadPool(4);

    @Override
    public void onCreate() {
        super.onCreate();
        permitirRotacionEnTablets();
        AppForeground.register(this); // el push solo se muestra con la app en segundo plano
        // App Check protege las llamadas a Gemini; el proveedor depende del tipo de build
        if (!com.google.firebase.FirebaseApp.getApps(this).isEmpty()) {
            com.example.hotelgo.ai.AppCheckInstaller.install();
            com.example.hotelgo.data.PrefsSync.install(this);
        }
    }

    /** El manifest fija vertical (así el celular no gira al abrir pantallas); las tablets (600dp o más) se liberan aquí. */
    private void permitirRotacionEnTablets() {
        registerActivityLifecycleCallbacks(new ActivityLifecycleCallbacks() {
            @Override public void onActivityCreated(Activity a, Bundle b) {
                if (a.getResources().getConfiguration().smallestScreenWidthDp >= 600) {
                    a.setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED);
                }
            }
            @Override public void onActivityStarted(Activity a) { }
            @Override public void onActivityResumed(Activity a) { }
            @Override public void onActivityPaused(Activity a) { }
            @Override public void onActivityStopped(Activity a) { }
            @Override public void onActivitySaveInstanceState(Activity a, Bundle b) { }
            @Override public void onActivityDestroyed(Activity a) { }
        });
    }
}
