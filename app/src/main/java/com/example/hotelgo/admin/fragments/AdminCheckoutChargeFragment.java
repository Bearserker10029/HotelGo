package com.example.hotelgo.admin.fragments;

import android.os.Bundle;
import android.text.InputType;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.RatingBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.core.app.NotificationManagerCompat;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.hotelgo.R;
import com.example.hotelgo.firestore.CheckoutFirestore;
import com.example.hotelgo.adapter.ExtraChargeAdapter;
import com.example.hotelgo.admin.AdminUi;
import com.example.hotelgo.data.CheckoutChargeRepository;
import com.example.hotelgo.model.ExtraCharge;
import com.example.hotelgo.model.PendingCheckout;

/**
 * Tras la alerta de checkout, el admin cobra la tarjeta registrada del cliente y puede
 * agregar cobros adicionales (monto, motivo y observación obligatorios).
 */
public class AdminCheckoutChargeFragment extends Fragment {

    public static final String ARG_CHECKOUT_ID = "checkoutId";

    private PendingCheckout checkout;
    private View root;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                              @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.admin_checkout_charge, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        root = view;

        int id = getArguments() != null ? getArguments().getInt(ARG_CHECKOUT_ID, 1) : 1;
        checkout = CheckoutChargeRepository.findById(id);
        if (checkout == null) {
            // Notificación de un checkout que ya no existe: no se muestra (ni cobra) otro huésped
            Toast.makeText(requireContext(), "Este checkout ya no está disponible", Toast.LENGTH_SHORT).show();
            view.post(() -> androidx.navigation.Navigation.findNavController(view).popBackStack());
            return;
        }
        AdminUi.bindTopBar(view, "Cobro de checkout", checkout.getReservationCode());

        String[] parts = checkout.getGuestName().split(" ");
        ((TextView) view.findViewById(R.id.tvChargeInitials)).setText(
                (parts[0].substring(0, 1) + (parts.length > 1 ? parts[1].substring(0, 1) : "")).toUpperCase());
        ((TextView) view.findViewById(R.id.tvChargeGuest)).setText(checkout.getGuestName());
        ((TextView) view.findViewById(R.id.tvChargeRoom)).setText(checkout.getRoomLabel() + " • " + checkout.getReservationCode());
        ((TextView) view.findViewById(R.id.tvStayAmount)).setText(AdminUi.money(checkout.getStayAmount()));
        ((TextView) view.findViewById(R.id.tvChargeCard)).setText("Tarjeta registrada: " + checkout.getCardLabel());

        // Valoración y observaciones que dejó el cliente al hacer checkout en la app
        View review = view.findViewById(R.id.layoutGuestReview);
        boolean hasReview = checkout.isFromApp() && checkout.getRating() > 0;
        review.setVisibility(hasReview ? View.VISIBLE : View.GONE);
        if (hasReview) {
            ((RatingBar) view.findViewById(R.id.ratingGuest)).setRating(checkout.getRating());
            TextView tvObs = view.findViewById(R.id.tvGuestObservations);
            boolean hasObs = checkout.getObservations() != null && !checkout.getObservations().isEmpty();
            tvObs.setVisibility(hasObs ? View.VISIBLE : View.GONE);
            tvObs.setText("“" + checkout.getObservations() + "”");
        }

        view.findViewById(R.id.btnAddCharge).setOnClickListener(v -> showAddChargeDialog());
        view.findViewById(R.id.btnCharge).setOnClickListener(v -> confirmCharge());
        refresh();
    }

    private void refresh() {
        boolean charged = checkout.isCharged();

        TextView banner = root.findViewById(R.id.tvBannerCharge);
        ImageView bannerIcon = root.findViewById(R.id.imgBannerCharge);
        View bannerBox = root.findViewById(R.id.bannerCharge);
        if (charged) {
            banner.setText("Cobro realizado: " + AdminUi.money(checkout.getTotal()) + " a " + checkout.getCardLabel());
            bannerIcon.setImageResource(R.drawable.ic_check_circle);
            bannerBox.setBackgroundResource(R.drawable.bg_banner_green);
        } else if (checkout.isFromApp()) {
            banner.setText("El cliente hizo checkout desde la app. Ya puedes realizar el cobro.");
            bannerIcon.setImageResource(R.drawable.ic_bell);
            bannerBox.setBackgroundResource(R.drawable.bg_btn_orange);
        } else {
            banner.setText("Salida del día. Registra el checkout y realiza el cobro.");
            bannerIcon.setImageResource(R.drawable.ic_info);
            bannerBox.setBackgroundResource(R.drawable.bg_btn_orange);
        }

        ((TextView) root.findViewById(R.id.tvExtrasAmount)).setText(AdminUi.money(checkout.getExtrasTotal()));
        ((TextView) root.findViewById(R.id.tvChargeTotal)).setText(AdminUi.money(checkout.getTotal()));

        RecyclerView rv = root.findViewById(R.id.rvCharges);
        rv.setLayoutManager(new LinearLayoutManager(requireContext()));
        rv.setAdapter(new ExtraChargeAdapter(checkout.getExtraCharges(), charged ? null : charge -> {
            CheckoutChargeRepository.removeExtraCharge(checkout.getId(), charge);
            refresh();
        }));
        root.findViewById(R.id.tvNoCharges).setVisibility(checkout.getExtraCharges().isEmpty() ? View.VISIBLE : View.GONE);

        root.findViewById(R.id.btnAddCharge).setVisibility(charged ? View.GONE : View.VISIBLE);
        TextView btnCharge = root.findViewById(R.id.btnCharge);
        btnCharge.setEnabled(!charged);
        btnCharge.setAlpha(charged ? 0.5f : 1f);
        btnCharge.setText(charged ? "✓ Cobro realizado" : "Cobrar " + AdminUi.money(checkout.getTotal()));
    }

    private void showAddChargeDialog() {
        View form = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_three_fields, null);
        ((TextView) form.findViewById(R.id.tvLabel1)).setText("MONTO (S/)");
        ((TextView) form.findViewById(R.id.tvLabel2)).setText("MOTIVO");
        ((TextView) form.findViewById(R.id.tvLabel3)).setText("OBSERVACIÓN");
        EditText etAmount = form.findViewById(R.id.etField1);
        EditText etReason = form.findViewById(R.id.etField2);
        EditText etObservation = form.findViewById(R.id.etField3);
        etAmount.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        etAmount.setHint("Ej. 60.00");
        etReason.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        etReason.setHint("Ej. Daño en la lámpara");
        etObservation.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
                | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        etObservation.setHint("Detalle del daño o consumo");

        AlertDialog dialog = new AlertDialog.Builder(requireContext())
                .setTitle("Cobro adicional")
                .setView(form)
                .setPositiveButton("Agregar", null)
                .setNegativeButton("Cancelar", null)
                .create();
        dialog.setOnShowListener(d -> dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            double amount;
            try {
                amount = Double.parseDouble(etAmount.getText().toString().trim());
            } catch (NumberFormatException e) {
                amount = 0;
            }
            String reason = etReason.getText().toString().trim();
            String observation = etObservation.getText().toString().trim();
            // Todo cobro adicional debe registrar monto, motivo y observación
            if (amount <= 0) {
                etAmount.setError("Monto mayor a 0");
                return;
            }
            if (reason.isEmpty()) {
                etReason.setError("Indica el motivo");
                return;
            }
            if (observation.isEmpty()) {
                etObservation.setError("Agrega una observación");
                return;
            }
            CheckoutChargeRepository.addExtraCharge(checkout.getId(), new ExtraCharge(amount, reason, observation));
            refresh();
            dialog.dismiss();
        }));
        dialog.show();
    }

    /** true mientras se procesa un cobro: evita que un doble toque (o un reintento) lo registre dos veces. */
    private boolean cobrando;

    private void confirmCharge() {
        if (cobrando || checkout.isCharged()) return;
        String detail = "Se cobrará " + AdminUi.money(checkout.getTotal()) + " a " + checkout.getCardLabel()
                + (checkout.getExtraCharges().isEmpty() ? "."
                : " (incluye " + checkout.getExtraCharges().size() + " cobro(s) adicional(es) por "
                + AdminUi.money(checkout.getExtrasTotal()) + ").");
        new AlertDialog.Builder(requireContext())
                .setTitle("Confirmar cobro")
                .setMessage(detail)
                .setPositiveButton("Cobrar", (d, w) -> ejecutarCobro())
                .setNegativeButton("Cancelar", null)
                .show();
    }

    /** Primero Firestore (si el checkout viene de la app); solo con esa confirmación se marca cobrado y se cierra. */
    private void ejecutarCobro() {
        cobrando = true;
        root.findViewById(R.id.btnCharge).setEnabled(false);
        if (checkout.isFromApp()) {
            // update(): cobrado=true y los cargos adicionales. El cliente escucha sus checkouts y recibe la
            // notificación del cobro en SU celular
            CheckoutFirestore.registrarCobro(checkout, new CheckoutFirestore.OnResultado() {
                @Override public void onListo() { confirmarCobroLocal(); }
                @Override public void onError(Exception e) { avisarErrorCobro(); }
            });
        } else {
            // Salida sin checkout en la app: no hay documento en Firestore que actualizar
            confirmarCobroLocal();
        }
    }

    private void confirmarCobroLocal() {
        if (!isAdded()) return;
        CheckoutChargeRepository.markCharged(checkout.getId());
        // Ya cobrado: se quita la alerta de la barra aunque se haya cobrado sin tocarla
        NotificationManagerCompat.from(requireContext()).cancel(checkout.getId());
        Toast.makeText(requireContext(), "Cobro realizado", Toast.LENGTH_SHORT).show();
        // Volver a la lista de reservas (el badge se recalcula en onResume)
        androidx.navigation.Navigation.findNavController(requireView()).popBackStack();
    }

    private void avisarErrorCobro() {
        cobrando = false;
        if (!isAdded()) return;
        root.findViewById(R.id.btnCharge).setEnabled(true);
        Toast.makeText(requireContext(), "No se pudo registrar el cobro. Revisa tu conexión e inténtalo de nuevo.",
                Toast.LENGTH_LONG).show();
    }
}
