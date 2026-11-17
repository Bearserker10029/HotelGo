package com.example.hotelgo.client.fragments;

import android.content.Intent;
import android.os.Bundle;
import android.provider.Settings;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.NavController;
import androidx.navigation.fragment.NavHostFragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.hotelgo.R;
import com.example.hotelgo.adapter.NotificationAdapter;
import com.example.hotelgo.client.ClientNotifications;
import com.example.hotelgo.client.viewmodel.ClientTaxiViewModel;
import com.example.hotelgo.data.HotelRepository;
import com.example.hotelgo.data.NotificationRepository;
import com.example.hotelgo.data.ReservationRepository;
import com.example.hotelgo.model.AppNotification;
import com.example.hotelgo.model.Reservation;

import java.util.List;

/** Bandeja de notificaciones del cliente: cobros, cargos adicionales, taxi, reservas y mensajes. */
public class NotificationsFragment extends Fragment {

    private RecyclerView rvNotifications;
    private View layoutEmpty;
    private View bannerPermission;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                              @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.client_notifications, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        NavController nav = NavHostFragment.findNavController(this);
        rvNotifications = view.findViewById(R.id.rvNotifications);
        rvNotifications.setLayoutManager(new LinearLayoutManager(requireContext()));
        layoutEmpty = view.findViewById(R.id.layoutEmpty);
        bannerPermission = view.findViewById(R.id.bannerPermission);

        view.findViewById(R.id.btnBack).setOnClickListener(v -> nav.navigateUp());
        view.findViewById(R.id.btnMarkAllRead).setOnClickListener(v -> NotificationRepository.markAllRead());
        view.findViewById(R.id.btnEnableNotifications).setOnClickListener(v ->
                startActivity(new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                        .putExtra(Settings.EXTRA_APP_PACKAGE, requireContext().getPackageName())));

        // Cada cambio en la bandeja (nueva notificación o leída) refresca la lista
        NotificationRepository.getUnreadCount().observe(getViewLifecycleOwner(), count -> showNotifications(nav));
    }

    @Override
    public void onResume() {
        super.onResume();
        // El usuario puede volver de los ajustes del sistema con el permiso ya concedido
        bannerPermission.setVisibility(ClientNotifications.hasPermission(requireContext()) ? View.GONE : View.VISIBLE);
    }

    private void showNotifications(NavController nav) {
        List<AppNotification> notifications = NotificationRepository.getAll();
        layoutEmpty.setVisibility(notifications.isEmpty() ? View.VISIBLE : View.GONE);
        rvNotifications.setVisibility(notifications.isEmpty() ? View.GONE : View.VISIBLE);
        rvNotifications.setAdapter(new NotificationAdapter(notifications, notification -> {
            NotificationRepository.markRead(notification);
            openRelated(nav, notification);
        }));
    }

    private void openRelated(NavController nav, AppNotification notification) {
        if (AppNotification.CHAT.equals(notification.getType())) {
            // Abre el chat de la reserva de la notificación, con el nombre de su hotel
            Bundle args = new Bundle();
            Reservation reservation = notification.getReservationCode() != null
                    ? ReservationRepository.findByCode(notification.getReservationCode()) : null;
            if (reservation != null) {
                args.putString(ChatFragment.ARG_RESERVATION_CODE, reservation.getCode());
                com.example.hotelgo.model.Hotel hotel = HotelRepository.findById(reservation.getHotelId());
                args.putString(ChatFragment.ARG_TITLE, hotel != null ? hotel.getName() : "Hotel");
            }
            nav.navigate(R.id.action_notificationsFragment_to_chatFragment, args);
        } else if (AppNotification.TAXI.equals(notification.getType())
                && new ViewModelProvider(requireActivity()).get(ClientTaxiViewModel.class).getService().getValue() != null) {
            nav.navigate(R.id.action_notificationsFragment_to_taxiTrackingFragment);
        }
    }
}
