package com.example.hotelgo.admin.fragments;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.Navigation;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.hotelgo.R;
import com.example.hotelgo.adapter.ExtraServiceAdapter;
import com.example.hotelgo.adapter.InfoRowAdapter;
import com.example.hotelgo.admin.viewmodel.AdminReservationDetailViewModel;
import com.example.hotelgo.data.BookingRepository;
import com.example.hotelgo.data.ExtraServiceRepository;
import com.example.hotelgo.data.TaxiRepository;
import com.example.hotelgo.model.Booking;
import com.example.hotelgo.model.InfoRow;
import com.example.hotelgo.model.TaxiService;

import java.util.ArrayList;
import java.util.List;

/**
 * Pestaña "Datos" del detalle de reserva: banner de estado, datos del huésped,
 * contacto, servicios adicionales, taxi vinculado y acciones de confirmación.
 * Contenido migrado del antiguo AdminReservationDetailFragment.
 */
public class AdminReservationInfoFragment extends Fragment {

    private AdminReservationDetailViewModel viewModel;
    private Booking booking;
    private View root;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.admin_reservation_info, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        root = view;

        int bookingId = 1;
        Bundle args = getArguments();
        if (args != null) bookingId = args.getInt(AdminReservationDetailHostFragment.ARG_BOOKING_ID, 1);

        // Scope del host: mismo ViewModel que las demás pestañas del detalle
        viewModel = new ViewModelProvider(requireParentFragment())
                .get(AdminReservationDetailViewModel.class);

        RecyclerView rvServices = view.findViewById(R.id.rvServices);
        rvServices.setLayoutManager(new LinearLayoutManager(requireContext(),
                LinearLayoutManager.HORIZONTAL, false));
        rvServices.setAdapter(new ExtraServiceAdapter(
                ExtraServiceRepository.rowOf(com.example.hotelgo.data.AdminHotelRepository.getServices()), service ->
                Toast.makeText(requireContext(), "Gestionando servicio: " + service.getName(),
                        Toast.LENGTH_SHORT).show()));

        view.findViewById(R.id.btnCallGuest).setOnClickListener(v -> {
            if (booking == null) return;
            startActivity(new Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + booking.getTelefono())));
        });

        view.findViewById(R.id.btnChatGuest).setOnClickListener(v -> {
            if (booking == null) return;
            // El chat solo está disponible con la reserva activa (confirmada)
            if (!BookingRepository.CONFIRMED.equals(booking.getEstado())) {
                Toast.makeText(requireContext(), "El chat se habilita cuando la reserva está confirmada",
                        Toast.LENGTH_SHORT).show();
                return;
            }
            Navigation.findNavController(v)
                    .navigate(R.id.action_adminReservationDetailFragment_to_adminChatFragment,
                            AdminConversationsFragment.chatArgs(booking));
        });

        view.findViewById(R.id.btnConfirmAction).setOnClickListener(v -> {
            if (booking == null) return;
            if (BookingRepository.PENDING.equals(booking.getEstado())) {
                BookingRepository.setStatus(booking.getId(), BookingRepository.CONFIRMED);
                Toast.makeText(requireContext(), "Reserva confirmada", Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(requireContext(), "Llegada de " + booking.getHuesped() + " registrada",
                        Toast.LENGTH_SHORT).show();
            }
            viewModel.cargar(booking.getId());
        });

        view.findViewById(R.id.btnCancelReservation).setOnClickListener(v -> {
            if (booking == null) return;
            new AlertDialog.Builder(requireContext())
                        .setTitle("Cancelar reserva")
                        .setMessage("¿Cancelar la reserva " + booking.getCodigo() + " de "
                                + booking.getHuesped() + "?")
                        .setPositiveButton("Sí, cancelar", (d, w) -> {
                            BookingRepository.setStatus(booking.getId(), BookingRepository.CANCELLED);
                            Toast.makeText(requireContext(), "Reserva cancelada", Toast.LENGTH_SHORT).show();
                            viewModel.cargar(booking.getId());
                        })
                        .setNegativeButton("No", null)
                        .show();
        });

        // Atajo al listado general de taxis del hotel
        view.findViewById(R.id.btnAllTaxis).setOnClickListener(v ->
                Navigation.findNavController(v).navigate(R.id.adminTaxisFragment));

        viewModel.getBooking().observe(getViewLifecycleOwner(), b -> {
            if (b == null) return;
            booking = b;
            bindBooking(view, b);
            bindStatus();
        });
        viewModel.cargar(bookingId);
    }

    @Override
    public void onResume() {
        super.onResume();
        // Si el taxista cambió de estado en la pantalla de taxis, se refleja aquí al volver
        if (root != null && booking != null) bindTaxi(root);
    }

    private void bindBooking(View view, Booking b) {
        ((TextView) view.findViewById(R.id.tvGuestName)).setText(b.getHuesped());
        ((TextView) view.findViewById(R.id.tvRoomName)).setText(b.getHabitacion());
        ((TextView) view.findViewById(R.id.tvCheckInDate)).setText(b.getFechaCheckin());
        ((TextView) view.findViewById(R.id.tvCheckOutDate)).setText(b.getFechaCheckout());

        List<InfoRow> rows = new ArrayList<>();
        rows.add(new InfoRow(R.drawable.ic_person, b.getHuespedes()));
        rows.add(new InfoRow(R.drawable.ic_phone, "+51 " + b.getTelefono()));
        if (b.getTotal() > 0) {
            rows.add(new InfoRow(R.drawable.ic_credit_card,
                    "Total: S/ " + b.getTotal() + " • Visa •••• 4242"));
        }
        RecyclerView rvInfo = view.findViewById(R.id.rvInfoRows);
        rvInfo.setLayoutManager(new LinearLayoutManager(requireContext()));
        rvInfo.setAdapter(new InfoRowAdapter(rows));

        bindTaxi(view);
    }

    /**
     * Drill-down: taxi vinculado a ESTA reserva (por huésped).
     * La card se oculta si el huésped no solicitó taxi.
     */
    private void bindTaxi(View view) {
        View card = view.findViewById(R.id.cardTaxi);
        TaxiService taxi = TaxiRepository.findByGuestName(booking.getHuesped());
        card.setVisibility(taxi == null ? View.GONE : View.VISIBLE);
        if (taxi == null) return;

        TextView tvInfo = view.findViewById(R.id.tvTaxiInfo);
        if (!taxi.hasDriver()) {
            tvInfo.setText("Esperando asignación de taxista…");
        } else {
            tvInfo.setText("Taxista: " + taxi.getDriverName()
                    + " • " + taxi.getVehicle() + " • " + taxi.getPlate());
        }

        TextView badge = view.findViewById(R.id.tvTaxiStatus);
        badge.setText(statusLabel(taxi.getStatus()));
        int badgeBg = R.drawable.bg_badge_gold;
        if (TaxiService.FINALIZADO.equals(taxi.getStatus())) {
            badgeBg = R.drawable.bg_badge_green;
        } else if (!taxi.hasDriver()) {
            badgeBg = R.drawable.bg_badge_red;
        }
        badge.setBackgroundResource(badgeBg);
    }

    /** Los estados de TaxiService ya son legibles ("EN CAMINO"); solo se capitalizan. */
    private static String statusLabel(String status) {
        if (status == null || status.isEmpty()) return "Sin asignar";
        return status.charAt(0) + status.substring(1).toLowerCase(java.util.Locale.ROOT);
    }

    private void bindStatus() {
        TextView title = root.findViewById(R.id.tvBannerTitle);
        ImageView icon = root.findViewById(R.id.imgStatusIcon);
        TextView btnConfirm = root.findViewById(R.id.btnConfirmAction);
        View btnCancel = root.findViewById(R.id.btnCancelReservation);
        int color;

        switch (booking.getEstado()) {
            case BookingRepository.PENDING:
                title.setText("Reserva pendiente");
                color = R.color.hg_orange;
                icon.setImageResource(R.drawable.ic_info);
                btnConfirm.setText("Confirmar reserva");
                break;
            case BookingRepository.CANCELLED:
                title.setText("Reserva cancelada");
                color = R.color.hg_red;
                icon.setImageResource(R.drawable.ic_close);
                break;
            case BookingRepository.COMPLETED:
                title.setText("Estadía finalizada (checkout)");
                color = R.color.hg_gray_nav;
                icon.setImageResource(R.drawable.ic_check_circle);
                break;
            default:
                title.setText("Reserva confirmada");
                color = R.color.hg_green;
                icon.setImageResource(R.drawable.ic_check_circle);
                btnConfirm.setText("Confirmar llegada");
                break;
        }
        // Cancelada o con checkout hecho: ya no se puede confirmar ni cancelar
        boolean closed = BookingRepository.CANCELLED.equals(booking.getEstado())
                || BookingRepository.COMPLETED.equals(booking.getEstado());
        btnConfirm.setVisibility(closed ? View.GONE : View.VISIBLE);
        btnCancel.setVisibility(closed ? View.GONE : View.VISIBLE);

        root.findViewById(R.id.bannerStatus)
                .setBackgroundColor(ContextCompat.getColor(requireContext(), color));
        ((TextView) root.findViewById(R.id.tvConfirmationCode))
                .setText("Código: " + booking.getCodigo());
    }
}
