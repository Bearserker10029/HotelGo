package com.example.hotelgo.admin.fragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.viewpager2.adapter.FragmentStateAdapter;
import androidx.viewpager2.widget.ViewPager2;

import com.example.hotelgo.R;
import com.example.hotelgo.admin.AdminUi;
import com.google.android.material.tabs.TabLayout;
import com.google.android.material.tabs.TabLayoutMediator;

/**
 * Host del detalle de reserva con 3 pestañas: Datos, Cargos y Timeline.
 * El reservationId llega como argumento "bookingId" del nav graph y se
 * reenvía a cada hijo con el mismo key. Los hijos comparten el
 * {@link com.example.hotelgo.admin.viewmodel.AdminReservationDetailViewModel}
 * con scope de parent fragment (mismo NavBackStackEntry que este host).
 */
public class AdminReservationDetailHostFragment extends Fragment {

    public static final String ARG_BOOKING_ID = "bookingId";

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.admin_reservation_detail_host, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        AdminUi.bindTopBar(view, "Reserva", null);

        int bookingId = 1;
        Bundle args = getArguments();
        if (args != null) bookingId = args.getInt(ARG_BOOKING_ID, 1);

        ViewPager2 pager = view.findViewById(R.id.pagerReservation);
        pager.setAdapter(new ReservationPagerAdapter(this, bookingId));
        pager.setOffscreenPageLimit(2);

        TabLayout tabs = view.findViewById(R.id.tabsReservation);
        new TabLayoutMediator(tabs, pager, (tab, position) -> {
            switch (position) {
                case 0:
                    tab.setText("Datos");
                    tab.setIcon(R.drawable.ic_description_24);
                    break;
                case 1:
                    tab.setText("Cargos");
                    tab.setIcon(R.drawable.ic_attach_money_24);
                    break;
                default:
                    tab.setText("Timeline");
                    tab.setIcon(R.drawable.ic_schedule_24);
                    break;
            }
        }).attach();
    }

    private static class ReservationPagerAdapter extends FragmentStateAdapter {

        private final int bookingId;

        ReservationPagerAdapter(@NonNull Fragment fragment, int bookingId) {
            super(fragment);
            this.bookingId = bookingId;
        }

        @NonNull
        @Override
        public Fragment createFragment(int position) {
            Fragment child;
            switch (position) {
                case 0:
                    child = new AdminReservationInfoFragment();
                    break;
                case 1:
                    child = new AdminReservationChargesFragment();
                    break;
                default:
                    child = new AdminReservationTimelineFragment();
                    break;
            }
            Bundle args = new Bundle();
            args.putInt(ARG_BOOKING_ID, bookingId);
            child.setArguments(args);
            return child;
        }

        @Override
        public int getItemCount() {
            return 3;
        }
    }
}
