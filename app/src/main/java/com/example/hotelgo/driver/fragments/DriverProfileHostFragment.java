package com.example.hotelgo.driver.fragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.viewpager2.adapter.FragmentStateAdapter;
import androidx.viewpager2.widget.ViewPager2;

import com.example.hotelgo.R;
import com.google.android.material.tabs.TabLayout;
import com.google.android.material.tabs.TabLayoutMediator;

/**
 * Host del perfil del taxista con 3 pestañas: Perfil, Vehículo y Configuración.
 * Atrás desde Vehículo o Configuración vuelve a Perfil (como cuando eran pantallas aparte).
 * "Información Personal" sigue siendo un destino propio del nav graph.
 */
public class DriverProfileHostFragment extends Fragment {

    public static final int PAGE_PROFILE = 0;
    public static final int PAGE_VEHICLE = 1;
    public static final int PAGE_SETTINGS = 2;

    private ViewPager2 pager;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.driver_profile_host, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        ViewPager2 viewPager = view.findViewById(R.id.pagerDriverProfile);
        pager = viewPager;
        pager.setAdapter(new ProfilePagerAdapter(this));
        pager.setOffscreenPageLimit(2);

        TabLayout tabs = view.findViewById(R.id.tabsDriverProfile);
        new TabLayoutMediator(tabs, pager, (tab, position) -> {
            switch (position) {
                case PAGE_PROFILE:
                    tab.setText("Perfil");
                    tab.setIcon(R.drawable.ic_person);
                    break;
                case PAGE_VEHICLE:
                    tab.setText("Vehículo");
                    tab.setIcon(R.drawable.ic_taxi);
                    break;
                default:
                    tab.setText("Ajustes");
                    tab.setIcon(R.drawable.ic_help);
                    break;
            }
        }).attach();
        com.example.hotelgo.util.TabMemory.attach(pager, "taxista_perfil");

        OnBackPressedCallback backToFirstPage = new OnBackPressedCallback(false) {
            @Override
            public void handleOnBackPressed() {
                showPage(PAGE_PROFILE);
            }
        };
        requireActivity().getOnBackPressedDispatcher().addCallback(getViewLifecycleOwner(), backToFirstPage);
        pager.registerOnPageChangeCallback(new ViewPager2.OnPageChangeCallback() {
            @Override
            public void onPageSelected(int position) {
                backToFirstPage.setEnabled(position != PAGE_PROFILE);
            }
        });
        // La página actual se restaura después de onViewCreated (p. ej. al volver de Información Personal)
        viewPager.post(() -> backToFirstPage.setEnabled(viewPager.getCurrentItem() != PAGE_PROFILE));
    }

    /** Lo usan las páginas para cambiar de pestaña (antes navegaban a otra pantalla). */
    public void showPage(int position) {
        if (pager != null) pager.setCurrentItem(position);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        pager = null;
    }

    private static class ProfilePagerAdapter extends FragmentStateAdapter {

        ProfilePagerAdapter(@NonNull Fragment fragment) {
            super(fragment);
        }

        @NonNull
        @Override
        public Fragment createFragment(int position) {
            switch (position) {
                case PAGE_PROFILE:
                    return new ProfileFragment();
                case PAGE_VEHICLE:
                    return new DriverVehicleFragment();
                default:
                    return new DriverSettingsFragment();
            }
        }

        @Override
        public int getItemCount() {
            return 3;
        }
    }
}
