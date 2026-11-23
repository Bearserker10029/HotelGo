package com.example.hotelgo.util;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.os.CountDownTimer;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;

import com.example.hotelgo.R;

import java.util.List;

/** Confirmación con fricción deliberada para cambios sensibles: exige revisar y esperar 5 segundos. */
public final class SensitiveChangeDialog {

    public static final class Row {
        public final String label;
        public final String currentValue;
        public final String newValue;

        public Row(String label, String currentValue, String newValue) {
            this.label = label;
            this.currentValue = currentValue;
            this.newValue = newValue;
        }
    }

    private SensitiveChangeDialog() {
    }

    public static void show(Context context, String title, List<Row> rows, Runnable onConfirm) {
        LinearLayout body = new LinearLayout(context);
        body.setOrientation(LinearLayout.VERTICAL);
        int horizontal = dp(context, 20);
        body.setPadding(horizontal, 0, horizontal, dp(context, 8));

        TextView description = text(context,
                "Revisa el cambio. Se aplicará de inmediato y no se puede deshacer.", 14, false);
        description.setPadding(0, 0, 0, dp(context, 16));
        body.addView(description);

        body.addView(row(context, "Campo", "Valor actual", "Valor nuevo", true));
        body.addView(separator(context));
        if (rows != null) {
            for (int i = 0; i < rows.size(); i++) {
                Row row = rows.get(i);
                body.addView(row(context, row.label, row.currentValue, row.newValue, false));
                if (i < rows.size() - 1) body.addView(separator(context));
            }
        }

        TextView titleView = text(context, title, 20, true);
        titleView.setPadding(horizontal, dp(context, 20), horizontal, dp(context, 12));

        AlertDialog dialog = new AlertDialog.Builder(context)
                .setCustomTitle(titleView)
                .setView(body)
                .setPositiveButton("Confirmar (5…)", null)
                .setNegativeButton("Cancelar", null)
                .create();
        dialog.setCanceledOnTouchOutside(false);

        dialog.setOnShowListener(d -> {
            if (dialog.getWindow() != null) {
                dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.WHITE));
            }
            Button confirm = dialog.getButton(AlertDialog.BUTTON_POSITIVE);
            Button cancel = dialog.getButton(AlertDialog.BUTTON_NEGATIVE);
            int gold = ContextCompat.getColor(context, R.color.hg_gold_dark);
            int gray = ContextCompat.getColor(context, R.color.hg_gray);
            int ink = ContextCompat.getColor(context, R.color.hg_ink);
            cancel.setTextColor(ink);

            confirm.setEnabled(false);
            confirm.setText("Confirmar (5…)");
            confirm.setTextColor(gray);

            CountDownTimer timer = new CountDownTimer(5000, 1000) {
                @Override
                public void onTick(long millisUntilFinished) {
                    int seconds = (int) Math.ceil(millisUntilFinished / 1000.0);
                    confirm.setText("Confirmar (" + seconds + "…)");
                }

                @Override
                public void onFinish() {
                    confirm.setText("Confirmar cambio");
                    confirm.setTextColor(gold);
                    confirm.setEnabled(true);
                }
            };
            dialog.setOnDismissListener(dismissed -> timer.cancel());
            confirm.setOnClickListener(v -> {
                if (!confirm.isEnabled()) return;
                confirm.setEnabled(false);
                confirm.setOnClickListener(null);
                dialog.dismiss();
                if (onConfirm != null) onConfirm.run();
            });
            timer.start();
        });
        dialog.show();
    }

    private static LinearLayout row(Context context, String label, String current, String value, boolean header) {
        LinearLayout row = new LinearLayout(context);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setPadding(0, dp(context, 10), 0, dp(context, 10));
        row.addView(cell(context, label, header));
        row.addView(cell(context, safe(current), header));
        row.addView(cell(context, safe(value), header));
        return row;
    }

    private static TextView cell(Context context, String value, boolean header) {
        TextView cell = text(context, value, header ? 12 : 13, header);
        cell.setPadding(0, 0, dp(context, 8), 0);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        cell.setLayoutParams(params);
        return cell;
    }

    private static TextView text(Context context, String value, int size, boolean bold) {
        TextView text = new TextView(context);
        text.setText(value);
        text.setTextSize(size);
        text.setTextColor(ContextCompat.getColor(context, R.color.hg_ink));
        if (bold) text.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        return text;
    }

    private static View separator(Context context) {
        View separator = new View(context);
        separator.setBackgroundColor(ContextCompat.getColor(context, R.color.hg_divider));
        separator.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(context, 1)));
        return separator;
    }

    private static String safe(String value) {
        return value == null || value.trim().isEmpty() ? "—" : value;
    }

    private static int dp(Context context, int value) {
        return Math.round(value * context.getResources().getDisplayMetrics().density);
    }
}
