package com.example.hotelgo.admin;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.DrawableRes;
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

    /** Agrega una fila de menú (ícono, título, subtítulo) a un contenedor y la devuelve. */
    public static View addMenuRow(ViewGroup container, @DrawableRes int icon, String title, String subtitle,
                                  View.OnClickListener onClick) {
        View row = LayoutInflater.from(container.getContext()).inflate(R.layout.item_menu_row, container, false);
        ((ImageView) row.findViewById(R.id.imgRowIcon)).setImageResource(icon);
        ((TextView) row.findViewById(R.id.tvRowTitle)).setText(title);
        ((TextView) row.findViewById(R.id.tvRowSubtitle)).setText(subtitle);
        row.setOnClickListener(onClick);
        container.addView(row);
        return row;
    }

    public static void setRowBadge(View row, int count) {
        TextView badge = row.findViewById(R.id.tvRowBadge);
        badge.setVisibility(count > 0 ? View.VISIBLE : View.GONE);
        badge.setText(String.valueOf(count));
    }

    public static String money(double amount) {
        return String.format(Locale.US, "S/ %,.2f", amount);
    }
}
