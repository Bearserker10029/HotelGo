package com.example.hotelgo.admin.fragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.Navigation;
import androidx.viewpager2.adapter.FragmentStateAdapter;
import androidx.viewpager2.widget.ViewPager2;

import com.example.hotelgo.R;
import com.example.hotelgo.admin.viewmodel.AdminDashboardViewModel;
import com.google.android.material.tabs.TabLayout;
import com.google.android.material.tabs.TabLayoutMediator;

/**
 * Host del dashboard con 3 pestañas: Ocupación, Ingresos y Actividad.
 * Las 3 páginas comparten el {@link AdminDashboardViewModel} con scope de
 * activity (los hijos lo piden con requireActivity()) y se mantienen vivas
 * con offscreenPageLimit = 2 para que los gráficos no se recarguen al deslizar.
 */
public class AdminDashboardHostFragment extends Fragment {

    private AdminDashboardViewModel viewModel;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.admin_dashboard_host, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        viewModel = new ViewModelProvider(requireActivity()).get(AdminDashboardViewModel.class);

        ViewPager2 pager = view.findViewById(R.id.pagerDashboard);
        pager.setAdapter(new DashboardPagerAdapter(this));
        pager.setOffscreenPageLimit(2);

        TabLayout tabs = view.findViewById(R.id.tabsDashboard);
        new TabLayoutMediator(tabs, pager, (tab, position) -> {
            switch (position) {
                case 0:
                    tab.setText("Ocupación");
                    tab.setIcon(R.drawable.ic_bar_chart_24);
                    break;
                case 1:
                    tab.setText("Ingresos");
                    tab.setIcon(R.drawable.ic_trending_up_24);
                    break;
                default:
                    tab.setText("Actividad");
                    tab.setIcon(R.drawable.ic_history_24);
                    break;
            }
        }).attach();

        view.findViewById(R.id.btnAdminAvatar).setOnClickListener(v ->
                Navigation.findNavController(v)
                        .navigate(R.id.action_adminDashboardFragment_to_adminProfileFragment));
    }

    @Override
    public void onResume() {
        super.onResume();
        // Refresca los datos: un cliente pudo hacer checkout mientras tanto
        viewModel.cargarDatos();
    }

    private static class DashboardPagerAdapter extends FragmentStateAdapter {

        DashboardPagerAdapter(@NonNull Fragment fragment) {
            super(fragment);
        }

        @NonNull
        @Override
        public Fragment createFragment(int position) {
            switch (position) {
                case 0:
                    return new AdminDashboardOccupancyFragment();
                case 1:
                    return new AdminDashboardRevenueFragment();
                default:
                    return new AdminDashboardActivityFragment();
            }
        }

        @Override
        public int getItemCount() {
            return 3;
        }
    }
}
