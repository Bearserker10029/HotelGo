package com.example.hotelgo.admin.fragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.viewpager2.adapter.FragmentStateAdapter;
import androidx.viewpager2.widget.ViewPager2;

import com.example.hotelgo.R;
import com.example.hotelgo.admin.AdminHeader;
import com.example.hotelgo.admin.viewmodel.AdminCheckinViewModel;
import com.example.hotelgo.model.CheckinGuest;
import com.google.android.material.tabs.TabLayout;
import com.google.android.material.tabs.TabLayoutMediator;

import java.util.List;

/**
 * Host de Recepción con 2 pestañas: Check-in (llegadas) y Check-out (salidas).
 * La pestaña Check-out lista las salidas; el cobro se apila sobre este host.
 */
public class AdminReceptionHostFragment extends Fragment {

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             Bundle savedInstanceState) {
        return inflater.inflate(R.layout.admin_reception_host, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        AdminHeader.bind(view, "Recepción");

        ViewPager2 pager = view.findViewById(R.id.pagerReception);
        pager.setAdapter(new ReceptionPagerAdapter(this));

        TabLayout tabs = view.findViewById(R.id.tabsReception);
        new TabLayoutMediator(tabs, pager, (tab, position) -> {
            tab.setText(position == 0 ? "Check-in" : "Check-out");
            tab.setIcon(position == 0 ? R.drawable.ic_check_circle : R.drawable.ic_logout);
        }).attach();
        com.example.hotelgo.util.TabMemory.attach(pager, "admin_recepcion");

        AdminCheckinViewModel viewModel = new ViewModelProvider(requireActivity())
                .get(AdminCheckinViewModel.class);

        viewModel.getLlegadas().observe(getViewLifecycleOwner(), lista ->
                actualizarBadge(tabs.getTabAt(0), contarPendientes(lista)));
        viewModel.getSalidas().observe(getViewLifecycleOwner(), lista ->
                actualizarBadge(tabs.getTabAt(1), contarPendientes(lista)));
    }

    private void actualizarBadge(@Nullable TabLayout.Tab tab, int pendientes) {
        if (tab == null) return;
        if (pendientes > 0) {
            tab.getOrCreateBadge().setNumber(pendientes);
        } else if (tab.getBadge() != null) {
            tab.getBadge().setVisible(false);
        }
    }

    private int contarPendientes(@Nullable List<CheckinGuest> lista) {
        if (lista == null) return 0;
        int n = 0;
        for (CheckinGuest g : lista) if (!g.isRegistrado()) n++;
        return n;
    }

    private static class ReceptionPagerAdapter extends FragmentStateAdapter {

        ReceptionPagerAdapter(@NonNull Fragment fragment) {
            super(fragment);
        }

        @NonNull
        @Override
        public Fragment createFragment(int position) {
            // FIX: la pestaña Check-out es la LISTA de salidas, no la pantalla de cobro
            return position == 0 ? new CheckinFragment() : new AdminCheckoutListFragment();
        }

        @Override
        public int getItemCount() {
            return 2;
        }
    }
}