package com.example.hotelgo.client.fragments;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;
import androidx.viewpager2.adapter.FragmentStateAdapter;
import androidx.viewpager2.widget.ViewPager2;

import com.example.hotelgo.R;
import com.example.hotelgo.client.ClientActivity;
import com.example.hotelgo.data.NotificationRepository;
import com.example.hotelgo.data.ReservationRepository;
import com.google.android.material.tabs.TabLayout;
import com.google.android.material.tabs.TabLayoutMediator;
import com.google.android.material.badge.BadgeDrawable;

/**
 * Mis Reservas con 3 pestañas deslizables (ViewPager2 + TabLayout): Próximas, Completadas y
 * Canceladas. Recuerda la última pestaña vista en SharedPreferences (Lab 5).
 */
public class ReservationsFragment extends Fragment {

    /** Id (Reservation.getId) de la reserva recién confirmada, que se muestra primero y resaltada. */
    public static final String ARG_NEW_RESERVATION_ID = "newReservationId";

    private static final String[] TAB_TITLES = {"Próximas", "Completadas", "Canceladas"};

    private TabLayout tabs;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                              @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.client_reservations, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        view.findViewById(R.id.btnNotifications).setOnClickListener(v ->
                Navigation.findNavController(v).navigate(R.id.action_reservationsFragment_to_notificationsFragment));

        TextView tvBadge = view.findViewById(R.id.tvNotifBadge);
        NotificationRepository.getUnreadCount().observe(getViewLifecycleOwner(), count -> {
            tvBadge.setVisibility(count > 0 ? View.VISIBLE : View.GONE);
            tvBadge.setText(count > 9 ? "9+" : String.valueOf(count));
        });

        // Si venimos de confirmar una reserva, se resalta y se abre "Próximas". El argumento se consume
        // una sola vez para que al volver del detalle ya no aparezca marcada.
        Bundle args = getArguments();
        int newReservationId = args != null ? args.getInt(ARG_NEW_RESERVATION_ID, -1) : -1;
        if (args != null) args.remove(ARG_NEW_RESERVATION_ID);

        ViewPager2 pager = view.findViewById(R.id.pagerReservations);
        pager.setAdapter(new ReservationsPagerAdapter(this, newReservationId));

        tabs = view.findViewById(R.id.tabsReservations);
        new TabLayoutMediator(tabs, pager, (tab, position) -> {
            tab.setText(TAB_TITLES[position]);
            tab.setIcon(tabIcon(position));
            mostrarContador(tab, position);
        }).attach();

        // Última pestaña vista (por defecto "Próximas")
        SharedPreferences prefs = requireContext()
                .getSharedPreferences(ClientActivity.PREFS_NAME, Context.MODE_PRIVATE);
        pager.setCurrentItem(newReservationId >= 0 ? ReservationsPageFragment.TAB_UPCOMING
                : prefs.getInt(ClientActivity.KEY_RESERVAS_TAB, ReservationsPageFragment.TAB_UPCOMING), false);
        pager.registerOnPageChangeCallback(new ViewPager2.OnPageChangeCallback() {
            @Override
            public void onPageSelected(int position) {
                prefs.edit().putInt(ClientActivity.KEY_RESERVAS_TAB, position).apply();
            }
        });
    }

    @Override
    public void onResume() {
        super.onResume();
        // Los contadores cambian al cancelar o completar una reserva en el detalle
        View root = getView();
        if (root == null) return;
        ((TextView) root.findViewById(R.id.tvReservationsCount))
                .setText(ReservationRepository.count() + " reservas en total");
        for (int i = 0; i < ReservationsPageFragment.TAB_COUNT; i++) {
            TabLayout.Tab tab = tabs.getTabAt(i);
            if (tab != null) mostrarContador(tab, i);
        }
    }

    /**
     * La cantidad de reservas de cada pestaña va en un badge sobre su ícono: con el estilo de pestañas de
     * Admin (mayúsculas, 14sp) el texto "Completadas (3)" no cabía y el número quedaba cortado.
     */
    private void mostrarContador(TabLayout.Tab tab, int position) {
        BadgeDrawable badge = tab.getOrCreateBadge();
        badge.setNumber(ReservationsPageFragment.reservationsFor(position).size());
        badge.setBackgroundColor(ContextCompat.getColor(requireContext(), R.color.hg_gold_dark));
        badge.setBadgeTextColor(ContextCompat.getColor(requireContext(), android.R.color.white));
        badge.setVisible(true);
    }

    private static int tabIcon(int position) {
        switch (position) {
            case ReservationsPageFragment.TAB_COMPLETED:
                return R.drawable.ic_check_circle;
            case ReservationsPageFragment.TAB_CANCELLED:
                return R.drawable.ic_close;
            default:
                return R.drawable.ic_schedule_24;
        }
    }

    private static class ReservationsPagerAdapter extends FragmentStateAdapter {

        private final int highlightId;

        ReservationsPagerAdapter(@NonNull Fragment fragment, int highlightId) {
            super(fragment);
            this.highlightId = highlightId;
        }

        @NonNull
        @Override
        public Fragment createFragment(int position) {
            return ReservationsPageFragment.newInstance(position, highlightId);
        }

        @Override
        public int getItemCount() {
            return ReservationsPageFragment.TAB_COUNT;
        }
    }
}
