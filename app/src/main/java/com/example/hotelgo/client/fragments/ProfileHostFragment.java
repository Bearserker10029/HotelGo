package com.example.hotelgo.client.fragments;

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
 * Host del "Perfil" del cliente con 3 pestañas: Cuenta, Estadísticas y Almacenamiento.
 * Las filas "Mis estadísticas" y "Almacenamiento local" del perfil abren su pestaña, y
 * "Atrás" desde ellas vuelve a Cuenta (como antes, cuando eran pantallas apiladas).
 */
public class ProfileHostFragment extends Fragment {

    public static final int TAB_ACCOUNT = 0;
    public static final int TAB_STATS = 1;
    public static final int TAB_STORAGE = 2;

    private ViewPager2 pager;
    private OnBackPressedCallback backToAccount;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.client_profile_host, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        pager = view.findViewById(R.id.pagerProfileClient);
        pager.setAdapter(new ProfilePagerAdapter(this));
        pager.setOffscreenPageLimit(2);

        TabLayout tabs = view.findViewById(R.id.tabsProfileClient);
        new TabLayoutMediator(tabs, pager, (tab, position) -> {
            switch (position) {
                case TAB_ACCOUNT:
                    tab.setText("Cuenta");
                    tab.setIcon(R.drawable.ic_person);
                    break;
                case TAB_STATS:
                    tab.setText("Resumen");
                    tab.setIcon(R.drawable.ic_bar_chart_24);
                    break;
                default:
                    tab.setText("Archivos");
                    tab.setIcon(R.drawable.ic_document);
                    break;
            }
        }).attach();

        backToAccount = new OnBackPressedCallback(false) {
            @Override
            public void handleOnBackPressed() {
                pager.setCurrentItem(TAB_ACCOUNT);
            }
        };
        requireActivity().getOnBackPressedDispatcher().addCallback(getViewLifecycleOwner(), backToAccount);
        pager.registerOnPageChangeCallback(new ViewPager2.OnPageChangeCallback() {
            @Override
            public void onPageSelected(int position) {
                if (backToAccount != null) backToAccount.setEnabled(position != TAB_ACCOUNT);
            }
        });
    }

    @Override
    public void onViewStateRestored(@Nullable Bundle savedInstanceState) {
        super.onViewStateRestored(savedInstanceState);
        // Al volver a esta pestaña (o al rotar) el pager restaura la página que estaba abierta
        if (pager != null && backToAccount != null) {
            backToAccount.setEnabled(pager.getCurrentItem() != TAB_ACCOUNT);
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        pager = null;
        backToAccount = null;
    }

    /** Lo usan las filas del perfil para abrir Estadísticas o Almacenamiento. */
    public void showTab(int position) {
        if (pager != null) pager.setCurrentItem(position);
    }

    private static class ProfilePagerAdapter extends FragmentStateAdapter {

        ProfilePagerAdapter(@NonNull Fragment fragment) {
            super(fragment);
        }

        @NonNull
        @Override
        public Fragment createFragment(int position) {
            switch (position) {
                case TAB_ACCOUNT:
                    return new ProfileFragment();
                case TAB_STATS:
                    return new ClientStatsFragment();
                default:
                    return new StorageFragment();
            }
        }

        @Override
        public int getItemCount() {
            return 3;
        }
    }
}
