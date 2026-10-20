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

/**
 * Mis Reservas con 3 pestañas deslizables (ViewPager2 + TabLayout): Próximas, Completadas y
 * Canceladas. Recuerda la última pestaña vista en SharedPreferences (Lab 5).
 */
public class ReservationsFragment extends Fragment {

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

        ViewPager2 pager = view.findViewById(R.id.pagerReservations);
        pager.setAdapter(new ReservationsPagerAdapter(this));

        tabs = view.findViewById(R.id.tabsReservations);
        new TabLayoutMediator(tabs, pager, (tab, position) -> tab.setText(tabTitle(position))).attach();

        // Última pestaña vista (por defecto "Próximas")
        SharedPreferences prefs = requireContext()
                .getSharedPreferences(ClientActivity.PREFS_NAME, Context.MODE_PRIVATE);
        pager.setCurrentItem(prefs.getInt(ClientActivity.KEY_RESERVAS_TAB, ReservationsPageFragment.TAB_UPCOMING), false);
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
            if (tab != null) tab.setText(tabTitle(i));
        }
    }

    private static String tabTitle(int position) {
        return TAB_TITLES[position] + " (" + ReservationsPageFragment.reservationsFor(position).size() + ")";
    }

    private static class ReservationsPagerAdapter extends FragmentStateAdapter {

        ReservationsPagerAdapter(@NonNull Fragment fragment) {
            super(fragment);
        }

        @NonNull
        @Override
        public Fragment createFragment(int position) {
            return ReservationsPageFragment.newInstance(position);
        }

        @Override
        public int getItemCount() {
            return ReservationsPageFragment.TAB_COUNT;
        }
    }
}
