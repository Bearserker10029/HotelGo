package com.example.hotelgo.superadmin.fragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;
import androidx.viewpager2.adapter.FragmentStateAdapter;
import androidx.viewpager2.widget.ViewPager2;

import com.example.hotelgo.R;
import com.example.hotelgo.data.ProfileRepository;
import com.example.hotelgo.profile.ProfileAvatar;
import com.google.android.material.tabs.TabLayout;
import com.google.android.material.tabs.TabLayoutMediator;

/**
 * Host de "Sistema" con 2 pestañas: Resumen (dashboard) y Logs.
 * Las acciones que usan las páginas (p. ej. action_logs_to_logDetails) están
 * definidas en este destino, así navigate() funciona desde dentro del ViewPager2.
 */
public class SuperadminSystemHostFragment extends Fragment {

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.superadmin_system_host, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        ViewPager2 pager = view.findViewById(R.id.pagerSystem);
        // Sin offscreenPageLimit: la página Logs (y su get() a Firestore) se crea al abrir esa pestaña
        pager.setAdapter(new SystemPagerAdapter(this));

        TabLayout tabs = view.findViewById(R.id.tabsSystem);
        new TabLayoutMediator(tabs, pager, (tab, position) -> {
            if (position == 0) {
                tab.setText("Resumen");
                tab.setIcon(R.drawable.ic_bar_chart_24);
            } else {
                tab.setText("Logs");
                tab.setIcon(R.drawable.ic_history_24);
            }
        }).attach();
        com.example.hotelgo.util.TabMemory.attach(pager, "superadmin_sistema");

        // Avatar del encabezado: abre el perfil del Superadmin
        view.findViewById(R.id.btnSuperadminAvatar).setOnClickListener(v ->
                Navigation.findNavController(v).navigate(R.id.superadminProfileFragment));
    }

    @Override
    public void onResume() {
        super.onResume();
        // Si el Superadmin subió una foto en su perfil, se ve también en el encabezado
        ProfileAvatar.apply(requireView().findViewById(R.id.imgHeaderAvatar), ProfileRepository.ROLE_SUPERADMIN);
    }

    private static class SystemPagerAdapter extends FragmentStateAdapter {

        SystemPagerAdapter(@NonNull Fragment fragment) {
            super(fragment);
        }

        @NonNull
        @Override
        public Fragment createFragment(int position) {
            return position == 0 ? new SuperadminDashboardFragment() : new SuperadminLogsFragment();
        }

        @Override
        public int getItemCount() {
            return 2;
        }
    }
}
