package com.example.hotelgo.push;

import android.app.Activity;
import android.app.Application;
import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

/**
 * Sabe si la app esta a la vista. Con la app abierta las pantallas ya se enteran de los cambios del viaje
 * (consultan cada 5 s y notifican ellas mismas), asi que el push solo se muestra con la app en segundo plano:
 * evita ver dos avisos del mismo evento.
 */
public final class AppForeground implements Application.ActivityLifecycleCallbacks {

    private static volatile int activitiesVisibles = 0;

    public static void register(Application app) {
        app.registerActivityLifecycleCallbacks(new AppForeground());
    }

    public static boolean isInForeground() {
        return activitiesVisibles > 0;
    }

    /** Para pruebas. */
    static void setVisibles(int n) {
        activitiesVisibles = n;
    }

    @Override
    public void onActivityStarted(@NonNull Activity activity) {
        activitiesVisibles++;
    }

    @Override
    public void onActivityStopped(@NonNull Activity activity) {
        activitiesVisibles = Math.max(0, activitiesVisibles - 1);
    }

    @Override public void onActivityCreated(@NonNull Activity a, @Nullable Bundle b) { }
    @Override public void onActivityResumed(@NonNull Activity a) { }
    @Override public void onActivityPaused(@NonNull Activity a) { }
    @Override public void onActivitySaveInstanceState(@NonNull Activity a, @NonNull Bundle b) { }
    @Override public void onActivityDestroyed(@NonNull Activity a) { }
}
