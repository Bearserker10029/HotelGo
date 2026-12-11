package com.example.hotelgo.client.fragments;

import android.content.Context;
import android.content.SharedPreferences;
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
import com.example.hotelgo.client.ClientActivity;
import com.google.android.material.tabs.TabLayout;
import com.google.android.material.tabs.TabLayoutMediator;

/** Perfil del cliente: Cuenta, Métodos de pago y Hoteles favoritos. */
public class ProfileHostFragment extends Fragment {
    public static final int TAB_ACCOUNT = 0;
    public static final int TAB_PAYMENTS = 1;
    public static final int TAB_ADDRESSES = 2;
    private ViewPager2 pager;
    private OnBackPressedCallback backToAccount;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle state) {
        return inflater.inflate(R.layout.client_profile_host, container, false);
    }
    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle state) {
        super.onViewCreated(view, state);
        pager = view.findViewById(R.id.pagerProfileClient);
        pager.setAdapter(new FragmentStateAdapter(this) {
            @NonNull @Override public Fragment createFragment(int position) {
                if (position == TAB_PAYMENTS) return new PaymentMethodsFragment();
                if (position == TAB_ADDRESSES) return new FavoriteHotelsFragment();
                return new ProfileFragment();
            }
            @Override public int getItemCount() { return 3; }
        });
        pager.setOffscreenPageLimit(2);
        TabLayout tabs = view.findViewById(R.id.tabsProfileClient);
        new TabLayoutMediator(tabs, pager, (tab, position) -> {
            if (position == TAB_PAYMENTS) { tab.setText("Pagos"); tab.setIcon(R.drawable.ic_credit_card); }
            else if (position == TAB_ADDRESSES) { tab.setText("Favoritos"); tab.setIcon(R.drawable.ic_bookmark); }
            else { tab.setText("Cuenta"); tab.setIcon(R.drawable.ic_person); }
        }).attach();
        backToAccount = new OnBackPressedCallback(false) {
            @Override public void handleOnBackPressed() { pager.setCurrentItem(TAB_ACCOUNT); }
        };
        requireActivity().getOnBackPressedDispatcher().addCallback(getViewLifecycleOwner(), backToAccount);
        // Última pestaña vista, igual que en Mis Reservas
        SharedPreferences prefs = requireContext()
                .getSharedPreferences(ClientActivity.PREFS_NAME, Context.MODE_PRIVATE);
        int lastTab = prefs.getInt(ClientActivity.KEY_PERFIL_TAB, TAB_ACCOUNT);
        pager.setCurrentItem(lastTab, false);
        backToAccount.setEnabled(lastTab != TAB_ACCOUNT);
        pager.registerOnPageChangeCallback(new ViewPager2.OnPageChangeCallback() {
            @Override public void onPageSelected(int position) {
                if (backToAccount != null) backToAccount.setEnabled(position != TAB_ACCOUNT);
                prefs.edit().putInt(ClientActivity.KEY_PERFIL_TAB, position).apply();
            }
        });
    }
    public void showTab(int position) { if (pager != null) pager.setCurrentItem(position); }
    @Override public void onDestroyView() { pager = null; backToAccount = null; super.onDestroyView(); }
}
