package com.example.hotelgo.model;

import androidx.annotation.DrawableRes;
import androidx.annotation.Nullable;

/** Una fila de un menú de opciones (perfil, "Mi hotel"): ícono, título, detalle opcional y acción. */
public class MenuRow {

    private final int iconRes;
    private final String title;
    private final String subtitle;
    private final int badge;
    private final Runnable action;

    public MenuRow(@DrawableRes int iconRes, String title, Runnable action) {
        this(iconRes, title, null, 0, action);
    }

    public MenuRow(@DrawableRes int iconRes, String title, @Nullable String subtitle, int badge, Runnable action) {
        this.iconRes = iconRes;
        this.title = title;
        this.subtitle = subtitle;
        this.badge = badge;
        this.action = action;
    }

    public int getIconRes() { return iconRes; }
    public String getTitle() { return title; }
    @Nullable public String getSubtitle() { return subtitle; }
    public int getBadge() { return badge; }
    public void run() { action.run(); }
}
