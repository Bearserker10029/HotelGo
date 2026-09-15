package com.example.hotelgo.admin.fragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;

import com.example.hotelgo.R;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Cada botón "Check-in"/"Check-out" pide confirmación, marca la tarjeta
 * como completada (atenuada, botón deshabilitado con ✓) y descuenta el
 * contador de "Llegadas hoy (N)" / "Salidas hoy (N)" correspondiente.
 */
public class CheckinFragment extends Fragment {

    private static final Pattern COUNT_PATTERN = Pattern.compile("\\((\\d+)\\)");

    private TextView tvArrivalsCount;
    private TextView tvDeparturesCount;

    public CheckinFragment() {
        // Required empty public constructor
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                              Bundle savedInstanceState) {
        return inflater.inflate(R.layout.admin_chekin, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        tvArrivalsCount = view.findViewById(R.id.tvArrivalsCount);
        tvDeparturesCount = view.findViewById(R.id.tvDeparturesCount);

        setupAction(view, R.id.cardCheckin1, R.id.btnCheckin1, "check-in", tvArrivalsCount);
        setupAction(view, R.id.cardCheckin2, R.id.btnCheckin2, "check-in", tvArrivalsCount);
        setupAction(view, R.id.cardCheckin3, R.id.btnCheckin3, "check-in", tvArrivalsCount);

        setupAction(view, R.id.cardCheckout1, R.id.btnCheckout1, "check-out", tvDeparturesCount);
        setupAction(view, R.id.cardCheckout2, R.id.btnCheckout2, "check-out", tvDeparturesCount);
    }

    private void setupAction(View root, int cardId, int buttonId, String type, TextView counter) {
        View card = root.findViewById(cardId);
        TextView button = root.findViewById(buttonId);
        TextView guestName = (TextView) ((ViewGroup) ((ViewGroup) card).getChildAt(0)).getChildAt(0);

        button.setOnClickListener(v -> {
            String action = type.equals("check-in") ? "Registrar check-in" : "Registrar check-out";
            new AlertDialog.Builder(requireContext())
                    .setTitle(action)
                    .setMessage("¿Confirmas el " + type + " de " + guestName.getText() + "?")
                    .setPositiveButton("Confirmar", (dialog, which) -> completeAction(card, button, type, counter))
                    .setNegativeButton("Cancelar", null)
                    .show();
        });
    }

    private void completeAction(View card, TextView button, String type, TextView counter) {
        button.setText("✓ Registrado");
        button.setEnabled(false);
        button.setClickable(false);
        card.setAlpha(0.5f);
        decrementCount(counter);

        Toast.makeText(requireContext(),
                (type.equals("check-in") ? "Check-in" : "Check-out") + " registrado", Toast.LENGTH_SHORT).show();
    }

    private void decrementCount(TextView counter) {
        String text = counter.getText().toString();
        Matcher matcher = COUNT_PATTERN.matcher(text);
        if (matcher.find()) {
            int current = Integer.parseInt(matcher.group(1));
            int updated = Math.max(0, current - 1);
            counter.setText(matcher.replaceFirst("(" + updated + ")"));
        }
    }
}
