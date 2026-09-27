package com.example.hotelgo.util;

import android.view.View;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;

/**
 * From API 35 the platform forces edge-to-edge on every window, which makes the theme's
 * statusBarColor a no-op and lets content draw under the status/navigation bars. This opts
 * every role activity into edge-to-edge explicitly (so behavior is identical on API 34 and
 * 35+) and pads the activity's content root by the system bar insets so nothing is covered.
 */
public final class EdgeToEdgeUtils {

    private EdgeToEdgeUtils() { }

    public static void apply(AppCompatActivity activity) {
        WindowCompat.setDecorFitsSystemWindows(activity.getWindow(), false);

        // Solo el top se recorta aquí: el bottom se maneja por separado en la propia
        // barra de navegación inferior (ver applyBottomInset) para que su fondo llegue
        // hasta el borde real de la pantalla en vez de quedar flotando con un hueco debajo.
        View content = activity.findViewById(android.R.id.content);
        ViewCompat.setOnApplyWindowInsetsListener(content, (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, 0);
            return insets;
        });
    }

    /**
     * Pads {@code view} (la barra de navegación inferior) por el inset inferior de los
     * system bars, preservando su padding original, para que el contenido no quede
     * detrás de la barra de gestos mientras su fondo sigue llegando al borde de la pantalla.
     */
    public static void applyBottomInset(View view) {
        int paddingLeft = view.getPaddingLeft();
        int paddingTop = view.getPaddingTop();
        int paddingRight = view.getPaddingRight();
        int paddingBottom = view.getPaddingBottom();

        ViewCompat.setOnApplyWindowInsetsListener(view, (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(paddingLeft, paddingTop, paddingRight, paddingBottom + systemBars.bottom);
            return insets;
        });
    }
}
