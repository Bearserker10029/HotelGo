package com.example.hotelgo.driver.fragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.viewpager2.adapter.FragmentStateAdapter;
import androidx.viewpager2.widget.ViewPager2;

import com.example.hotelgo.R;
import com.google.android.material.tabs.TabLayout;
import com.google.android.material.tabs.TabLayoutMediator;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * Host del historial del taxista con 2 pestañas: Ganancias y Calificaciones.
 * Atrás desde Calificaciones vuelve a Ganancias (como cuando era una pantalla aparte).
 */
public class DriverHistoryHostFragment extends Fragment {

    public static final int PAGE_EARNINGS = 0;
    public static final int PAGE_RATINGS = 1;

    private ViewPager2 pager;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.driver_history_host, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        ViewPager2 viewPager = view.findViewById(R.id.pagerDriverHistory);
        pager = viewPager;
        pager.setAdapter(new HistoryPagerAdapter(this));
        pager.setOffscreenPageLimit(1);

        TabLayout tabs = view.findViewById(R.id.tabsDriverHistory);
        new TabLayoutMediator(tabs, pager, (tab, position) -> {
            if (position == PAGE_EARNINGS) {
                tab.setText("Ganancias");
                tab.setIcon(R.drawable.ic_attach_money_24);
            } else {
                tab.setText("Calificaciones");
                tab.setIcon(R.drawable.ic_star);
            }
        }).attach();
        com.example.hotelgo.util.TabMemory.attach(pager, "taxista_historial");

        OnBackPressedCallback backToFirstPage = new OnBackPressedCallback(false) {
            @Override
            public void handleOnBackPressed() {
                showPage(PAGE_EARNINGS);
            }
        };
        requireActivity().getOnBackPressedDispatcher().addCallback(getViewLifecycleOwner(), backToFirstPage);
        pager.registerOnPageChangeCallback(new ViewPager2.OnPageChangeCallback() {
            @Override
            public void onPageSelected(int position) {
                backToFirstPage.setEnabled(position != PAGE_EARNINGS);
            }
        });
        // La página actual se restaura después de onViewCreated (p. ej. al volver de otra pantalla)
        viewPager.post(() -> backToFirstPage.setEnabled(viewPager.getCurrentItem() != PAGE_EARNINGS));

        String hoy = new SimpleDateFormat("EEE d MMM", new Locale("es", "PE")).format(new Date());
        ((TextView) view.findViewById(R.id.tvDriverFecha)).setText(hoy.replace(".", ""));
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

    private static class HistoryPagerAdapter extends FragmentStateAdapter {

        HistoryPagerAdapter(@NonNull Fragment fragment) {
            super(fragment);
        }

        @NonNull
        @Override
        public Fragment createFragment(int position) {
            return position == PAGE_EARNINGS ? new HistoryFragment() : new DriverRatingsFragment();
        }

        @Override
        public int getItemCount() {
            return 2;
        }
    }
}
