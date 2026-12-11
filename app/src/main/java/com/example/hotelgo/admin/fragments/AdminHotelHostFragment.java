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
import com.example.hotelgo.admin.AdminHeader;
import com.google.android.material.tabs.TabLayout;
import com.google.android.material.tabs.TabLayoutMediator;

/**
 * Host de "Mi hotel" con 3 pestañas: Datos, Ubicación y Fotos.
 * Mantiene las 3 páginas vivas (offscreenPageLimit = 2) para que
 * el mapa y las fotos no se recarguen al deslizar.
 */
public class AdminHotelHostFragment extends Fragment {

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.admin_hotel_host, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        AdminHeader.bind(view, "Mi hotel");

        ViewPager2 pager = view.findViewById(R.id.pagerHotel);
        pager.setAdapter(new HotelPagerAdapter(this));
        pager.setOffscreenPageLimit(2);

        TabLayout tabs = view.findViewById(R.id.tabsHotel);
        new TabLayoutMediator(tabs, pager, (tab, position) -> {
            switch (position) {
                case 0:
                    tab.setText("Datos");
                    tab.setIcon(R.drawable.ic_info_24);
                    break;
                case 1:
                    tab.setText("Ubicación");
                    tab.setIcon(R.drawable.ic_map_24);
                    break;
                default:
                    tab.setText("Fotos");
                    tab.setIcon(R.drawable.ic_photo_24);
                    break;
            }
        }).attach();
        com.example.hotelgo.util.TabMemory.attach(pager, "admin_hotel");
    }

    private static class HotelPagerAdapter extends FragmentStateAdapter {

        HotelPagerAdapter(@NonNull Fragment fragment) {
            super(fragment);
        }

        @NonNull
        @Override
        public Fragment createFragment(int position) {
            switch (position) {
                case 0:
                    return new AdminHotelFragment();
                case 1:
                    return new AdminLocationFragment();
                default:
                    return new AdminPhotosFragment();
            }
        }

        @Override
        public int getItemCount() {
            return 3;
        }
    }
}
