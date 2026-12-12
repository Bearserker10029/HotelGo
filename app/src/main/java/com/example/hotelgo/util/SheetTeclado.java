package com.example.hotelgo.util;

import android.view.ViewGroup;
import android.view.WindowManager;

import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.bottomsheet.BottomSheetDialog;

/**
 * Hace que un bottom sheet con buscador no quede tapado por el teclado: se abre expandido, se sube sobre el
 * teclado y la lista se acorta mientras el teclado está visible.
 */
public final class SheetTeclado {

    private SheetTeclado() {
    }

    public static void ajustar(BottomSheetDialog dialog, android.view.View sheetView, RecyclerView lista) {
        if (dialog.getWindow() != null) {
            dialog.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        }
        dialog.getBehavior().setSkipCollapsed(true);
        dialog.getBehavior().setState(BottomSheetBehavior.STATE_EXPANDED);

        final int base = sheetView.getPaddingBottom();
        final float dp = sheetView.getResources().getDisplayMetrics().density;
        final int altoNormal = lista.getLayoutParams().height;
        ViewCompat.setOnApplyWindowInsetsListener(sheetView, (v, insets) -> {
            Insets ime = insets.getInsets(WindowInsetsCompat.Type.ime());
            Insets barras = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            boolean tecladoVisible = insets.isVisible(WindowInsetsCompat.Type.ime());
            v.setPadding(v.getPaddingLeft(), v.getPaddingTop(), v.getPaddingRight(),
                    base + Math.max(ime.bottom, barras.bottom));
            ViewGroup.LayoutParams lp = lista.getLayoutParams();
            int nuevo = tecladoVisible ? (int) (120 * dp) : altoNormal;
            if (lp.height != nuevo) {
                lp.height = nuevo;
                lista.setLayoutParams(lp);
            }
            return insets;
        });
    }
}
