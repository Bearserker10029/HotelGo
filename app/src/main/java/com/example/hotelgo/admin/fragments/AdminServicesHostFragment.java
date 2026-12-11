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
import com.google.android.material.tabs.TabLayout;
import com.google.android.material.tabs.TabLayoutMediator;

/**
 * Host de Servicios con 2 pestañas fijas: Servicios y Reportes.
 */
public class AdminServicesHostFragment extends Fragment {

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.admin_services_host, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        com.example.hotelgo.admin.AdminUi.bindTopBar(view, "Servicios", null);
        View back = view.findViewById(R.id.btnBack);
        back.setVisibility(View.VISIBLE);
        back.setOnClickListener(v -> androidx.navigation.fragment.NavHostFragment.findNavController(this).navigateUp());

        ViewPager2 pager = view.findViewById(R.id.pagerServices);
        pager.setAdapter(new ServicesPagerAdapter(this));

        TabLayout tabs = view.findViewById(R.id.tabsServices);
        new TabLayoutMediator(tabs, pager, (tab, position) -> {
            if (position == 0) {
                tab.setText("Servicios");
                tab.setIcon(R.drawable.ic_room_service_24);
            } else {
                tab.setText("Reportes");
                tab.setIcon(R.drawable.ic_analytics_24);
            }
        }).attach();
        com.example.hotelgo.util.TabMemory.attach(pager, "admin_servicios");
    }

    private static class ServicesPagerAdapter extends FragmentStateAdapter {

        ServicesPagerAdapter(@NonNull Fragment fragment) {
            super(fragment);
        }

        @NonNull
        @Override
        public Fragment createFragment(int position) {
            return position == 0 ? new AdminServicesFragment() : new AdminServicesReportFragment();
        }

        @Override
        public int getItemCount() {
            return 2;
        }
    }
}
