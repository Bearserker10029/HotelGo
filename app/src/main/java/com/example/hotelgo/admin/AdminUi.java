package com.example.hotelgo.admin;

import android.view.View;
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
        ((TextView) root.findViewById(R.id.tvTopTitle)).setText(title);
        TextView tvSubtitle = root.findViewById(R.id.tvTopSubtitle);
        tvSubtitle.setVisibility(subtitle == null ? View.GONE : View.VISIBLE);
        tvSubtitle.setText(subtitle);
        root.findViewById(R.id.btnBack).setOnClickListener(v -> Navigation.findNavController(v).navigateUp());
    }

    public static String money(double amount) {
        return String.format(Locale.US, "S/ %,.2f", amount);
    }
}
