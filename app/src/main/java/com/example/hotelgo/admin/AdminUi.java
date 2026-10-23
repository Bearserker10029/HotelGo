package com.example.hotelgo.admin;

import android.view.View;
import android.view.ViewParent;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.navigation.Navigation;

import com.example.hotelgo.R;

import java.util.Locale;

/** Utilidades de UI compartidas por las pantallas del administrador. */
public final class AdminUi {

    private AdminUi() {
    }

    /** Configura la barra superior incluida con {@code @layout/view_top_bar}. */
    public static void bindTopBar(View root, String title, @Nullable String subtitle) {
        TextView tvTitle = root.findViewById(R.id.tvTopTitle);
        if (tvTitle == null) return; // la pantalla no incluye view_top_bar
        tvTitle.setText(title);

        TextView tvSubtitle = root.findViewById(R.id.tvTopSubtitle);
        if (tvSubtitle != null) {
            tvSubtitle.setVisibility(subtitle == null ? View.GONE : View.VISIBLE);
            tvSubtitle.setText(subtitle);
        }

        View btnBack = root.findViewById(R.id.btnBack);
        if (btnBack == null) return;
        btnBack.setOnClickListener(v -> Navigation.findNavController(v).navigateUp());

        // Dentro de un ViewPager2 (pestañas) no hay a dónde regresar: se oculta el botón atrás.
        // FIX: recorrer con ViewParent; antes se hacía (View) decorView.getParent(), que es un
        // ViewRootImpl y provocaba ClassCastException (crash) en toda pantalla con barra superior.
        ViewParent parent = root.getParent();
        while (parent instanceof View) {
            if (parent instanceof androidx.viewpager2.widget.ViewPager2) {
                btnBack.setVisibility(View.GONE);
                break;
            }
            parent = ((View) parent).getParent();
        }
    }

    public static String money(double amount) {
        return String.format(Locale.US, "S/ %,.2f", amount);
    }
}