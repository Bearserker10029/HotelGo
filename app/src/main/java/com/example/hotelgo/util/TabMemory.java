package com.example.hotelgo.util;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.viewpager2.widget.ViewPager2;

/** Recuerda la última pestaña vista de una pantalla con ViewPager2, como en Mis Reservas. */
public final class TabMemory {

    private TabMemory() {
    }

    /** Llamar después de poner el adapter: abre la pestaña guardada y guarda cada cambio. */
    public static void attach(ViewPager2 pager, String key) {
        SharedPreferences prefs = pager.getContext().getSharedPreferences("pestanas", Context.MODE_PRIVATE);
        pager.setCurrentItem(prefs.getInt(key, 0), false);
        pager.registerOnPageChangeCallback(new ViewPager2.OnPageChangeCallback() {
            @Override
            public void onPageSelected(int position) {
                prefs.edit().putInt(key, position).apply();
            }
        });
    }
}
